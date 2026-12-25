# Purify Next

Update to Purify to bring it up to scratch with modern phones.

Unofficial 2026 modernization of [Purify by echo-devim](https://github.com/echo-devim/purify). Original concept and work credited to echo-devim. GPLv3; see [license](https://www.gnu.org/licenses/gpl-3.0.html).

Experimental APK editor: replaces two known ad-host strings in DEX files. Output is unsigned and requires separate signing. Some apps may break; only modify apps you have permission to modify.

## Build
JDK 17, Gradle 8.13, Android SDK 36. Run `gradle :app:testDebugUnitTest :app:assembleDebug`. Download the debug APK artifact from [Actions](https://github.com/joesnose/Purify-next/actions) after a successful build.
