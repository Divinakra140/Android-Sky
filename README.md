# Android-Sky


<img width="1920" height="832" alt="banner" src="https://github.com/user-attachments/assets/28bc2fa5-1e82-4002-b307-ead4fad655d3" />

**Important Update**

Wicked has since updated their app to version 7.16.3 and included these changes, so its no longer needed to patch the game using this tool, this tool was made for an older version of the app (v.7.10.4) and my hope was for Wicked to find this project and build it into the app, so mission accomplished. This patcher is now obsolete aside from the vertical line fix during pulse driving (L1 + R1) that artifact still remains in the 7.16.3 wicked release, but its really not that bad of a glitch. I may release a patcher that only fixes that glitch but leaves the rest alone. As a reminder i just fixed it by turning off the shader: 3eb4b226c361357e. 


**Description and Instructions:**

- Android Sky is a patcher for Wicked's 4GB Android Port of the IOS game. Changes it makes: android save file management, import save files, export save files, save file cross compatibility with PC and a few bugs fixed. [Watch the Video Guide](https://www.youtube.com/watch?v=ESAE1CHFLtU)

- You need the original 4GB Wicked Android .apk somewhere on your android device, and you also need 4.6GB of free space before you begin the patching process.
  
- [Download the patcher](https://github.com/Divinakra140/Android-Sky/releases/download/7.10.4/Android-Sky-Patcher.apk) and run it once on your own obtained Wicked .apk and then it spits out a new and improved version of the app, with both bugfixes and save file management all built in. The app icon of the port it spits out will look red to be able to tell them apart. The red app can live alongside the old wicked port, with a different Android > Data Folder.
  
- You can delete your old Wicked apk and game once its done patching, but just know that if you have save data in the old Wicked game, it will be deleted once you uninstall it. Wicked's port's save data is locked away in private app storage, only accessible on a rooted device. Android Sky creates an app who's saves are available for you to manage freely in the Android file browser without root. You can also delete this patcher once you are finished patching. So at the end you will only have the patched red app, thats your game now.

- Android Sky allows users to import PC save files to the Android App (so far PC is all that I tested) I also tested save files from my other android device and those work too. Android Sky also has a few bug fixes that I went ahead and fixed myself, such as visual artifacts during dogfighting/pulse driving and the green border around the screen that comes on sometimes due to the android overlay.
  
**Use Case** 

- This app is useful for anyone who wants to be able to access their save files from the Android port of the game, because the original Wicked port stores the saves in the app's private folder which is only accessible on a rooted device. It's also a great app for anyone who does not want the visual artifacting bugs in the wicked port or anyone who wants to be able to import PC saves and potentially other saves from console (I have no way of testing console saves, but they all seem to be the same save file structure).

- This app should work on any android device, but I have only tested it on the RP5/Flip 2 SD865.

**Bug Fixes in Detail**

- The annoying intermittent green screen border is actually the app's own Android window. The game's picture is a separate layer underneath that window. Fixing the green border is just telling the app that the green window cannot draw over the game, it was a simple java code fix.
-   The other two visual artifacts were fixed by turning off the two problematic shaders that caused them:
-   7b75854b49a60b04	(Black static overlay thing during dogfights)
-   3eb4b226c361357e	(white vertical lines during pulse driving (L1 + R1 Boost in space ).
-   The 7b75854b49a60b04 turned out to also turn off the enemy health bar and after turning off that shader, all enemy health bars disappeared, so I went back and enabled the health bars again by selectively removing the black artifacts while keeping the enemy health bars. The game draws each health bar in two passes: a normal pass, then a second pass over the exact same spots. On the SD865 Retroid Pocket Flip 2's graphics chip, that second pass renders wrong and shows up as the black static. Android Sky now lets each health-bar strip be drawn at most twice per frame (the normal pass) and skips the repeat. It also gets rid of the grey background of the health bars once diminished since those draws caused the same artifacting only when viewed from an angle. I also had to change the way the enemy health bars appear, so now only the shield appears, then once the shield is depleted, the health bar appears, so you always see a bar, but having both at once caused artifacting to occur. TLDR, You get the enemy health bars without the artifacts.
-   The grass shader is 14730db393aae343. I am really annoyed by how the grass looks in the port; looks dark when the ground is light and also appears to have very bad lighting and shading, making it just look like a flat furry blanket of mismatched color on the ground. Android Sky makes it so planet quality set to "standard" just wont have any of that strange looking grass, and then other planet quality settings will have the grass, and it looks better at higher quality planet settings anyways, so low quality grass has become no grass.
-   Note* These bugs may or may not have been occurring on other devices, I am not sure as I have only tested on the SD865 Retroid Pocket Flip 2, so if your device didn't have these bugs, the patcher will not implement these bug fixes, because it will sense that you are not on an SD865.
-   Your device may have different bugs and I am not going to fix them, I am just sharing my own bugfixed and save-management-enabled patch for the game, I am not the developer of the port or the game itself, I only developed this patch. 
   
# Save Files

**PC Save Comaptibility**

- Android Sky is locked at version 7.10.4 which is equivalent to PC version 7.10 Forsaken released on October 28th 2026. So saves from that update or any older update are compatible by drag and drop into the "Import Saves" folder. Saves on newer updates of the PC game such as 7.16 will not work with Android Sky.

**Save File Location**

- Look in the internal storage of your device for Android > Data > android.sky > files > Library > Application Support > ....
- You can also find the save files in the Files app of your device, scroll down from documents, downloads, ect.. down where your apps have their own folders and you will find the game's name with the small red icon, just click there and then click the folder "Export Saves", that will have all your saves from the game refreshed every time the game starts.

**Save Slots Numbering Confusion?**

- Each save slot uses two numbered files. Slot 1 is save.hg (auto-save) plus save2.hg (manual save). Slot 2 is save3.hg + save4.hg, slot 3 is save5.hg + save6.hg, and so on. Each has a matching mf_ file.

- These save files are however encoded, (the mf_ file is encoded with a key based on its file number, so renaming it alone may make it unreadable) so it's not as simple as renaming the intended import save to save3.hg and save4.hg to add onto your save.hg and save2.hg as a second save file on the list, the intended import needs to be decoded and re-encoded for its new save slot number, which is why I built in the **Import Save** feature in Android Sky. It does the decoding/re-encoding for you. 

**Built-in Save File Importer**

- This importer works for any compatible saves as outlined in PC Save Compatibility above (7.10 and older).

- In the Files app of your device, scroll down from documents, downloads, ect.. down where your apps have their own folders and you will find the game's name with the small red icon, just click there and then click the folder "Import Saves" and copy and paste the save files you want to import in there. What you drag in should be an mf_save.hg and a save.hg. Android Sky will put it in the next available save slot in your app and number/encode it correctly, so you don't have to worry about slot management or naming/numbering/encoding the save files you import.

# **Troubleshooting**

Someone had an error message when running the patcher, so I am copy pasting my response to them here which covers some common errors and how to resolve them on your own as well as the limitations of Android Sky: 

When you get an error while patching, there will always be a line of small text under the "Something went wrong" error line. 
That line can be very helpful in diagnosing your error, so read it and see if it falls under any of these categories. If it does not, create an issue on github and I'll get back to you as soon as I can. 

1 . "…isn't the No Man's Sky v7.10.4 port APK this patcher was made for (classes.dex / libnms.so differs)" 
- That one means that your file is a different 7.10.4 build: re-uploaded, re-signed, or a "lite" version. This is the most likely cause. 
- The solution to this error would be to get the original build. The one the patcher expects is exactly 4,080,871,480 bytes, any other sized file will be rejected.

2. "This isn't an APK",  "…zip64…"  or "The APK's file index is damaged"
- That one means that the download cut short, or you picked a .zip, .xapk or .apks bundle instead of the .apk. 
- The solution to this error would be to download the apk again and check the file size.

3. "…is compressed" 
- This one means that someone rebuilt the APK. 
- The solution here would be to use the original file that I built the patcher for. It's always a possibility that Wicked may update their apk and break compatibility with this patcher, and it may still be labelled 7.10.4 since thats the version of the game that they ported, not the version of the port. If that ever happens, I will have to rebuild the patcher with for newer versions, but I can't promise I will do that, since I already have the patched version I want for myself, and i just figured some others might enjoy it too, thats why I made this repo. I am not necessarily making this into a project where I keep up with Wicked's releases, and it would be cool if wicked just incorporated my code into their next release if there is going to be a next release. By the way, when did wicked release said version? If it is more recent than the date of my release, this could be a culprit. I could possibly look into making the patcher more adaptable to future releases but I am not sure how far I would be able to go with that, since things can change on Wicked's release that I have no control over. Feel free to send Wicked my project and ask them to incorporate if not all, some of my code, such as the PC save file migration code, since who wouldn't want that, its open source and free, they have my permission if they want. 

4. "already patched" 
- This one means that you picked an Android Sky APK instead of a unpatched wicked apk.
- The solution to this error is to pick the original.

5. "EOFException". "IOException" 
- This one means that the file picker couldn't finish reading the file, e.g. a cloud or Telegram location. 
- The solution to this error is to move the APK to your downloads folder on the device and pick it from there.
