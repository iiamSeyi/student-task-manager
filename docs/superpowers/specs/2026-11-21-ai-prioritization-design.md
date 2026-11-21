# AI Task Prioritization & Study Scheduling — Design

Date: 2026-11-21
Branch base: `frontend-seyi`

## Intent

This was a five-person COSC412 class project. The rest of the team has moved on, and one member is finishing it solo as a portfolio piece. Their resume says:

> Designed API level integration for AI driven task prioritization and study scheduling in Spring Boot, automating task ranking based on deadlines and priorities.

The work has to make that line true and easy to show: a reviewer can clone the repo, run it, and see a Spring Boot backend that ranks a student's tasks and builds a study schedule by calling an AI model. The backend must also keep working when the AI model can't be reached.

## Current state

- **Frontend** (React 19 + Vite, repo root): has all its pages (login, register, dashboard, create/edit task, groups, import, settings). `ProtectedRoute` was fixed in d61a276. Problems: `src/services/api.js` points at `:5000` while `AuthContext` points at `:8080`; tasks are keyed by `_id`; the Dashboard sorts in the browser; the "Generate study schedule" button does nothing; the week grid is always empty.
- **Backend** (`backend/studenttaskmanager`, Spring Boot 4.0, Java, Maven, MongoDB Atlas, Lombok): a `User` document (`username`, `email`, `passwordHash`, `createdAt`, `role`), `UserRepository`, `GET /` and `GET /api/users`. Security allows every request. BCrypt is configured. There is no CORS setup.
- **Secrets:** the MongoDB Atlas URI, including username and password, is committed in `application.properties`.

## Goals

1. Register and log in with JWTs, matching what the frontend already sends and expects.
2. Per-user task create/read/update/delete, matching the fields the frontend forms already have, plus a `completed` flag.
3. **Prioritization:** the backend ranks the user's open tasks. A deterministic scoring formula always runs. When the AI is available, Claude adjusts the ranking and writes a one-line reason for each task. When it isn't, the formula's ranking is returned with its own reasons. The response says which one produced the result.
4. **Study schedule:** the backend creates study sessions for the next 7 days from the ranked tasks. It uses Claude when available and a simple greedy allocator otherwise. The latest schedule is saved so it survives a page reload.
5. The frontend uses all of the above: the dashboard shows tasks in backend order with rank and reason, the schedule button works, and the week grid fills in.
6. Secrets move to environment variables. The README explains how to run everything.
7. Tests that show the logic is sound: formula unit tests, fallback-path tests, and controller/security tests.

## Non-goals (later designs)

- Groups backend, syllabus import, reminders/notifications (email or otherwise).
- Containerizing the backend/frontend, deployment, CI. (Only MongoDB runs in Docker Compose.)
- Rewriting git history to purge the leaked password (rotating the password is enough for now).
- Sharing tasks between users.
- Moving the project to the owner's own GitHub account or rewriting the README to credit individual work.

## Anti-goals (failure even if it "works")

- **The AI is the only path.** With no `ANTHROPIC_API_KEY`, the app must still rank, schedule and run fully.
- **Fake "AI".** Never label formula output as AI output. The `source` field must be accurate.
- **Leaking data across users.** A user's tasks, and the AI prompt built from them, must only ever contain that user's own tasks.
- **Committing secrets again**, or logging tokens, passwords or the API key.
- **Calling the AI on every dashboard load.** Results are cached until the user's tasks change.

## Approaches considered

| | Approach | Trade-off |
|---|---|---|
| A | Claude does all ranking and scheduling | Most literal match to the resume line, but the app breaks without a key or when the API is down, and it is hard to test. |
| **B (chosen)** | **The formula ranks; Claude adjusts the order, explains it and schedules; fall back to the formula/allocator** | Works offline and is unit-testable. Shows algorithm design, API integration and fault tolerance, all good interview topics. Somewhat more code. |
| C | Formula only, labeled "AI" | Cheap, but dishonest and doesn't match "API-level integration". |

The owner chose B.

## Design

### Configuration and secrets

- **Local database (owner's decision):** a root `docker-compose.yml` runs only MongoDB (official `mongo` image, a pinned major version, port 27017, a named volume). Reviewer setup is `docker compose up -d`, then start the backend. The owner keeps using Atlas by setting `MONGODB_URI` in their `.env`.
- `application.properties` reads `${MONGODB_URI:mongodb://localhost:27017}`, `${MONGODB_DATABASE:studenttaskmanager}`, `${JWT_SECRET}`, `${ANTHROPIC_API_KEY:}`, `${CORS_ALLOWED_ORIGINS:http://localhost:5173}`, plus AI settings: `ai.enabled` (default true), `ai.model` (default `claude-opus-5-5`), `ai.timeout-seconds` (default 20).
- Commit a `backend/studenttaskmanager/.env.example`. Gitignore the real `.env`. How env vars get loaded locally is the builder's call: shell, IDE run config, or `spring.config.import=optional:file:.env[.properties]`.
- If `JWT_SECRET` is missing or shorter than 32 bytes, the app fails at startup with a clear message. `.env.example` explains how to generate one. A missing `ANTHROPIC_API_KEY` only turns the AI off; log a single line at startup saying so.
- **The owner rotates the Atlas password** (a manual step, noted in the README).
- **Database name** *(builder's call, settled in review)*: the default changes from `db` to `studenttaskmanager`, a fresh database. The old `db` database, its class-era users and its unique `username` index are left alone and not migrated.

### Auth

- `POST /api/auth/register` takes `{name, email, password}` and returns `201 {token, user: {id, name, email}}`. Reject duplicate emails with `409`. Validate inputs (email format, password at least 8 characters, name required).
- `POST /api/auth/login` takes `{email, password}` and returns `200 {token, user}`, or `401` for any wrong-credential case (same message for unknown email and wrong password).
- `User` changes: replace `username` with `name` (display name, not unique). `email` stays unique and is the login. Keep `passwordHash`, `createdAt` and `role`.
- JWT: HS256, signed with `JWT_SECRET`, subject is the user id, expires after 24 hours. Every `/api/**` route except `/api/auth/**` requires `Authorization: Bearer <token>`. Whether to use Spring Security's resource-server support or a custom filter is the builder's call.
- Remove `GET /api/users`, since it exposes every user. Replace it with `GET /api/users/me`.
- CORS allows the configured origins on `/api/**`.

### Tasks

`Task` document (`tasks` collection):

| Field | Type | Notes |
|---|---|---|
| `id` | String | |
| `ownerId` | String | indexed; set from the JWT, never from the request body |
| `title` | String | required, 1–200 chars |
| `description` | String | optional, up to 2000 chars |
| `course` | String | nullable |
| `dueDate` | LocalDate | nullable; the forms use `<input type="date">` and send `"YYYY-MM-DD"`. *(Builder's call, settled in review:)* a task "due D" is due by the end of day D. "Days until due" counts calendar days from today in the server's local date: due today = 0 (not overdue), overdue means D is before today. Sessions on day D count as on or before the due date. |
| `priority` | enum `HIGH/MEDIUM/LOW` | serialized as `"High"/"Medium"/"Low"` to match the frontend |
| `hasReminder`, `reminderChannel`, `isShared` | as the frontend sends them | stored; no behavior yet |
| `completed` | boolean | default false |
| `createdAt`, `updatedAt` | Instant | auditing |

Endpoints (all limited to the caller's own tasks; another user's task id returns `404`, not `403`):
`GET /api/tasks`, `GET /api/tasks/{id}`, `POST /api/tasks`, `PUT /api/tasks/{id}`, `DELETE /api/tasks/{id}` (returns `204`).

### Prioritization

`GET /api/tasks/prioritized` returns:

```json
{
  "source": "ai" | "rules",
  "generatedAt": "2026-11-21T15:00:00Z",
  "tasks": [
    { "task": { ...Task... }, "rank": 1, "score": 87.5, "reason": "Due tomorrow and marked High; start tonight." }
  ]
}
```

Only open (`completed == false`) tasks are ranked.

**Formula (`RuleBasedScorer`, pure, no I/O):** score from 0 to 100 = a weighted mix of urgency and priority.

- Urgency rises as the due date gets closer. Overdue tasks get maximum urgency, and tasks with no due date get low urgency.
- Priority weight: High > Medium > Low.
- Ties break by earlier due date, then earlier `createdAt`.
- The exact curve and weights are the builder's call. They must satisfy these tested properties:
  - an overdue High task outranks everything else;
  - with equal priority, the sooner task ranks higher;
  - with equal due dates, the higher priority ranks higher;
  - a Low task due today outranks a High task due in 30 days;
  - no-due-date tasks sort below dated tasks of the same priority;
  - the same input always gives the same output.

The "current time" comes from an injected `Clock` so tests are deterministic. Formula reasons are generated from a template (e.g. "Overdue by 2 days · High priority", "Due in 5 days · Medium priority").

**AI adjustment (`AiPrioritizer`, behind an interface so tests can mock it):**

1. Input to Claude: the current date/time, plus for each task its `id`, `title`, `course`, `description` (cut to about 300 chars), `dueDate`, `priority` and formula score. Nothing else: no user email or name.
2. Use the official Anthropic Java SDK (`com.anthropic:anthropic-java`) with model `ai.model` and structured output (JSON schema) requiring `{"rankings":[{"taskId": string, "rank": int, "reason": string}]}`. The system prompt tells Claude to use the formula scores as a strong baseline, to move a task only when the title or description gives a reason (e.g. an exam vs. a reading), and to keep each reason under 20 words. Use low effort, since this is a light task. Include the server-side refusal `fallbacks` parameter, per the SDK guidance for this model.
3. **Validation:** every input task id appears exactly once, there are no unknown ids, and ranks are a permutation of 1..N. Any failure, plus timeouts, API errors, refusals, the AI being turned off, or a missing key, makes the service return the formula result with `source: "rules"` and log the reason at WARN (without task content).
4. **Cache:** keyed by `(userId, today's date, hash of the ranked tasks' ids + updatedAt)`. Including the date means "Due in N days" reasons and overdue status refresh each day. **Only `source: "ai"` results are cached**: the formula is cheap and is recomputed every time, so a temporary AI failure is retried on the next request. A hit returns the cached response, with `generatedAt` from when it was made. The cache is in memory, and the implementation (a simple map or Caffeine) is the builder's call. Entries expire after 24 hours, with a size limit. *(Builder's calls, settled in review.)*

Zero open tasks: return an empty list with `source: "rules"` without calling the AI.

### Study schedule

`POST /api/schedule/generate`, optional body `{ "hoursPerDay": 2 }` (1–8, default 2), returns and stores:

```json
{
  "source": "ai" | "rules",
  "generatedAt": "...",
  "days": [
    { "date": "2026-11-21", "name": "Saturday",
      "sessions": [ { "taskId": "...", "title": "Calc II problem set", "time": "18:00", "durationMinutes": 60, "type": "Study" } ] }
  ]
}
```

- **Window:** 7 days starting today (the server's local date; using the user's time zone is a later improvement). Always 7 entries, possibly with empty `sessions`.
- **Session types:** `Study`, `Review`, `Work`.
- **Input:** the prioritized ranking (the same service as above) plus `hoursPerDay`.
- **AI path:** Claude gets the ranked tasks (same minimal fields plus rank), the 7 dates and the hours limit, and returns sessions through structured output. **Validation:**
  - dates are inside the window;
  - `time` is HH:mm between 07:00 and 23:00;
  - sessions on the same day don't overlap;
  - each day's total is at most `hoursPerDay`;
  - every `taskId` is one of the user's open tasks;
  - no session falls after its task's due date.

  Any failure falls back to the allocator.
- **Fallback allocator (`GreedyScheduler`, pure):** walk the tasks in rank order and give each 1-hour blocks, starting today, until that task gets 2 blocks (or 1 if it's due tomorrow or sooner). Only use days on or before the due date. Fill each day from 18:00 onward up to `hoursPerDay`. Tasks that don't fit are left out. Tested with an injected `Clock`.
- **Persistence:** one `Schedule` document per user (`schedules` collection), replaced on each generate. `GET /api/schedule` returns it, or `404` if none exists yet. *(Builder's call, settled in review:)* when returning it, drop days before today and sessions whose task is no longer open (deleted or completed), and add `"stale": true` if the stored window doesn't start today or any session was dropped. The frontend then shows "Schedule out of date. Regenerate?" next to the button. Nothing regenerates automatically, since that would mean surprise AI calls.

### Errors

A consistent JSON error body `{ "error": "<code>", "message": "<human text>" }` from a `@RestControllerAdvice`. Codes: `400` validation (include field errors), `401`, `404`, `409`. Never return stack traces.

### Frontend changes

- One API base URL: `import.meta.env.VITE_API_URL ?? "http://localhost:8080/api"`. `AuthContext` uses `services/api.js` instead of its own `fetch` calls.
- On any `401` from the API, log out and send the user to `/`.
- Rename `_id` to `id` everywhere (`useTasks`, `TaskCard`, edit links).
- **Dashboard:** load `GET /api/tasks/prioritized`. Show tasks in backend order with a rank number and the reason line on each `TaskCard`, plus a small label: "Ranked by AI" or "Ranked by rules (AI unavailable)". Keep the existing All/Personal/Course/Shared filters (they filter the ranked list). Keep "Sort by due date" as an option, but default to the backend ranking.
- **Generate study schedule:** calls `POST /api/schedule/generate`, shows a loading state, then fills the week grid from the response. On load, `GET /api/schedule` fills the grid if a schedule exists. The grid shows the 7 returned days in order (it no longer has hardcoded Monday–Sunday).
- **EditTask:** add a "Mark complete" / "Reopen" control that sets `completed`.
- **Dashboard "Completed" section** *(builder's call, settled in review)*: a collapsed-by-default list of completed tasks, taken from `GET /api/tasks` filtered client-side. Each opens EditTask, so "Reopen" can be reached.
- **Date fields:** keep `type="date"`. Send and receive `"YYYY-MM-DD"` strings, and don't convert through `new Date()` in a way that shifts the day in time zones west of UTC.
- Groups, Import and Settings stay as they are (their API calls will fail softly, which is acceptable for now and out of scope).

### Testing

- **Unit:** `RuleBasedScorer` (each property above), `GreedyScheduler`, and the AI response validators (valid, missing id, duplicate id, unknown id, bad time, overlap, over the hours limit).
- **Service:** with a mocked `AiPrioritizer`/AI client, test that success gives `source: "ai"` with the AI order, and that each failure mode (exception, timeout, invalid output, AI disabled) gives `source: "rules"` with the formula order. Test that a cache hit makes no second AI call and that a task change triggers a new call.
- **Web/security:** a missing or invalid token gives `401`; another user's task gives `404`; register → login → create task → prioritized works end to end at the controller level.
- **Persistence tests:** Testcontainers MongoDB if Docker is available, otherwise mocked repositories in service tests. The builder's call.
- **No test calls the real Anthropic API.** A manual smoke check with a real key is done once by the owner and noted in the README.

### README

Rewrite the setup section to cover: prerequisites (JDK version matching the pom, Node, Docker), `docker compose up -d` for MongoDB, the env vars with `.env.example`, running the backend and the frontend, how to see AI vs. rules mode (with and without `ANTHROPIC_API_KEY`), and a short "How prioritization works" section describing the formula, the AI adjustment, validation, fallback and caching. Keep team credits.

## Left to the builder

- JWT library and filter design; cache implementation; how env vars load locally.
- Formula curve and weights (within the tested properties); exact prompt wording.
- Package layout, DTO and mapper style, Lombok use.
- Whether to use Testcontainers.
- Frontend component structure for the rank and reason display, within the existing CSS style.
