# HealCUT Android app

The native Android app is designed for Android 10 or newer. It opens an embedded YouTube livestream, lets the user choose the start and end times, asks Android for screen-capture and playback-audio permission, and saves the selected section as an MP4 in `Movies/HealCUT`.

The app records only after the user starts a capture session. Android displays its screen-capture consent and the foreground recording notification. The video and audio remain on the phone. Playback audio capture depends on Android and on the source app allowing playback capture; a source that blocks it may produce a silent recording. YouTube DVR and embedding must be enabled for the stream.

## Build

The GitHub Actions workflow builds an installable debug APK and a release AAB. Without signing secrets, the AAB is unsigned and cannot be uploaded to Play Console. To build a signed AAB, the adult publisher must create and keep their Play upload key, then add these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`: the upload keystore file encoded as base64
- `ANDROID_KEY_ALIAS`: the alias chosen when creating the upload key
- `ANDROID_STORE_PASSWORD`: the keystore password
- `ANDROID_KEY_PASSWORD`: the key password

Never commit the keystore or its passwords to this public repository. Add secrets under **Settings → Secrets and variables → Actions**. Rerun the Android workflow after adding all four. The resulting `HealCUT-release.aab` will be signed with that key. Keep a secure backup of the keystore and passwords; losing them can prevent future updates.

The app targets Android 16 (API 36), as currently required for new Play submissions. The privacy policy is hosted at [HealCUT privacy policy](https://elzzy.github.io/HealCut/privacy.html).
