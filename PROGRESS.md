# Android enhancements
Based on officialra00-sudo graphics-settings-legion-tab5 56452c24. GitHub fork API returned 403 for TheBenster. Work is local. Winter touch-controls 70724b9 is MIT.
Baseline bash build.sh --audit passed (248 files). bash build.sh --lazy stopped before compilation at missing licensed Unity 2022.3.62f2 runtime. No SDK or NDK configured.

## Initial static review (partial)
Launcher and runtime support LAN broadcasts and user-defined relay connections on 27060/27061. Internet permission is needed. Review Wi-Fi state, multicast and vibration on hardware before removing. No obvious credential collector in initial endpoint scan. Native driver ZIPs and imported game code execute with app privileges. Only use trusted sources. Offline Steam shim is separate from launcher authentication. Original build clones floating libadrenotools and passes a default signing password in command arguments. Full native and transitive dependency audit remains open.

Public Steam metadata via api.steamcmd.net/v1/info/3164500 confirms Schedule I depot 3164501 with public and alternate manifests. Validate Windows IL2CPP payload and Unity version locally before conversion. No manifest tested on hardware.
