# Navaa Link 0.4.0

[Downloads](https://github.com/yasin1364/Navaa-Android/releases) · [Changelog](CHANGELOG.md) · [Checklist](TASKS.md) · [Windows companion](https://github.com/yasin1364/Navaa)

Separate application ID app.navaa.mobile.linked. No migration from 0.3.1. Use only one local monitor. To display Windows speeds and daily usage, authorize USB debugging on a trusted PC with adb on PATH, run Phone-Link.cmd (C), enable USB in Navaa 1.8 Ctrl+4 → More and enter the temporary ten-digit code under Tools. Disconnect on both sides and use D to remove the forwarding rule. No signing key is included.

Navaa displays download and upload rates in its dashboard and in an ongoing Android notification. Tap **Start monitoring** and allow notifications. The graph shows the latest 60 samples. The Reports tab shows the current day and month and exports recorded daily totals to CSV. Settings include language, theme, color, direction order, units and optional startup after reboot.

Android 8.0 or later on ARM64 or x86-64. The Android screens use native Java views. The Rust sampling function is adapted from Navaa for Windows and called through JNI. All reports stay on the device until you export them. The INTERNET permission allows read-only polling of 127.0.0.1:18762 via adb reverse while Tools is visible.

Reports cover periods when its foreground service is running. Android device-wide counters can include LAN traffic. Android versions, notification permissions, manufacturer settings and force-stop affect notification visibility and restart behavior. This build has passed its host unit test and Android package checks. On-device installation, notification behavior and reboot have yet to be verified.

## Build

On Linux, use JDK 17 or newer, Rust with the aarch64-linux-android and x86_64-linux-android targets, the Android 35 platform, SDK build-tools 35, and ZIP utilities. Run these commands from this directory. The keystore is your own local file.

```bash
rustup target add aarch64-linux-android x86_64-linux-android
export ANDROID_TOOLS="$ANDROID_SDK_ROOT/build-tools/35.0.0"
export ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
export NAVAA_KEYSTORE="/absolute/path/to/your-keystore.p12"
export NAVAA_KEY_ALIAS="your-alias"
read -rs -p "Keystore password: " NAVAA_STORE_PASSWORD
export NAVAA_STORE_PASSWORD
bash build.sh
unset NAVAA_STORE_PASSWORD
```

The APK appears under build/. Set NAVAA_BUNDLETOOL to the absolute path of the standalone Bundletool 1.18.1 JAR to also create an unsigned AAB. Sign the AAB with your Play upload key before submission. The downloadable preview APK uses a test signing certificate. Android app updates require a compatible signing certificate.

The Linux build also accepts NAVAA_ECJ as the absolute path to the standalone Eclipse compiler JAR if using a JRE. The build downloads no dependencies.

## 0.3.1

To start monitoring after reboot, enable **Start monitoring on boot** at the top of Settings. The service starts in the background after Android delivers the boot event. Allow notifications to see the rate.

Four bottom tabs separate Live, Reports, Tools and Settings. Open Tools for the stopwatch and network interfaces. Expand a settings category to adjust it.

The small icon now renders a numeric rate and unit. Default: combined download and upload in decimal KB/s, automatically scaled to MB/s and GB/s. Select download or upload in Settings. Device software may hide or resize notification icons. The optional movable readout requires Display over other apps permission. Tap it to hide briefly. The launcher artwork is the 128 px image from the Windows ICO.

Reports now include hourly buckets for today, Monday-based weeks and a month-end estimate. Thresholds use decimal MB. The stopwatch counts sampled traffic, with partial sampling intervals estimated. Network selection applies to subsequent samples, and reports combine selections. Non-mobile is the device total minus mobile. The live screen lists visible network interfaces, and local addresses. It does not enumerate other applications' TCP sockets. New controls use English and Persian. System UI and overlay behavior require device testing.
