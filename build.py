"""Build the v5 module from tracked sources using only standard Python."""
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

root = Path(__file__).resolve().parent
module = root / "fixes/bluetooth-a2dp/module"
out = root / "releases"
out.mkdir(exist_ok=True)
archive = out / "AcerOne8-A2DP-v5.1-universal.zip"
names = ["LICENSE", "action.sh", "common.sh", "customize.sh", "module.prop", "service.sh"]
with ZipFile(archive, "w") as z:
    for name in names:
        data = (module / name).read_bytes().replace(b"\r\n", b"\n")
        item = ZipInfo(name)
        item.create_system = 3
        item.external_attr = (0o100755 if name.endswith(".sh") else 0o100644) << 16
        z.writestr(item, data, compress_type=ZIP_DEFLATED)
with ZipFile(archive) as z:
    assert z.testzip() is None and sorted(z.namelist()) == names
checks = "".join(f"{sha256(p.read_bytes()).hexdigest()}  {p.name}\n"
                 for p in sorted(out.iterdir()) if p.suffix in (".zip", ".apk"))
(out / "SHA256SUMS").write_bytes(checks.encode("ascii"))
print(checks, end="")
