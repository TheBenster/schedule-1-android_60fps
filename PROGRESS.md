# Android enhancements

## Current result

Full local ARM64 build passed on the enhanced branch with real Unity 2022.3.62f2, JDK 17, Kotlin 2.2.21, Rust 1.97.0, SDK 35, NDK r27d and CMake 3.31.5. The prior stub and missing-tool reports below are historical. Schedule1-arm64-test.apk uses a workspace-only test key, package com.schedule1.recomp and versionCode 13. Do not uninstall an existing installation without exporting saves. A different certificate prevents in-place updates. No signing material is included in source archives. Android apksigner verified v3, zipalign -c -P 16 4 passed and tools/check_launcher_apk.py checked nine ARM64 libraries and five DEX files. Compiler warnings include a truncated snprintf in the third-party linkernsbypass helper. Test with the system GPU driver first. No device or emulator test has been run. Next verify launcher startup, login, entitlement, conversion and game load on hardware.

Based on officialra00-sudo graphics-settings-legion-tab5 56452c24. GitHub fork API returned 403 for TheBenster. Work is local. Winter touch-controls 70724b9 is MIT.
Baseline bash build.sh --audit passed (248 files). bash build.sh --lazy stopped before compilation at missing licensed Unity 2022.3.62f2 runtime. No SDK or NDK configured.

## Initial static review (partial)
Launcher and runtime support LAN broadcasts and user-defined relay connections on 27060/27061. Internet permission is needed. Review Wi-Fi state, multicast and vibration on hardware before removing. No obvious credential collector in initial endpoint scan. Native driver ZIPs and imported game code execute with app privileges. Only use trusted sources. Offline Steam shim is separate from launcher authentication. Original build clones floating libadrenotools and passes a default signing password in command arguments. Full native and transitive dependency audit remains open.

Public Steam metadata via api.steamcmd.net/v1/info/3164500 confirms Schedule I depot 3164501 with public and alternate manifests. Validate Windows IL2CPP payload and Unity version locally before conversion. No manifest tested on hardware.

## Unity automation update

Unity [release metadata](https://services.api.unity.com/unity/editor/release/v1/releases?version=2022.3.62f2&platform=LINUX) lists revision 7670c08855a9 and the Android package under MacEditorTargetInstaller even for Linux. Verified its size and published integrity value before pinning SHA-256. The workflow staging step passed locally with both Unity secrets unset. An invalid package was rejected. Extraction, ARM64 ELF identification and Java compilation with the actual UnityPlayerActivity.java and classes.jar passed. These checks supersede the earlier missing-Unity and stub results. The local APK build subsequently passed. A CI run remains outstanding.

## What is implemented on android-enhancements

* Winter-derived Kotlin session, depot and resumable transfer code under steam/ with MIT notice. The launcher offers QR approval and an optional interactive Steam Guard login with app approval or device/email code. Use a second device for QR. Account and refresh token are AES-GCM encrypted under an Android Keystore key in noBackupFilesDir. Logout clears local credentials, without revoking unrelated Steam sessions. The login path does not persist passwords. Do not share login details with maintainers or put Steam credentials in CI.
* Entitlement via the signed-in license list and Steam depot key. Reads only the public manifest of 3164501. The observed public GID was 7793412407016776643. No fixed version is approved for gameplay. The manifest must contain GameAssembly.dll, globalgamemanagers and IL2CPP metadata. Conversion requires the Unity 2022.3.62f2 header. A mismatch stops conversion. No alternate branch or DRM handling is added.
* Use Download from Steam again to resume or check updates. The foreground UI reports phases, percent, average transfer rate and seconds remaining. Cancellation discards the staged files after the worker stops. The journal survives process death. Conversion uses the existing native importer. An invalidated update can be retried. The previous OBB survives until rename. Runtime file copies after rename are not transactional. Allow ample space for the depot, temporary files, output OBB and existing install. The space check is an estimate. ZIP32 conversion limits remain.
* Existing folder, ZIP and unified OBB import remain. Before game replacement the latest save tree is backed up under noBackupFilesDir. Export current or previous saves to a ZIP. For restore, unzip locally and select a SaveGame_1 through SaveGame_5 directory via the folder importer. A single existing Android save profile and an unused destination slot are required. Keep an external copy before uninstalling or changing signing identities. Safe mode selects the system driver and battery graphics for one launch. Diagnostic text is filtered heuristically. Review exports before sharing.
* The native input queue in runtime/s1_il2cpp_so.c injects a Windows XInput layout. The overlay maps two sticks, buttons, D-pad and triggers to it. Tap the gear to drag buttons. ± changes size, ◐ opacity, ↻ sensitivity, G toggles gyro while LT is held and ✓ saves. Physical input hides the overlay. Tap the controller icon to return. Actual inventory, phone, shop, driving, context-specific actions and precision input have not been verified. Game-aware prompts and full controller-free navigation are still open.
* The mobile graphics preset defaults to 30 FPS with 67% resolution, reduced detail and shadows disabled. Power saver or thermal pressure at profile selection reduces scale to 60%. Adjust the existing FPS, scale, LOD, shadow and texture selectors for other targets including 45 and 60. The FPS overlay estimates milliseconds as 1000/FPS. This is not a frame-time trace. The versioned conversion cache stores up to 384 MiB of shader records locally. Bump shader_disk::version whenever the converter output changes. No claim about driver pipeline caching or measured performance.

## Local build

Use Linux x86-64, JDK 17, Android SDK platform 35, build-tools 35.0.0, NDK 27.3.13750724, CMake 3.31.5, Ninja, Rust 1.97.0, Kotlin compiler 2.2.21, Python 3, curl, Git and standard archive tools. Set ANDROID_HOME and put kotlinc on PATH. The older Docker recipe lacks Kotlin. Use the official module downloader below under your own valid Unity license. Unity Hub is optional. Unity files are proprietary. Verify that your terms permit use in this project, remote build storage and any APK distribution. Keep all inputs and builds private unless authorized. Never add game content or Unity binaries to Git.

```bash
rustup toolchain install 1.97.0 --profile minimal --target aarch64-linux-android
rustup override set 1.97.0
export ANDROID_NDK="$ANDROID_HOME/ndk/27.3.13750724"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
python3 tools/unity_module.py
python3 tools/steam_libs.py
bash build.sh --audit
read -rs -p 'Signing password: ' KEY_PASS
export KEY_PASS
export KEYSTORE="$HOME/schedule1-release.p12" KEY_ALIAS=schedule1
bash build.sh --lazy
unset KEY_PASS
```

The local build creates a key if the path is missing. Preserve it securely. For existing installs use the exact original signing certificate, alias and key. The store and key passwords must match. Preserve package com.schedule1.recomp. Source manifest versionCode is already 13, with dynamic OBB migration, so this branch retains 13. Check Android update acceptance before a release.

## GitHub Actions

The fork API returned HTTP 403 Resource not accessible by integration. Create or authorize a fork under TheBenster. From a clone of the supplied bundle, rename the bundle remote and add the authorized destination. Push both branches only to your own fork.

```bash
git clone -b android-enhancements schedule1.bundle port
cd port
git remote rename origin bundle
git remote add origin https://github.com/TheBenster/schedule-1-android_60fps.git
git push origin refs/remotes/bundle/graphics-settings-legion-tab5:refs/heads/graphics-settings-legion-tab5
git push -u origin android-enhancements
```

The manual dispatch workflow must be present on the fork default branch. Set android-enhancements as default or merge the workflow there. Configure a protected android-release environment under Settings → Environments. Limit approvals to reviewed commits. Use a private build repository if APK artifact access must be restricted. GitHub artifacts on public repositories can be downloadable by other users.

1. **Default automatic mode** — leave UNITY_URL and UNITY_SHA256 unset. The runner downloads the official 677,451,775-byte Unity Android module, verifies its pinned SHA-256 and extracts only four runtime files. No Hub, editor installation or Unity login is used. **Optional private mirror** — after Unity staging, run the ZIP commands below only if using a mirror. Use a private storage service you control only if your license permits. Supply UNITY_URL as a time-limited direct HTTPS GET URL without redirects and UNITY_SHA256 as the 64-character digest of this ZIP. If private remote staging is not authorized, use the local build.
2. Supply KEYSTORE_B64 as the single-line Base64 of the same binary signing store for all builds. Supply KEY_ALIAS and KEY_PASS as the alias and shared store/key password. If creating a new identity, run the keytool command below once. Do not replace an existing key. Never commit, print or upload the store as a build artifact.
3. Run Actions → ARM64 launcher → Run workflow. Check apksigner verification and download launcher-arm64. Run sha256sum -c SHA256SUMS in the extracted folder. No game files or Steam account are needed for building.

```bash
(cd third_party/unity-2022.3.62f2/android && zip -j "$HOME/unity-private.zip" libunity.so libmain.so classes.jar UnityPlayerActivity.java)
sha256sum "$HOME/unity-private.zip"
# Only for a new signing identity
keytool -genkeypair -keystore "$HOME/schedule1-release.p12" -storetype PKCS12 -alias schedule1 -keyalg RSA -keysize 3072 -validity 10000
# After selecting the correct authorized fork
base64 -w0 "$HOME/schedule1-release.p12" | gh secret set KEYSTORE_B64 --env android-release
gh secret set KEY_ALIAS --env android-release
gh secret set KEY_PASS --env android-release
gh secret set UNITY_URL --env android-release
gh secret set UNITY_SHA256 --env android-release
```

## Verification and next session

Verified both upstream SHAs, public metadata, Maven checksums, AAPT2 compile/link with SDK 35, Kotlin compilation with the Android classpath and Java compilation with a temporary UnityPlayerActivity stub. The stub is outside the repository and cannot run the game. Host C++ syntax check passed for s1_obb_builder.cpp. Host tests below passed. No CI execution, live Steam session, device launch, game load, gameplay or performance results. The source review is partial. In particular review untrusted native code, library licensing, JavaSteam network behavior, permissions used by the Unity runtime, activity recreation, cancellation during sign-in, update recovery after loss of power and redaction of free-form crash messages. The multicast lock is used by LAN scanning. Docker's upstream rustup install and command-line tools download remain unverified. The workflow uses the runner JDK and SDK manager, so byte-for-byte reproducibility is unproven.

```bash
mkdir -p build/tests
javac -d build/tests android/src/com/schedule1/recomp/{SaveArchive,SaveSlot,StreamingAssets}.java tests/*.java
for t in SaveArchiveTest SaveSlotTest StreamingAssetsTest; do java -ea -cp build/tests com.schedule1.recomp.$t; done
cc tests/test_gamepad_queue.c -o build/tests/gamepad && build/tests/gamepad
g++ -std=c++17 tests/test_shader_cache.cpp -o build/tests/cache && build/tests/cache build/tests/sample.bin
kotlinc steam/{BundleLinks,StoreDownload}.kt tests/DepotTest.kt -include-runtime -d build/tests/depot.jar
java -jar build/tests/depot.jar
```

Next build a clean baseline from 56452c24 in a separate worktree with the licensed runtime and compare the enhanced build. On an Android device verify startup, negative ownership and invalid-code paths, successful Guard and QR, cancellation, interrupted resume, low storage, stale versions, corrupt data, logout and conversion. Record the exact compatible public manifest before recommending a game build. Confirm a save survives an in-place signed update. Test the phone, shop, inventory and driving before finalizing action mappings. Capture sustained frame timing and thermal data at 30, 45 and 60 FPS.

D8 8.12.14 produced five DEX files in a standalone launcher check without Unity classes. Two coroutine methods had invalid local variable debug information stripped. This check preceded the last Java-only backup export change, which separately passed resource linking and Java compilation. Final bash build.sh --audit returned zero findings. The audit checks repository hygiene and resource parity, not runtime safety.
