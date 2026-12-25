# Runs inside one root shell. Everything happens in this single session because
# deleting SukiSU's files also breaks any later "su" call.
# Path list based on DeRootify (github.com/RandomShitTest/DeRootify).
T=/data/local/tmp
A=/data/adb
D=/sdcard/Download

if [ "$(id -u)" != "0" ]; then echo "FAIL|Root was denied"; echo "END|noroot"; else

# 1. Tiramisu first, so it can't put SukiSU back while we work.
am force-stop tir.am.isu >/dev/null 2>&1
pkill -f "$T/tiramisu" >/dev/null 2>&1
pkill -f "$T/mochi" >/dev/null 2>&1
pkill -f "$T/frida-server" >/dev/null 2>&1

has() { pm list packages "$1" 2>/dev/null | grep -qx "package:$1"; }
# EXTRA holds matches the app found by name. Sync each time so a crash can't undo it.
for p in tir.am.isu com.sukisu.nova com.sukisu.ultra com.resukisu.resukisu $EXTRA; do
  if has "$p"; then
    pm uninstall "$p" >/dev/null 2>&1
    sync
    if has "$p"; then echo "FAIL|Could not remove $p"; else echo "OK|Removed $p"; fi
  fi
done

# 2. Installer copies, so nobody reinstalls it by accident.
for f in "$D"/[Tt]iramisu*.apk "$D"/[Ss]uki[Ss][Uu]*.apk; do
  [ -f "$f" ] && rm -f "$f" && echo "OK|Deleted ${f##*/} from Downloads"
done

# 3. Exploit files. Known names only, never the whole folder.
n=0; bad=0
for f in tiramisu .tiramisu tiramisu-q2 .tcmd run-out.txt mochi mochi.log q2.log q2root.log \
  frida-server .raspsu .rh fugu dfpoison e2e.dex magisk.apk kugel_q2 kugel.log \
  payload_chain.sh payload_chain.log stager.log stager.err rdbg_cred.ko uv.ko flip.ko \
  cfg_patched.bin out_inject.spec out_libas.spec out_cfg.spec out_cfg_pe.spec \
  hide_mc2.pid hide_mc2.log empty_mc2.so disable_ota.sh remove_modules.sh soft_reboot.sh persistent_port.sh; do
  if [ -e "$T/$f" ]; then
    rm -rf "${T:?}/${f:?}"
    if [ -e "$T/$f" ]; then bad=$((bad+1)); else n=$((n+1)); fi
  fi
done

# 4. SukiSU data and boot scripts. Last, because su itself lives here.
for f in service.d post-fs-data.d post-mount.d boot-completed.d modules modules_update ksu ksud; do
  if [ -e "$A/$f" ]; then
    rm -rf "${A:?}/${f:?}"
    if [ -e "$A/$f" ]; then bad=$((bad+1)); else n=$((n+1)); fi
  fi
done
echo "OK|Deleted $n leftover root files"
[ "$bad" -gt 0 ] && echo "FAIL|$bad leftover files would not delete"
sync
echo "END|done"
fi
