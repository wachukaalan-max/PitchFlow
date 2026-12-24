# Signal — Investor Pipeline & Fundraising Analytics for Android (12+)

A native Android multi-project investor CRM and fundraising analytics app built for solo founders and small founding teams to discover investors, send outreach via Gmail, track replies, schedule Google Meet calls on Google Calendar, and monitor customizable stage-by-stage conversion rates.

## User Review & Critical Decisions

> [!IMPORTANT]
> Cloud SQL for PostgreSQL (`us-west1`) and Google sign-in authentication are already provisioned for this app. Before connecting live Gmail, Google Calendar, Google Meet, and deep-reasoning AI memo analysis during build execution, I will prompt you once for Workspace API permissions and once to confirm your API key selection for the deep-reasoning model.

- **Confirmed Decision — Operator & Team**: Built for a solo founder or small founding team managing one or more fundraising projects (e.g., Pre-Seed, Seed, Bridge).
- **Confirmed Decision — Visual Mood**: Crisp light institutional dashboard — white and cool-neutral surfaces, hairline dividers, disciplined accent color, tabular numerals.
- **Platform**: Native Android, Android 12 (API 31) and up. *Assumption:* the app replaces the React web client; the backend and database stay.
- **Decision Needed — Gmail Reply Sync**: `gmail.readonly` is a restricted scope. Public release needs Google verification, and storing or sending that data through our server also needs a recurring security assessment. This plan keeps mail content on the device and sends the server only reply time and a manually chosen sentiment. Confirm this with Google before launch. AI reply classification is deferred because it would send mail text to the server.
- **Confirmed Decision — Pipeline Structure**: Customizable funnel stages per project. Each raise starts from a clean editable template and allows founders to add, rename, reorder, or archive stages with automatic conversion recalculation.
- **Confirmed Decision — Hero Metrics**: Stage conversion rates, reply rate, and meeting velocity anchored at the top of every project dashboard, backed by real-time stage-transition logs.
- **Confirmed Decision — v1 Integrations & AI**: Real Gmail outreach and reply sync, Google Calendar + Google Meet booking, live Google Search investor discovery, AI memo drafting and deep diligence advisor, live voice pitch coach, and spoken morning briefings.
- **Scoped Out for v1**: Investor map views, route planning, tablet-specific dashboards, iOS.

## 1. Overview & Core Concept

- **What It Does**: Signal gives founders a project-scoped command center where every fundraising round tracks its own investor target list, customizable funnel stages, outreach threads, scheduled meetings, stage transition events, and live conversion analytics.
- **Target Audience**: Solo founders and small founding teams running structured investor outreach without juggling disconnected spreadsheets, email threads, and calendar invites.
- **Key Value**: Connects real outreach actions (sending an email, receiving a reply, booking a Meet call, advancing a stage) directly to real-time funnel metrics—so founders immediately see where investors drop off, which messaging earns replies, and how quickly meetings convert into term sheets.

## 2. User Experience & Visual Design

### Key User Flows

1. **Sign In & Project Switcher**: Founders sign in with Google through Android Credential Manager; Gmail and Calendar access is requested only when first needed (no fake pre-loaded Workspace emails or meetings when signed out). Once inside, they create or select a fundraising project (name, target amount, round type, thesis summary) and customize its pipeline stages.
2. **Real-Time Analytics Dashboard**: Opening a project immediately surfaces the three primary metrics—Overall Stage Conversion, Reply Rate, and Meeting Velocity—above a stage-by-stage funnel chart, drop-off delta breakdown, time-in-stage table, weekly outreach momentum trend, and live recent activity feed derived from database stage events.
3. **Live Investor Discovery**: Founders search for relevant investors by thesis, check size, stage, and geography using live Google Search grounding. Every match displays cited web sources, key focus areas, and a one-click **Add to Project** action that inserts the investor into the project's first pipeline stage (with duplicate detection).
4. **Investor Pipeline & Customizable Stages**: Toggle between a compact sortable list (search and filter by stage/status/owner) and a swipeable one-stage-per-page board. Swiping or long-pressing to move an investor writes an immutable stage-transition event that updates conversion percentages and velocity metrics instantly. A bottom-sheet **Stage Manager** lets founders create, rename, reorder, or remove stages per project.
5. **Gmail Outreach & Reply Tracking**: Select any investor to open the conversation screen. Draft personalized cold emails or follow-ups in seconds (fast AI draft tailored to the project memo and investor thesis), preview and explicitly confirm before sending via **Gmail**, and sync thread replies directly from Gmail into the investor timeline. Replies automatically log response timestamps, update the project's reply rate, and let founders tag reply sentiment (Positive, Question, Pass, Out of Office).
6. **Google Calendar & Google Meet Scheduling**: Book intro calls or partner pitches straight from an investor record. Pick date/time, duration, and attendees, preview the invite, and confirm to create a real **Google Calendar** event with an auto-generated **Google Meet** link—automatically logging the meeting, advancing velocity tracking, and surfacing upcoming calls in the project Schedule tab.
7. **AI Memo Advisor, Deep Diligence Chat & Voice Coach**:
   - **Diligence & Memo Studio**: Draft/refine the project investment memo and run a multi-turn advisor chat using deep reasoning for tough investor objections, valuation framing, and deck Q&A.
   - **Spoken Briefings**: Generate a concise, single-speaker audio briefing summarizing today's replies, stalled deals, and upcoming meetings (played on the phone with lock-screen controls).
   - **Live Voice Pitch Coach**: Start a real-time, two-way voice practice session where founders pitch their project and handle live partner-style follow-up questions with low-latency audio feedback.

### Visual Identity & Theme

- **Aesthetic Direction**: Crisp light institutional financial workspace — calm, authoritative, high-signal, zero visual noise.
- **Color Palette & Mood** (Material theme tokens, 60-30-10 discipline):
  - *60% Canvas*: Pure white (`#FFFFFF`) main workspace with soft cool-gray structural rails (`#F8FAFC`).
  - *30% Structure*: Hairline borders (`#E2E8F0`), slate body ink (`#0F172A` / `#334155`), and muted metadata (`#64748B`).
  - *10% Accent*: Deep institutional indigo-cobalt (`#1E40AF` hover `#1D4ED8`) strictly for primary actions, active tabs, and funnel highlights.
  - *Semantic Data States* (always paired with text labels, never color alone): Emerald (`#16A34A`) for advancing/positive reply, Amber (`#D97706`) for awaiting reply/stalled SLA, Crimson (`#DC2626`) for passed/overdue.
- **Typography & Hierarchy**:
  - *Display & Navigation*: `Plus Jakarta Sans` (SemiBold 600 / Bold 700) for sharp headers, navigation, and KPI callouts with balanced line wrapping.
  - *Body & Controls*: `DM Sans` (Regular 400 / Medium 500) for crisp scannability across tables, forms, and outreach threads.
  - *Metrics, Dates & Tables*: `IBM Plex Mono` with strict `tabular-nums` on every count, conversion rate, check size, and duration so columns align vertically.
- **Component Styling & Layout**:
  - Bottom navigation with 5 destinations: Overview, Pipeline, Discover, Schedule, Coach. Outreach opens from an investor; the project switcher sits in the top app bar.
  - Jetpack Compose with Material 3, using the palette above rather than dynamic wallpaper color.
  - Edge-to-edge layout, predictive back, 48dp touch targets, TalkBack labels, and font scaling up to 200%.
  - Flat, single-elevation cards bounded by subtle 1px hairline borders—no nested card-inside-card boxes, no thick left accent bars, and no decorative pulsing dots.
  - Metadata rendered as clean unboxed text separated by `·` rather than pill-badge clusters.
  - Every data view ships with populated, loading skeleton, empty-state action, and inline error/retry states.
- **Interactive Feedback & Motion**: Micro-interactions settle within 150–200ms using `transform`/`opacity` only. Every mutating external Workspace action (sending Gmail, creating Calendar events, updating/deleting invites) requires an explicit in-app confirmation modal before firing.

### Added Features

**v1 (launch)**

1. **Follow-up reminders**: Flags investors with no reply after a set number of days and drafts a follow-up. Nothing sends without confirmation.
2. **Today screen**: Due follow-ups, upcoming calls and stalled deals in one list, shown first on launch.
3. **Raise tracker**: Soft-circled, committed and wired amounts against the target.
4. **Offline mode**: Read the pipeline and add notes without signal. Sends and invites stay disabled offline.
5. **Notifications**: Meeting reminders and follow-ups due, each category switchable.
6. **App lock**: Optional biometric or screen-lock unlock.
7. **CSV import and export**: Bring in an existing spreadsheet, with duplicate detection.
8. **Outreach safeguards**: Daily send limit, do-not-contact list and an opt-out line in templates.

Later releases are listed in the Roadmap (section 6).

## 3. Key Product Decisions & Trade-Offs

- **Relational Event-Sourced Metrics (Cloud SQL for PostgreSQL)**
  - *Chosen Approach*: Store projects, customizable stages, investors, messages, meetings, and immutable `stage_events` in Cloud SQL PostgreSQL with server-side aggregation queries for stage conversion, reply rate, and meeting velocity.
  - *Why*: Conversion percentages stay mathematically accurate even when founders rename or reorder stages, because rates are derived from timestamped stage entries rather than brittle snapshots.
  - *Alternatives Considered*: Storing counts directly on investor records would lose drop-off history and break historical velocity charts when stages change.
- **On-Device Workspace Access + Server-Verified Firebase Auth**
  - *Chosen Approach*: Google's `AuthorizationClient` supplies Gmail and Calendar tokens on the device; the app does not persist them itself. Backend calls carry Firebase ID tokens and App Check (Play Integrity).
  - *Why*: The server never holds mailbox credentials.
  - *Trade-off*: Reply sync runs on the phone through WorkManager, so it is periodic and can be delayed by battery limits. Pull to refresh syncs immediately.
- **Tiered Gemini Model Routing**
  - *Chosen Approach*: Route each AI workflow to its ideal model server-side: fast outreach drafts (`gemini-3.5-flash-lite`), live investor search with cited URLs and general chat (`gemini-helium` + `google_search`), deep diligence/memo analysis (`gemini-4-carbon` with `thinking_level: "high"`), spoken daily briefings (`gemini-3.8-flash-lite-tts`), and live two-way pitch practice (`gemini-4-live` over WebSocket).
  - *Why*: Founders get near-instant drafting for high-volume emails, grounded web citations for investor discovery, deep reasoning only when tackling high-stakes diligence, and natural low-latency voice coaching.
- **Explicit Confirmation Gate for External Actions**
  - *Chosen Approach*: Present a clear review modal displaying recipient, subject, body (or Calendar time, attendees, and Meet generation) with **Confirm** / **Cancel** buttons before any Gmail send or Calendar event mutation.
  - *Why*: Prevents accidental emails or calendar invites to real investors during outreach sprints.

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture

```text
Android app (Kotlin, Compose)
  ├─ Room cache + mail content ── WorkManager sync
  ├─ Gmail / Calendar APIs (on-device token)
  └─ HTTPS + WebSocket (ID token + App Check)
        │
  Express server ── Gemini (drafts, search, memo, TTS, live voice)
        │
  Cloud SQL for PostgreSQL (Drizzle, us-west1)
```

### Android Build Targets

- `minSdk 31`, `targetSdk 36` (Google Play's requirement for new apps since August 31, 2026), `compileSdk` 36 or newer.
- Kotlin, Compose, MVVM, Hilt, Retrofit/OkHttp, Room, DataStore, WorkManager.
- `POST_NOTIFICATIONS` is requested on Android 13+. `RECORD_AUDIO` is requested only when voice practice starts.
- A live pitch that continues with the screen off uses a microphone foreground service, started while the app is visible.
- Reminders use inexact scheduling, so no exact-alarm permission is needed.

### Data Model & State

- **Users**: Linked by verified Firebase `uid` (atomic upsert on login) owning all personal/team projects.
- **Projects**: Name, round stage, target raise amount, currency, thesis summary, investment memo content, and timestamps.
- **Pipeline Stages**: Per-project ordered list (`position`), label, stage kind (`open`, `won`, `lost`), and color accent token. Editable without losing investor references.
- **Investors**: Scoped to a project with firm name, contact name, email, role, website/source URL, check size range, thesis notes, current stage reference, last contacted timestamp, reply timestamp, reply sentiment, and owner.
- **Stage Events**: Immutable append-only log (`investor_id`, `project_id`, `from_stage_id`, `to_stage_id`, `occurred_at`) powering accurate stage-by-stage conversion rates, funnel retention, and median days-in-stage velocity.
- **Messages**: Server stores `investor_id`, Gmail thread and message IDs, `direction`, `sentiment` and `sent_at`. Subjects and snippets stay in the on-device database.
- **Meetings**: Scheduled investor calls (`investor_id`, `project_id`, `calendar_event_id`, `meet_url`, `title`, `start_at`, `end_at`, `attendees`, `status`, `notes`).
- **Commitments**: `investor_id`, `amount`, `status` (soft, committed, wired), `updated_at`.
- **Do-Not-Contact**: `project_id`, `email`, `added_at`.
- **Advisor Threads & Messages**: Persistent multi-turn diligence chat history scoped per project and model mode (`fast`, `general`, `deep`).

### Interactive Component & State Mapping

- **Project Switcher & Creator Sheet**: Validates name/target raise, creates project + default editable stage set in Cloud SQL, and refreshes active project state + analytics immediately.
- **Analytics Dashboard**: Fetches real-time aggregated KPIs (`overallConversionRate`, `replyRate`, `meetingVelocityPerWeek`, `avgResponseHours`, per-stage funnel counts, conversion-from-previous %, median days in stage, weekly activity series) and updates immediately after any stage move, email send, reply sync, or meeting booking.
- **Stage Manager Sheet**: Reorders, renames, adds, or archives stages (safely preventing deletion of stages containing active investors until reassigned) and triggers analytics recomputation.
- **Investor Discovery View**: Calls server-side Search-grounded endpoint, displays cited sources that open in Custom Tabs, highlights already-tracked firms, and inserts selected investors into the project's entry stage with optimistic snackbar feedback.
- **Outreach Composer & Thread Sync**: Generates fast personalized drafts from project memo + investor context, gates Gmail send behind explicit confirmation modal, syncs inbound replies via Gmail API using matching investor email/thread ID, lets the founder tag sentiment, and recalculates Reply Rate.
- **Meeting Scheduler**: Validates start/end times and attendee emails, gates Calendar creation (with `conferenceData` Google Meet link) behind explicit confirmation modal, writes meeting row to Cloud SQL, and updates Meeting Velocity.
- **AI Memo Studio, TTS Briefing & Live Pitch Coach**: Supports streaming multi-turn chat with switchable reasoning depth (`gemini-3.5-flash-lite` / `gemini-helium` / `gemini-4-carbon`), one-click spoken daily briefing playing returned unary WAV directly, and WebSocket-bridged 16kHz-in / 24kHz-out audio session for live voice pitch practice with clean start/stop controls and live transcript panel.

### Key Sequences & Integrations

- **Minimum Workspace Permissions**: `gmail.send`, `gmail.readonly`, `calendar.events`. The Meet link is created through the Calendar event, so no separate Meet scope is planned.
- **Analytics Refresh Strategy**: Server computes conversion metrics via SQL aggregation over `stage_events`, `messages`, and `meetings` whenever a project view loads or a mutation completes—zero polling loops and instant post-action consistency.
- **Error Handling**: Two-layer sanitized DB error responses, inline retry/re-auth prompts on expired Google Workspace tokens (`401`), and explicit upstream API error messages for Gemini/Search/Voice calls without silent mock fallbacks.

## 5. Delivery Plan & Release Checks

1. **Foundation**: Sign-in, projects, stages, pipeline, offline cache.
2. **Outreach**: Gmail send and reply sync, follow-ups, safeguards.
3. **Scheduling & Analytics**: Calendar/Meet, dashboard, Today screen, raise tracker.
4. **AI**: Discovery, memo advisor, briefing, voice coach.
5. **Release**: Testing on API 31 and 36 (plus the newest Android), accessibility pass, closed test, store listing.

**Before public release**

- Start Google OAuth verification early; it can hold up launch. While the OAuth app is in Testing mode, access is limited to listed test users and expires periodically.
- Publish a privacy policy and complete the Play Data safety form.
- Provide in-app and web account deletion.
- Let users report offensive or wrong AI output from inside the app.
- Confirm the Gemini model IDs in this plan against the current API list.

**Done when**: a founder can add an investor, send a confirmed email, see the reply, book a Meet call and watch the metrics update, all on an Android 12 phone.

## 6. Roadmap After Launch

### v1.1: Faster Capture
- Home screen widget and app shortcuts
- Share a web page or profile into the app to create an investor
- Business card scanning
- Voice notes turned into a summary and next step
- Email templates with reply rates

### v1.2: Better Follow-Through
- Multi-step follow-up sequences, with each send confirmed
- Warm intro tracking
- Meeting prep brief before each call
- Weekly progress report

### v1.3: Deal Closing
- Pitch deck and data room link tracking
- Term sheet comparison
- Diligence request checklist
- Investor update emails

### v2.0: Team Workspaces
- Shared projects with email invitations
- One pipeline synced across members, with conflict handling for offline edits
- Activity history showing who changed what
- Shared do-not-contact list and duplicate outreach warnings
- Data migration from single-owner projects; each member's mail stays private unless they choose to share it

### v2.1: Teams and Scale
- Roles and permissions
- Investor assignments and comments
- Tablet and foldable layouts
- AI reply tagging, only after the Gmail security assessment is complete
- Outlook email and calendar support
