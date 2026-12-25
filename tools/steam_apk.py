"""Stage verified Android dependencies, service descriptors and notices."""
from pathlib import Path
from zipfile import ZipFile
import shutil
import re
import sys
import steam_libs as libs

out = Path(sys.argv[1])
jars = libs.for_apk() + [p for p in libs.fetch() if p.name.startswith('kotlin-stdlib-2.')]
(out / 'steam.list').write_text(''.join(str(p)+'\n' for p in jars))
for so in libs.native_for_apk():
    shutil.copy(so, out / 'jni/arm64-v8a')
services = {}
with ZipFile(out / 'resources.zip', 'w') as resources:
    resources.write(libs.ROOT / 'steam/LICENSE-Winter', 'assets/licenses/Winter.txt')
    resources.write(libs.ROOT / "steam/Kotlin-Apache-2.0.txt", "assets/licenses/Kotlin-Apache-2.0.txt")
    resources.write(libs.ROOT / "steam/Kotlin-NOTICE.txt", "assets/licenses/Kotlin-NOTICE.txt")
    resources.writestr('assets/licenses/Steam.txt', libs.NOTICE)
    for jar in jars:
        with ZipFile(jar) as z:
            for name in z.namelist():
                if name.startswith('META-INF/services/') and not name.endswith('/'):
                    services[name] = services.get(name, b'') + z.read(name) + b'\n'
                elif re.fullmatch(r'(META-INF/)?(LICEN[SC]E|NOTICE)[^/]*', name, re.I):
                    resources.writestr('assets/licenses/'+jar.name+'/'+name,z.read(name))
    for name, data in services.items():
        resources.writestr(name, data)
