# NexDrive privacy policy

Last updated: 25 December 2026

NexDrive is an Android navigation app for phones, car head units and Android Auto. It is developed by the NexDrive developer (GitHub: yupthatpandadk). For privacy questions and requests, email [yupthatpanda@gmail.com](mailto:yupthatpanda@gmail.com). This policy applies to the Google Play and GitHub editions.

## Summary

- No NexDrive account or sign-in is required. NexDrive has no advertising.
- The developer does not operate a server storing your location, searches or trips in the current release.
- Saved and recent places, navigation history, parking location, trip logs, imported GPX tracks, settings and map-provider keys are normally stored on your device.
- Online navigation sends data to third-party services. Mapbox also includes telemetry, described below. Offline navigation uses downloaded data where available.

## Information used and why

NexDrive uses your precise location, motion and heading (from the phone or supported Android Auto vehicle GPS) to show your position, calculate and follow routes, provide warnings and find nearby places. It uses addresses and searches to find destinations, and may use your chosen vehicle information to plan suitable routes and charging stops. During active route guidance the app can continue using location when the phone screen is off; a foreground-service notification accompanies this use. The Play edition limits phone interaction while Android Auto is connected. The app requests location access and explains its purpose before the Play edition's permission prompt. You can deny or revoke location in Android settings; navigation will be limited.

Saved places, home and work locations, recent searches, trips, GPX tracks, parking location and preferences are stored locally. Map downloads, operational logs, crash reports, diagnostic information and service caches may also be stored locally. These are used for navigation, functionality and troubleshooting, not advertising.

## Online services and recipients

When online features are used, NexDrive sends information necessary to provide them, such as a position or map area, search terms, route origin and destination, selected vehicle constraints and required map-service credentials. Providers also receive network metadata such as an IP address. Their own privacy terms govern their processing and retention.

- **Mapbox** — map rendering, search and routes ([privacy policy](https://www.mapbox.com/legal/privacy)). Its Maps SDK may send de-identified location and usage telemetry to Mapbox by default. You may opt out using the attribution/information control on the map.
- **TomTom** — optional routes, traffic and search ([privacy notice](https://www.tomtom.com/privacy/)).
- **OpenStreetMap-related services** — Nominatim, Photon and Overpass instances provide addresses, places and road data. OpenStreetMap Foundation information: [privacy policy](https://osmfoundation.org/wiki/Privacy_Policy).
- **Open-Meteo, RainViewer and Met Office** — local weather and radar information.
- **Postcodes.io** — UK postcode lookups; **GeoNames** — offline place-name downloads.
- **Open Charge Map and official fuel-price/traffic services** — charging stations, fuel prices and traffic incidents. Nearby lookups can include your location or route area; some services provide a general public data file without location.
- **GitHub and map-pack hosts** — app/source information, release notes and country-map downloads. The GitHub edition may use GitHub for its own updates; the Play edition does not install updates outside Google Play.
- **Google services** — the selected Android speech-recognition service may process voice queries; selected shared map links or place logos may be retrieved from Google, and Google Play handles app distribution and signing.
- Other public map and route-data endpoints used by optional features receive the minimum request information needed for their response.

Online requests use encrypted HTTPS connections; the exception is an on-device loopback map server for offline maps, which is not an internet transfer.

## Optional features and sharing

- **Voice search:** if you use the microphone, Android speech recognition converts your speech to search text. The recognition service may process audio online under its own policy. NexDrive receives the text and does not store raw audio.
- **Send to car:** paired devices send destinations, stops and route information through ntfy.sh using encrypted messages and a pairing code. The relay can see network metadata and stores messages temporarily (the app uses a 12-hour retrieval window). Keep your pairing code private.
- **Battery and fuel level:** with your permission, NexDrive reads the level your car shares over Android Auto to work out when you need to charge and to add charging stops. The level stays on-device. Finding chargers sends points along your route to charger-data providers. Not every car shares its level.
- **Media information:** optional notification access in the Play edition permits reading active media-session information, including song title, artist, artwork and playing app. This stays on-device; the listener does not read other notification contents. Disable the permission in Android settings.
- **ETA, places, GPX and backups:** when you export or share data, the chosen destination app or storage provider receives it. When automatic backup is enabled, NexDrive writes to the folder you choose; it may be managed by a third-party cloud service. Review exports before sharing them.
- **Feedback:** reporting is optional. Diagnostics may contain device/version details, country, downloaded areas, app settings, errors, crash information, and information you type. In the Play edition, you may copy and review the report, and send it separately using your own email app. Opening support mail does not upload the report. The GitHub edition can open a prefilled issue URL, which transmits the included data to GitHub when opened. Remove sensitive details before sharing. Support correspondence is used to respond and troubleshoot.
- **Purchases:** the current build has no active NexDrive subscription/key-server feature. If enabled in a future release, Google Play would process purchases; the policy and Data safety declarations will be updated before activation.

## Retention and deletion

Automatically recorded local recent places, trips, route-resume information and last known position expire after 90 days and are cleaned up on startup and during use; old records without a reliable date are removed. You can delete recorded history in Settings > About & backup > Privacy and data in the Play edition. Explicitly saved places, GPX tracks, downloaded maps and backups are kept until you delete them. Clear app storage in Android settings or uninstall NexDrive to remove local app data. You may delete external backups and GPX exports at their chosen storage destination; uninstalling does not remove copies stored outside app storage. Third-party online services set their own retention and deletion policies. Contact yupthatpanda@gmail.com about deleting data you have sent to NexDrive support; support correspondence is retained only as needed for the request, troubleshooting and applicable obligations. No NexDrive account needs deletion.

## Security and choices

NexDrive uses Android app-private storage for local records and HTTPS for online requests. Android permission controls let you revoke location, microphone and notification access. Mapbox telemetry can be disabled through the map attribution control. You may choose offline features, avoid sharing or exporting data, and stop navigation to end its active location service (or disconnect Android Auto).

## Children

NexDrive is intended for drivers and is not directed at children under 13.

## Contact and changes

For privacy questions, requests or support, contact [yupthatpanda@gmail.com](mailto:yupthatpanda@gmail.com). Changes will be published here with a revised date.
