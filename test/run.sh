#!/bin/bash
# Runs the real cleanup.sh against a fake headset filesystem with stub pm/am/pkill.
cd "$(dirname "$0")"; S=$(mktemp -d); mkdir -p $S/bin $S/tmp/other $S/adb/{ksu/bin,modules/x,service.d} $S/dl
touch $S/tmp/{tiramisu,.tcmd,run-out.txt,frida-server,keepme.txt} $S/adb/{ksud,unrelated} $S/dl/{Tiramisu-0.1.4.apk,SukiSU_Nova.apk,gilla.apk}
printf '%s\n' tir.am.isu com.sukisu.nova hidden.manager.xyz com.gilla.game > $S/pk
cat > $S/bin/pm <<X
#!/bin/sh
case "\$1" in list) grep -F "\$3" $S/pk | sed 's/^/package:/';; uninstall) echo "\$2" >> $S/order; [ "\$2" = "\$STUCK" ] || { grep -vx "\$2" $S/pk > $S/p2; mv $S/p2 $S/pk; };; esac
X
printf '#!/bin/sh\nexit 0\n' | tee $S/bin/am $S/bin/pkill >/dev/null; printf '#!/bin/sh\necho ${FAKEUID:-0}\n' > $S/bin/id; chmod +x $S/bin/*
sed "s#^T=.*#T=$S/tmp#;s#^A=.*#A=$S/adb#;s#^D=.*#D=$S/dl#" ../assets/cleanup.sh > $S/c.sh
sed -i "1i EXTRA='hidden.manager.xyz '" $S/c.sh
PATH=$S/bin:$PATH ${SH:-sh} < $S/c.sh
echo "-- order: $(tr '\n' ' ' < $S/order 2>/dev/null)"; echo "-- packages left: $(tr '\n' ' ' < $S/pk)"; echo "-- files left:"; (cd $S; find tmp adb dl -mindepth 1 | sort)
