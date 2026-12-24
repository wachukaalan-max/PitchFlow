# Signal --- Android Fundraising Intelligence Workspace

## Enhanced Product & Implementation Specification

**Platform:** Native Android\
**Minimum OS:** Android 12 (API 31)\
**Target SDK:** Android 16 (API 36)\
**Primary users:** Solo founders and small founding teams\
**Backend:** Existing Cloud SQL for PostgreSQL in `us-west1`, existing
authenticated API and Google integrations

------------------------------------------------------------------------

## 1. Executive product decision

Build Signal as a native Android application while preserving the
existing product's core: project-scoped investor CRM, customizable
fundraising funnels, event-sourced analytics, investor discovery, Gmail
outreach, Calendar/Meet scheduling, memo diligence and voice pitch
coaching.

The Android app should be a first-class mobile client, not merely a web
page wrapped in a WebView. Use Kotlin and Jetpack Compose for the UI, a
repository-based architecture, Room for a local cache, WorkManager for
reliable deferred synchronization, and the existing backend as the
source of truth.

The Android app must support Android 12 and later. Set `minSdk = 31`.
For a Google Play release made on or after 31 August 2026, target API 36
or higher. Keep target SDK current as Google Play requirements evolve.

## 2. Product principles to preserve

-   Multi-project fundraising workspace: Pre-Seed, Seed, Bridge and
    other user-defined raises.
-   Per-project editable stages: add, rename, reorder and archive
    stages; protect active investor records from destructive stage
    deletion.
-   Event-sourced analytics: immutable stage transition history remains
    the source for conversion, funnel retention and time-in-stage
    calculations.
-   Real integrations only: Gmail, Calendar, Meet and live investor
    search must never silently fall back to fabricated data.
-   Explicit confirmation before sending an email or creating, updating
    or deleting a real calendar event.
-   Clear loading, empty, offline, error and retry states throughout.
-   Crisp institutional light theme: white and cool-neutral surfaces,
    restrained indigo-cobalt actions, semantic status labels and tabular
    numeric typography.

## 3. Mobile navigation and information architecture

Use a compact bottom navigation for the five most frequent
destinations: 1. Overview 2. Pipeline 3. Discover 4. Schedule 5. More

The More destination contains Outreach, Memo & AI Coach, Reports,
Settings and Help. Keep the active project switcher in the top app bar
and retain the selected project across navigation.

On tablets and foldables, use an adaptive navigation rail or permanent
navigation drawer and a two-pane layout where useful. Investor lists
should open details in a secondary pane on wide screens and a
full-screen detail view on phones.

### Core screens

-   **Sign-in and onboarding:** Google sign-in, clear explanation of
    optional Workspace permissions, create/import first project, choose
    a stage template.
-   **Overview:** overall stage conversion, reply rate, meeting
    velocity, funnel, stage drop-off, median time in stage, weekly
    outreach momentum and recent activity.
-   **Pipeline:** searchable/sortable investor list, filters, stage
    board, investor detail, stage manager and bulk actions.
-   **Discover:** live investor search by thesis, stage, check size and
    geography; cited sources; duplicate detection; add-to-project
    action.
-   **Outreach:** Gmail-connected threads, AI draft composer, reply
    classification and explicit send confirmation.
-   **Schedule:** upcoming and past calls, event details, Meet links,
    attendee list, notes and rescheduling/cancellation confirmation.
-   **Memo & AI Coach:** memo editor, diligence chat, objection
    preparation, voice practice and spoken daily briefing.
-   **Reports:** funnel performance, source quality, outreach
    performance, project comparisons and export.
-   **Settings:** integrations, notification preferences, security, data
    export, account and team management.

## 4. Additions that materially improve the Android product

### P0 --- Required for a dependable mobile release

**A. Offline-first access and sync** - Cache projects, pipeline records,
stages, recent activity, meeting details and the last successful
analytics snapshot in Room. - Allow users to browse cached records and
prepare notes or draft outreach while offline. - Queue safe local edits
and synchronize through WorkManager when connectivity returns. - Show
sync state per item: Pending, Synced, Conflict or Failed. - Never queue
an email send or calendar mutation for silent background execution.
Require the user to review and confirm the external action when
online. - Use server revisions or updated-at/version fields for conflict
detection. Provide a clear conflict-resolution screen rather than
silently overwriting edits.

**B. Actionable Android notifications** - User-configurable
notifications for investor replies, upcoming meetings, overdue
follow-ups, stalled deals and completed discovery searches. -
Notification actions may open the relevant investor, thread or meeting
directly. - Use notification channels by category and respect Android
notification permission. - Do not put sensitive email bodies, investor
notes or financial details on the lock screen by default. - Provide
quiet hours, per-project controls and a global pause option.

**C. Follow-up task manager** - Add a task to an investor with due date,
priority, owner, status and notes. - Create tasks from a reply or
meeting outcome. - Surface overdue and due-today follow-ups on
Overview. - Support snooze, complete and reschedule actions. - Keep task
history auditable and project-scoped.

**D. Investor relationship timeline** - Consolidate stage changes,
emails, replies, meetings, notes, tasks and diligence updates into a
chronological timeline. - Add private founder notes and meeting
outcomes. - Clearly distinguish manually entered notes from synchronized
external events.

**E. Secure mobile session** - Use Android Credential Manager for
supported Google sign-in flows. - Offer optional
biometric/device-credential app lock after sign-in. - Store only the
minimum necessary session material; protect sensitive local data using
Android Keystore-backed encryption. - Keep Google Workspace
authorization separate from app authentication and request
Gmail/Calendar scopes incrementally when the user first invokes those
features. - Never place API keys or privileged service credentials in
the APK.

### P1 --- High-value differentiators

**F. Home-screen widgets** - Compact widget: next meeting and overdue
follow-ups. - Project widget: target raise, active pipeline count and
reply rate. - Widgets show only user-authorized, non-sensitive summaries
and offer a tap-through to the app. Provide a setting to hide financial
figures.

**G. Android share-sheet capture** - Add an investor or firm from a
shared website URL, email address, article or contact card. - Parse
candidate details locally where possible, then ask the user to review
and confirm before saving. - Preserve the original source URL and
discovery timestamp. - Apply duplicate detection before creating a
record.

**H. Quick actions and deep links** - App shortcuts for Add Investor,
New Follow-up, Search Investors and Open Next Meeting. - Verified HTTPS
App Links for investor, project, meeting and outreach destinations. -
Notification and widget taps should route directly to the intended
screen, with authentication and project authorization checked first.

**I. Better meeting preparation** - Pre-call brief generated from the
investor thesis, prior emails, notes and project memo. - Meeting agenda
and question checklist. - Post-call outcome capture: Interested, Partner
Meeting, Diligence, Pass or custom result. - Optional reminder before
the meeting and follow-up task creation afterward. - Do not record calls
or capture microphone audio unless the user explicitly starts a clearly
indicated feature.

**J. Fundraising intelligence** - Investor fit score with explainable
factors: thesis alignment, stage, check-size fit, geography and evidence
freshness. - Track source confidence and last-verified date for investor
facts. - Compare outreach cohorts by source, investor segment, email
template and project stage. - Detect stale investor data and prompt
verification rather than presenting old facts as current. - Show sample
sizes alongside conversion percentages; warn when a cohort is too small
for meaningful conclusions.

**K. Export and portability** - Export selected project data to CSV. -
Generate a shareable PDF fundraising report with configurable inclusion
of investor names and sensitive fields. - Export should be
user-initiated, scoped to the selected project and protected by normal
authorization checks.

### P2 --- Optional expansion after core reliability

-   Small-team collaboration with role-based permissions, ownership
    assignment and activity audit.
-   CRM import from CSV with column mapping, preview, duplicate
    detection and rollback.
-   Investor update email drafting and quarterly portfolio-style
    progress summaries.
-   Multiple currencies with explicit exchange-rate source and
    timestamp; never silently convert historic amounts.
-   Calendar availability suggestions and meeting time-zone clarity.
-   App language, dynamic type, screen-reader semantics and
    high-contrast accessibility refinements.

Do not add a public investor map, route planner, social feed or broad
contact scraping to v1. These increase scope without strengthening the
core mobile workflow.

## 5. Android technical architecture

### Recommended stack

-   **Language/UI:** Kotlin + Jetpack Compose + Material 3.
-   **Architecture:** UI → ViewModel → use cases/repositories → local
    and remote data sources.
-   **Async/state:** Kotlin Coroutines and Flow.
-   **Local persistence:** Room for cached domain data and pending safe
    edits.
-   **Background sync:** WorkManager with network constraints,
    retry/backoff and unique work.
-   **Networking:** Retrofit or Ktor with typed API models, TLS and
    structured error handling.
-   **Dependency injection:** Hilt.
-   **Navigation:** Navigation Compose with verified deep-link routing.
-   **Authentication:** Credential Manager / supported Google sign-in,
    with backend token verification.
-   **Security:** Android Keystore-backed encryption for sensitive local
    material; no secrets embedded in the app.
-   **Push:** Firebase Cloud Messaging through a backend event
    dispatcher.
-   **Crash/performance:** privacy-conscious crash reporting and
    performance monitoring, with sensitive payloads redacted.

The existing PostgreSQL backend remains authoritative. Do not connect
the Android app directly to Cloud SQL. The app communicates with
authenticated backend APIs.

### Suggested module boundaries

-   `app`: application entry point, navigation and dependency graph.
-   `core:ui`: theme, reusable components and accessibility.
-   `core:network`: API client, auth interceptor and error mapping.
-   `core:database`: Room entities, DAOs and migrations.
-   `core:security`: encrypted local storage and app-lock policy.
-   `core:sync`: WorkManager jobs, retry and conflict handling.
-   `feature:auth`
-   `feature:projects`
-   `feature:overview`
-   `feature:pipeline`
-   `feature:discover`
-   `feature:outreach`
-   `feature:schedule`
-   `feature:tasks`
-   `feature:memo`
-   `feature:reports`
-   `feature:settings`

## 6. Backend and data-model extensions

Retain the current users, projects, stages, investors, stage events,
messages, meetings and advisor conversation entities.

Add or extend the following:

-   **Tasks:** `id`, `project_id`, `investor_id`, `owner_uid`, `title`,
    `due_at`, `priority`, `status`, `created_at`, `completed_at`.
-   **Investor notes:** `id`, `project_id`, `investor_id`, `author_uid`,
    `body`, `created_at`, `updated_at`.
-   **Meeting outcomes:** `meeting_id`, `outcome`, `notes`,
    `follow_up_task_id`.
-   **Sync metadata:** per-record version/revision, server update
    timestamp and deletion tombstone where needed.
-   **Notification preferences:** user/project/category preferences,
    quiet hours and delivery state.
-   **Push device registrations:** user ID, installation ID, FCM token
    hash/reference, platform and last-seen timestamp.
-   **Investor evidence:** source URL, claim/fact category, captured
    timestamp, last-verified timestamp and confidence/provenance
    metadata.
-   **Audit events:** actor, action, entity, timestamp and safe metadata
    for important mutations.

Use database transactions for stage transitions and associated event
creation. Preserve append-only stage history. Add idempotency keys for
retryable API mutations so network retries cannot create duplicate
tasks, meetings or stage events.

## 7. Integration and permission behavior

-   Request Google sign-in first; request Gmail and Calendar
    authorization only when a user selects the corresponding feature.
-   Explain the exact benefit before each permission prompt.
-   Keep Gmail send and Calendar event mutation behind an in-app
    review-and-confirm step.
-   Make reconnect and revoked-permission states visible, with a clear
    retry path.
-   Sync Gmail replies only within the authorized scope and avoid broad
    mailbox ingestion.
-   Use FCM for server-originated updates; do not poll continuously.
-   Use WorkManager for deferrable background synchronization. Do not
    rely on unrestricted background services.
-   Start microphone/voice sessions only from a visible user action,
    explain microphone use, show an active-session indicator and provide
    a reliable stop control.

## 8. Android 12--16 compatibility requirements

-   **Android 12 / API 31:** explicitly set `android:exported` on
    components with intent filters; specify PendingIntent mutability;
    handle approximate location if location is ever introduced; respect
    background foreground-service launch restrictions.
-   **Android 13 / API 33:** request `POST_NOTIFICATIONS` at a
    contextually appropriate moment; provide useful behavior when
    denied.
-   **Android 14 / API 34:** declare valid foreground-service types and
    their required permissions only for services genuinely needed;
    handle stricter background execution and media/microphone rules.
-   **Android 15 / API 35:** implement edge-to-edge layouts and
    system-bar insets; test large-screen and predictive-back behavior.
-   **Android 16 / API 36:** test current platform behavior and target
    API 36 for new Google Play submissions under the published 2026
    requirement.

Keep `minSdk = 31`; use runtime feature checks and graceful fallbacks
for APIs introduced after Android 12. Recheck Google Play target API
requirements before every release.

## 9. Privacy, security and data governance

-   Enforce user and project authorization on every backend endpoint;
    never rely on client-side project filtering.
-   Use least-privilege OAuth scopes and incremental authorization.
-   Encrypt network traffic with HTTPS/TLS and sensitive local data at
    rest.
-   Redact tokens, email bodies, investor notes, memo content and
    meeting details from logs and crash reports.
-   Provide disconnect controls for Gmail and Calendar and explain what
    local cached data is retained or cleared.
-   Provide account data export and account deletion workflows,
    including defined handling of backups and retention.
-   Apply rate limits and abuse controls to discovery and AI endpoints.
-   Validate AI-generated investor facts against cited sources; label
    model-generated assessments as analysis, not verified facts.
-   Require user review before AI-generated content is sent externally.
-   Avoid collecting location, contacts or microphone access unless a
    specific user-invoked feature requires it.

## 10. Analytics and product quality

Keep the existing primary metrics: - Overall stage conversion. - Reply
rate. - Meeting velocity. - Stage-by-stage conversion and drop-off. -
Median time in stage. - Weekly outreach momentum.

Add: - Follow-up completion rate. - Median time to first response. -
Meeting-to-next-stage conversion. - Investor source-to-meeting
conversion. - Cohort comparison by round, source and investor segment.

Every rate must expose its numerator, denominator and date range.
Exclude or separately label open, won and lost stage categories
according to a documented metric definition. Avoid misleading
percentages when sample sizes are small.

## 11. Testing and release gates

**Automated tests** - Unit tests for conversion calculations, stage
ordering, task due dates, conflict resolution and permission state. -
Repository tests for offline cache and remote synchronization. - API
contract tests for auth, idempotency and project isolation. - UI tests
for primary journeys and accessibility semantics. - Migration tests for
Room schema changes. - Integration tests with Gmail/Calendar test
accounts and mocked upstream failures.

**Device/API coverage** - Android 12 (API 31), Android 13 (API 33),
Android 14 (API 34), Android 15 (API 35) and Android 16 (API 36). -
Small phone, large phone, tablet and foldable layouts. - Light/dark
system modes, large font scale, screen reader and reduced motion. - Poor
connectivity, airplane mode, process death, token expiry, notification
denied, revoked OAuth access and backend outage.

**Release gates** 1. No fabricated investor, email, meeting or analytics
data in production. 2. No duplicate external sends or calendar events on
retries. 3. No cross-user or cross-project data leakage. 4. Offline
changes reconcile predictably. 5. Every external mutation has a
review/confirmation step. 6. Core screens remain useful with
notification permission denied. 7. No critical accessibility, crash or
security defects. 8. Privacy disclosures and Google Play Data safety
declarations match actual SDK and data behavior.

## 12. Delivery sequence

**Phase 1 --- Mobile foundation:** Kotlin/Compose shell, authentication,
project switcher, API integration, Room cache, adaptive navigation and
design system.

**Phase 2 --- Core fundraising CRM:** Overview, pipeline, investor
details, stage manager, event-sourced metrics, tasks and timeline.

**Phase 3 --- Google Workspace:** incremental OAuth, Gmail threads/reply
sync, confirmed sending, Calendar/Meet booking and notifications.

**Phase 4 --- Intelligence:** investor discovery with citations, memo
studio, diligence chat, meeting preparation and reports.

**Phase 5 --- Voice and polish:** live pitch coach, spoken briefing,
widgets, share-sheet capture, shortcuts, accessibility and performance
optimization.

**Phase 6 --- Release hardening:** Android 12--16 matrix, security
review, Play compliance, staged rollout and crash monitoring.

## 13. Acceptance criteria

The Android release is ready when a founder can: 1. Sign in and create
or switch between multiple fundraising projects. 2. View accurate
project analytics and understand each metric's denominator and date
range. 3. Add, discover, edit and advance investors without losing stage
history. 4. Work with cached pipeline data during network interruptions
and see sync status. 5. Draft, review and explicitly confirm a real
Gmail send. 6. Sync replies and classify sentiment without ingesting
unrelated mailbox content. 7. Schedule, review and confirm a real
Calendar/Meet event. 8. Create and complete investor follow-up tasks. 9.
Prepare for a meeting using a consolidated investor timeline and notes.
10. Use AI diligence and voice coaching with clear consent and visible
failure states. 11. Receive useful, privacy-conscious notifications when
permission is granted. 12. Export selected project information and
disconnect integrations.

------------------------------------------------------------------------

## 14. Final scope recommendation

Ship the P0 additions with the existing core. Prioritize offline-first
reliability, tasks, investor timeline, notification controls and secure
native authentication. These directly improve daily fundraising
execution.

Deliver widgets, share-sheet capture, investor fit intelligence and
richer reporting in the next release once the core mobile workflows are
stable. Defer team collaboration and other expansion features until
there is validated demand.

**Important implementation distinction:** this specification assumes the
existing backend and database are retained, but the client is rebuilt as
a native Android app. The original browser-only OAuth token handling
must not be copied literally into Android; implement native,
short-lived, least-privilege authorization and secure local handling
instead.
