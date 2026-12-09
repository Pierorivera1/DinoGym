# Open items

As of 2026-11-21. Remove an item when it is done or decided, and record decisions in [DECISIONS.md](DECISIONS.md).

## The owner will set up

- [x] Install Go (mise, 1.27.4, decision 37)
- [x] Install Terraform (mise, v1.17.2)
- [ ] Before 2027-03-18 the AWS free plan ends: either the AWS side is torn down by then (planned for 2027-02-01, decision 76) or the account is upgraded to a paid plan
- [x] Create a Firebase project: `DinoGym`, project ID `dinogym-3870b`. The Android app is added to it later, once the package name and signing key exist.
- [x] Create a Grafana Cloud account (free tier). Tokens are created later, when observability is wired up.
- [x] Back up the release signing key, `~/.config/dinogym/` (both files). Without it no update installs over the app ([RELEASE.md](RELEASE.md), decision 45). Done: a passphrase-encrypted archive in the owner's Google Drive (`dinogym-signing-key.tar.gz.gpg`, 2026-11-17); decrypted and compared byte for byte with both files on 2026-11-22
- [ ] So people other than the owner can sign in to 2.1.0: Google Cloud console › Google Auth Platform › Audience, publishing status **In production** (basic scopes only, so no Google review). Until then only listed test users can sign in; everyone can use the app offline

## Task 26: to do and to verify

- [x] The owner sends the Grafana Cloud stack's OTLP endpoint and instance ID (2026-11-21: `otlp-gateway-prod-us-east-6`, instance 1926627, set in `envs/staging`)
- [ ] The owner creates a Grafana Cloud access policy token (`metrics:write`, `logs:write`, `traces:write`) and stores it as `/dinogym-staging/grafana-token` and `/dinogym-prod/grafana-token` ([infra/README.md](../infra/README.md)). Both must exist before `grafana` is set in `envs/staging` and `envs/prod`, or the Lambdas fail at cold start (decision 118)
- [x] Pull request 1 (decision 118): the API and the reminder function export to Grafana Cloud (#51); staging turned on (#53)
- [x] On staging with `grafana` set (2026-11-21): traces (with DynamoDB spans), metrics (`http_server_request_duration_seconds_*`) and logs (`sync pull` at DEBUG) from `dinogym-api` show in Grafana Cloud
- [x] Staging latency: with the flush before the response, `/health` took about 1.4 s against 0.33 s on prod; after decision 119 (#54) it is 0.33–0.44 s, like prod's (2026-11-21)
- [ ] Reminder function traces show in Grafana Cloud after a reminder fires on staging
- [x] Prod: `grafana` set in `envs/prod` (#55); the owner's sign-in on prod shows in Grafana Cloud as `POST /auth/google` and `GET /sync/pull` with `deployment.environment.name=prod` (2026-11-21)
- [x] Pull request 2: dashboards and alerts in Terraform with the Grafana provider (decision 121). Service account `github-actions` (Editor, token expires 2027-02-01), folders `dinogym-staging` and `dinogym-prod` with Edit for it, and the environment secrets `GRAFANA_TOKEN` and `ALERT_EMAIL` set (2026-11-21)
- [x] Deployed (#59, 2026-11-22): both dashboards exist; prod's three rules are evaluated by Grafana with health `ok`, staging's are paused
- [x] The owner opens both dashboards and sees data in the request, latency and logs panels (2026-11-22)
- [x] Prove an alert email arrives: **Test** on `dinogym-prod-email` reached the owner's inbox (2026-11-22)
- [ ] Prod's alerts cannot see a Lambda that fails before telemetry starts (a missing SSM parameter, a crash at cold start) or one that times out: neither sends spans. A CloudWatch alarm on the Lambda `Errors` metric would; not added (decision 121)
- [ ] Sync refusals (decision 126) are checked with JVM tests only: try a refused row against the AWS Emulator or staging, and see a non-fatal in Crashlytics. A single row over the size limit (`413` alone) still stops every push; not handled
- [ ] The API's `http_server_request_duration_seconds` is now read by nothing in our dashboards (decision 121). Drop it with a view, or keep it for Grafana's own Application Observability pages
- [ ] Before 2027-02-01: the Grafana token expires; make a new one or stop deploying Grafana changes
- [x] Pull request 3: Crashlytics in the app (decision 120)
- [x] On a phone, debug build: force a crash with `adb shell am crash io.github.pierorivera1.dinogym.debug`, open the app again, and see it in the Firebase console › Crashlytics for the `.debug` app ([android/README.md](../android/README.md)) (checked by the owner 2026-11-21: one crash, one user; Crashlytics needed no enabling in the console)
- [x] The same with the 2.1.0 release APK (decision 123) (`io.github.pierorivera1.dinogym`), which also proves the release workflow's API key reaches Crashlytics (checked by the owner 2026-11-22: one crash in the release app `DinoGym`)

## Task 25: to do and to verify

- [x] The owner reviews the dashboard mocks (approved 2026-11-20) (`WebHistory`, `WebProgress`, `WebWeight`, `WebPhone`, `WebSignIn`) before the web app is built (decisions 16 and 110)
- [x] Before building: add the dashboard's CloudFront origins (staging and prod) and `http://localhost`, `http://localhost:5173` as authorized JavaScript origins on the Web OAuth client (added 2026-11-20; Google accepted the `*.cloudfront.net` origins)
- [x] Decide how the browser keeps the session: in memory only (decision 111)
- [x] The owner signs in at `npm run dev` (web/dashboard/README.md) and sees the counts of workouts and weigh-ins: proves Google sign-in, `/auth/google` and the pull from a browser (2026-11-21: signed in against staging; 0 workouts and 0 weigh-ins, since staging has no synced data from the owner's phone)
- [x] Pull request 2: the views from the approved mocks (decision 112)
- [x] The owner reviews the views (2026-11-21, on the desktop with SEE AN EXAMPLE and `npm run dev`; changes in decisions 113–114)
- [x] Pull request 3: CloudFront behaviours for `/auth/*` and `/sync/*`, the dashboard's routes, the upload in `deploy.yml` (decision 116)
- [x] The owner approves the prod deploy in GitHub Actions (2026-11-21; staging and prod deployed and passed their smoke tests)
- [x] On staging and prod (`d1q286cdeyw8ks` and `d1ktti3qymlgmy`.cloudfront.net): sign in with Google, open SEE AN EXAMPLE, switch to Night and check Google's button has no white frame, and open a `/history/<day>` link directly. Proves Google accepts the `*.cloudfront.net` origin from a real deploy, the CSP lets Google Identity Services run, and `/auth/*` and `/sync/*` reach the API through CloudFront (checked by the owner 2026-11-21, after the fix in decision 117)
- [ ] Optional: sign in to a debug build on the phone so staging has real data, then look at it on the staging dashboard

## Task 24: to do and to verify

- [x] The owner reviews `Reminders.dc.html` before the REMINDERS section is built (approved 2026-11-19)
- [x] The owner installs the Google Cloud CLI (AUR `google-cloud-cli` 594.0.0, 2026-11-18)
- [x] Before the backend PR merges: the owner applies `infra/bootstrap` (new boundary and deploy-role permissions, decision 108) and `infra/google` ([infra/README.md](../infra/README.md)). The project number (854486518090) is already in `envs/staging` and `envs/prod`
- [x] The owner registers the Android app (`io.github.pierorivera1.dinogym` and `.debug`) in the Firebase project `dinogym-3870b`
- [x] Before the next release (set 2026-11-20): the owner adds the GitHub secret `DINOGYM_FIREBASE_API_KEY` (the `current_key` in `google-services.json`); the release workflow fails without it (decision 109)
- [ ] Optional: restrict the Firebase API key in Google Cloud › Credentials to the two Android apps (package and signing SHA-1) and the Firebase Installations and FCM Registration APIs. Afterwards, force a test crash again to check Crashlytics still reports (decision 120)
- [x] The Android part: REMINDERS in Settings, the four preferences, FCM token registration, notification channels and the messaging service (decision 109)
- [x] On staging with a debug build on a phone (checked by the owner 2026-11-20): turn Workout day on for a few minutes ahead; the schedule fires, the federation token exchange works and the notification shows. Then the weekly summary (Sundays 20:00), the time sheet, ALLOW NOTIFICATIONS and sign-out (DELETE)

## Task 23: to do and to verify

- [ ] On a phone: App Links verify (`adb shell pm get-app-links io.github.pierorivera1.dinogym.debug` shows `d1q286cdeyw8ks.cloudfront.net: verified`)
- [ ] On staging: open a link in a desktop and a phone browser (Night and Day, English and Spanish); `assetlinks.json` is served as JSON; a share is cached by CloudFront (`x-cache: Hit from cloudfront` on the second request)
- [ ] On a phone: SHARE ROUTINE signed in and signed out, the share sheet, opening a link from a chat app, OPEN IN DINOGYM on the web page with and without the app, pasting a link, importing offline, and that imported rows sync
- [x] The owner reviews `SharePage.dc.html`, `ShareFlow.dc.html` and `ImportShare.dc.html` (approved 2026-11-22, decision 122)
- [ ] Shares cannot be deleted yet (decision 97); add a "my links" list with delete if anyone asks

## Still to decide

- [x] The owner reviews the new-program sheet mock (`NewProgram.dc.html`, task 22): approved 2026-11-22 (decision 122)
- [x] The owner reviews the second mock batch (Programs, Exercises, Stats, Settings) and the body weight mock: approved 2026-11-22 (decision 122)
- [ ] Not drawn at all, so not covered by that approval: the Stats PROGRESS list (decision 47) and the licences screen (decision 46). Review them in the app

## To verify later

- [ ] First CI runs: the emulator image cache in `infra.yml` saves time; if not, remove it (decision 68)
- [ ] AWS provider 6.22.0 is pinned because of aws/aws-emulator#56 (decision 58). Move to the current provider once it is fixed
- [ ] Bump the pinned AWS Emulator version from time to time; security fixes only reach the latest release (decision 57)
- [ ] On staging: a full 500-row push finishes well inside the Lambda's 10 s timeout, and a 3,000-row first upload is not throttled (10 requests a second, decision 67). The emulator cannot show either (decisions 86–87)

- [ ] A second phone or a reinstall that signs in gets two copies of the seeded program, since every install seeds it with new ids (decision 90). Delete one by hand, or give seed rows fixed ids
- [ ] On a phone: Back handling in a workout, the notification permission prompt, the rest alarm and its sound with the screen off, the in-app rest-over vibration and sound in each ringer mode, the LOG SET and NEW BEST haptics, resume after the app is killed, the scroll picker. None of these can be checked on the laptop
- [ ] On a phone, for the Exercises screens: drag to reorder, keyboard and focus, and that edits reach the database
- [ ] On a phone, for task 22: `+ NEW` → a starter → it opens in the program editor, Back closes the sheet, the new program syncs. In Spanish, the compact cycle strip cuts `TREN SUPERIOR` to `TREN SUPE` (also on program cards); shorter routine names or a two-line cell would fix it
- [ ] Starter exercises without a fitting icon use the generic one (deadlifts, leg curls, calf raises, flies, extensions); draw icons for them (decision 92)
- [x] With the system font at 130%, long button labels are cut off (`EMPEZAR PULL` shows as `EMPEZAR`). Fixed by decision 127: button labels shrink to fit
- [ ] Still cut at a 150% system font on a 360dp phone (decision 127 left them): the bottom bar's `PROGRAMAS` and `EJERCICIOS` at the 8sp floor, the body weight chart legend (`objetivo`), and a done set row with the `▲ RÉCORD` tag breaks `reps` across lines. Also the Stats history weekday (`muted` on `surface2`, 4.21:1 at 11sp in Day) is under 4.5:1; fixing it means a new colour, not a token tweak
- [ ] On a phone at 130% and 200% system font, in landscape: the rest timer and the active exercise (scrolling with SKIP REST pinned), Home, the library, Stats and Weight. The JVM screenshots cover 130% and 150% portrait only
- [ ] On a phone, for tasks 7–11: drag to reorder in the cycle and routine editors, the exercise picker → exercise editor round trip, editing a past set, the theme switch, the kg keyboard on a weigh-in, Back closing sheets, TalkBack on the new screens
- [ ] When Night or Day is forced against the phone's dark mode, the window background shows the phone's mode for a moment at launch (decision 46)
- [ ] On a phone, for decision 129: Back from an untouched `+ NEW` exercise, program and routine removes it (and the deletion syncs); SHOW ONLY on a logged exercise asks first; Home's Last workout row opens the session and Back returns Home; Stats and the library filter keep their segment across tabs. A `NEW ROUTINE` step made from the program editor's sheet is in the cycle at once, so it is never removed this way

- [ ] The AWS free-tier terms for a new account (AWS changed them in 2025); [WISHLIST.md](WISHLIST.md) assumes the always-free allowances
- [ ] The r/bodyweightfitness Recommended Routine wiki against the mirror used in [research/exercise-selection.md](research/exercise-selection.md)


## State of the build

- Task 26: both Lambdas send traces, metrics and logs to Grafana Cloud, flushing after the response (decisions 118–119). Each environment has a Terraform-managed dashboard and three email alert rules on Grafana's span metrics, paused on staging (decision 121). The app reports crashes to Crashlytics (decision 120).
- Task 24: the backend stores device tokens (`PUT`/`DELETE /devices/{installationId}`) and each reminder preference as an EventBridge Scheduler schedule; a separate reminder Lambda reaches FCM through workload identity federation (decisions 104–108). The app registers its FCM token, has REMINDERS in Settings and shows the workout-day and weekly-summary notifications (decision 109). Checked on a phone against staging by the owner (2026-11-20).
- Task 23: the API publishes and serves shares (`POST /shares`, public `GET /shares/{id}`, decisions 96–97); CloudFront serves the page `/r/<id>`, its files and `assetlinks.json` from a private bucket and sends `/shares/*` to the API (decisions 98–101); the app shares from the routine and program editors and imports through task 22's installer (decisions 102–103). Checked with Go unit tests, the emulator (including requests to the distribution it serves), JVM tests and screenshots; the installer's new test runs in CI. Staging and prod serve the page, `assetlinks.json` and shares through CloudFront (`d1q286cdeyw8ks` and `d1ktti3qymlgmy`.cloudfront.net, 2026-11-18); publishing and importing are not yet tried on a phone.
- Task 22: `+ NEW` on the Programs tab opens a sheet with an empty program and four starter programs (Gym and Calisthenics, 5 and 4 days, decision 92). Starters, the first-run seed and later imports are installed by `ProgramInstaller`, which reuses library exercises by name and kind (decision 93). Checked with JVM tests and screenshots; the installer's instrumented tests run in CI.
- Task 21: the backend's `/sync/push` and `/sync/pull` work on the laptop and the emulator (decisions 86–87). The app tracks changes with SQLite triggers, pushes and pulls through WorkManager while signed in, uploads the whole history on the first sign-in, and shows the sync row in Settings › ACCOUNT (decisions 88–91). Checked with JVM tests and CI's instrumented tests; not yet tried on a phone against staging.
- Task 20: the backend verifies Google ID tokens and issues sessions (decisions 79–80). The app signs in from Settings › ACCOUNT through Credential Manager, keeps the session encrypted with a Keystore key, and refreshes it under the rules of decision 83 (decisions 81–84). Debug builds use staging, release builds prod. Nothing else in the app needs an account.
- Task 19: the bootstrap is applied on real AWS (us-east-1) as the IAM user `piero-admin-dinogym`, its state is in the bucket, and the `staging` and `prod` GitHub environments and variables are set. Staging is deployed by `deploy.yml` and answers `/health`; prod deploys after the owner approves the run (decisions 74–78). The AWS side is torn down on 2027-02-01 (decision 76).
- Task 18: pull requests run the emulator checks (`infra/emulator/check.sh`); `deploy.yml` deploys staging, then prod after approval, through OIDC (decisions 68–73). `infra/bootstrap` holds the state bucket, the OIDC provider, the deploy roles, the permissions boundaries and the budget. The deploy jobs are skipped until `DEPLOY_ENABLED` is set in task 19, so neither workflow has reached AWS yet.
- Task 17: Terraform in `infra/` describes the backend for staging and prod: the table, the Go Lambda and the HTTP API (decisions 66–67; the SSM parameters were taken out in decision 69). It applies, plans clean and destroys on the emulator. Nothing exists on real AWS yet: the state bucket and the first apply are task 19, the deploy pipeline task 18.
- Task 16: the Go API (`backend/`) runs as one binary on the laptop and on Lambda, with OpenTelemetry (decisions 63–64). Its DynamoDB store applies the sync rules and is tested on the emulator, as are SQS, S3 and Scheduler (decision 65).
- Task 15: the API contract is `api/openapi.yaml`. It generates the Kotlin client (`android/api-client`) and the Go server interfaces (`backend/internal/api`); see decisions 60–62. Token formats for `/auth/*` are in decisions 79–80.
- Task 14: the AWS Emulator 1.0.491 runs in Docker; DynamoDB, SQS, S3, Scheduler and Terraform (provider 6.22.0) work on it; the Go Lambda cannot run on it ([WORKFLOW.md](WORKFLOW.md)).
- Task 12 decided the cloud items: sync (51), DynamoDB model (52), region (53), secrets (54), FCM auth (55). Ordering of concurrent pushes and the sync index lag were settled in task 21 (decision 86).
- Part 1 (tasks 1–10) and Part 2 (task 11) are done; progress is tracked in [TASKS.md](TASKS.md). The first release is tagged from `main` as described in [RELEASE.md](RELEASE.md). `docs/design/references/` (third-party art) is git-ignored and stays local.
