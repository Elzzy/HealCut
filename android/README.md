# HealCUT Android app

The native Android app is designed for Android 10 or newer. It opens an embedded YouTube livestream, lets the user choose the start and end times, asks Android for screen-capture and playback-audio permission, and saves the selected section as an MP4 in `Movies/HealCUT`.

The app records only after the user starts a capture session. Android displays its screen-capture consent and the foreground recording notification. The video and audio remain on the phone. Playback audio capture depends on Android and on the source app allowing playback capture; a source that blocks it may produce a silent recording. YouTube DVR and embedding must be enabled for the stream.

## Build

The GitHub Actions workflow builds an installable debug APK and an unsigned release AAB. The AAB must be signed with the publisher's Play upload key before Play Console will accept it. Never commit a keystore or its passwords to this repository.

The app targets Android 16 (API 36), as currently required for new Play submissions. The privacy policy is hosted at [HealCUT privacy policy](https://elzzy.github.io/HealCut/privacy.html).
