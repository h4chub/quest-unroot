# Quest Unroot

Removes Tiramisu, SukiSU and their leftover files from a Meta Quest. Runs on the headset, no PC needed. It has no internet permission.

## Download

Open this link in the headset's browser:

https://github.com/h4chub/quest-unroot/raw/main/QuestUnroot.apk

## Use

1. In Tiramisu, turn off Root on Boot and every tweak, then press Root.
2. In SukiSU Nova, allow Quest Unroot as superuser.
3. Open Quest Unroot and press Unroot.
4. Press Reboot headset. Don't root again.

Without root it can only uninstall the apps, and leftover files stay. If a game still reports root after a reboot, factory reset the headset.

It also deletes all root modules, and Tiramisu and SukiSU installers in Downloads.

## Status

The cleanup script is tested against a simulated file system (`test/run.sh`). On its first real headset, 1.0.0 removed Tiramisu but left SukiSU Nova, and the headset restarted during the process. 1.0.1 also finds SukiSU by app name and removes it without root. 1.0.1 has not been tested on a real headset.

Leftover file list based on [DeRootify](https://github.com/RandomShitTest/DeRootify).
