"""Structural checks for the Hostel WiFi app. Standard library only."""
from hashlib import sha256
from pathlib import Path
import subprocess
import sys

root = Path(__file__).resolve().parent.parent
app = root / "fixes/hostel-wifi"
src = app / "src"
apk = root / "releases/HostelWiFi-v1.1.0.apk"

required = [
    app / "README.md",
    app / "build.ps1",
    src / "Main.java",
    src / "AndroidManifest.xml",
    src / "res/drawable/icon.xml",
    apk,
    root / "releases/SHA256SUMS",
]
for path in required:
    assert path.is_file() and path.stat().st_size > 0, f"Missing: {path}"
print("PASS required files")

manifest = (src / "AndroidManifest.xml").read_text(encoding="utf-8")
java = (src / "Main.java").read_text(encoding="utf-8")
for token in ('package="local.miet.wifi"', 'android:versionCode="2"',
              'android:versionName="1.1.0"', 'android:minSdkVersion="28"',
              'android:targetSdkVersion="34"', '.Main$Boot',
              '.Main$Reconnect', '.Main$Shutdown', 'FOREGROUND_SERVICE_SPECIAL_USE'):
    assert token in manifest, f"Manifest missing {token}"
print("PASS manifest declarations")

for token in ('ACTION_SHUTDOWN', 'ACTION_BOOT_COMPLETED', 'JobService',
              'AndroidKeyStore', 'AES/GCM/NoPadding', 'PERIODIC_ID',
              'schedulePeriodic', 'uiNetwork', 'RippleDrawable', 'backdrop',
              'getBoolean("watch",false)', 'Sign out before shutdown',
              'After a power cut', 'When Wi-Fi returns', 'Switch Wi-Fi'):
    assert token in java, f"Source missing {token}"
assert "192.168.176.1:8090" in java
assert not any(line.startswith("CHANGE_NETWORK_STATE") for line in java.splitlines())
print("PASS source features")

sums = (root / "releases/SHA256SUMS").read_text(encoding="ascii").splitlines()
for artifact in (root / "releases").iterdir():
    if artifact.suffix in (".zip", ".apk"):
        line = f"{sha256(artifact.read_bytes()).hexdigest()}  {artifact.name}"
        assert line in sums, f"Checksum stale or missing: {artifact.name}"
print("PASS release checksums")

try:
    out = subprocess.check_output(["aapt", "dump", "badging", str(apk)],
                                  text=True, stderr=subprocess.DEVNULL)
except (OSError, subprocess.CalledProcessError):
    print("SKIP APK badging (aapt not on PATH)")
else:
    assert "package: name='local.miet.wifi' versionCode='2' versionName='1.1.0'" in out
    assert "sdkVersion:'28'" in out and "targetSdkVersion:'34'" in out
    assert "CHANGE_NETWORK_STATE" not in out
    print("PASS APK badging")
