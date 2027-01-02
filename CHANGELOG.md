# Changelog

What changed in each TapoCtrl release. Every release on the [Releases page](https://github.com/VoidedKN0X/TapoCtrl/releases) also lists the exact changes in that build.

To publish a new version: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add a section here, and push to `main`. Pushes without a version bump only build; they don't make a release.

## v0.16.6 (2027-01-01)

Checked before this release was published, without any Tapo device, with builds shrunk like the released one, and without a crash. **On a Samsung Galaxy S9:** updated from 0.16.5 with the app lock on, where a wrong PIN was refused and the right one opened the app. Also there: the list "Currency", in six text sizes on its side and in three upright: opened, an entry tapped, scrolled to its last line and closed with Back. Not tried: a real Tapo device and a real fingerprint.

### Fixed
- **A panel that fills almost the whole screen reacts to taps.** In two of the Ctrl apps, such a panel took no tap and didn't close with Back, with the phone on its side or with large text. TapoCtrl has the same kind of panel; a narrow strip above it stays free now.

## v0.16.5 (2026-12-31)

Checked before this release was published, with builds shrunk like the released one that could reach nothing but made-up data, and without a crash. **On a Samsung Galaxy S9:** updated from 0.16.4 with the app lock on, where a wrong PIN was refused and the right one opened the app; and the app lock turned off and on again, with a restart after each. **On an Android emulator:** "Forgot PIN?" in German, English, Dutch and French with the largest text, upright and on its side, to its last word; a question with a field and the keyboard open: the typed text stayed in sight with normal and with the largest text, upright and on its side, also when the phone was turned, and "Save" saved it; the fields for a device's address and for your account's password, upright and on its side: they stayed above the keyboard; all settings changed and still there after a new start; the settings file saved, and read into a new installation; and a made-up Tapo account saved. **Not tried:** a real Tapo device or account, and looking for devices in the network.

### Fixed
- **With large text or the phone on its side, a question uses more of the screen and scrolls as a whole,** so that a long one can be read to its end. Buttons that don't fit beside each other stand under each other.
- With large text, "Add" stands under the name of a device that was found instead of squeezing it.
- With large text, titles get more lines instead of ending in dots.
- **While you type in a question, the field stays in sight and the buttons come right after it.** Before, they were behind the keyboard, with large text and with the phone on its side.
- While a list is open at the bottom of the screen, the letters of the status bar follow a change between light and dark.
- **While you type on a page, the field stays above the keyboard.** Before, a field low on the page for your account or a new device was behind it, so you typed without seeing it.

## v0.16.4 (2026-12-27)

Checked before this release was published, with test builds shrunk like the released ones, made-up plugs on a computer, and without a crash. **On a Samsung Galaxy S9:** updating from 0.16.3 with the app lock on, where the PIN and the devices stayed and a wrong PIN was refused; a plug that didn't accept the account: with the list opened three times, 0.16.3 sent the account three more times and 0.16.4 not once, until the list was pulled down, the plug's page was opened, the account was saved again or TapoCtrl was started anew, each of which sent it once. **App lock:** off and on again, each with a restart; Cancel and Back tapped while it was being saved; the PIN page with the phone on its side, in Dutch and German with large text; "Forgot PIN?" to the end; turning on the fingerprint, which asked for the PIN first and stayed off after a wrong PIN and Back, with a stand-in for the finger. **With TapoCtrl ended by Android while the file page was open:** the settings were saved whole, also over an earlier, longer file; and when they couldn't be read, no new file was left and an earlier one stayed as it was. **Looks:** the pages in the light theme and with large and the largest text, and the first page in Dutch, German and French. **On an Android emulator:** the energy graph saved while Android had closed TapoCtrl, where 0.16.3 left an empty file and 0.16.4 wrote all of it. **Not tried:** a real plug, lamp or camera, a camera that blocks sign-ins, and a real finger.

### Changed
- **Turning on fingerprint unlock asks for your PIN first.** That way nobody can add their own finger while the app happens to be open. If it is on already, nothing changes.

### Fixed
- The energy graph is also saved when Android closes TapoCtrl while you choose the file. Before, that left an empty file.
- **A refused account isn't sent again and again.** When a device didn't accept your account, TapoCtrl asked it again each time the device list came up, and a camera blocks sign-ins for a while after some wrong ones. Now it's left alone until you pull down to refresh, open the device, save the account again or start the app anew.
- The messages about settings or a device list that can't be read are short enough to be read whole.
- Turning the lock off is refused when the app locks at that same moment.
- Back and Cancel no longer leave a PIN page while your PIN is being checked or saved. The page says "Saving…" meanwhile.
- The PIN keys no longer move when a longer message comes or goes.
- With the phone on its side, the PIN keys are beside the title. Before, some or all of them were below the edge of the screen.
- The message when "Forgot PIN?" couldn't delete everything is short enough to be read whole.
- After a wrong PIN, some of the keys you had pressed lost their background.
- When your settings can't be read, saving them to a file says so and leaves no empty file behind.
- In Settings and on a device's page, the rows with a switch have the same icon tile as the other rows.
- With large text, long texts in the settings are no longer cut off with dots.

## v0.16.3 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones and a made-up account and devices, without internet and without a crash: updating from 0.16.2 with the app lock on, where the account and the devices stayed; forgetting the account, which was gone from the phone after that; turning the lock off and on again; damaged settings, which 0.16.2 silently replaced by the standard ones and this version says and keeps, with "Try again" and "Start over"; a damaged lock file, where the PIN still worked; a device list that can't be opened, where an export says why and writes nothing into the file; and "Forgot PIN?" to the end. **With test commands instead of taps:** saving the made-up account and devices, and damaging the key and files. **Known:** when an export isn't possible, the empty file that Android made stays; you can delete it. **Only read in the code:** what importing says then. **Only in automatic tests:** a full storage, a lock that can't be turned off or reset because nothing can be saved, and both lock files damaged. **Not tried:** a real plug or camera, and a real fingerprint.

### Fixed
- **Settings that can't be read are no longer taken for the standard ones.** TapoCtrl says so and lets you try again or start over. Until then TapoCtrl hides itself in screenshots and recent apps, and nothing is written over the damaged file.
- **A damaged lock file no longer turns the app lock off.** TapoCtrl keeps a second copy, and your PIN is checked with that. If both can't be read, the app stays locked.
- An account you forget only counts as forgotten when it is gone from the phone; when that fails, TapoCtrl says so.
- Turning the app lock off only counts once that is saved. When it can't be, the lock stays on, your PIN keeps working and TapoCtrl says so.
- **A settings file is never saved without your devices.** While the device list couldn't be opened, TapoCtrl exported a file without them and called it saved. It now says that it isn't possible. Importing one then changes nothing, and says so too.

## v0.16.2 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with a made-up account and made-up devices, and test builds shrunk like the released ones that can't use the network. The S9 has no separate security chip, so lost and busy keys, the fingerprint and the phone's screen lock were stand-ins. Tried: updating from 0.16.1 with a PIN on, closed by force at each step of the move to the new key; keys that are lost, busy and back again; entering the account again with a lost key, which failed on 0.16.1 and works now, also after a restart; a PIN whose key is lost, opened with the fingerprint and reset with the screen lock. Not tried: a phone that really lost its keys, and controlling real devices with this version.

### Fixed
- **Your PIN works again after a phone update that broke its key.** Some phones lose the key behind the PIN when the system is updated, and then refuse the right PIN. TapoCtrl now says so, and lets you in with your fingerprint or by resetting the lock with your phone's screen lock. What the app keeps stays.
- **Your device list after a phone update.** Some phones lose the key that encrypts it when the system is updated. The key is now kept in a way that doesn't depend on the phone's separate security chip; a key that still works moves over by itself.
- **Your Tapo account after a phone update.** It had a key of its own that some phones lose too, and then even entering the account again failed. Now it gets a key that doesn't depend on the separate security chip, by itself as long as the old one works. If the old key is lost, TapoCtrl says so and you can enter the account again.
- **"Start empty" keeps what can't be opened, and brings it back** by itself if the key ever works again: the old devices then join the new ones, also a list that an earlier version set aside. What was encrypted only with a key that is really lost can't be recovered, also not by an app update.
- **When the phone's secure storage is only busy for a moment,** the app tries again by itself. "Start empty" is only offered when the key is lost, or after trying again didn't help.
- **Your device list is never saved unencrypted any more.** Earlier versions did that when there was no key. The app now says that a change isn't saved yet, and keeps trying.
- **A save that can't be put in its place no longer removes the copy that was there.**

## v0.16.1 (2026-12-23)

Checked on a test phone (Galaxy S9, Android 16) with test builds of this version and stand-in devices: the update over 0.16.0 keeps the devices, the account and the PIN; a reset that was cut off right after confirming is finished at the next start, with everything gone and the lock off; a normal reset; opening a device with a tap and a long press. The network search itself was not started on the phone: that it stops is covered by the code and by automatic tests. The same goes for a reset where something can't be deleted.

### Security
- **"Forgot PIN?" can no longer be cut off halfway.** The app now first writes down that a reset was started, then starts again, deletes everything and takes the lock off as the very last step. If the app is closed, crashes or the phone goes off in between, the next start finishes the reset before anything is shown. Before, closing the app in the middle could leave your TP-Link account or devices on the phone. If something can not be deleted, the lock stays on and the app says so.

### Fixed
- **Adding a device:** the search on your network stops when you leave the app, not only when you leave the page. What it had found stays on the page.

## v0.16.0 (2026-12-22)

Checked on a test phone (Galaxy S9, Android 16) against stand-in devices on a computer, updating from 0.15.0 with an account and devices saved. **No real Tapo device has been tested with TapoCtrl yet**, so the two points below that depend on how real firmware answers say so.

### Added
- **A temperature sensor's last 24 hours.** Tap a T310 or T315 under its hub to see temperature and humidity as two graphs, with the lowest and highest value and when they were measured. Tap a graph for the values at that moment. It is read from the sensor's own record (one value per quarter of an hour) through the hub; reading it changes nothing on the sensor or the hub. Not yet tried on a real hub.

### Security
- **TapoCtrl now checks that an answer really comes from your device.** Plugs, bulbs and hubs sign every answer with a key that only the device and TapoCtrl have for that session. TapoCtrl used to skip that signature; it now checks it before reading the answer, so an answer changed on the way, repeated from an earlier request or sent by something else on the network is thrown away and you see a message instead. This is the same check python-kasa (the library Home Assistant uses) has made since its version 0.13, which is where the exact rule comes from; if a real device of yours suddenly shows "The answer wasn't signed by this device", please report it with the model and firmware.

### Fixed
- Long explanations in information rows (for example the reason a device can't be reached, on its Device information page) are shown in full instead of being cut off after three lines.

### Changed
- Example addresses in the app and its documentation now use 192.168.0.x.

## v0.15.0 (2026-12-18)

Checked on a test phone (Galaxy S9, Android 16) against stand-in devices on a computer, updating from 0.14.2 with an account and a camera saved. **No real Tapo camera has been tested.**

### Added
- **Camera live view.** See what a camera sees, straight from the camera over your Wi-Fi, signed in with your Tapo account (no separate "camera account" to make, nothing through the cloud).
  - **When you add a camera**, its picture shows first: "Is this the right camera?" with **Keep it** or **Not this one, remove it**.
  - **On the camera's page** the picture is at the top: tap it for full screen (sideways), pinch to zoom there, and switch between SD and HD.
  - Video only: no sound, and no talking back.
  - It plays only while you look at it. Leaving the page or the app ends the connection, and the screen stays on while a picture shows.
  - With **privacy mode** on, TapoCtrl says the camera isn't filming instead of showing an error.
  - Clear messages when the camera doesn't accept your account's password, can't be reached, or stops sending.
  - Cameras whose firmware encrypts the video with a password built into every camera instead of yours are not supported: TapoCtrl only ever uses your own account.

### Changed
- The live view plays with AndroidX Media3, which contains Guava, Google's open-source collections library (plain code: no network, no tracking). TapoCtrl still has no Google service or SDK and never contacts Google; the build checks that. The download grows by about 2 MB.

### Security
- The account screen (email and password) never shows in screenshots or screen recordings.
- The keyboard is asked not to learn from what you type in TapoCtrl. Words it already knows are still suggested.
- Releases are signed with APK Signature Scheme v3 as well as v2, with the same key: updates install as before.

### Fixed
- "of 1 devices" on the Devices screen now reads "of 1 device".
- With large text, "Privacy mode" and the camera's model each get their own line instead of being cut off.
- The current tab always shows its name when there is room for it; tiles next to each other are the same height.

## v0.14.2 (2026-12-16)

Checked on a phone (Oppo, Android 17) with a debug build: the Devices screen before an account is entered, the new button and the account screen it opens. Talking to devices is unchanged in this release.

### Fixed
- **"Enter your Tapo account" on the Devices screen** looked like a heading with nothing to tap (the whole block could be tapped, but nothing showed it). It now has an **Enter account** button that opens the Tapo account screen.

### Development
- Debug builds can reach the simulated devices of TapoCtrl-Linux's `tools/mock-tapo` through `adb reverse` for testing on a phone (off unless a marker file is placed in the debug app's own storage). Release builds contain only an inert stub and behave exactly as before.

## v0.14.1 (2026-12-15)

Checked on a phone with a debug build before this release was published: Back, landscape, large text, Dutch and scrolling the empty screen. The settings switch change is checked in code only.

### Fixed
- **Back tapped twice quickly** on a screen could also close the screen under it and leave an empty screen. Back is now ignored while a screen is still closing, and never closes the first screen.
- **Landscape:** screens keep clear of the navigation buttons and the camera cutout at the side of the screen; the background still runs edge to edge.
- **Empty and error messages** scroll when large text or landscape doesn't fit them on screen, so their button is always reachable.
- **Settings switches** show their whole explanation instead of cutting it after three lines.

### Documentation
- README: the Ctrl series table now lists DiagCtrl, the new offline phone test and report app. Docs only; the app itself is unchanged.
- README: the Ctrl series table now lists AuthCtrl, the new offline two-factor authenticator (TOTP, HOTP, Steam, Yandex and mOTP codes in an encrypted vault, with Aegis-compatible backups). Docs only; the app itself is unchanged.

## v0.14.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **A hidden easter egg.** Switch the same device on and off five times within four seconds and it's disco time. The device still switches every time.

### Changed
- **System fonts only.** The app no longer bundles its own fonts: numbers, IDs and other fixed-width text now use your phone's built-in monospace font, and everything else uses the system font as before. The app is a little smaller too.

## v0.13.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **New look: Ctrl Tonal.** The background glows are gone. Every screen is built from deep, dark tones in one colour family (soft light ones in light mode), with cards as solid rounded blocks one tone above the background instead of glass.
- **Colours follow your wallpaper.** With "Colour from wallpaper" on (the default), the background, cards, text tones and accent all come from your wallpaper. Turn it off in Settings and the same tones are worked out from the app's own colour instead.
- **Buttons** use the accent: main buttons are filled with it instead of white (or black).
- **Switches** are one solid accent colour when on (no more two-colour gradient).

## v0.12.0 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **New look: Ctrl Island.** Cards and settings lists now sit in frosted-glass islands with rounded corners and a thin edge, over a true-black (or light) background with soft glows in two colours. Text inside cards keeps clear of the edges.
- **New app icon.** A drawn smart plug on a tile that follows your phone's theme: light in light mode, dark graphite in dark mode. With themed icons turned on, it takes your system colours like the other icons.
- **Reduce transparency** (Settings): turns the glass into solid panels and switches off the blur, if you find it easier to read or want to save a little battery.

### Changed
- **Colours from your wallpaper are now on by default.** The accent and the second glow colour come from your wallpaper (Material You). To keep the app's own green, turn off "Colour from wallpaper" in Settings; if you had turned it off before, it stays off.
- **Switches** run from the accent into the second colour when on, the knob is white and springs across, and the phone gives a light tick when you flip one.

## v0.11.2 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text and icons are readable again.** The previous version made screen backgrounds see-through to show the glow, and on those screens text and icons without their own colour, such as screen titles, list names and top-bar icons, fell back to black on the dark background. They use the theme's text colour again.
- **No more bright blocks in lists.** Every row drew its glow past its own edges, so the rows stacked their glow on top of each other and the top of a list showed a bright, hard-edged block of colour. Each row now draws only its own part of the glow, so the glow looks the same as on the rest of the screen.
- **Labels above the big number are no longer cut off.** The first and last letters of the small labels at the top of the main card (for example the label on the left and the sort order on the right) were clipped by the card's rounded corners, left over from when the card had a box.

## v0.11.1 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The status bar is no longer black.** The app asked Android to paint the status bar (and the navigation bar) a solid colour, which your phone draws over the app. Both are now see-through, so the accent glow carries on behind the clock and icons, and the gesture bar sits over the app instead of a black strip.
- **The glow on every screen.** Screens, top bars, tab rows and the lock screen used to paint a plain background over the accent glow, so it only showed on some screens, or only behind the status bar. They now draw the same glow, lined up with the rest of the app, so it looks the same everywhere and nothing shows through when a list scrolls under a top bar.
- **A softer status bar over pictures.** The layer behind the clock is now slightly see-through (92%), so over a backdrop or artwork it reads as a soft shade rather than a solid band, while text that scrolls under it stays hidden.

## v0.11.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **The Pulse ring on the main screen.** Home opens with how many devices are on inside a glowing ring, lit for their share of all your devices.
- **The status bar follows the theme.** The strip behind the clock and icons now shows the app's soft accent glow over its background instead of plain black (or white), and lists scroll softly under it instead of stopping at a hard edge.

## v0.10.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Your phone's own font.** All text now uses your phone's system font (Roboto, or the font your phone maker uses) instead of the bundled Instrument Sans, so the app matches the rest of your phone. Numbers and code keep JetBrains Mono. The app is a little smaller because it no longer carries its own font.
- **A floating tab bar.** The tab bar at the bottom is now a rounded pill only as wide as its tabs, centred, slightly see-through with a soft shadow and no outline. The selected tab is a round white pill (black in light mode) with its name; the others show just their icon.
- **A smaller tab title.** Each tab's title is now 24-point semibold instead of the big bold heading, and sits right under "TapoCtrl", so lists start higher on the screen.
- **Icons in small tiles.** Icons in lists and settings sit in small rounded grey tiles, and grey icons are drawn in the text colour so they're easier to see.

## v0.9.1 (2026-12-02)

Built and checked by CI only: not yet run on a phone when it was published.

### Fixed

- **"Colour from wallpaper" now reaches every control.** With the switch on, standard controls such as loading spinners, text cursors and selections, sliders and date or time pickers also take your wallpaper's colour instead of staying in TapoCtrl's own colour.

## v0.9.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Colour from wallpaper.** A new switch in Settings, "Colour from wallpaper", lets TapoCtrl use your wallpaper's colour (Material You) as its accent instead of its own, for the glow, switches, highlights and anything else in the accent colour. It's off by default; black, white and the rest of the look stay the same.

### Changed

- **No more boxes.** Lists, settings groups, cards and stat tiles no longer sit in grey boxes: everything is straight on the background, separated by spacing and thin lines, like AdCtrl.
- **The big card at the top is no longer a coloured box.** Its big number and text now sit straight on the background in white (black in light mode), with the accent kept for highlights.
- **A simpler header.** The top of each tab shows "TapoCtrl" small and grey instead of the capitalised wordmark.
- **Main buttons are white pills** (black in light mode), like in the other Ctrl apps.

## v0.8.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **A new look: Pulse.** TapoCtrl gets the calmer, more modern design that AdCtrl got first, replacing the violet "Signal" look. Dark mode is now pure black with deeper, borderless cards; light mode is a soft cool white. Dark or light still follows your phone.
- **A colour of its own.** TapoCtrl's accent is now mint instead of violet, so each Ctrl app is easy to tell apart while they all share the same look.
- **The selected tab is a white pill** (black in light mode) in the tab bar, instead of a violet one.
- **Main buttons are white pills** (black in light mode) instead of violet rounded rectangles.
- **Rounder controls.** Switches, chips, small buttons and the profile picture are now fully round.
- **A new font.** Text uses Instrument Sans instead of Space Grotesk, and small labels use it too instead of a monospaced font, so the app reads more calmly.
- **Cards no longer have outlines**; they stand out from the background by their colour alone.

## v0.7.1 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **A plug or bulb that speaks KLAP is never switched to the older protocol.** Before, whenever a device's first handshake step didn't look like KLAP, TapoCtrl quietly switched that device to the older securePassthrough protocol and logged in with it. That older protocol doesn't prove which device is answering, and its login sends values made from your Tapo account (with "Keep the password for older firmware" on, even the password itself). So anything on your network that took over a plug's address could collect them. Now TapoCtrl remembers, per device, which protocol it answered with. A device that has answered with KLAP is never switched: you see "Protocol changed" on its tile and an explanation on its page, and nothing is sent. Devices that really have older firmware, and new devices, work as before. Devices in your list are remembered the first time they answer after this update. If you really put older firmware on a device, remove it and add it again. Needs a test with a KLAP plug and, if you have one, an older-firmware device.
- **A scan can't move a plug to another address just by claiming its MAC address.** The MAC address in a scan answer is whatever the sender says, so any device on the network could make TapoCtrl move one of your plugs or bulbs to its own address. Now a plug or bulb is only moved after a quick read at the new address over KLAP, which only works with your account, returns the same MAC address. If that check fails (or the device only has older firmware), the device keeps its saved address and is simply listed as found. Cameras are moved as before; at the new address only the certificate you confirmed is trusted. The end of a scan can take a few seconds longer when a device really moved.
- **A camera can't keep your phone busy with an absurd login.** A camera's login can ask for a number of hashing rounds; TapoCtrl accepted up to almost a billion, which would keep a processor core busy for a long time with no way to stop it. More than one million rounds (the C200 asks for 5,000) now stops the login with a "doesn't support yet" message.
- **"Forgot PIN?" now asks for your phone's screen lock first.** Before, anyone holding your unlocked phone could tap "Forgot PIN?" on TapoCtrl's lock screen and reset it. Now the reset first asks for your phone's own PIN, pattern, password or fingerprint. If you cancel or it fails, nothing is reset. If your phone has no screen lock at all, the reset works as before.

### Fixed

- **A plug's page stops reading the power in the background.** With a plug's page open, TapoCtrl kept asking the plug for its power reading every 15 seconds also after you left the app, until Android closed it. It now stops when TapoCtrl is in the background and reads the power again as soon as you come back.

### Changed

- **Settings files remember which devices speak KLAP.** An exported settings file now marks devices that have answered with KLAP, and importing it keeps that mark for the devices it adds (a file can only make a device stricter; it can never mark a device as older firmware). Older settings files still import as before.

### Project

- CI now runs the unit tests on every build (`:app:testDebugUnitTest`). New tests cover the KLAP pinning rules, the round limit and the settings file mark.

## v0.7.0 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Cameras that stopped with "doesn't support yet".** In 0.6.0 that message came only from the newest camera login (TPAP, used by C200 firmware 1.4.x and other recent camera firmware), when the camera's answer to the first login step (`pake_register`) had something TapoCtrl didn't take. TapoCtrl now also takes, as the Tapo app does: an answer **without a PBKDF2 round count** (the app then uses 10000), the password transform **MD5-crypt** (`password_shadow`, `passwd_id` 1, alongside 2 and 5), a SHA-256-crypt salt given **without the `$5$` marker** (as pytapo reads it) or only as `passwd_salt`, a `passwd_id` sent as text, and a SHA-256-crypt prefix with `rounds=5000` written out. Each of these is checked before anything derived from your password is sent. The whole TPAP login was also run on a computer against a simulated C200 (pytapo's model of a C200 on firmware 1.4.6, the one confirmed on real cameras), including the variants above; it hasn't been tried on a real camera yet.
- **Error messages now say which camera login step stopped and why.** "Not supported yet" now ends with details such as `TPAP pake_register: password transform password_shadow passwd_id=3 [passwd_id,passwd_prefix]` or `no dev_share (fields: …)`: the step, and the names (never the values) of what the camera asked for. A camera that refuses a login step says which one ("error -40401 at TPAP pake_share", "at login encrypt_type 3, step 1"), and an answer TapoCtrl doesn't recognise is named instead of shown as "error 0". On the camera's page the message can be selected and copied. The message also says plainly that nothing derived from your password was sent.
- **Adding a camera by its address without an account saved yet.** It was added as if it were a plug. TapoCtrl now checks whether the address answers the plug protocol (a random handshake start, nothing else) and, if not, shows the camera's certificate to confirm, as it does with an account saved.
- **A camera the scan found but that doesn't answer on HTTPS** now says exactly that ("The scan found a camera at …, but it didn't answer on HTTPS (port 443)") instead of "Nothing answered".
- **Scanning with Tailscale (or another VPN) on said "Connect this phone to your Wi-Fi".** With a VPN on, Android reports the VPN as the phone's network, and TapoCtrl only looked at that one, whose address (Tailscale's 100.x) isn't on your Wi-Fi. TapoCtrl now looks at all of the phone's networks, skips VPNs, and scans the Wi-Fi's subnet as before. Because a VPN with a route to your home network can carry the traffic to your devices instead of the Wi-Fi, the scan now also sends TP-Link's discovery packet to each address on its own (as well as the broadcast), which reaches devices either way.

### New

- **Scan a network range**, for when you aren't on Wi-Fi (for example away from home on mobile data with Tailscale). Type a range such as `192.168.0.0/24`; TapoCtrl remembers the last one. A VPN doesn't carry TP-Link's discovery broadcast, so TapoCtrl asks each address on its own: the discovery packet to UDP port 20002 and the same random handshake start as the normal scan, up to 48 addresses at a time, with longer timeouts than on Wi-Fi, a progress bar ("120 of 254 addresses asked") and a **Stop** button. Ranges are limited to private networks (10.x, 172.16–31.x, 192.168.x and the shared range 100.64–127.x) and at most a /22 (1022 addresses). It needs a route to that network through your VPN, such as a Tailscale subnet route; the screen says so. Tapping **Scan network** without Wi-Fi now opens this instead of only saying to connect to Wi-Fi. Like every scan, it only reads.
- **Adding by address works through Tailscale.** Nothing in adding a device or camera by its address needs Wi-Fi; with a VPN route to your home network it works from anywhere. The "No answer" message now asks whether the phone is on the device's network at home or through a VPN, instead of only "on the same Wi-Fi".
- **The shared address range 100.64.0.0/10 counts as local.** It's the range carriers and Tailscale use and it's never routed on the internet, so TapoCtrl now accepts it alongside 10.x, 172.16–31.x, 192.168.x and 169.254.x. TP-Link's cloud and every public address are still refused before connecting.

### Safety

- No new permission: still only `INTERNET` and `ACCESS_NETWORK_STATE`. TapoCtrl doesn't read the Wi-Fi name, uses no location, and never switches between addresses or networks by itself.
- Scanning (Wi-Fi or range) only sends the discovery packet and the random handshake start; it never logs in or sends a device a command. A new unit test checks this in the source (no device method, login or account value in the scan code; reading the phone's networks sends nothing), along with the range rules. New camera tests use the recorded C200 discovery reply from python-kasa, the tapo crate's camera fixtures and the C200 1.4.6 password transform, with expected values computed with pytapo and `openssl passwd`. Unit tests run on a computer only (CI doesn't run them); nothing was run on a phone or a real camera.

## v0.6.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Tapo cameras** (such as the C200). The scan now offers **Add** for cameras, and typing a camera's address works too. Before anything is sent, TapoCtrl shows the SHA-256 fingerprint of the certificate the camera made itself; the camera is added only when you tap **Trust and add**, and from then on TapoCtrl accepts only that exact certificate for it (if it ever changes, TapoCtrl stops and says so). A camera shows on Home with its privacy mode, and its page has:
  - **Privacy mode** on or off (`setLensMaskConfig`, as python-kasa and pytapo send it).
  - **Pan and tilt** on cameras that can (`ptz`): arrow buttons that turn the camera one step per tap (`motorMove`, python-kasa's steps of 30 and 10), and the **saved positions** from the camera, one tap to turn to each (`getPresetConfig` / `motorMoveToPreset`). Which way the left and right arrows turn **needs confirming on your device**: python-kasa and the tapo crate disagree on it.
  - **Restart camera** after a confirmation (`rebootDevice`, as pytapo sends it), and the model, firmware, hardware, MAC address, address and certificate fingerprint.
  - TapoCtrl picks the camera's login by itself, as pytapo does: TPAP (SPAKE2+ on P-256 with AES-128-CCM, for recent firmware), the "encrypt_type 3" login (python-kasa), or the older hashed login. The camera user is always "admin" with your Tapo account's password, the camera's own login for that account; there are no built-in or default passwords. With encrypt_type 3 and TPAP the camera proves it knows your password before TapoCtrl uses the session. No live video, recordings or detection settings.
- **Older plug and bulb firmware (securePassthrough).** Devices that don't have KLAP yet now work: TapoCtrl notices it at the first step of the KLAP handshake (before anything else is sent) and switches to the older protocol by itself (RSA-1024 key exchange, login_device, AES-CBC; as python-kasa and plugp100 do it). Devices that announce login version 2 in the scan get only hashes; others get login version 1 first, which needs the password itself (see below), then version 2.
- **What is stored, and a new choice on the Tapo account screen.** To talk to cameras and older firmware, TapoCtrl now also keeps, encrypted exactly like the KLAP hashes (AES-256-GCM with a key in the phone's secure hardware, dropped from memory when the app lock locks): MD5 and SHA-256 of your password (cameras) and SHA-1 of your email and of your password (older firmware, login version 2). Your email itself is still never stored. **New switch "Keep the password for older firmware", off by default:** some older firmware (login version 1) checks your password itself, not a hash, so only with this switch on does TapoCtrl keep your password, encrypted the same way. The account screen says which of the two you have. An account saved with an earlier version keeps working for plugs and bulbs; for cameras and older firmware, enter it again (TapoCtrl tells you when).

### Safety

- Opening, refreshing, scanning and adding cameras only read (`getDeviceInfo`, `getLensMaskConfig`, `getAppComponentList`, `getPresetConfig`). Privacy mode, pan/tilt, positions and restart are sent only from your tap, and never sent a second time after a broken connection; the same holds for older firmware. The automatic tests that check this now cover cameras, and new tests check the camera and older-firmware crypto against the RFC 9383 SPAKE2+ test vector and known answers from the tapo crate, pytapo and python-kasa.
- Nothing here was run on a phone, a camera or an older-firmware device yet.

### Fixed

- **Footer badges translated.** The "Google-free · Telemetry-free · arm64" line at the bottom of the You page was still in English in Dutch, French and German; it now reads "Google-vrij · Zonder telemetrie", "Sans Google · Sans télémétrie" and "Google-frei · Ohne Telemetrie", like the other Ctrl apps.
- **Built-in bulb effects named in your language.** A colour bulb's two built-in effects, Party and Relax, were always shown with their English names. When the bulb has no name of its own for them, they now show as "Feest"/"Ontspannen", "Fête"/"Détente" or "Party"/"Entspannung". Effects you renamed in the Tapo app keep your name.

## v0.5.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **TapoCtrl in French and German, following the phone's language.** With your phone set to French, TapoCtrl is now in French (formal "vous", as Android itself uses); set to German, it is in German (informal "du", as modern Android apps use). Every screen, message, the energy pages and the app lock are translated. Model names, units and technical terms (KLAP, MAC, kWh, CSV) are not, and like the Dutch version the brand line, badges, licence name and source link stay in English. Android's per-app language setting (Settings > Apps > TapoCtrl > Language) now offers English, Dutch, French and German, so you can also pick one for TapoCtrl alone.

## v0.4.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Single sockets on power strips.** A power strip (P300 and similar) now shows each of its sockets on its page, in order, with its own name and an on/off switch. A tap switches only that socket: TapoCtrl sends `set_device_info` for that socket through the strip (`control_child`, the way python-kasa does it). The strip's page asks which features the device has (`component_nego`) once and then reads its sockets (`get_child_device_list`) with each refresh; both are reads.
- **Wall switches and dimmers.** Tapo wall switches (S500, S505 and similar, device type `SMART.TAPOSWITCH`) show with their own icon and the big on/off button, and dimmers (S500D, S505D) also get a brightness slider. Switching and dimming use the same `set_device_info` as plugs and bulbs, and only from your tap.
- **Hub sensors, read-only.** A Tapo hub (H100, H200) no longer shows an on/off button; its page lists the sensors and switches paired with it: temperature and humidity (T310, T315), contact sensors as open or closed (T110), motion sensors as motion or no motion (T100), and buttons (S200, without readings), each with "Battery low" and "Offline" when the hub says so. Switches paired with a hub get an on/off switch like a strip's sockets. TapoCtrl only reads sensors; it doesn't change their settings.
- **Settings on the device.** A device's page has a new "Settings on the device" section, with what that device supports (it asks `component_nego`): the **status light** on or off (`get_led_info` / `set_led_info`), **auto-off** on or off and after how many minutes (5 minutes to 8 hours; `get_auto_off_config` / `set_auto_off_config`), and **after a power cut** (last state, on or off) as the device reports it. Changing the power-cut behaviour isn't offered: the command for it couldn't be confirmed from established open-source Tapo projects, so that row says "Needs confirming on your device". Each change is sent only when you tap it, and never sent twice after a broken connection.
- **Time on.** Devices that count it show how long they were on today, in the last 7 days and in the last 30 days (`get_device_usage`, read-only).
- **Light effects and presets.** Bulbs and light strips have a new "Effects and presets" section. **Presets** lists the light settings saved on the device (brightness and colour temperature or colour, as set up in the Tapo app; `get_preset_rules`); tapping one applies it with `set_device_info`. **Effect** picks one of a light strip's 17 built-in effects (Aurora, Bubbling Cauldron, Candy Cane, Christmas, Flicker, Grandma's Christmas Lights, Hanukkah, Haunted Mansion, Icicle, Lightning, Ocean, Rainbow, Raindrop, Spring, Sunrise, Sunset, Valentines) or Off, sent with `set_lighting_effect` exactly as the open-source python-kasa project defines them, at the strip's current brightness. On colour bulbs with built-in effects it offers Party and Relax (or the names you gave them) and Off (`get_dynamic_light_effect_rules` / `set_dynamic_light_effect_rule_enable`). Everything is sent only when you tap it.
- **Usage statistics as a CSV file.** The energy graph screen has a new **Export as CSV** button: it saves the graph you're looking at (today by the hour, 7 or 30 days by the day, or 12 months by the month) as a CSV file where you choose, with the start time, energy in Wh and kWh and, when you've set an electricity price, the cost. Together with **Time on** above, these are TapoCtrl's usage statistics. Exporting only reads what's already on screen; nothing is sent to the plug.
- **Rooms and your own order.** The new **Arrange devices** button on Home lets you move devices up and down and put each in a room (pick one you already use, a new one, or none). As soon as there is a room, Home shows room chips (All and each room) to show one room at a time. Rooms and the order are kept in TapoCtrl's encrypted device list on this phone only; nothing is sent to the devices.
- **Export and import settings.** Settings has a new Settings file section. **Export settings** saves TapoCtrl's settings (grid or list, electricity price and currency, lock timing, hide in screenshots and recent apps) and your device list (each device's address, name, model, type, MAC address and room) as a JSON file where you choose. **Import settings** reads one back, lists exactly what will change (each setting old → new, how many devices are added and how many get a different room) and asks first. Devices you don't have yet are added (matched by MAC address, then by IP address; only private network addresses are taken); devices you already have only take their room from the file. The file never holds your Tapo account (its hashes stay encrypted on the phone) or anything of the app lock, and it isn't encrypted, so keep it somewhere private. An import can turn Hide in screenshots and Hide in recent apps on but never off, and can make the lock ask sooner but never later.
- **TapoCtrl in Dutch.** With your phone set to Dutch, TapoCtrl is now in Dutch (written for Flanders, informal "je"): every screen, message and the app lock. It follows the phone's language, so there's no language setting in the app; otherwise it stays in English. Model names, units and technical terms (KLAP, MAC, kWh) are not translated.

### Not in this version

- **Tapo cameras (C200: privacy mode, pan and tilt, reboot)** are not built. Cameras don't use the KLAP protocol: they need a separate HTTPS protocol with the camera's own self-signed certificate, and a login with other values derived from your Tapo password than the two KLAP hashes TapoCtrl keeps. TapoCtrl's rule is to keep only those two hashes, so this needs your decision first (storing extra password-derived values, encrypted like the others, and confirming the camera's certificate fingerprint once).
- **The older protocol for devices on old firmware (securePassthrough)** is not built, for the same reason: its login needs your email's and password's SHA-1 (and on some firmware the password itself, only base64-encoded), which TapoCtrl doesn't keep. Updating the device's firmware with the Tapo app once usually moves it to KLAP, which TapoCtrl supports.

### Safety

- The new reads (`component_nego`, `get_child_device_list`, `get_led_info`, `get_auto_off_config`, `get_device_usage`, `get_preset_rules`, `get_dynamic_light_effect_rules`) are on the read-only list, so they're the only new things TapoCtrl may ask a device without a tap. The new writes (`set_led_info`, `set_auto_off_config`, `control_child`, `set_lighting_effect`, `set_dynamic_light_effect_rule_enable`) are not, so they are never sent on their own and never repeated after a broken connection. The unit tests that guard this were extended to the new writes (CI doesn't run unit tests).

## v0.3.1 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It is the first release built with the new build tools (Android Gradle Plugin 9, stricter code shrinking), so update over your installed version and check that your data and settings are still there. It has also never been tried with real Tapo devices.

### Changed

- **Newer build tools; nothing changes in how TapoCtrl looks or works.** TapoCtrl is now built with the current stable toolchain: Android Gradle Plugin 8.13.2 → 9.5.1, Gradle 8.14.3 → 9.9.2 and Compose BOM 2026.06.01 → 2026.09.00 (Compose 1.12.1, Material 3 1.4.0). Kotlin stays at 2.4.21, and every library stays at the version it had (TapoCtrl was already on the versions the newest Ctrl apps use). No library was added, and the app is still Google-free (CI checks it).
- **Compiled against the Android 17 SDK.** Compose 1.12 needs `compileSdk` 37, so that goes from 36 to 37. The Android versions TapoCtrl runs on and targets are unchanged (`minSdk` 35, `targetSdk` 36), so Android treats the app exactly as before.
- **The app is shrunk by a newer R8.** Android Gradle Plugin 9 compiles Kotlin itself (the separate Kotlin Android plugin is gone from the build files) and brings the R8 version that understands Kotlin 2.4. TapoCtrl's own keep rules are unchanged. The newer R8 has stricter defaults than the old one, so the release build needs a check on a phone before the next version is published.
- The checksums Gradle verifies every download against (`gradle/verification-metadata.xml`) were regenerated on CI for the new versions. Built and checked by CI only; not yet run on a phone.

### Security

- **The signing key is no longer available to the build.** Until now the release key and its passwords were present in the same GitHub Actions job that runs Gradle, so any build plugin or library could in principle have read them. The build job now has no secrets at all and produces an unsigned APK. A separate job, which checks out no code and runs no Gradle, signs it with `apksigner`, and then refuses to hand it on unless it is signed by exactly the certificate published in SECURITY.md and README.md and its contents are identical to what the build job made. Releases are signed with the same key and the same signature scheme (v2) as before, so updates install as usual. The app itself is unchanged by this. The release step of the new workflow has not run yet for TapoCtrl: it runs for the first time with the next version.
- **The build checks that the published fingerprint and the enforced one are the same.** If `build.yml`, SECURITY.md and README.md ever disagree about the signing certificate, the build fails.

### Project

- **Builds no longer use a saved Gradle cache, and the Gradle plugin portal is no longer a plugin source.** Other Ctrl apps had builds fail with "Dependency verification failed ... from repository Gradle Central Plugin Repository", and keep failing until the caches were deleted by hand. The cause (found on DateCtrl): with a restored cache Gradle still fetches the plugin files from Maven Central on every build; when Maven Central can't be reached for a moment, Gradle takes the Kotlin plugin "marker" file from the Gradle plugin portal instead, the portal serves a different file under the same name, verification rightly refuses it, and the failed run then saved that state as the cache for every later run. Now every build and the code scan start from a clean Gradle home (a build takes a minute or two longer), and `settings.gradle.kts` lists only Google's Maven and Maven Central for plugins. Dependency verification itself is unchanged and as strict as before. Nothing in the app changed.

## v0.3.0 (2026-11-20)

**This release encrypts some of what the app stores on the phone. An older version cannot read it afterwards, so export or back up anything you need before you update (details below).** Built and checked by CI only: nothing in this release had been run on a phone when it was published. It has also never been tried with real Tapo devices.

### Security

- **Your device list is now encrypted on the phone.** The list of devices you added (each one's address on your network, name, model, type and MAC address) was ordinary text in TapoCtrl's private settings storage, protected by Android's own storage encryption and app sandbox only. It is now also encrypted with AES-256-GCM. The key is 32 random bytes kept in memory while the app runs and stored in `data.key`, itself encrypted by an AES-256-GCM key in the Android Keystore (the phone's secure hardware, StrongBox when the phone has it) that can't be copied off the phone. It needs no PIN or fingerprint and works the same with the app lock on or off. This protects the list when the app's files are copied off the phone; it does not protect against something that can already read the running app's memory.
- **Checked and left as they are:** your Tapo account hashes were already encrypted with their own Keystore key (`account.bin`); that file, its key and its format are untouched. The app lock's PIN data was already protected by the secure hardware. The settings (theme, grid or list, electricity price, lock options) stay ordinary: they say nothing about your devices. Live device state and energy history are never stored; they are read from the device each time.
- **How the existing list is moved over:** at the first start the list is read as before. The same text is then encrypted, opened again and compared, and only if that matches does it replace the ordinary text, in one step of the settings storage (which writes a complete new file, flushes it and renames it over the old one). If anything fails, or the phone has no working Keystore, the ordinary text stays in use exactly as it was and TapoCtrl tries again at the next start. Killed halfway, the list is either still the ordinary text or already the encrypted copy. Both kinds stay readable: encrypted text starts with the marker `TAPOCTRL-REST1:`.
- **If the key is ever gone** (it lives in this phone's secure hardware, so that could only happen if Android's Keystore loses it), TapoCtrl does not show an empty list and does not overwrite anything. Home shows "Can't open your device list" with **Try again**; nothing is saved while it shows, and the add button is hidden. **Start empty** (after a confirmation) keeps the unreadable list aside in the same storage under another name, and `data.key` as `data.key.unreadable`, instead of deleting them; you can then add your devices again (a scan finds them). "Forgot PIN?" on the lock screen still deletes the list, also one that can't be opened.
- **Going back to an older build:** TapoCtrl 0.2.0 and older can't read the encrypted list. They show no devices, and the first device you add there replaces the encrypted list for good. TapoCtrl has no export, so after going back you add your devices again; your account and the devices themselves are not affected.

### Changed

- **No "No devices yet" flash at start, and the first refresh waits for the list.** Home stays blank for the moment it takes to read the saved list (now including asking the secure hardware for the key) instead of briefly showing the empty screen, and the refresh that runs when the app opens waits until the list is read instead of possibly finding nothing to refresh. Reading only, as before: nothing is ever sent to a device that changes it.

## v0.2.0 (2026-11-13)

### New

- **Energy graphs** for plugs that measure energy (such as the P110 and P115). On a plug's page, tap **Energy use** to see today hour by hour, the last 7 days and the last 30 days day by day, and the last 12 months month by month. Each graph shows the total, the highest hour, day or month, and an estimated cost if you've set your electricity price. Tap a bar to see its value.
- The history comes from the plug's own memory, so it covers time when TapoCtrl wasn't open. Plugs with older firmware that keep their history differently are supported too.
- **Still read-only:** looking at the graphs only reads from the plug. TapoCtrl still never switches a plug or bulb on or off by itself, and the automatic tests that check this now cover the energy graphs too.

## v0.1.1 (2026-11-13)

A security and maintenance release. Nothing changes in how you use TapoCtrl, and TapoCtrl still never switches a plug or bulb on or off by itself.

### Security

- **More checks that TapoCtrl never changes a device on its own:** new automatic tests make sure power, brightness, colour, rename and firmware commands can only come from a tap, never from opening, resuming or refreshing a screen, and that TapoCtrl has nothing that runs in the background (no services, widgets, tiles or scheduled jobs).
- **A broken reply from a device** (for example after a glitch on the network) now shows as "can't reach the device" instead of possibly closing the app.
- **Your Tapo account key:** on phones with a separate security chip (StrongBox), a newly saved account is now protected by that chip. An account you already saved keeps working as it is.
- The build tool download is now checked against its published checksum.

### Performance

- Updated Jetpack Compose, AndroidX and Kotlin libraries to their current versions.
- Release builds drop debug logging.
## v0.1.0 (2026-11-12)

The first release of TapoCtrl: control your Tapo plugs and bulbs on your home network, without the Tapo app and without TP-Link's cloud.

### New

- **Devices** in a grid or list, each with its state and a big on/off button. Refreshes when you open the app and when you pull down.
- **Add by IP address, or scan your Wi-Fi network** with TP-Link's local discovery and a quick check of every address. Devices that move to a new address are found again by their MAC address.
- **Tapo account kept as hashes only:** your email and password are turned into the hashes the devices check and are never stored; the hashes are encrypted with a key in the phone's secure hardware. TapoCtrl only ever uses your own account: no built-in or setup accounts, and if a device doesn't accept yours it says so and stops.
- **Lights:** brightness, colour temperature, and hue and saturation for colour bulbs and light strips.
- **Energy** for plugs that measure it (such as the P110 and P115): power now, today and this month, with an estimated cost from your electricity price.
- **Rename** a device, and a **device info** page with model, firmware and hardware version, MAC address, Wi-Fi signal and IP address.
- **Firmware updates** done by the device itself: see the new version and its release notes, confirm, and follow the download, install and restart.
- **Never switches anything on its own:** starting the app, refreshing, scanning and adding devices only read; a device changes only when you tap its control or confirm a firmware update.
- **Privacy:** local network only (every other address is refused), no analytics, app lock, Hide in screenshots and Hide in recent apps.

### Not yet supported

- Devices with older firmware (securePassthrough), cameras, single sockets of power strips, hubs and sensors.
