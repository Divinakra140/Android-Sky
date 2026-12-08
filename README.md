# Android-Sky

- Android Sky with accessible save files (Android_Sky) and two shader fixes added with a different folder name that installs as a second app next to the other (Android_Sky_Hotfix) 

**Use Case** 

- This app is useful for anyone who wants to be able to access their save files from the Android port of the game, because the original one stores the saves in the app's private folder which is only accessible on a rooted device. The hotfix version of the app is also useful for anyone who is tired of the visual artifacting when pulse driving in outer space (vertical white lines) or in dogfights with other fighters (black static overlay). Android_Sky_Hotfix turns off the two shaders responsible for both artifacting. I am not sure if this was happening on any other device other than mine (Retroid Pocket Flip 2 SD865).

**Differences**

- The Android_Sky app that doesn't have the shader fixes, will install in place and replace your original App, it cannot be installed side by side. So if you have save files in the original you want to keep, you will need to root you device, extract the saves and then install Android_Sky and drag them into the newly accessible folder. 

- The Android_Sky_Hotfix app can be installed side by side with the original and won't overwrite the app or saves. You can run both on one device without the deleting the other.

- Both Apps have a different red app icon, to be able to tell the difference. If you see the icon change, do not be alarmed, that is intended. 

- The only difference between the original app and Android_Sky is that it saves externally, in the Android > Data Folder, the only differences between the Android_Sky_Hotfix and the original is the external saving + two shaders turned off that were problematic in the original.

# Save Files

**PC Save Comaptibility**

- Android Sky is locked at version 7.10.4 which is equivalent to PC version 7.10 Forsaken released on October 28th 2026. So saves from that update or any older update are compatible as a drag and drop scenario. Saves on newer updates of the PC game such as 7.16 will not work with Android Sky.

**Save File Location**

- Look in the internal storage of your device for Android > Data > android.sky > files > Library > Application Support > ....

**Save Slots Numbering Problem**

- Each save slot uses two numbered files. Slot 1 is save.hg (auto-save) plus save2.hg (manual save). Slot 2 is save3.hg + save4.hg, slot 3 is save5.hg + save6.hg, and so on. Each has a matching mf_ file.

- These save files are however encoded, (the mf_ file is encoded with a key based on its file number, so renaming it alone may make it unreadable) so it's not as simple as renaming the intended import save to save3.hg and save4.hg to add onto your save.hg and save2.hg as a second save file on the list, the intended import needs to be decoded and re-encoded for its new save slot number, which is why I built in the import save feature in Android Sky.

**Built-in Save File Importer**

- This importer works for any compatible saves as outlined in PC Save Compatibility above (7.10 and older).

- 
