# Setting up NexDrive (your own copy)

You don't need Android Studio: GitHub builds the app for you. All of this works from a phone browser, though a computer is easier for step 2.

## 1. Make your repo
1. On github.com, tap **+ › New repository**. Name it e.g. `NexDrive`. **Public** (the GPL licence needs the source to be available to people who get the app, and public repos get free build minutes).
2. Don't add a README (this project has one).

## 2. Upload the project
- **Easiest (computer):** unzip `nexdrive.zip`, open the new repo, tap **uploading an existing file**, drag in everything inside the `nexdrive` folder (including the hidden `.github` folder), and commit.
- **With git:**
  ```
  cd nexdrive
  git init -b main && git add -A && git commit -m "NexDrive"
  git remote add origin https://github.com/yupthatpandadk/NexDrive.git
  git push -u origin main
  ```
  > If you upload through the website, make sure `.github/workflows/build.yml` made it up. Without it, nothing builds.

## 3. Add your signing key (once)
Open `github-secrets.txt` (sent separately, not in the zip) and add the 4 secrets it lists in
**Settings › Secrets and variables › Actions › New repository secret**.
Keep that file and `meridian-signing.keystore` safe. If you lose them, you can't release updates that install over the old app.

## 4. Build and publish
1. **Actions** tab › **Build NexDrive** › **Run workflow**, tick **publish**, run.
2. After ~10 minutes, the APK is at `https://github.com/yupthatpandadk/NexDrive/releases/download/app/NexDrive-public.apk`.
3. Install it. From then on, the app finds new versions by itself whenever you publish again.

## Adding, editing and removing things
Change any file in the repo (in GitHub's editor, or on your computer and push), add a line to the top of `CHANGELOG.md`,
then run the build with **publish** ticked. Useful places:

| What | Where |
|---|---|
| App name, slogan, app ID, donate link | `gradle.properties` |
| Icon | `app/src/main/res/drawable/ic_launcher_*.xml` (and `drawable-night/`) |
| Settings screens | `app/src/main/kotlin/com/headunit/launcher/ui/SettingsScreen.kt` |
| Map page and on-screen buttons | `ui/ImmersiveNav.kt`, `ui/RouteUi.kt`, `MapBinding.kt` |
| Routing and navigation | `NavEngine.kt` |
| Android Auto screens | `car/` folder |
| Text in other languages | `I18n*.kt` (English text is the key; each file maps it to a translation) |
| How the app is built | `app/build.gradle.kts`, `.github/workflows/build.yml` |

`docs/ARCHITECTURE.md` explains how the code fits together.

## Good to know
- **Change the app ID before your first publish, never after.** Android sees a new ID as a different app.
- To build the separate Google Play AAB (`com.nexdrive.app.play`), follow [Google Play release preparation](docs/GOOGLE_PLAY.md). Do not upload the GitHub APK to Play.
- Offline map packs still download from the original NexDrive project's public releases. To host your own, use the
  **build-country-packs** workflow and change the addresses in `PackRegions.kt` and `OfflineRouter.kt`.
- Licence: keep `LICENSE` and the credit in the README. You may charge for the app, but the source must stay available under GPL-3.0.
