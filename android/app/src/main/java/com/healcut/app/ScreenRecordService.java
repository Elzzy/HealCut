package com.healcut.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ScreenRecordService extends Service {
    public static final String ACTION_START = "com.healcut.app.action.START";
    public static final String ACTION_READY = "com.healcut.app.action.READY";
    public static final String ACTION_BEGIN_TIMER = "com.healcut.app.action.BEGIN_TIMER";
    public static final String ACTION_STOP = "com.healcut.app.action.STOP";
    public static final String ACTION_FINISHED = "com.healcut.app.action.FINISHED";
    public static final String ACTION_ERROR = "com.healcut.app.action.ERROR";
    public static final String EXTRA_DURATION_SECONDS = "durationSeconds";
    public static final String EXTRA_MESSAGE = "message";

    private static final String CHANNEL_ID = "healcut_recording";
    private static final int NOTIFICATION_ID = 61;
    private static final int SAMPLE_RATE = 48000;
    private static final int CHANNELS = 2;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean stopping = new AtomicBoolean(false);
    private MediaProjection projection;
    private VirtualDisplay virtualDisplay;
    private MediaCodec videoEncoder;
    private MediaCodec audioEncoder;
    private AudioRecord audioRecord;
    private MediaMuxer muxer;
    private ParcelFileDescriptor outputPfd;
    private Uri outputUri;
    private Thread encoderThread;
    private int width;
    private int height;
    private int density;
    private int videoTrack = -1;
    private int audioTrack = -1;
    private boolean muxerStarted;
    private boolean timerStarted;
    private boolean finalized;
    private double durationSeconds;
    private long audioBytesQueued;
    private long bitrate;
    private String failureMessage;

    private final MediaProjection.Callback projectionCallback = new MediaProjection.Callback() {
        @Override public void onStop() { requestStop(null); }
    };

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        String action = intent.getAction();
        if (ACTION_STOP.equals(action)) {
            requestStop(null);
            return START_NOT_STICKY;
        }
        if (ACTION_BEGIN_TIMER.equals(action)) {
            beginStopTimer();
            return START_NOT_STICKY;
        }
        if (!ACTION_START.equals(action)) return START_NOT_STICKY;
        durationSeconds = intent.getDoubleExtra(EXTRA_DURATION_SECONDS, 285);
        try {
            startForeground(NOTIFICATION_ID, notification(),
                    Build.VERSION.SDK_INT >= 29 ? android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION : 0);
            startCapture(intent);
        } catch (Exception e) {
            requestStop("Could not start screen recording: " + safeMessage(e));
        }
        return START_NOT_STICKY;
    }

    private void startCapture(Intent startIntent) throws Exception {
        int resultCode = startIntent.getIntExtra(CaptureActivity.EXTRA_RESULT_CODE, 0);
        Intent captureData = parcelableIntent(startIntent, CaptureActivity.EXTRA_CAPTURE_DATA);
        if (captureData == null) throw new IllegalStateException("Screen recording permission was not received.");
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        projection = manager.getMediaProjection(resultCode, captureData);
        if (projection == null) throw new IllegalStateException("Android did not start screen capture.");
        projection.registerCallback(projectionCallback, mainHandler);

        readDisplaySize();
        createOutput();
        configureVideoEncoder();
        configureAudioEncoder();
        configureAudioCapture();
        virtualDisplay = projection.createVirtualDisplay("HealCUT", width, height, density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, videoEncoder.createInputSurface(), null, mainHandler);
        videoEncoder.start();
        audioEncoder.start();
        audioRecord.startRecording();

        encoderThread = new Thread(this::encodeLoop, "HealCUT-codec-loop");
        encoderThread.start();
        broadcast(ACTION_READY, null);
    }

    private Intent parcelableIntent(Intent source, String key) {
        if (Build.VERSION.SDK_INT >= 33) return source.getParcelableExtra(key, Intent.class);
        //noinspection deprecation
        return source.getParcelableExtra(key);
    }

    private void readDisplaySize() {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(metrics);
        width = metrics.widthPixels & ~1;
        height = metrics.heightPixels & ~1;
        density = metrics.densityDpi;
        if (width < height) {
            int oldWidth = width;
            width = height;
            height = oldWidth;
        }
    }

    private void createOutput() throws IOException {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        ContentValues values = new ContentValues();
        values.put(MediaStore.Video.Media.DISPLAY_NAME, "HealCUT_" + stamp + ".mp4");
        values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/HealCUT");
            values.put(MediaStore.Video.Media.IS_PENDING, 1);
        }
        outputUri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
        if (outputUri == null) throw new IOException("Could not create the clip in Movies/HealCUT.");
        outputPfd = getContentResolver().openFileDescriptor(outputUri, "w");
        if (outputPfd == null) throw new IOException("Could not open the clip file.");
        muxer = new MediaMuxer(outputPfd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
    }

    private void configureVideoEncoder() throws IOException {
        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        bitrate = Math.min(18_000_000L, Math.max(5_000_000L, (long) width * height * 5L));
        format.setInteger(MediaFormat.KEY_BIT_RATE, (int) bitrate);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, 30);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        videoEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
    }

    private void configureAudioEncoder() throws IOException {
        MediaFormat format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, SAMPLE_RATE, CHANNELS);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, 160_000);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32_768);
        audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        audioEncoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
    }

    private void configureAudioCapture() {
        AudioFormat format = new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                .build();
        AudioPlaybackCaptureConfiguration config = new AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .build();
        int min = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
        audioRecord = new AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(Math.max(min * 2, 64_000))
                .setAudioPlaybackCaptureConfig(config)
                .build();
        if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException("Playback audio capture did not initialize on this phone.");
    }

    private void encodeLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
        MediaCodec.BufferInfo videoInfo = new MediaCodec.BufferInfo();
        MediaCodec.BufferInfo audioInfo = new MediaCodec.BufferInfo();
        boolean audioInputEos = false;
        boolean videoInputEos = false;
        boolean videoOutputEos = false;
        boolean audioOutputEos = false;
        try {
            while (!videoOutputEos || !audioOutputEos) {
                if (stopping.get() && !videoInputEos) {
                    videoEncoder.signalEndOfInputStream();
                    videoInputEos = true;
                }
                if (stopping.get() && !audioInputEos) {
                    int inputIndex = audioEncoder.dequeueInputBuffer(10_000);
                    if (inputIndex >= 0) {
                        audioEncoder.queueInputBuffer(inputIndex, 0, 0, audioPresentationTime(), MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        audioInputEos = true;
                    }
                } else if (!stopping.get()) {
                    feedAudioEncoder();
                }
                videoOutputEos = drainEncoder(videoEncoder, videoInfo, false) || videoOutputEos;
                audioOutputEos = drainEncoder(audioEncoder, audioInfo, true) || audioOutputEos;
                if (stopping.get() && !audioInputEos && audioRecord != null && audioRecord.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                    audioInputEos = queueAudioEos();
                }
                if (!stopping.get()) Thread.sleep(4);
            }
        } catch (Exception e) {
            failureMessage = "Recording stopped: " + safeMessage(e);
        } finally {
            finishEncoding();
        }
    }

    private void feedAudioEncoder() {
        int inputIndex = audioEncoder.dequeueInputBuffer(0);
        if (inputIndex < 0) return;
        ByteBuffer input = audioEncoder.getInputBuffer(inputIndex);
        if (input == null) return;
        input.clear();
        int count = audioRecord.read(input, input.remaining(), AudioRecord.READ_NON_BLOCKING);
        if (count > 0) {
            long pts = audioPresentationTime();
            audioBytesQueued += count;
            audioEncoder.queueInputBuffer(inputIndex, 0, count, pts, 0);
        } else {
            audioEncoder.queueInputBuffer(inputIndex, 0, 0, audioPresentationTime(), 0);
        }
    }

    private boolean queueAudioEos() {
        int inputIndex = audioEncoder.dequeueInputBuffer(0);
        if (inputIndex < 0) return false;
        audioEncoder.queueInputBuffer(inputIndex, 0, 0, audioPresentationTime(), MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        return true;
    }

    private long audioPresentationTime() {
        return audioBytesQueued * 1_000_000L / (SAMPLE_RATE * CHANNELS * 2L);
    }

    private boolean drainEncoder(MediaCodec codec, MediaCodec.BufferInfo info, boolean audio) {
        boolean eos = false;
        while (true) {
            int index = codec.dequeueOutputBuffer(info, 0);
            if (index == MediaCodec.INFO_TRY_AGAIN_LATER) break;
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                int track = muxer.addTrack(codec.getOutputFormat());
                if (audio) audioTrack = track; else videoTrack = track;
                startMuxerIfReady();
            } else if (index >= 0) {
                ByteBuffer data = codec.getOutputBuffer(index);
                if (data != null && info.size > 0 && muxerStarted && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                    data.position(info.offset);
                    data.limit(info.offset + info.size);
                    muxer.writeSampleData(audio ? audioTrack : videoTrack, data, info);
                }
                eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                codec.releaseOutputBuffer(index, false);
                if (eos) break;
            }
        }
        return eos;
    }

    private void startMuxerIfReady() {
        if (!muxerStarted && audioTrack >= 0 && videoTrack >= 0) {
            muxer.start();
            muxerStarted = true;
        }
    }

    private void beginStopTimer() {
        if (timerStarted || stopping.get()) return;
        timerStarted = true;
        long stopAfter = Math.max(1000L, (long) (durationSeconds * 1000.0) + 2500L);
        mainHandler.postDelayed(() -> requestStop(null), stopAfter);
        updateNotification("Recording your selected section");
    }

    private void requestStop(String message) {
        if (message != null && !message.isEmpty()) failureMessage = message;
        if (!stopping.compareAndSet(false, true)) return;
        try { if (audioRecord != null && audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) audioRecord.stop(); } catch (Exception ignored) {}
        if (virtualDisplay != null) { virtualDisplay.release(); virtualDisplay = null; }
        if (projection != null) { try { projection.unregisterCallback(projectionCallback); projection.stop(); } catch (Exception ignored) {} projection = null; }
        if (encoderThread == null) finishEncoding();
    }

    private synchronized void finishEncoding() {
        if (finalized) return;
        finalized = true;
        try { if (muxerStarted && muxer != null) muxer.stop(); } catch (Exception ignored) {}
        try { if (muxer != null) muxer.release(); } catch (Exception ignored) {}
        muxer = null;
        try { if (videoEncoder != null) { videoEncoder.stop(); videoEncoder.release(); } } catch (Exception ignored) {}
        try { if (audioEncoder != null) { audioEncoder.stop(); audioEncoder.release(); } } catch (Exception ignored) {}
        try { if (audioRecord != null) audioRecord.release(); } catch (Exception ignored) {}
        try { if (virtualDisplay != null) virtualDisplay.release(); } catch (Exception ignored) {}
        try { if (projection != null) projection.stop(); } catch (Exception ignored) {}
        try { if (outputPfd != null) outputPfd.close(); } catch (Exception ignored) {}
        outputPfd = null;
        String message = failureMessage;
        if (message == null) {
            if (outputUri != null && Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Video.Media.IS_PENDING, 0);
                getContentResolver().update(outputUri, values, null, null);
            }
            message = "Clip saved in Movies/HealCUT.";
        } else if (outputUri != null) {
            try { getContentResolver().delete(outputUri, null, null); } catch (Exception ignored) {}
        }
        broadcast(failureMessage == null ? ACTION_FINISHED : ACTION_ERROR, message);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
        encoderThread = null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "HealCUT recording", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shows when HealCUT is recording the selected livestream section.");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    private Notification notification() {
        createNotificationChannel();
        Intent stop = new Intent(this, ScreenRecordService.class).setAction(ACTION_STOP);
        PendingIntent action = PendingIntent.getService(this, 62, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.presence_video_online)
                .setContentTitle("HealCUT is ready")
                .setContentText("Recording starts when livestream playback begins.")
                .setOngoing(true)
                .addAction(android.R.drawable.ic_media_pause, "Stop", action)
                .build();
    }

    private void updateNotification(String text) {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.presence_video_online)
                .setContentTitle("HealCUT is recording")
                .setContentText(text)
                .setOngoing(true);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID, builder.build());
    }

    private void broadcast(String action, String message) {
        Intent intent = new Intent(action).setPackage(getPackageName());
        if (message != null) intent.putExtra(EXTRA_MESSAGE, message);
        if (outputUri != null) intent.putExtra("outputUri", outputUri.toString());
        sendBroadcast(intent);
    }

    private String safeMessage(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onDestroy() {
        if (!stopping.get()) requestStop(null);
        super.onDestroy();
    }
}
