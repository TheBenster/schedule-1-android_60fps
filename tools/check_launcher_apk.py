"""Verify the lazy launcher's native ABI, alignment and expected contents."""
import re
import struct
import sys
from zipfile import ZipFile, ZIP_STORED


def check(condition, message):
    if not condition:
        raise SystemExit(message)


def verify(apk):
    with ZipFile(apk) as archive:
        names = set(archive.namelist())
        check(len(names) == len(archive.infolist()), "Duplicate APK file")
        check(archive.testzip() is None, "Corrupt APK")
        required = {"AndroidManifest.xml", "resources.arsc", "assets/licenses/Winter.txt",
                    "assets/unity_obb_guid", "assets/bin/Data/boot.config"}
        check(required <= names, f"Missing resources: {required - names}")
        check(not any(n.lower().endswith((".dll", ".obb", ".keystore", ".p12",
                                          "global-metadata.dat", "steam.session")) for n in names),
              "Unexpected private content in launcher")
        dex = [n for n in names if re.fullmatch(r"classes[0-9]*\.dex", n)]
        for i in range(1, len(dex) + 1):
            check(f"classes{i if i > 1 else ''}.dex" in names, "Non-contiguous DEX files")
        markers = {b"Lcom/schedule1/recomp/LauncherActivity;", b"Lcom/schedule1/recomp/SteamPanel;",
                   b"Lcom/unity3d/player/UnityPlayerActivity;", b"Lcom/schedule1/recomp/TouchPad;"}
        for name in dex:
            data = archive.read(name)
            check(data.startswith(b"dex\n"), f"Malformed {name}")
            markers = {m for m in markers if m not in data}
        check(not markers, f"Missing launcher classes: {markers}")
        libs = {n for n in names if n.endswith(".so")}
        expected = {"lib/arm64-v8a/lib" + stem + ".so" for stem in
                    ("unity", "main", "il2cpp", "s1repack", "zstd-jni-1.5.7-6",
                     "main_hook", "file_redirect_hook", "gsl_alloc_hook", "hook_impl")}
        check(libs == expected, f"Unexpected native library set: {libs ^ expected}")
        for name in sorted(libs):
            check(archive.getinfo(name).compress_type == ZIP_STORED, f"Compressed {name}")
            data = archive.read(name)
            check(data[:6] == b"\x7fELF\x02\x01" and struct.unpack_from("<HH", data, 16) == (3, 183),
                  f"Expected AArch64 shared object: {name}")
            table = struct.unpack_from("<Q", data, 32)[0]
            stride, count = struct.unpack_from("<HH", data, 54)
            loads = 0
            for i in range(count):
                kind, _, offset, address, _, _, _, alignment = struct.unpack_from(
                    "<IIQQQQQQ", data, table + i * stride)
                if kind == 1:
                    loads += 1
                    check(alignment >= 16384 and (address - offset) % 16384 == 0,
                          f"Invalid 16 KiB segment alignment: {name}")
            check(loads, f"No loadable segments: {name}")
        print(f"Verified {len(libs)} ARM64 libraries and {len(dex)} DEX files")


if __name__ == "__main__":
    verify(sys.argv[1])
