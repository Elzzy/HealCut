# HealCUT

## Record a clip from a live YouTube stream

**[Open HealCUT](https://elzzy.github.io/HealCut/)** on a computer in Chrome or Edge.

1. Paste the church livestream link and choose **Load & connect**.
2. Drag the timeline and the **IN** and **OUT** handles to choose the section. For example, set **IN** to `00:15` and **OUT** to `05:00`.
3. Choose **Clip this range**. When the browser asks what to share, choose the HealCUT tab and turn on tab audio.
4. HealCUT records the selected playback, leaves the livestream running, and prepares an MP4 you can download.

The browser records the visible YouTube player area and its tab audio. HealCUT saves a 1080p MP4; the picture quality depends on the source stream. YouTube DVR must be enabled, and the selected section must still be available in its rewind window.

Live screen recording needs a desktop browser. Phone browsers cannot let a web page record another app’s screen. On a phone, use its built-in screen recorder, then move the saved video to a computer to trim it with HealCUT.

## Download and start HealCUT on Windows

**[Download HealCUT for Windows](https://github.com/Elzzy/HealCut/releases/latest/download/HealCUT-Windows-Portable.zip)**

1. Open your **Downloads** folder.
2. Right-click **HealCUT-Windows-Portable.zip** and choose **Extract All…**. Choose **Extract**.
3. Open the new **HealCut** folder and double-click **START HERE.txt**.
4. Double-click **Run HealCUT.bat**. Leave the black window open while you use the app; close it when you are done.

The portable app includes Python and FFmpeg. Keep the files together in the extracted folder.

## Cut an existing video file

In the Windows app, find **Python cutter · saved video files**, choose a video, enter start and end times in seconds, then choose **Cut with Python**. The result downloads as an MP4.

## Run locally from source

For people comfortable with Python: install Python 3.10 or newer and FFmpeg, run `python app.py`, then open [http://localhost:8765](http://localhost:8765).
