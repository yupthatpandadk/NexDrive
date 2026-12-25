# NexDrive — Google Play release preparation

This guide is an engineering checklist, not a Google approval or a completed Data safety declaration.

## 1. Publish the privacy policy

`PRIVACY.md` is the single source for the in-app policy and the public site. Contact: **yupthatpanda@gmail.com**.

In GitHub, open **Settings → Pages**, choose **GitHub Actions** as source, then **Actions → Publish NexDrive privacy policy → Run workflow** on main. The workflow publishes only the policy. Its expected URL is https://yupthatpandadk.github.io/NexDrive/ (verify the actual Pages deployment URL and confirm it is publicly readable without login before entering it in Play Console).

GitHub Pages for private repositories requires an eligible paid plan. If not available, use an explicitly public dedicated privacy repository or another public HTTPS website. Do not expose the private NexDrive repository just to publish a policy.

## 2. Play App Signing and AAB

The separate Play package ID is `com.nexdrive.app.play`, target API 36. Do not change the package ID after the first Play release. Accept the Play App Signing agreement in Play Console yourself, after reading its terms. Use a dedicated upload key; Google manages or imports the app signing key separately. Never commit signing keys or passwords.

For a **new Play app only**, generate a new upload key locally, or use the existing Play upload key if already registered:

```sh
keytool -genkeypair -v -keystore nexdrive-play-upload.jks -alias nexdrive-play-upload -keyalg RSA -keysize 2048 -validity 10000
```

Record the passwords securely and back up the keystore. Add these GitHub Actions repository secrets:
- `PLAY_UPLOAD_KEYSTORE_BASE64` — base64-encoded keystore file
- `PLAY_UPLOAD_STORE_PASSWORD`
- `PLAY_UPLOAD_KEY_ALIAS`
- `PLAY_UPLOAD_KEY_PASSWORD`
- `MAPBOX_PUBLIC_TOKEN` — the one public Mapbox token (`pk.`) shared by everyone using the Play edition. Use a separate token with public scopes only, no URL restrictions. It can be read out of the app, so watch usage at account.mapbox.com (usage past the free tier is billed to that account) and replace it with a new build if it is abused
- `MAPBOX_DOWNLOADS_TOKEN` only if dependency resolution requires it

Choose **Actions → Build NexDrive for Google Play → Run workflow**. Enter a strictly increasing versionCode (larger than every Play upload; for the first upload, e.g. 1), enable **build_signed_bundle**, and download the AAB artifact after successful checks. The workflow never publishes automatically to Google Play, and the GitHub APK signing/update workflow remains separate.

CI runs Play compile, unit tests and lint; for production it requires the dedicated upload key, checks the AAB signature, merged manifest, version, dangerous unnecessary permissions and 64-bit ELF load segment alignment. Also verify bundle ZIP alignment with the official bundletool (`bundletool dump config --bundle=...` should show PAGE_ALIGNMENT_16K) and test Android 15/16 devices configured for 16 KB pages. Native dependencies such as Valhalla must pass both packaging and runtime checks.

### Review the update popup before each AAB

Before preparing every new release, send the owner a draft of the text that users will see in the update popup, grouped under **New**, **Improved**, **Fixed**, and **Removed** (omit empty categories). Wait for the owner's approval or revisions before creating the final release notes file. Use the actual changes in that version, not promises or previous releases.

Save the approved Markdown under `docs/play-releases/<versionCode>.md` with these headings, then build the AAB with that exact version code. The workflow bundles the same reviewed notes into the app. A normal CI debug build does not require the file. The signed and unsigned release workflow requires the exact reviewed notes file. Never publish/roll out an AAB on the owner's behalf without approval.

The app only shows a Play update after Google's update-availability API reports a higher version code available for that user and device. It opens Google Play for updating; it does not download an APK. The notes file is read only after Play confirms availability, so preparing notes earlier cannot trigger the popup. If notes cannot be retrieved, the app directs users to Play's release notes.

## 3. App content and Data safety — verify before declaring

Use the actual uploaded release and its merged manifest, runtime traffic and SDK documentation. Do not mark “no data collected” just because NexDrive does not have a developer database.

| Area | Actual design / verification |
|---|---|
| Location | Precise location; transmitted as needed for online maps, routing, search, traffic and weather. SDK location/usage telemetry may be enabled by default; review Mapbox disclosures and opt-out. |
| Search & map data | User search terms, route coordinates, destination and vehicle parameters may go to providers. Consider Data safety categories including location, search history, app interactions and device identifiers; verify provider processing, sharing exemptions and deletion. |
| Microphone | Optional voice recognition; verify speech provider's audio processing. |
| Notification access | Optional media metadata only; no notification content uploaded. |
| Diagnostics | Local diagnostics, optional email feedback. Exports/share links and backups are user-directed. Verify all SDKs' telemetry, not just first-party code. |
| Foreground service | Manifest declares `location`; active guidance uses location while the screen is off; the Play edition stops the location foreground service when guidance ends. Complete FGS declaration and provide a video demonstrating initiation, notification and stopping/canceling navigation/disconnection. No `ACCESS_BACKGROUND_LOCATION` is requested by app manifests; confirm merged manifest. |
| Advertising / payments | No advertising in current app; Play subscription code is disabled while KEY_SERVER is blank. Verify current behavior and Play Billing/SDK declarations. |
| Accounts / age rating | No NexDrive account; account deletion requirements differ if accounts are added. Choose actual target audience and complete content rating honestly. |

The developer must verify the live privacy URL, applicable data handling and all console answers. Give reviewers clear setup instructions and a functioning test path, including a usable restricted test map token if their testing flow requires one. Do not expose a secret token or embed credentials in a public repo.

## 4. Android Auto quality and functional checks

The Play flavor uses trusted Android Auto hosts and official navigation templates for turn steps/lane guidance, ETA, search, controls and settings, rather than the GitHub edition's custom overlay. This intentionally changes the car screen, not the phone's navigation UI. Verify on Android Auto Desktop Head Unit and real hardware:
- **VI-1 (Visual information on phone):** use the Desktop Head Unit driving-restriction controls. Revoke precise location, connect Android Auto in driving mode, and verify that the location screen shows the parked-only safety message first and that tapping Allow location cannot start a phone permission activity. Switch to parked mode, tap Allow location, grant precise location, and verify that navigation becomes the root screen without restarting the car session. Repeat with denial, approximate-only permission, permanent denial, returning from Android settings, and a pending Assistant navigation intent. The microphone fallback must open host search without directing the driver to pick up the phone. Repeat in English and Danish.
- Search, pick route, route preview, start, reroute, stop, add stop, return from settings, lane image, turn/ETA update and notification.
- Parked/during-driving template restrictions, touch and rotary operation, night mode, narrow and wide display, cluster and phone screen safety.
- No external package installation, donation link, sideload instructions or unapproved purchase functionality in the Play edition.
- Offline maps, loss of GPS/network, permission changes, cancellation/disconnect, and data removal. Play disables enforcement-camera, average-check and ALPR features rather than relying on an incomplete country list. Re-enable only after a jurisdiction and policy review.

## 5. License and publishing

NexDrive is derived from GPL-3.0 software. Provide corresponding source for the exact distributed binary according to the license, preserve upstream copyright/LICENSE/NOTICE, and verify third-party content/provider terms, including map attribution and any map pack redistribution. The repository is public; make the corresponding exact release source available and preserve license notices. The privacy site does not substitute for the source-code obligations.

Run through Play Console internal testing, any applicable closed-testing requirement, Android Auto review and pre-launch reports. Do not declare approval until Google has reviewed the release.

Official references:
- https://support.google.com/googleplay/android-developer/answer/9859455
- https://support.google.com/googleplay/android-developer/answer/9842756
- https://support.google.com/googleplay/android-developer/answer/10787469
- https://support.google.com/googleplay/android-developer/answer/10144311
- https://developer.android.com/docs/quality-guidelines/car-app-quality
- https://developer.android.com/guide/practices/page-sizes

## Offline signing fallback

Main-branch builds with `[play-unsigned]` in the head commit message create an explicitly **UNSIGNED** Play app bundle after the Play compile/test checks. Other main-branch pushes only compile/test. This file is not upload-ready. The workflow can also be dispatched with `build_unsigned_bundle` and the desired unused version code. Use a user-controlled dedicated Google Play upload key, never the committed test key. Sign the extracted AAB locally using JDK `jarsigner` and verify the result and upload-certificate fingerprint before uploading it in Play Console. Keep a secure backup of the upload key and password outside GitHub; never put the keystore or password in source, logs, or artifacts. The separate signed CI workflow requires the existing four dedicated GitHub Actions secrets and remains available.


### Phone interaction and retention

The Play edition locks the phone while Android Auto is connected, with one exception chosen by the owner: during active guidance, **Passenger route editor** lets a passenger search for, add, reorder and remove stops. It opens only after a passenger confirmation, asked again each time the editor is opened. The app cannot reliably distinguish driver from passenger, so a driver could also confirm; consider this a Play review risk and describe the feature accurately to reviewers. The map, settings, destination changes and ending the route stay locked on the phone. Verify that other phone dialogs and settings disappear on connection and return only after disconnection, that the editor closes when guidance ends or Android Auto disconnects, and that a failed update leaves the active route unchanged. Verify that active guidance continues and the foreground location notification ends when guidance ends.

Test Settings > About & backup > Privacy and data, including manual history deletion and the Android app-storage deletion path. Automatically recorded local history expires after 90 days on use. Do not select automatic deletion of all collected data within 90 days in Data safety: external providers and user-created exports have independent retention. Verify the policy and form against actual behavior.

### Parked planning on Android Auto

In the Play variant, Settings > Parked planning provides host-rendered destination search, add/reorder/remove stops, and charging/fuel/food/parking searches. Both the entry and every action in this flow use `ParkedOnlyOnClickListener`. Search input uses `SearchTemplate` and the host controls keyboard availability. This flow introduces no persistent parked flag, GPS-derived park state or phone UI unlock (the separate passenger editor is described above). Full handset controls remain available after Android Auto disconnection. Test parked and driving transitions in the Desktop Head Unit, including changing to driving while search results or stop options are visible: each parked-only click must be blocked by the host. Test a route preview and active guidance, charging searches, failed recalculation (old route intact), and reconnect.

Explicit Android Share intents while NexDrive has an Android Auto session may put a destination in a short-lived, in-memory inbox. No phone UI is unlocked, no route is started automatically, and the receiving car action and each route selection are host-parked-only. The entry expires after five minutes or session close. Test a new share before/during connection, while guiding, and with an untrusted or expired destination; verify the active route is unchanged until the car confirms it.

### Driving-safe quick stops

The Play navigation action strip has a native search shortcut during guidance, opening a host-rendered list with search, charging, fuel, food, coffee and parking. Each choice uses the host's normal navigation list or SearchTemplate, never a phone editor. The keyboard is not shown by default during this flow; Android Auto retains control of keyboard and interaction restrictions. Results add one next stop while keeping the existing destination and remaining stops. Route calculation is transactional: a failed recalculation leaves the active route unchanged. If a route ends while a stop picker is visible, the selection must not start a new trip. Advanced reordering, deletion and editing remain in the host-parked planner. Test driving-mode selection, keyboard lockout, phone lockout (except the passenger editor), no GPS/network, stale destination, and adding a charging stop to an active route with existing stops.