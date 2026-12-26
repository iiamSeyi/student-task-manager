# Student Task Manager - CODE-J

[![CI](https://github.com/iiamSeyi/student-task-manager/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/iiamSeyi/student-task-manager/actions/workflows/ci.yml)

**Live demo:** https://student-task-manager-3dce.onrender.com (free hosting, so the first login can take about a minute)

Erik Voronov, Oluwaseyi Salisu, Jesica Sarah, Chase Rebstock, Defne Serhatli

## Project Overview
The **Student Task Manager** is a web-based productivity platform that enables students to organize assignments, track deadlines, and collaborate on group projects. The system will provide services such as task creation, deadline reminders, and AI-powered prioritization while operating under constraints of usability, performance, and secure access.
This repository started as a **COSC412** class project (Sprint 2) and now contains a working React frontend and a Spring Boot + MongoDB backend with AI-assisted task prioritization and study scheduling.

> **About this repository.** This is Oluwaseyi Salisu's solo continuation of the CODE-J team project, built after the course ended. The team's original class submission (Fall 2025: session auth, groups, courses, Gemini syllabus import) lives in the team's own repository and is unchanged. This version rebuilds the backend independently around:
> - JWT authentication with per-user data isolation
> - deterministic deadline/priority scoring, re-ranked by the Claude API with schema-validated output and automatic fallback
> - AI-generated weekly study schedules with strict validation and a greedy fallback scheduler
> - 182 backend tests (JUnit/Mockito) and 26 frontend tests (Vitest)
> - an opt-in morning email of due tasks, confirmed by link and triggered by a scheduled GitHub Actions workflow
>
> Team credits above refer to the original project.

## Architecture

- **Frontend** (repo root): React 19 + Vite, served on http://localhost:5173.
- **Backend** (`backend/studenttaskmanager`): Spring Boot 4, Java 21, JWT auth, MongoDB, Anthropic Java SDK. Serves the API on http://localhost:8080/api.
- **Database**: MongoDB. `docker-compose.yml` at the repo root runs it locally; MongoDB Atlas also works.

The backend works fully **without** an Anthropic API key: ranking and scheduling then use deterministic rules.

## Prerequisites

- **JDK 21+**
- **Node.js 20+** (vitest is pinned to `^3` because vitest 5 needs a newer Node)
- **Docker** (optional): only needed for the local MongoDB in `docker-compose.yml`. Skip it if you use an Atlas URI.
- **Git**

## Setup

1. Clone the repository and `cd` into it:
   ```bash
   git clone https://github.com/iiamSeyi/student-task-manager.git
   cd student-task-manager
   ```
2. Create the backend environment file and set `JWT_SECRET`:
   ```bash
   cp backend/studenttaskmanager/.env.example backend/studenttaskmanager/.env
   ```
   Edit `backend/studenttaskmanager/.env`. `JWT_SECRET` is required and must be at least 32 bytes (the app refuses to start otherwise); generate one with `openssl rand -base64 48`, or in PowerShell: `$b = New-Object byte[] 48; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)`.
3. Start MongoDB (skip if you set an Atlas `MONGODB_URI`):
   ```bash
   docker compose up -d
   ```
4. Start the backend. Run it **from `backend/studenttaskmanager`**: the `.env` file is read from the current directory.
   ```bash
   cd backend/studenttaskmanager
   ./mvnw spring-boot:run          # macOS / Linux / Git Bash
   .\mvnw.cmd spring-boot:run       # Windows cmd / PowerShell
   ```
5. In a second terminal, from the repo root, start the frontend:
   ```bash
   npm install
   npm run dev
   ```
6. Open http://localhost:5173, register an account and add some tasks.

### Environment variables

Backend (`backend/studenttaskmanager/.env`, see `.env.example`):

| Variable | Required | Default | Purpose |
|---|---|---|---|
| `MONGODB_URI` | no | `mongodb://localhost:27017` | MongoDB connection string. Leave it unset (not blank) to use Docker Compose; set an Atlas URI to use Atlas. |
| `MONGODB_DATABASE` | no | `studenttaskmanager` | Database name. |
| `JWT_SECRET` | **yes** | none | HS256 signing secret, at least 32 bytes. |
| `ANTHROPIC_API_KEY` | no | empty | Enables AI mode. Without it the app uses rules mode. |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:5173` | Comma-separated browser origins allowed to call `/api/**`. |
| `PORT` | no | `8080` | Port the API listens on. |
| `AI_DAILY_LIMIT_PER_USER` | no | `20` | Claude calls one user may trigger per day. |
| `AI_DAILY_LIMIT_TOTAL` | no | `100` | Claude calls allowed per day across all users. |
| `BREVO_API_KEY` | no | empty | Brevo API key. The morning email is off without it and `MAIL_SENDER`. |
| `MAIL_SENDER` | no | empty | Sender address, verified in Brevo. |
| `APP_URL` | no | `http://localhost:5173` | Site address used for links in emails. |
| `JOB_SECRET` | no | empty | Secret for `/jobs/daily-email`, which rejects every call while this is unset. |
| `MAIL_DAILY_LIMIT` | no | `250` | Emails allowed per day across all users. |

Frontend (optional, e.g. in a root `.env.local`): `VITE_API_URL`, default `http://localhost:8080/api`.

### AI mode vs. rules mode

- **AI mode**: set `ANTHROPIC_API_KEY` in `.env` and restart the backend. Claude adjusts the formula ranking, writes a one-line reason per task, and plans the study schedule.
- **Rules mode**: leave the key unset. Ranking and scheduling use the formula and greedy allocator. The dashboard shows "Ranked by rules" and the API reports `"source": "rules"`.

The API always says which one produced a result in its `source` field; formula output is never labelled as AI.

### Verify AI mode (manual smoke check)

No automated test calls the real Anthropic API, so check it by hand (a real key costs a few cents):

1. Set `ANTHROPIC_API_KEY` in `.env`, restart the backend, and look for the log line `AI enabled with model claude-opus-5-5`.
2. Add 3 or more tasks with different due dates and priorities, then load the dashboard. Expect the label "Ranked by AI" and a reason on every task.
3. Click **Generate study schedule**. Expect the week grid to fill in; `POST /api/schedule/generate` should respond with `"source": "ai"`.
4. Remove the key, restart, and reload. Expect "Ranked by rules" and `"source": "rules"`.

If AI mode shows "rules" unexpectedly, check the backend log for a `WARN` line (`AI ranking unavailable` or `AI ranking rejected`) that gives the reason.

## Running the tests

```bash
# backend (from backend/studenttaskmanager)
./mvnw test          # Windows: .\mvnw.cmd test

# frontend (from the repo root)
npm test
```

GitHub Actions runs both suites, plus lint and the production build, on every push and pull request ([`ci.yml`](.github/workflows/ci.yml)). Render deploys `main` only after those checks pass.

Currently 182 backend tests and 26 frontend tests. No test calls the real Anthropic API, sends email or needs a running MongoDB. (The backend test log may print MongoDB "connection refused" monitor noise from the Spring test contexts; it is harmless.)

## API

Base URL `http://localhost:8080/api`. Everything marked "yes" under Auth requires `Authorization: Bearer <token>` (JWT, HS256, 24 h expiry) and only ever touches the caller's own data. Errors are JSON: `{ "error": "<code>", "message": "..." }`.

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/auth/register` | no | Create an account (`name`, `email`, `password` of 8+ characters); returns `201` with `{token, user}`, `409` for a duplicate email. |
| POST | `/auth/login` | no | Log in with `email` and `password`; returns `{token, user}`, `401` on bad credentials. |
| POST | `/auth/forgot-password` | no | Email a reset link. Answers `204` whether or not `email` has an account (`429` after 3 a day per address, `503` if email is not set up). |
| POST | `/auth/reset-password` | no | Set `newPassword` with the emailed `token`, which works once and for one hour (`400 invalid_link` otherwise). |
| GET | `/users/me` | yes | The current user's profile and saved courses. |
| PUT | `/users/me` | yes | Change the display name. |
| PUT | `/users/me/courses` | yes | Replace the saved course list (up to 30 names of 50 characters). |
| PUT | `/users/me/password` | yes | Change the password; needs `currentPassword` (`400 invalid_password` if wrong). |
| POST | `/users/me/delete` | yes | Delete the account, its tasks and its schedule; needs `password`. |
| POST | `/users/me/daily-email` | yes | Email a confirmation link for the morning email (`429` after 3 a day, `503` if email is not set up). |
| DELETE | `/users/me/daily-email` | yes | Turn the morning email off. |
| POST | `/email-links` | no | Use a confirm or unsubscribe `token` from an email (`400 invalid_link` if altered or expired). |
| POST | `/jobs/daily-email` | `X-Job-Secret` | Send today's morning emails; returns counts, `502` if any failed. |
| GET | `/tasks` | yes | List the user's tasks. |
| GET | `/tasks/{id}` | yes | Get one task (`404` if it is not yours). |
| POST | `/tasks` | yes | Create a task. |
| PUT | `/tasks/{id}` | yes | Update a task, including the `completed` flag. |
| DELETE | `/tasks/{id}` | yes | Delete a task (`204`). |
| GET | `/tasks/prioritized` | yes | Open tasks in ranked order with `rank`, `score`, `reason` and `source` (`ai` or `rules`). |
| POST | `/schedule/generate` | yes | Build and save a 7-day study schedule from the ranking. Optional body `{ "hoursPerDay": 1-8 }`, default 2. |
| GET | `/schedule` | yes | The saved schedule (`404` if none yet). Past days and sessions for deleted or completed tasks are dropped, and `stale: true` is set if so. |

## How prioritization works

`GET /api/tasks/prioritized` ranks the user's open (not completed) tasks in two stages.

**1. Formula (always runs, no I/O).** For each task:

```
score = 70 * urgency + 30 * priorityWeight        (0 to 100)
urgency        = 1.0                    if overdue
               = 0.9 / (1 + days / 3)   otherwise, days = calendar days until the due date
               = 0                      if there is no due date
priorityWeight = High 1.0, Medium 0.6, Low 0.2
```

A task due on day D counts as due through the end of D, so "due today" is not overdue. Ties break by earlier due date, then earlier creation time. Each task gets a templated reason such as "Due tomorrow · High priority".

**2. Claude adjustment (optional).** If an API key is set, the formula-ranked list is sent to Claude (model `claude-opus-5-5`, low effort, structured JSON output) to re-order it and write a one-line reason per task. Only minimal task fields go to the model: `id`, `title`, `course`, `description` (truncated to 300 characters), `dueDate`, `priority` and the formula score, plus today's date. No user name, email or other account data is sent. Calls use a 20 second timeout and no retries.

**3. Validation.** The model's answer is accepted only if it contains every task id exactly once, no unknown ids, ranks that are exactly 1..N, and a reason of 1 to 200 characters. Anything else is discarded.

**4. Fallback to rules.** The response is the formula ranking with `"source": "rules"` when: no API key is set, AI is disabled (`taskmanager.ai.enabled=false`), the call times out or errors, the model refuses, its output fails validation, the daily AI call limit is reached, or the user has more than 50 open tasks (the AI is skipped entirely). The reason is logged at WARN without task content. With zero open tasks the result is an empty list and the AI is not called.

**5. Caching.** Only AI results are cached, in memory, keyed by user + today's date + each ranked task's id and last-updated time, for 24 hours (max 1000 entries). An unchanged list does not re-call the AI; editing a task or a new day does. Rules results are recomputed every time, so a temporary AI outage is retried on the next request.

**6. Daily limits.** Each ranking or schedule sent to Claude counts against a per-user and a total daily limit, including calls that fail. Cached results do not count. The counts are stored in MongoDB (`ai_usage`) so a restart does not reset them, and MongoDB deletes them after about two days. If the count cannot be read, the AI is skipped.

### Study schedule

`POST /api/schedule/generate` takes the ranking above and builds sessions for 7 days starting today (server local date). It is not cached; each call replaces the user's single saved schedule.

- **AI path:** Claude plans the sessions (structured output) and the result is accepted only if every session is for one of the user's open tasks, falls inside the 7-day window and not after the task's due date (an overdue task only on today), starts and ends between 07:00 and 23:00 with a strict `HH:mm` time, lasts 30 to 180 minutes, does not overlap another session that day, and each day's total stays within `hoursPerDay`.
- **Greedy fallback** (`"source": "rules"`; used with no key, on error or on invalid output): walk the tasks in rank order and give each two 1-hour blocks, or one block if it is due within a day, on the earliest day on or before its due date with room (overdue tasks: today only). Days fill from 18:00 up to `hoursPerDay` hours (the start moves earlier only when `hoursPerDay` is above 5, to end by 23:00). Tasks that do not fit are left out.

## Morning email

Users turn this on in Settings. They get a confirmation link first, so nobody can subscribe an address they do not own. After that, they get one email on mornings when an open task with an email reminder is due today, due tomorrow, or up to 7 days overdue. Every email has a link to stop it. Links are signed (HMAC-SHA256) rather than stored: confirmation links last 24 hours, unsubscribe links a year.

The free API sleeps, so it cannot run its own timer. [`daily-email.yml`](.github/workflows/daily-email.yml) calls `/api/jobs/daily-email` twice each morning. Each user is claimed atomically in MongoDB for the day before their email is sent, so repeated or overlapping runs do not send twice, and a failed send is released for the retry. GitHub may start scheduled jobs late, and it turns them off after 60 days without repository activity.

**Possible extensions:** text messages (needs a paid provider) and app notifications. Both appear in the task form as disabled options.

## Deploying to Render

[`render.yaml`](render.yaml) defines a free Docker web service for the API and a free static site for the frontend. The database is MongoDB Atlas.

1. In the Render Dashboard, choose **New > Blueprint** and select this repository.
2. Enter `MONGODB_URI` (your Atlas connection string) and `ANTHROPIC_API_KEY` when asked. Render generates `JWT_SECRET` and links the two services' URLs.
3. In Atlas, under **Network Access**, allow the API service's outbound IP ranges (shown under **Connect > Outbound** on its Render page).
4. Set a monthly spend limit in the Claude Console. The daily limits above cap the number of calls, not their cost.

5. Optional, for the morning email: verify a sender and create an API key in Brevo, then set `BREVO_API_KEY`, `MAIL_SENDER` and `JOB_SECRET` (a long random value) on the API service. Add the same `JOB_SECRET` under **Settings > Secrets and variables > Actions** on GitHub. In a fork, also change the repository name and `API_URL` in the workflow.

The free API service sleeps after 15 minutes without traffic, so the next request takes a minute or more while it starts. "Today" follows the `TZ` value in `render.yaml` (`America/New_York`).

## Security note

Credentials for a MongoDB Atlas cluster were committed to this repository's earlier history. They have been moved to environment variables, and **that Atlas password must be rotated** (treat anything in old history as public). Never commit a real `.env`; it is gitignored, and only `.env.example` belongs in git.

## Credits and context
Built by team CODE-J for COSC412. The AI prioritization, study scheduling, JWT auth and task API backend were added afterwards.
