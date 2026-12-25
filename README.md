# Schedule I for Android

[Deutsch](README.de.md) · [Build instructions](PROGRESS.md#local-build) · [GitHub Actions](PROGRESS.md#github-actions)

An unofficial Android launcher for people who own **Schedule I** on Steam. It downloads the Windows game files from Steam and converts the assets for Vulkan on the device. The APK contains no game files.

**Experimental build.** The ARM64 APK compiled and passed signature, package and 16 KB alignment checks. Launcher startup, Steam sign-in, conversion and gameplay still need testing on Android. There are no verified frame-rate results for this branch.

## Install from Steam

You need Android 10 or later, ARM64, Vulkan support and enough free space for the download, temporary conversion files and installed game. You can use this installation method entirely on your phone.

1. Install the signed APK from a trusted build of this branch. If replacing an existing installation, export your saves first.
2. Open **Download from Steam**. Scan the QR code with Steam Guard on a second device, or choose **Sign in with Steam Guard instead** to use one phone.
3. Approve the sign-in and keep the launcher open. It checks your license, downloads the files and verifies their integrity before starting conversion.
4. Once conversion finishes, select **Play**.

Use **Download from Steam** again to resume an interrupted transfer or check for updates. **Pause** keeps downloaded data. **Cancel and delete download** removes the staged files. Logging out removes locally stored Steam credentials.

The downloader uses the public Windows IL2CPP depot. Conversion stops if the required game files or Unity version do not match. The alternate Mono branch is unsupported.

### Manual installation

Select the Steam game folder, a ZIP of that folder or a compatible unified OBB in the launcher. Folder and ZIP imports use the same on-device converter as the Steam download.

## Controls and graphics

Use the left stick to move and swipe on the right to look around. Tap the gear to reposition buttons, adjust size, opacity and sensitivity, or enable gyro aiming while holding LT. Physical controller input hides the overlay. Tap the controller icon to bring it back.

In **Graphics & Performance**, start with Auto and adjust the FPS limit, resolution, textures, shadows and detail distance. If the game crashes during startup, try **Safe mode** with the system graphics driver.

## Saves and updates

The launcher backs up saves before replacing game files. Export the current saves or the previous backup as a ZIP. To restore a slot, unzip it and select its `SaveGame_1` through `SaveGame_5` folder with the folder importer. You need one existing save profile and an empty destination slot.

Android requires the same signing certificate for in-place APK updates. Keep an exported copy of your saves outside the app before uninstalling.

## Multiplayer (LAN & Custom Relay Server)

- **Same Wi-Fi / LAN (Zero-Config):**
  1. Leave **Connection mode** on **LAN (Same Wi-Fi)** and pick a player name on each device.
  2. **Host:** Launch the game and create/load a multiplayer lobby as usual — your device automatically starts a local hub (`:27060`) and broadcasts a LAN beacon (`:27061`).
  3. **Friends:** Tap **Scan LAN / Server Lobbies** in the launcher and tap the discovered lobby (or type the host's LAN IP shown in the launcher and tap **Direct Join IP:Port & Play**).
- **Internet / Cross-Network (Own Relay Server):**
  1. Run the zero-dependency relay server on any Linux host/VPS/NAS (see [server/README.md](server/README.md)):
     ```bash
     python3 server/s1_relay_server.py --host 0.0.0.0 --port 27060
     ```
  2. Select **Custom Relay Server** in the launcher, enter `your-server:27060`, host as usual, and friends join via **Scan LAN / Server Lobbies**.

---

## Build the APK

Follow the [local build guide](PROGRESS.md#local-build) or configure the [ARM64 launcher workflow](PROGRESS.md#github-actions). The workflow downloads the official Unity Android module, verifies its SHA-256 and extracts the required runtime files. Leave `UNITY_URL` and `UNITY_SHA256` unset for automatic provisioning. Configure a stable signing key before running the workflow.

The build requires a license permitting your use of the Unity runtime. Review redistribution rights before sharing APKs. Keep signing keys, Unity binaries and game content out of Git.

## Architecture Overview

| Directory | Purpose |
| --- | --- |
| `jit/` | Clean-room Rust Cranelift ARM64/x86-64 JIT (`iced-x86` + `cranelift-codegen`), W^X arena, ASLR-safe disk cache |
| `runtime/` | Win64-to-POSIX shim, dynamic PE loader/IAT binder, MSVC x64 FH3/FH4/SEH unwinder (`runtime/se64/`), 241 dynamic `il2cpp_*` exports, Unity 2022.3/Mono iCall signatures, JNI bridge, offline SteamAPI stub |
| `android/` | Bilingual (EN/DE) Android launcher, SAF OBB/folder importer, JIT cache controls, `Schedule1UnityActivity` gamepad bridge |
| `tools/` | Lazy JIT host/Android build scripts, Unity runtime staging helper, single-OBB & DXBC->SPIR-V repacker, optional static AOT lifter |
| `scripts/` | Pre-release clean-tree IP, binary, privacy & EN/DE string parity audit (`audit-clean-tree.py`) |
| `port/` | Verification log and technical status (`RECOMP_STATUS.md`) |

---

## License

MIT License — see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
Schedule I is a trademark of TVGS; this project is an unofficial independent compatibility tool.

Steam integration adapts MIT-licensed code from [Winter](https://github.com/TheBenster/winter/tree/touch-controls). See the [Winter license](steam/LICENSE-Winter).
