# Time-to-Green (experimental, disabled by default)

This PR adds an advisory for supported traffic signals. It does NOT enable
live coverage in Denmark or claim approval by Google. OpenStreetMap provides
location only; no timing is inferred from OSM, historical cycle length, or speed.

## Provider integration gate

No real provider is currently contracted/verified, so regular builds have
an empty `TIME_TO_GREEN_FEED_URL`: no network request, location processing for
this feature, UI setting, or countdown occurs. After verifying an authorized
regional SPaT/MAP provider, the owner can build a controlled test variant with
`-PtimeToGreenFeedUrl=https://<approved-provider>/<regional-feed>`.
Use a small public read-only regional feed, not a credential embedded in the
APK. If authentication is required, use an authorized server-side adapter.
Do not enable on Play until provider coverage, accuracy, licensing, privacy
disclosure (including provider's receipt of IP/request metadata), and DHU
checks are complete. Never send the device's GPS, route, or account to this endpoint.

The normalized schema is `nexdrive-spat-v1`, with a `signals` array of
unique approach IDs (up to 512). Each signal requires:
`id`, `stopLineLat`, `stopLineLon` (centre of the vehicle stop line),
`approachHeading` (direction of travel toward stop line, degrees true),
`approachWidthM` (verified vehicle approach width), `phase` (RED / other),
`allMovementsSamePhase` (true ONLY if every possible vehicle lane and turn
on that approach has the same confirmed phase/timing),
`confirmed` (true ONLY if the controller guarantees the supplied timing
window, including adaptive control and priority), `observedEpochMs`,
`validUntilEpochMs`, `earliestGreenEpochMs`, `latestGreenEpochMs` (UTC millis).
The provider must supply complete, current records for nearby approaches,
including conflicting phases. Unknown or lane-specific data must not be
marked confirmed. No extrapolation across data outages.

In normal operation a user explicitly enables the feature on the phone
settings page, when available. It fetches only while actively navigating,
following, stopped, with current accurate real GPS; phone projection
restrictions remain intact. The UI shows one neutral, non-interactive,
estimated-time label in the existing speed-info area, not when next-speed
limit is displayed. The countdown disappears ≥5 seconds before the earliest
green, and hides on movement, uncertain/duplicate/missing signal data, stale
fix/feed, conflicting directions, or inaccurate positioning. No green light,
zero, start/go prompt, speed recommendation, sound, flashing, phone prompt
or cluster addition.

## Android Auto review checklist

References: https://developer.android.com/docs/quality-guidelines/car-app-quality
and https://developer.android.com/training/cars/apps/library/draw-maps
and https://developer.android.com/training/cars/testing/dhu .

- Existing host navigation template, lane/turn/ETA cards remain untouched.
- Advisory only in ample host-reported safe area on main car display. Omit
  compact, portrait, split-screen, crowded, covered, alert, custom trip
  position and large speed-size layouts.
- No extra interactive element or phone permission flow.
- Test day/night, wide/full/split/tall, host action strip visibility and
  map panning, arrive/cancel/reroute, phone projection, data loss/expiry,
  wrong approach, lane-specific phase, moving/stopped and actual signal
  sequence using a controlled test fixture on DHU (never in real traffic).
- Unit tests verify the policy, not physical signal accuracy or Google
  acceptance. DHU manual checks and a real licensed feed remain necessary
  before enabling the build flag in a release.
