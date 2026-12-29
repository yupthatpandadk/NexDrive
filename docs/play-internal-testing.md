# NexDrive: automatic Google Play internal testing

The normal Play workflow can automatically build, test, sign and deliver a new
AAB to the **internal** test track after a relevant push to `main`. It never
promotes an internal build to closed, open or production. The app package is
`com.nexdrive.app.play`; the existing Play upload key is reused.

## One-time setup (account owner)

1. In [Google Cloud](https://console.cloud.google.com/apis/library/androidpublisher.googleapis.com),
   choose a project and enable the Google Play Android Developer API.
2. Create a dedicated service account in that project. In [Play Console](https://play.google.com/console/),
   invite its service-account email under Users and permissions. Grant access
   only to NexDrive, including the app-level permissions needed to view app
   information and release apps to testing tracks. Do **not** grant account
   administrator or production-release permissions.
3. Create a JSON key for the service account and save its entire contents
   directly as the Actions repository secret
   `GOOGLE_PLAY_INTERNAL_CREDENTIALS` in
   [GitHub Settings > Actions secrets](https://github.com/yupthatpandadk/NexDrive/settings/secrets/actions).
   Treat this key as a password: never commit it, share it in chat, or attach
   it to a release. Retain it securely or revoke/delete it when no longer needed.
   Leave the existing Play upload key and Mapbox secrets unchanged.
4. In Play Console, configure Internal testing, add your own Google account
   to the testers list, and accept the internal-test opt-in link on your phone.
   Enable automatic app updates in the Play Store if desired. A user opted
   into internal testing may need to leave that test before enrolling in
   closed or open testing; keep the required closed-test group separate.
5. On [Build NexDrive for Google Play](https://github.com/yupthatpandadk/NexDrive/actions/workflows/build-play.yml),
   run the workflow on `main` with only **publish_internal** enabled.
   Leave version_code blank to choose it automatically. Confirm that the
   workflow succeeded and that the release appears in the internal track.
   Google may still require review or delay availability.

## Everyday use

Relevant pushes to main automatically initiate internal builds once the
credential is configured. The workflow verifies source, tests, lint, version,
package, native alignment and upload signature before publishing. It checks
the current Play versions and uses a higher version code; it stops rather than
overwriting an unfinished internal release or reusing an existing version.

For one push, add `[skip-internal]` to the commit message. To disable all
automatic internal publishing, create the Actions repository variable
`NEXDRIVE_AUTO_INTERNAL` with the value `false`. Set it back to `true`
or delete the variable to re-enable publishing.

## Closed/open/production releases

Continue to review the actual changes with the app owner and prepare
`docs/play-releases/<versionCode>.md` before using the manual signed/unsigned
AAB options. Choose a version code greater than the internal builds already
uploaded. Upload and submit the approved release manually. Internal build
notes explicitly say that the final change list and public release are
approved separately.

Do not run a manual Play Console release edit simultaneously with the
automatic publisher. Play review, managed publishing, account restrictions
and tester eligibility remain controlled by Google. Check Play Console
if an API response reports an error, and do not retry an uncertain release
commit without verifying its status.
