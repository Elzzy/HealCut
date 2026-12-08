# HealCUT

## Use HealCUT on a phone, from anywhere

**[Open HealCUT in your phone browser](https://elzzy.github.io/HealCut/)**

Choose a video saved on your Android phone or iPhone, enter start and end times, then tap **Make my clip** and **Save my clip**. Your video is processed in the browser on your device; it is not uploaded to HealCUT.

The first use downloads the browser video tool (about 31 MB). Keep the page open while it works. Shorter videos work best on phones, especially older models.

## Download and start on Windows

**[Download HealCUT for Windows](https://github.com/Elzzy/HealCut/releases/latest/download/HealCUT-Windows-Portable.zip)**

1. Open your **Downloads** folder.
2. Right-click **HealCUT-Windows-Portable.zip** and choose **Extract All…**. Choose **Extract**.
3. Open the new **HealCut** folder and double-click **START HERE.txt**.
4. To open HealCUT, double-click **Run HealCUT.bat**. Leave the black window open while you use the app; close it when you are done.

You do not need to install Python or FFmpeg. Keep everything in the extracted folder together. If Windows shows a security warning you do not recognize, stop and ask someone you trust for help.

## What HealCUT does

HealCUT is a browser-based clipping studio. The phone web app trims a video saved on your device. The Windows app can make clips from video files on the computer or record a section of a public or unlisted YouTube Live stream using browser tab sharing.

### Clip a video file on your computer

1. Open **Python cutter · saved video files** in HealCUT.
2. Choose a video file.
3. Enter the start and end times in seconds. For example, `15` and `45` makes a 30-second clip starting at 15 seconds.
4. Choose **Cut with Python**. The finished MP4 downloads to your Downloads folder.

Large videos can take a while to process. HealCUT exports 1920×1080 MP4 and preserves the source proportions.

### Clip a YouTube Live stream on Windows

Paste a public or unlisted YouTube Live link and choose **Load & connect**. If asked, share the HealCUT browser tab and turn on tab audio. The stream must allow rewinding. Keep HealCUT open during recording.

HealCUT does not download YouTube videos or bypass access controls. Only record and clip videos you have permission to use.

## Run locally from source

For people comfortable with Python: install Python 3.10 or newer and FFmpeg, run `python app.py`, then open [http://localhost:8765](http://localhost:8765).
