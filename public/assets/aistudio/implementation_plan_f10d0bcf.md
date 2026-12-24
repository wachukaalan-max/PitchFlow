# Signal — Multi-Project Investor Pipeline & Fundraising Analytics

A multi-project investor CRM and real-time fundraising analytics workspace built for solo founders and small founding teams to discover investors, send outreach via Gmail, track replies, schedule Google Meet calls on Google Calendar, and monitor customizable stage-by-stage conversion rates.

## User Review & Critical Decisions

> [!IMPORTANT]
> Cloud SQL for PostgreSQL (`us-west1`) and Google sign-in authentication are already provisioned for this app. Before connecting live Gmail, Google Calendar, Google Meet, and deep-reasoning AI memo analysis during build execution, I will prompt you once for Workspace API permissions and once to confirm your API key selection for the deep-reasoning model.

- **Confirmed Decision — Operator & Team**: Built for a solo founder or small founding team managing one or more fundraising projects (e.g., Pre-Seed, Seed, Bridge).
- **Confirmed Decision — Visual Mood**: Crisp light institutional dashboard — high-clarity white and cool-neutral surfaces, single-elevation hairline dividers, disciplined accent color budget, and tabular numeric typography for financial/funnel precision.
- **Confirmed Decision — Pipeline Structure**: Customizable funnel stages per project. Each raise starts from a clean editable template and allows founders to add, rename, reorder, or archive stages with automatic conversion recalculation.
- **Confirmed Decision — Hero Metrics**: Stage conversion rates, reply rate, and meeting velocity anchored at the top of every project dashboard, backed by real-time stage-transition logs.
- **Confirmed Decision — v1 Integrations & AI**: Real Gmail outreach and reply sync, Google Calendar + Google Meet booking, live Google Search investor discovery, AI memo drafting and deep diligence advisor, live voice pitch coach, and spoken morning briefings.
- **Scoped Out for v1**: Interactive investor HQ map views and route planning were skipped based on your selection to keep the workspace focused on outreach velocity and analytics.

## 1. Overview & Core Concept

- **What It Does**: Signal gives founders a project-scoped command center where every fundraising round tracks its own investor target list, customizable funnel stages, outreach threads, scheduled meetings, stage transition events, and live conversion analytics.
- **Target Audience**: Solo founders and small founding teams running structured investor outreach without juggling disconnected spreadsheets, email threads, and calendar invites.
- **Key Value**: Connects real outreach actions (sending an email, receiving a reply, booking a Meet call, advancing a stage) directly to real-time funnel metrics—so founders immediately see where investors drop off, which messaging earns replies, and how quickly meetings convert into term sheets.

## 2. User Experience & Visual Design

### Key User Flows

1. **Sign In & Project Switcher**: Founders authenticate with Google via a clean institutional sign-in screen (no fake pre-loaded Workspace emails or meetings when signed out). Once inside, they create or select a fundraising project (name, target amount, round type, thesis summary) and customize its pipeline stages.
2. **Real-Time Analytics Dashboard**: Opening a project immediately surfaces the three primary metrics—Overall Stage Conversion, Reply Rate, and Meeting Velocity—above a stage-by-stage funnel chart, drop-off delta breakdown, time-in-stage table, weekly outreach momentum trend, and live recent activity feed derived from database stage events.
3. **Live Investor Discovery**: Founders search for relevant investors by thesis, check size, stage, and geography using live Google Search grounding. Every match displays cited web sources, key focus areas, and a one-click **Add to Project** action that inserts the investor into the project's first pipeline stage (with duplicate detection).
4. **Investor Pipeline & Customizable Stages**: Toggle between a high-density sortable data grid (compact rows, tabular numbers, inline stage transitions, search/filter by stage/status/owner) and a stage-column board view. Dragging or advancing an investor writes an immutable stage-transition event that updates conversion percentages and velocity metrics instantly. A slide-over **Stage Manager** lets founders create, rename, reorder, or remove stages per project.
5. **Gmail Outreach & Reply Tracking**: Select any investor to open the conversation drawer. Draft personalized cold emails or follow-ups in seconds (fast AI draft tailored to the project memo and investor thesis), preview and explicitly confirm before sending via **Gmail**, and sync thread replies directly from Gmail into the investor timeline. Replies automatically log response timestamps, update the project's reply rate, and let founders tag reply sentiment (Positive, Question, Pass, Out of Office).
6. **Google Calendar & Google Meet Scheduling**: Book intro calls or partner pitches straight from an investor record. Pick date/time, duration, and attendees, preview the invite, and confirm to create a real **Google Calendar** event with an auto-generated **Google Meet** link—automatically logging the meeting, advancing velocity tracking, and surfacing upcoming calls in the project Schedule tab.
7. **AI Memo Advisor, Deep Diligence Chat & Voice Coach**:
   - **Diligence & Memo Studio**: Draft/refine the project investment memo and run a multi-turn advisor chat using deep reasoning for tough investor objections, valuation framing, and deck Q&A.
   - **Spoken Briefings**: Generate a concise, single-speaker audio briefing summarizing today's replies, stalled deals, and upcoming meetings (played directly in the browser).
   - **Live Voice Pitch Coach**: Start a real-time, two-way voice practice session where founders pitch their project and handle live partner-style follow-up questions with low-latency audio feedback.

### Visual Identity & Theme

- **Aesthetic Direction**: Crisp light institutional financial workspace — calm, authoritative, high-signal, zero visual noise.
- **Color Palette & Mood** (Tailwind semantic tokens, 60-30-10 discipline):
  - *60% Canvas*: Pure white (`#FFFFFF`) main workspace with soft cool-gray structural rails (`#F8FAFC`).
  - *30% Structure*: Hairline borders (`#E2E8F0`), slate body ink (`#0F172A` / `#334155`), and muted metadata (`#64748B`).
  - *10% Accent*: Deep institutional indigo-cobalt (`#1E40AF` hover `#1D4ED8`) strictly for primary actions, active tabs, and funnel highlights.
  - *Semantic Data States* (always paired with text labels, never color alone): Emerald (`#16A34A`) for advancing/positive reply, Amber (`#D97706`) for awaiting reply/stalled SLA, Crimson (`#DC2626`) for passed/overdue.
- **Typography & Hierarchy**:
  - *Display & Navigation*: `Plus Jakarta Sans` (SemiBold 600 / Bold 700) for sharp headers, navigation, and KPI callouts with balanced line wrapping.
  - *Body & Controls*: `DM Sans` (Regular 400 / Medium 500) for crisp scannability across tables, forms, and outreach threads.
  - *Metrics, Dates & Tables*: `IBM Plex Mono` with strict `tabular-nums` on every count, conversion rate, check size, and duration so columns align vertically.
- **Component Styling & Layout**:
  - Standard SaaS sidebar navigation (240px width: Project Switcher + Overview, Pipeline, Discover, Outreach, Schedule, Memo & AI Coach) + single-row top header breadcrumb bar with at most 2 concise actions.
  - Flat, single-elevation cards bounded by subtle 1px hairline borders—no nested card-inside-card boxes, no thick left accent bars, and no decorative pulsing dots.
  - Metadata rendered as clean unboxed text separated by `·` rather than pill-badge clusters.
  - Every data view ships with populated, loading skeleton, empty-state action, and inline error/retry states.
- **Interactive Feedback & Motion**: Micro-interactions settle within 150–200ms using `transform`/`opacity` only. Every mutating external Workspace action (sending Gmail, creating Calendar events, updating/deleting invites) requires an explicit in-app confirmation modal before firing.

## 3. Key Product Decisions & Trade-Offs

- **Relational Event-Sourced Metrics (Cloud SQL for PostgreSQL)**
  - *Chosen Approach*: Store projects, customizable stages, investors, messages, meetings, and immutable `stage_events` in Cloud SQL PostgreSQL with server-side aggregation queries for stage conversion, reply rate, and meeting velocity.
  - *Why*: Conversion percentages stay mathematically accurate even when founders rename or reorder stages, because rates are derived from timestamped stage entries rather than brittle snapshots.
  - *Alternatives Considered*: Storing counts directly on investor records would lose drop-off history and break historical velocity charts when stages change.
- **Client-Side Workspace Token + Server-Verified Firebase Auth**
  - *Chosen Approach*: Keep Google Workspace OAuth access tokens strictly in browser memory (never in `localStorage`) for Gmail/Calendar/Meet actions, while authenticating all Cloud SQL and Gemini backend requests with short-lived Firebase ID tokens verified server-side.
  - *Why*: Matches preview environment security constraints, avoids redirect URI mismatches, and protects every database record per authenticated user.
- **Tiered Gemini Model Routing**
  - *Chosen Approach*: Route each AI workflow to its ideal model server-side: fast outreach drafts and reply classification (`gemini-3.5-flash-lite`), live investor search with cited URLs and general chat (`gemini-helium` + `google_search`), deep diligence/memo analysis (`gemini-4-carbon` with `thinking_level: "high"`), spoken daily briefings (`gemini-3.8-flash-lite-tts`), and live two-way pitch practice (`gemini-4-live` over WebSocket).
  - *Why*: Founders get near-instant drafting for high-volume emails, grounded web citations for investor discovery, deep reasoning only when tackling high-stakes diligence, and natural low-latency voice coaching.
- **Explicit Confirmation Gate for External Actions**
  - *Chosen Approach*: Present a clear review modal displaying recipient, subject, body (or Calendar time, attendees, and Meet generation) with **Confirm** / **Cancel** buttons before any Gmail send or Calendar event mutation.
  - *Why*: Prevents accidental emails or calendar invites to real investors during outreach sprints.

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Diagram

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                          Browser Client (React)                         │
│  ┌──────────────┐  ┌─────────────────────────────────────────────────┐  │
│  │ Auth Context │  │              Workspace Shell                    │  │
│  │ Firebase ID  │  │ Sidebar: Projects · Overview · Pipeline         │  │
│  │ + In-Memory  │  │          Discover · Outreach · Schedule · AI    │  │
│  │ OAuth Token  │  └───────────────────────┬─────────────────────────┘  │
│  └──────┬───────┘                          │                            │
│         │          ┌───────────────────────┼─────────────────────────┐  │
│         │          ▼                       ▼                         ▼  │
│         │   REST API Calls         Live Voice WS            Direct Google│
│         │   (Bearer ID Token)      (/api/live-pitch)        Workspace API│
│         │          │                       │                (In-Mem Token│
└─────────┼──────────┼───────────────────────┼────────────────┼────────────┘
          │          ▼                       ▼                │
          │  ┌─────────────────────────────────────────┐      │
          │  │          Express Server (server.ts)     │      │
          └─▶│  Firebase Admin verifyIdToken middleware│      ▼
             │  ┌──────────────┐  ┌──────────────────┐ │ ┌──────────────┐
             │  │ Analytics &  │  │ Gemini AI Router │ │ │ Gmail v1     │
             │  │ CRUD Routes  │  │ • Search Ground. │ │ │ Calendar v3  │
             │  │              │  │ • Carbon High    │ │ │ Meet v2      │
             │  │              │  │ • Flash-Lite     │ │ └──────────────┘
             │  │              │  │ • TTS (WAV)      │ │
             │  │              │  │ • Live 4 Bridge  │ │
             │  └──────┬───────┘  └──────────────────┘ │
             └─────────┼───────────────────────────────┘
                       ▼
             ┌────────────────────────────────┐
             │   Cloud SQL for PostgreSQL     │
             │   (Drizzle ORM · us-west1)     │
             └────────────────────────────────┘
```

### Data Model & State

- **Users**: Linked by verified Firebase `uid` (atomic upsert on login) owning all personal/team projects.
- **Projects**: Name, round stage, target raise amount, currency, thesis summary, investment memo content, and timestamps.
- **Pipeline Stages**: Per-project ordered list (`position`), label, stage kind (`open`, `won`, `lost`), and color accent token. Editable without losing investor references.
- **Investors**: Scoped to a project with firm name, contact name, email, role, website/source URL, check size range, thesis notes, current stage reference, last contacted timestamp, reply timestamp, reply sentiment, and owner.
- **Stage Events**: Immutable append-only log (`investor_id`, `project_id`, `from_stage_id`, `to_stage_id`, `occurred_at`) powering accurate stage-by-stage conversion rates, funnel retention, and median days-in-stage velocity.
- **Messages**: Outreach and synced Gmail reply records (`investor_id`, `gmail_thread_id`, `gmail_message_id`, `direction`, `subject`, `body_snippet`, `sentiment`, `sent_at`).
- **Meetings**: Scheduled investor calls (`investor_id`, `project_id`, `calendar_event_id`, `meet_url`, `title`, `start_at`, `end_at`, `attendees`, `status`, `notes`).
- **Advisor Threads & Messages**: Persistent multi-turn diligence chat history scoped per project and model mode (`fast`, `general`, `deep`).

### Interactive Component & State Mapping

- **Project Switcher & Creator Modal**: Validates name/target raise, creates project + default editable stage set in Cloud SQL, and refreshes active project state + analytics immediately.
- **Analytics Dashboard**: Fetches real-time aggregated KPIs (`overallConversionRate`, `replyRate`, `meetingVelocityPerWeek`, `avgResponseHours`, per-stage funnel counts, conversion-from-previous %, median days in stage, weekly activity series) and updates immediately after any stage move, email send, reply sync, or meeting booking.
- **Stage Manager Drawer**: Reorders, renames, adds, or archives stages (safely preventing deletion of stages containing active investors until reassigned) and triggers analytics recomputation.
- **Investor Discovery View**: Calls server-side Search-grounded endpoint, displays cited sources with clickable links, highlights already-tracked firms, and inserts selected investors into the project's entry stage with optimistic toast feedback.
- **Outreach Composer & Thread Sync**: Generates fast personalized drafts from project memo + investor context, gates Gmail send behind explicit confirmation modal, syncs inbound replies via Gmail API using matching investor email/thread ID, updates message sentiment, and recalculates Reply Rate.
- **Meeting Scheduler**: Validates start/end times and attendee emails, gates Calendar creation (with `conferenceData` Google Meet link) behind explicit confirmation modal, writes meeting row to Cloud SQL, and updates Meeting Velocity.
- **AI Memo Studio, TTS Briefing & Live Pitch Coach**: Supports streaming multi-turn chat with switchable reasoning depth (`gemini-3.5-flash-lite` / `gemini-helium` / `gemini-4-carbon`), one-click spoken daily briefing playing returned unary WAV directly, and WebSocket-bridged 16kHz-in / 24kHz-out audio session for live voice pitch practice with clean start/stop controls and live transcript panel.

### Key Sequences & Integrations

- **Minimum Workspace Permissions**: `gmail.send`, `gmail.readonly`, `calendar.events`, and `meetings.space.created` (requested explicitly during build turn before writing Workspace API code).
- **Analytics Refresh Strategy**: Server computes conversion metrics via SQL aggregation over `stage_events`, `messages`, and `meetings` whenever a project view loads or a mutation completes—zero polling loops and instant post-action consistency.
- **Error Handling**: Two-layer sanitized DB error responses, inline retry/re-auth prompts on expired Google Workspace tokens (`401`), and explicit upstream API error messages for Gemini/Search/Voice calls without silent mock fallbacks.
