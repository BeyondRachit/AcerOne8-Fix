# Hostel WiFi for MIET (Android app)

A small, root-free Android app for MIET hostel Wi-Fi portals. It signs in with your own roll number and password, can save the login encrypted with Android Keystore, and can sign in again after a restart or when Wi-Fi returns.

**Download:** [`HostelWiFi-v1.1.0.apk`](../../releases/HostelWiFi-v1.1.0.apk) · [SHA-256](../../releases/SHA256SUMS) · [MIT license](../../LICENSE) · [Dedicated app repository](https://github.com/BeyondRachit/MIET-Hostel-WiFi)

Install the signed APK on a personal Android phone or tablet (Android 9 / API 28 or newer). Join a trusted MIET Wi-Fi network. Enter your own roll number and password. **Save for auto sign-in is off by default.** If selected, the login is saved only after a successful MIET sign-in. No credentials are included in this repository or release.

## Features

- Manual sign-in / sign-out with optional encrypted password saving (Android Keystore).
- Optional auto sign-in after Android unlocks following a restart.
- Optional "When Wi-Fi returns" recovery: checks the internet before submitting a login.
- Optional "Sign out before shutdown": uses the normal Android power menu to free the login slot while Wi-Fi is still available.
- Pause auto sign-in for laptop use, resume saved login, or enter a different password.
- Switch account, Switch Wi-Fi (sign out first, then open Android settings), Check connection, and one delayed retry when MIET reports a login limit.
- History tab with the latest 96 local events and a clear button.
- Ongoing notification for optional shutdown monitoring (off by default) and the Switch Wi-Fi shortcut.
- Battery-friendly background: no always-on service by default, adaptive glass UI (light/dark), ripple feedback, cached icons, faster network probes.

## Which phones and networks?

Runs on **any Android 9+ (API 28+) phone or tablet**; the sign-in flow is written for the **MIET hostel gateway** (`192.168.176.1:8090`, hostel subnet `192.168.176.0–192.168.191.255`, MIET XML portal and roll-number format). Other college or generic captive portals require adapting those gateway constants in `src/Main.java`.

## Battery and background

No permanent background service by default: **Sign out before shutdown** is off on fresh installs. While Auto sign-in and When Wi-Fi returns are on, Android runs one lightweight JobScheduler check about every 15 minutes plus an instant check while the app is open. Turning off Auto sign-in or When Wi-Fi returns cancels scheduled jobs. No wake locks, polling loop, or location access.

## Accounts

- The app keeps one saved login per Android user profile. After a normal restart it can sign in after Android unlocks. Auto sign-in is optional and cannot guarantee an uninterrupted session.
- To use your roll number on a laptop, choose **Sign out** and leave **Pause auto sign-in for laptop use** checked. Wait for the signed-out state, then use the MIET portal on your laptop. Sign out on the laptop before choosing **Resume saved login** on the tablet.
- To sign out just for now and let the next restart or reconnect sign in, uncheck Pause. This retains the saved login.
- **Switch account** signs out the current known session and erases the previous saved login on confirmation. If already offline, forgetting the login does not close a server session on a different IP. A different user should enter their own login. On shared devices, leave password saving off.
- Settings lets you remove the encrypted password by turning off **Auto sign-in**. This does not end an existing session.

## Network changes

**Switch Wi-Fi** requests sign-out before opening Android settings. Pick another hostel network; Android controls which saved network joins. Keep **When Wi-Fi returns** enabled for reconnect checks. The app uses an ongoing notification to listen for Wi-Fi changes and normal shutdown. Force-stopping the app can prevent this. No root needed.

After a sudden outage another IP may still hold the session. A login limit response can schedule one automatic retry after about five minutes. This is not the gateway expiry time. The administrator can confirm expiry or disconnect a stale session.

### Switching rooms

While still online on the old network, choose **Switch Wi-Fi** on Home or expand the Hostel WiFi notification and tap **Switch Wi-Fi**. Confirm **Sign out & choose**, then select the destination in Android settings. Direct switching from the system list can strand the earlier session. A new IP may be assigned even if you return to the same room. The countdown is the time until an app retry is due, not the remaining lifetime of a gateway session. Android may defer the job.

### Reconnecting

Android chooses among saved networks with Auto-join enabled. Forget a network in Android settings to remove it from automatic selection. The app checks internet access after Wi-Fi returns and can sign in when recovery is enabled. Manual pause remains in effect. If the scheduled retry still hits the login limit, use **Retry saved login** on Home once the old session is released. A power outage alone does not establish that an IP address changed.

### Paused login

When auto sign-in is paused, use **Resume saved login** after signing out elsewhere. **Enter a different password** is available if you have changed it. The new password is saved only after a successful sign-in.

## Reading History

History stores the latest 96 local events including tablet IP, Wi-Fi link changes, loss of internet validation and HTTPS checks. The listener waits for an assigned hostel IP and handles a changed network. When internet validation disappears, the app schedules a check if enabled. Transient portal connection errors before password submission can trigger two extra checks after approximately 15 and 45 seconds. A login limit still allows only one delayed retry. Android controls timing. The app cannot turn on a powered-off router, force an Android Wi-Fi association or establish a power-cut cause.

- **Wi-Fi disconnected** means the link dropped.
- **Internet lost** means Wi-Fi remained connected.
- **MIET accepted** is the portal response.
- **Internet verified • HTTP 204** confirms the tablet reached a website.

If MIET signed you in but websites still fail, tap **Check connection** and check Private DNS in Android settings. A direct connection can work while website names fail to resolve.

## Privacy and security

MIET uses HTTP. Subnet and page fingerprint checks cannot authenticate a network. Saved passwords are encrypted on the tablet with Android Keystore, bound to the Android user profile. Use only on trusted hostel networks. Internet probes contact Google and Cloudflare. The History tab records events and timestamps and includes a clear button. `android:allowBackup="false"` prevents backup of app data.

## Compatibility

- Package: `local.miet.wifi` · Version `1.1.0` (version code 2). Signed `1.0.0` APK is kept in `releases/` for reference.
- Android phones and tablets, minimum API 28 (Android 9), target API 34.
- Verified on Android 16 tablets. No root access, privileged restart commands or Magisk modules are needed.
- The login path is specific to the MIET hostel gateway (`192.168.176.1:8090`, hostel subnet `192.168.176.0–192.168.191.255`).
- Android background restrictions can affect recovery. Windows and iOS do not run this APK natively.

## Build from source

Requirements: Windows, a JDK (Android Studio JBR works), Android SDK platform 34 and build tools 36.0.0 (or set `-Platform` / `-BuildToolsVersion` to installed versions).

```powershell
cd fixes/hostel-wifi
.\build.ps1 -BuildOnly
```

The script auto-detects `JAVA_HOME` and the Android SDK (`ANDROID_HOME`, `ANDROID_SDK_ROOT` or `%LOCALAPPDATA%\Android\Sdk`), compiles `src/Main.java`, packages `src/AndroidManifest.xml` and `src/res`, aligns and signs the APK, and writes it to `releases/HostelWiFi-v1.0.0.apk`. Omit `-BuildOnly` to also install via `adb` if available.

By default a local signing key is generated under `fixes/hostel-wifi/build/debug-release.jks` (git-ignored). To keep a stable update key, pass `-KeyStore C:\path\to\your.jks -KeyAlias youralias -StorePass yourpassword` and back that file up privately. **Android requires the same signing key for updates.** The published APK is signed with the maintainer's key; building locally with a new key produces a different signature, so you must uninstall the previous version first.

## Source layout

```
fixes/hostel-wifi/
├── README.md              this guide
├── build.ps1              portable Windows build and sign script
└── src/
    ├── AndroidManifest.xml
    ├── Main.java          activity, foreground monitor, boot receiver and reconnect job
    └── res/drawable/icon.xml
```
