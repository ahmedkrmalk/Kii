# DataVault Explorer

Native Kotlin Android file browser. It browses files in-place through Android's Storage Access Framework. It does not copy, move, modify, or delete user files.

## Build
Upload this project to GitHub. Open Actions -> Build DataVault APK -> Run workflow. Download `DataVault-Explorer-APK` from Artifacts.

## Android access limitations
Choose the Android directory using the system folder picker. Android versions may prevent selection or traversal of `Android/data` and `Android/obb`. This app does not bypass those restrictions. `Android/media` is generally the most accessible area for shared WhatsApp media.
