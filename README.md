# Android-Sky

- Android Sky is a modified fork of Wicked Game's Recent 4GB Android Port of the IOS game. It allows users to import PC save files (so far thats all that I tested) I also tested save files from my other android device and those work too. Android Sky also has a few bug fixes that were in the port that I went ahead and fixed myself, such as visual artifacting during dogfighting/pulse driving and the green border around the screen that comes on sometimes. The Green border is actually the app's own Android window. The game's picture is a separate layer underneath that window. Fixing the green border is just telling the app that the green window cannot draw over the game, it was a simple java code fix. The other two visual artifacts were fixed by turning off the two problematic shaders that caused them: 7b75854b49a60b04	(Black static overlay thing during dogfights) and 3eb4b226c361357e	(white vertical lines during pulse driving (L1 + R1 Boost in space ). The 7b75854b49a60b04 turned out to also turn off the enemy health bar so I went back and enabled the health bars again by   
**Use Case** 

- This app is useful for anyone who wants to be able to access their save files from the Android port of the game, because the original one stores the saves in the app's private folder which is only accessible on a rooted device. The hotfix version of the app is also useful for anyone who is tired of the visual artifacting when pulse driving in outer space (vertical white lines) or in dogfights with other fighters (black static overlay). Android_Sky_Hotfix turns off the two shaders responsible for both artifacting. I am not sure if this was happening on any other device other than mine (Retroid Pocket Flip 2 SD865).

**Development**

- The Green border is actually the app's own Android window. The game's picture is a separate layer underneath that window. Fixing the green border is just telling the app that the green window cannot draw over the game, it was a simple java code fix. The other two visual artifacts were fixed by turning off the two problematic shaders that caused them: 7b75854b49a60b04	(Black static overlay thing during dogfights) and 3eb4b226c361357e	(white vertical lines during pulse driving (L1 + R1 Boost in space ). The 7b75854b49a60b04 turned out to also turn off the enemy health bar so I went back and enabled the health bars again by
   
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
