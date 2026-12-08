# HealCUT

HealCUT is a browser-based clipping studio with a small Python server. The web page handles YouTube playback and browser-authorized live capture; Python serves the app and provides an FFmpeg-powered cutter for saved video files.

## Run on Windows

1. Install Python 3.10 or newer and install FFmpeg. Make sure `python` and `ffmpeg` work from Command Prompt.
2. Double-click [Run HealCUT.bat](Run%20HealCUT.bat). It starts the local server and opens HealCUT in your default browser.
3. If you prefer to start the server yourself, run `python app.py` in this folder, then open [http://localhost:8765](http://localhost:8765).

The Windows launcher checks that Python and FFmpeg are available, and reuses an already running HealCUT server. Its server console stays open so you can close it to stop HealCUT.

## Live YouTube clipping

Paste a public or unlisted YouTube Live link, load the stream, and use its rewind controls to select a section. The browser requires you to share the HealCUT tab with audio for live capture. YouTube does not expose its underlying video feed to an ordinary web page, so this workflow uses browser tab capture and may require the app to stay open during the clip.

## Saved video files

Choose a local video and start/end times in seconds. The Python cutter exports an MP4 at 1920×1080, preserving the source aspect ratio with padding when needed. Video is processed on the computer running HealCUT; the temporary upload and output are removed after download.

## Notes

- The Python server uses only the Python standard library; FFmpeg is required for file cutting.
- File uploads are limited to 2 GB and clip duration to four hours.
- MP4 encoding can take time, depending on source size and computer speed.
- HealCUT does not bypass YouTube access controls or turn a YouTube URL into a source file. Only use videos you have permission to record and clip.
