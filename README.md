# ZIP Viewer

A small Android app that keeps the photos and videos from downloaded ZIP files in private storage, so they stay out of your gallery and photo backup.

## Features
- Import a ZIP with "Open with", Share or the Import button, including password-protected ZIPs
- Delete the original ZIP after importing
- Swipe through photos and videos in one viewer
- Video player with automatic rotation, speed control, touch lock and brightness and volume gestures
- Share, save, rename and delete files; export a folder as a ZIP
- App lock using your phone's fingerprint or screen lock
- No internet permission

## Install
Download `ZipViewer.apk` from the Releases page and open it on Android 8 or newer. Allow "Install unknown apps" if asked.

## Good to know
- Uninstalling the app or clearing its data deletes everything imported. Export what you want to keep.
- The app lock hides the app's screens. It does not add its own encryption to the files.
- Without a screen lock on the phone, the app does not lock.

## Build
On Ubuntu 24.04, run `./build.sh` (as root the first time, so it can install the build tools). It creates a signing key in `keys/` if there is none. Set `KEYSTORE` and `KEYSTORE_PASS` to use your own.

## License
MIT. Uses [zip4j](https://github.com/srikanth-lingala/zip4j) (Apache License 2.0).
