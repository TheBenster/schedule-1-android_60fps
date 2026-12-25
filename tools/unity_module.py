"""Fetch the pinned Unity Android support module without installing the editor."""
import argparse
import gzip
import hashlib
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zlib

VERSION = "2022.3.62f2"
URL = ("https://download.unity3d.com/download_unity/7670c08855a9/"
       f"MacEditorTargetInstaller/UnitySetup-Android-Support-for-Editor-{VERSION}.pkg")
SHA256 = "f51e939720664aa13c7be50571babc4c3523cb4a13887e219be9c964e7f42bd0"
ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "third_party" / f"unity-{VERSION}" / "android"
RELEASE = "Variations/il2cpp/Release/"
FILES = {RELEASE + "Libs/arm64-v8a/libunity.so", RELEASE + "Libs/arm64-v8a/libmain.so",
         RELEASE + "Classes/classes.jar", "Source/com/unity3d/player/UnityPlayerActivity.java"}


def extract(package, stage):
    # Only parse the exact verified XAR. Never execute package scripts.
    with package.open("rb") as stream:
        digest = hashlib.sha256()
        while chunk := stream.read(1024 * 1024):
            digest.update(chunk)
        if digest.hexdigest() != SHA256:
            raise SystemExit("Unity package SHA-256 mismatch")
        stream.seek(8)
        length = int.from_bytes(stream.read(8), "big")
        stream.seek(28)
        toc = ET.fromstring(zlib.decompress(stream.read(length)))
        payload = toc.find(".//file[name='Payload']/data/offset")
        stream.seek(28 + length + int(payload.text))
        missing = FILES.copy()
        with gzip.GzipFile(fileobj=stream) as archive:
            # Portable ASCII (odc) CPIO has a 76-byte header and no padding.
            while missing:
                header = archive.read(76)
                if not header.startswith(b"070707"):
                    raise SystemExit("Unexpected Unity payload format")
                size = int(header[65:76], 8)
                name = archive.read(int(header[59:65], 8))[:-1].decode().removeprefix("./")
                if name == "TRAILER!!!":
                    raise SystemExit(f"Missing Unity files: {sorted(missing)}")
                if name not in missing:
                    archive.seek(size, 1)
                    continue
                data = archive.read(size)
                if not size or len(data) != size:
                    raise SystemExit(f"Incomplete file: {name}")
                (stage / Path(name).name).write_bytes(data)
                missing.remove(name)
                print("Verified module, extracted", name, size)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--package", type=Path, help="Previously downloaded official .pkg")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        stage = Path(tmp)
        package = args.package or stage / "android.pkg"
        if not args.package:
            subprocess.run(["curl", "--proto", "=https", "--retry", "3", "-fsSL",
                            URL, "-o", str(package)], check=True)
        extract(package, stage)
        DEST.mkdir(parents=True, exist_ok=True)
        for path in FILES:
            name = Path(path).name
            shutil.copyfile(stage / name, DEST / name)


if __name__ == "__main__":
    main()
