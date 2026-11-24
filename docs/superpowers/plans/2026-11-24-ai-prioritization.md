# AI Task Prioritization & Study Scheduling Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn the skeleton Spring Boot backend into a working API with JWT auth, per-user tasks, formula ranking adjusted by Claude, and a 7-day study schedule (with a fallback for each), then connect the existing React frontend to it.

**Architecture:** Feature packages under `com.codej.studenttaskmanager` (`config`, `common`, `auth`, `user`, `task`, `ai`, `priority`, `schedule`). The pure algorithms (`RuleBasedScorer`, `GreedyScheduler`, the validators) take an injected `Clock` and do no I/O. Everything that calls Claude goes through one `ClaudeGateway` interface, so tests never reach the network. Each service tries the AI, validates what comes back, and falls back to the formula or allocator result.

**Tech Stack:** Java 21, Spring Boot 4.0.0 (Security 7, Jackson 3, Spring Data MongoDB), OAuth2 resource-server JWT (Nimbus, HS256), Anthropic Java SDK `com.anthropic:anthropic-java:3.3.0`, Caffeine, Lombok, JUnit 5 + Mockito + spring-security-test; React 19 + Vite 7, Vitest.

**Spec:** `docs/superpowers/specs/2026-11-21-ai-prioritization-design.md`

## Global Constraints

- Backend root: `backend/studenttaskmanager`. Base package `com.codej.studenttaskmanager` (abbreviated `…` below). Run backend commands from the backend root with `./mvnw` (Git Bash) or `mvnw.cmd` (PowerShell).
- Java 21 (`<java.version>21</java.version>` stays). Spring Boot 4.0.0 parent stays.
- Spring Boot 4 uses **Jackson 3**: `tools.jackson.databind.*` for mappers. Annotations stay in `com.fasterxml.jackson.annotation.*`. Never add `com.fasterxml.jackson.core:jackson-databind` yourself.
- Spring Boot 4 test-slice packages moved. `@WebMvcTest` is `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`. Mocks use `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`). If an import doesn't resolve, trust the compiler error rather than guessing.
- Env vars: `MONGODB_URI` (default `mongodb://localhost:27017`), `MONGODB_DATABASE` (default `studenttaskmanager`), `JWT_SECRET` (required, ≥ 32 bytes), `ANTHROPIC_API_KEY` (optional), `CORS_ALLOWED_ORIGINS` (default `http://localhost:5173`).
- AI defaults: `ai.enabled=true`, `ai.model=claude-opus-5-5`, `ai.timeout-seconds=20`, effort `LOW`.
- JWT: HS256, subject = user id, 24 h expiry. Every `/api/**` route except `/api/auth/**` requires `Authorization: Bearer <token>`. `GET /` stays public.
- Error body everywhere: `{"error": "<code>", "message": "<text>"}`. Codes: `validation_error` (400, plus `"fields": {name: message}`), `unauthorized` (401), `not_found` (404), `conflict` (409), `internal_error` (500). Never return stack traces.
- Priority JSON values are exactly `"High"`, `"Medium"`, `"Low"`. Ranking/schedule `source` is exactly `"ai"` or `"rules"`. Session `type` is exactly `"Study"`, `"Review"` or `"Work"`.
- `dueDate` is a `LocalDate` sent as `"YYYY-MM-DD"`. "Today" is `LocalDate.now(clock)` (server local zone). Due today = 0 days = not overdue.
- Never log tokens, passwords, the API key, or task content. AI-failure WARN logs carry the reason class/message only.
- No test calls the real Anthropic API. No test needs Docker or a live MongoDB (Docker isn't installed on the dev machine): use mocked repositories or Spring slices.
- Commit after each task with the repo's trailer: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Due dates shifting by a day in browsers west of UTC.** `new Date("2026-11-24")` parses as UTC midnight, which is the previous evening in Baltimore. Due labels and the edit form must show the date the user picked. Pinned by `dates.test.js` (Task 10).
2. **Two registrations with the same email at the same moment.** Both pass the `existsByEmail` check, and the unique index throws `DuplicateKeyException`. Expect 409 `conflict`, not 500. Pinned in Task 2.
3. **Malformed task input** (`"priority": "Urgent"`, `"dueDate": "2026-13-45"`, missing title). Expect 400 `validation_error`, not 500. Pinned in Task 3.
4. **A user with many open tasks (more than 50).** Expect a formula ranking, with no oversized prompt and no truncated AI output. The service skips the AI above 50 tasks. Pinned in Task 6.
5. **A valid-looking token whose user no longer exists, or an expired or garbage token.** Expect 401 `unauthorized` JSON, not 500. Pinned in Task 2.

---

### Task 1: Configuration, secrets and local MongoDB

**Files:**
- Create: `docker-compose.yml` (repo root)
- Create: `backend/studenttaskmanager/.env.example`
- Modify: `backend/studenttaskmanager/src/main/resources/application.properties`
- Modify: `backend/studenttaskmanager/pom.xml`
- Create: `…/config/JwtProperties.java`, `…/config/AiProperties.java`, `…/config/AppConfig.java`
- Create: `backend/studenttaskmanager/src/test/resources/application.properties`
- Test: `…/config/JwtPropertiesTest.java`; existing `StudenttaskmanagerApplicationTests`

**Interfaces:**
- Produces: `record JwtProperties(String secret, Duration expiry)` bound to the `jwt` prefix, with validation that `secret` is ≥ 32 bytes (UTF-8). `record AiProperties(boolean enabled, String apiKey, String model, int timeoutSeconds)` bound to the `ai` prefix. A `Clock` bean (`Clock.systemDefaultZone()`) in `AppConfig`, plus `@EnableConfigurationProperties` for both records.

- [ ] **Step 1: Write the failing test** `JwtPropertiesTest`

```java
@Test void rejectsShortSecret() {
    assertThatThrownBy(() -> new JwtProperties("too-short", Duration.ofHours(24)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("JWT_SECRET");
}
@Test void acceptsLongSecret() {
    var p = new JwtProperties("x".repeat(32), Duration.ofHours(24));
    assertThat(p.expiry()).isEqualTo(Duration.ofHours(24));
}
@Test void rejectsMissingSecret() {
    assertThatThrownBy(() -> new JwtProperties(null, null)).isInstanceOf(IllegalStateException.class);
}
```

- [ ] **Step 2: Run it and confirm it fails.** `./mvnw -q test -Dtest=JwtPropertiesTest`. Expected: compilation failure (`JwtProperties` not found).

- [ ] **Step 3: Implement the configuration**
  - `JwtProperties`: a compact constructor that throws `IllegalStateException("JWT_SECRET must be set and at least 32 bytes")`, and defaults `expiry` to 24 h when null.
  - `AiProperties`: no validation.
  - `AppConfig`: the `Clock` bean.
  - `application.properties` (replaces the whole file, removing the Atlas credentials):

```properties
spring.application.name=studenttaskmanager
server.port=8080
spring.config.import=optional:file:.env[.properties]
spring.mongodb.uri=${MONGODB_URI:mongodb://localhost:27017}
spring.mongodb.database=${MONGODB_DATABASE:studenttaskmanager}
spring.data.mongodb.auto-index-creation=true
jwt.secret=${JWT_SECRET:}
jwt.expiry=24h
ai.enabled=true
ai.api-key=${ANTHROPIC_API_KEY:}
ai.model=claude-opus-5-5
ai.timeout-seconds=20
app.cors.allowed-origins=${CORS_ALLOWED_ORIGINS:http://localhost:5173}
```

  - Test `application.properties`: `jwt.secret=test-secret-test-secret-test-secret-123`, `ai.enabled=false`, `spring.data.mongodb.auto-index-creation=false`.
  - `.env.example` lists the five env vars, one comment each. `JWT_SECRET` says to generate it with `openssl rand -base64 48`. `MONGODB_URI` says to leave it unset to use Docker Compose, or to paste an Atlas URI. The root `.gitignore` already ignores `.env`.
  - `docker-compose.yml`: service `mongo`, image `mongo:8`, port `27017:27017`, named volume `mongo-data:/data/db`.
  - `pom.xml`: add `spring-boot-starter-security-oauth2-resource-server` (Boot 4 name; if it doesn't resolve, use `spring-boot-starter-oauth2-resource-server`), `com.anthropic:anthropic-java:3.3.0`, and `com.github.ben-manes.caffeine:caffeine` (version managed by Boot).

- [ ] **Step 4: Run the tests and confirm they pass.** `./mvnw -q test`. Expected: `JwtPropertiesTest` passes and `contextLoads` passes (the MongoDB client connects lazily, so no database is needed).

- [ ] **Step 5: Commit.** `git add docker-compose.yml backend/studenttaskmanager && git commit -m "chore: move secrets to env vars, add Docker Compose MongoDB and config properties"`

---

### Task 2: Auth: users, JWT, security, errors

**Files:**
- Move and modify: `…/model/User.java` → `…/user/User.java`; `…/repository/UserRepository.java` → `…/user/UserRepository.java`. Delete `…/controller/UserController.java`.
- Create: `…/user/UserController.java`, `…/user/UserDto.java`
- Create: `…/auth/AuthController.java`, `…/auth/AuthService.java`, `…/auth/JwtService.java`, `…/auth/RegisterRequest.java`, `…/auth/LoginRequest.java`, `…/auth/AuthResponse.java`
- Modify: `…/config/SecurityConfig.java`; create `…/config/JwtConfig.java`
- Create: `…/common/ApiError.java`, `…/common/GlobalExceptionHandler.java`, `…/common/NotFoundException.java`, `…/common/ConflictException.java`, `…/common/UnauthorizedException.java`
- Test: `…/auth/AuthServiceTest.java`, `…/auth/AuthControllerTest.java`, `…/user/UserControllerTest.java`

**Interfaces:**
- Consumes: `JwtProperties`, `Clock` (Task 1).
- Produces:
  - `User` (`@Document("users")`): `id`, `name`, `@Indexed(unique=true) email`, `passwordHash`, `@CreatedDate Instant createdAt`, `role="STUDENT"`. `username` is removed.
  - `UserRepository`: `Optional<User> findByEmail(String)`, `boolean existsByEmail(String)`.
  - `record UserDto(String id, String name, String email)` with `static UserDto from(User)`.
  - `record AuthResponse(String token, UserDto user)`.
  - `JwtService.issue(User) → String`.
  - `AuthService.register(RegisterRequest) → AuthResponse` (throws `ConflictException`); `AuthService.login(LoginRequest) → AuthResponse` (throws `UnauthorizedException("Invalid email or password")`).
  - `ApiError(String error, String message, Map<String,String> fields)`, with `fields` omitted from JSON when null (`@JsonInclude(NON_NULL)`).
  - `NotFoundException(String message)`, `ConflictException(String message)`, `UnauthorizedException(String message)`, all `RuntimeException`.
  - **Controllers get the current user id from `@AuthenticationPrincipal Jwt jwt` → `jwt.getSubject()`.**

- [ ] **Step 1: Write the failing tests**

`AuthServiceTest` (mocked `UserRepository`, real `BCryptPasswordEncoder`, `JwtService` mock returning `"tok"`):
```java
@Test void registerLowercasesEmailHashesPasswordAndReturnsToken() {
    when(repo.existsByEmail("a@b.com")).thenReturn(false);
    when(repo.save(any())).thenAnswer(i -> { User u = i.getArgument(0); u.setId("u1"); return u; });
    AuthResponse r = service.register(new RegisterRequest("Ada", "A@B.com", "password123"));
    assertThat(r.token()).isEqualTo("tok");
    assertThat(r.user()).isEqualTo(new UserDto("u1", "Ada", "a@b.com"));
    verify(repo).save(argThat(u -> encoder.matches("password123", u.getPasswordHash())));
}
@Test void registerDuplicateEmailIsConflict() { when(repo.existsByEmail("a@b.com")).thenReturn(true); /* assert ConflictException */ }
@Test void registerRaceOnUniqueIndexIsConflict() {
    when(repo.existsByEmail(any())).thenReturn(false);
    when(repo.save(any())).thenThrow(new DuplicateKeyException("dup"));
    assertThatThrownBy(() -> service.register(new RegisterRequest("Ada","a@b.com","password123")))
        .isInstanceOf(ConflictException.class);
}
@Test void loginWrongPasswordAndUnknownEmailGiveSameMessage() { /* both throw UnauthorizedException("Invalid email or password") */ }
```

`AuthControllerTest` (`@WebMvcTest(AuthController.class)`, `@Import({SecurityConfig.class, JwtConfig.class, GlobalExceptionHandler.class})`, `@MockitoBean AuthService`):
- `POST /api/auth/register` with a valid body → 201 and the `token` and `user.email` fields.
- Body `{"name":"","email":"nope","password":"short"}` → 400, `$.error == "validation_error"`, and `$.fields.name`, `$.fields.email` and `$.fields.password` all present.
- Service throws `ConflictException` → 409, `$.error == "conflict"`.
- `POST /api/auth/login` where the service throws `UnauthorizedException` → 401, `$.error == "unauthorized"`.

`UserControllerTest`:
- `GET /api/users/me` with `jwt().jwt(j -> j.subject("u1"))` and a user found → 200 `{"id":"u1",...}`.
- No token → 401, with a JSON body where `$.error == "unauthorized"`.
- Header `Authorization: Bearer garbage` → 401 JSON.
- A token for a user id that doesn't exist → 401 JSON (`UserController` throws `UnauthorizedException`).
- `GET /api/users` → 404 or 401 (the endpoint no longer exists).

- [ ] **Step 2: Run them and confirm they fail.** `./mvnw -q test -Dtest='Auth*Test,UserControllerTest'`. Expected: compilation failures.

- [ ] **Step 3: Implement**
  - `RegisterRequest(@NotBlank @Size(max=100) name, @NotBlank @Email email, @NotBlank @Size(min=8,max=100) password)`; `LoginRequest(@NotBlank email, @NotBlank password)`. Emails are trimmed and lowercased in the service.
  - `JwtConfig`: build `SecretKeySpec(secret bytes, "HmacSHA256")`. Expose a `JwtEncoder` bean (`NimbusJwtEncoder` over `ImmutableSecret`) and a `JwtDecoder` bean (`NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256)`).
  - `JwtService.issue`: claims are `sub=user.id`, `iat=now(clock)` and `exp=iat+expiry`; header `alg=HS256`.
  - `SecurityConfig`: CSRF off, stateless sessions.
    - Routes: `permitAll` for `/` and `/api/auth/**`; `authenticated` for `/api/**`.
    - `oauth2ResourceServer(jwt)`.
    - CORS from `app.cors.allowed-origins` (comma-separated) for methods GET, POST, PUT, DELETE and OPTIONS, with the `Authorization` and `Content-Type` headers.
    - An `authenticationEntryPoint` that writes a 401 `ApiError("unauthorized", "Authentication required", null)` as JSON (`application/json`). The resource-server `.authenticationEntryPoint(...)` gets the same one, so invalid tokens also get JSON.
    - The `PasswordEncoder` bean stays.
  - `GlobalExceptionHandler` (`@RestControllerAdvice`):
    - `MethodArgumentNotValidException` → 400 with `fields`.
    - `HttpMessageNotReadableException` (bad JSON, bad enum, bad date) → 400 `validation_error` with message "Malformed request body".
    - `NotFoundException` → 404; `ConflictException` → 409; `UnauthorizedException` → 401.
    - Any other `Exception` → 500 `internal_error` "Unexpected error", logged at ERROR.
  - `UserController`: `GET /api/users/me` → `UserDto`.

- [ ] **Step 4: Run the tests and confirm they pass.** `./mvnw -q test`. Expected: all pass, including `contextLoads`.

- [ ] **Step 5: Commit.** `git commit -m "feat: JWT auth with register/login, /api/users/me, JSON error handling"`

---

### Task 3: Tasks CRUD

**Files:**
- Create: `…/task/Task.java`, `…/task/Priority.java`, `…/task/TaskRepository.java`, `…/task/TaskRequest.java`, `…/task/TaskService.java`, `…/task/TaskController.java`
- Modify: `StudenttaskmanagerApplication` (it already has `@EnableMongoAuditing`; leave it)
- Test: `…/task/TaskServiceTest.java`, `…/task/TaskControllerTest.java`, `…/task/PriorityJsonTest.java`

**Interfaces:**
- Consumes: `NotFoundException`, `GlobalExceptionHandler`, `SecurityConfig` and `JwtConfig` (Task 2).
- Produces:
  - `enum Priority { HIGH("High", 1.0), MEDIUM("Medium", 0.6), LOW("Low", 0.2) }` with `String label()` (`@JsonValue`), `double weight()`, and `@JsonCreator static Priority fromLabel(String)` (case-insensitive; unknown values throw `IllegalArgumentException`).
  - `Task` (`@Document("tasks")`, Lombok `@Data @Builder @NoArgsConstructor @AllArgsConstructor`):
    - `id`;
    - `@Indexed @JsonIgnore ownerId`;
    - `title`, `description`, `course`;
    - `LocalDate dueDate`;
    - `Priority priority`;
    - `boolean hasReminder`, `String reminderChannel`;
    - `@JsonProperty("isShared") boolean isShared` (without the annotation, Lombok + Jackson would serialize it as `shared`);
    - `boolean completed`;
    - `@CreatedDate Instant createdAt`, `@LastModifiedDate Instant updatedAt`.
  - `TaskRepository`: `List<Task> findByOwnerIdOrderByCreatedAtAsc(String)`, `Optional<Task> findByIdAndOwnerId(String id, String ownerId)`, `List<Task> findByOwnerIdAndCompletedFalse(String)`.
  - `record TaskRequest(@NotBlank @Size(max=200) String title, @Size(max=2000) String description, String course, LocalDate dueDate, @NotNull Priority priority, Boolean hasReminder, String reminderChannel, @JsonProperty("isShared") Boolean isShared, Boolean completed)`.
  - `TaskService`: `List<Task> list(String ownerId)`, `Task get(String ownerId, String id)`, `Task create(String ownerId, TaskRequest)`, `Task update(String ownerId, String id, TaskRequest)`, `void delete(String ownerId, String id)`, `List<Task> openTasks(String ownerId)`. Null `Boolean`s mean `false` on create and "keep existing" on update.
  - Endpoints: `GET /api/tasks`, `GET /api/tasks/{id}`, `POST /api/tasks` (201), `PUT /api/tasks/{id}`, `DELETE /api/tasks/{id}` (204).

- [ ] **Step 1: Write the failing tests**

`PriorityJsonTest` (using the Boot-provided `JsonMapper`, or `JsonMapper.builder().build()`):
- `"High"` round-trips to `HIGH` and back.
- `"high"` deserializes to `HIGH`.
- `"Urgent"` throws.
- A `Task` with `isShared=true` serializes to contain `"isShared":true` and no `"ownerId"`.

`TaskServiceTest`:
```java
@Test void getOtherUsersTaskIsNotFound() {
    when(repo.findByIdAndOwnerId("t1", "u2")).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.get("u2", "t1")).isInstanceOf(NotFoundException.class);
}
@Test void createSetsOwnerFromCallerNotBody() { /* saved task has ownerId "u1", completed false */ }
@Test void updateWithNullCompletedKeepsExistingValue() { /* existing completed=true stays true */ }
@Test void deleteOtherUsersTaskIsNotFoundAndDeletesNothing() { /* verify(repo, never()).delete(any()) */ }
```

`TaskControllerTest` (`@WebMvcTest(TaskController.class)` + security imports, `jwt().jwt(j -> j.subject("u1"))`):
- POST valid → 201 and `$.priority == "High"`.
- POST `{"title":"x","priority":"Urgent"}` → 400 `validation_error`.
- POST `{"title":"x","priority":"Low","dueDate":"2026-13-45"}` → 400 `validation_error`.
- POST `{"priority":"Low"}` → 400 with `$.fields.title`.
- GET `/api/tasks/t9` where the service throws `NotFoundException` → 404.
- DELETE → 204.
- No token → 401.

- [ ] **Step 2: Run them and confirm they fail.** `./mvnw -q test -Dtest='Task*Test,PriorityJsonTest'`. Expected: compilation failures.

- [ ] **Step 3: Implement** the types and endpoints above. The controller passes `jwt.getSubject()` as `ownerId`.

- [ ] **Step 4: Run the tests and confirm they pass.** `./mvnw -q test`. Expected: all pass.

- [ ] **Step 5: Commit.** `git commit -m "feat: per-user task CRUD API"`

---

### Task 4: Rule-based scorer

**Files:**
- Create: `…/priority/RuleBasedScorer.java`, `…/priority/ScoredTask.java`
- Test: `…/priority/RuleBasedScorerTest.java`

**Interfaces:**
- Consumes: `Task`, `Priority` (Task 3); `Clock`.
- Produces: `record ScoredTask(Task task, double score, String reason)`. `RuleBasedScorer(Clock clock)` (`@Component`) with `List<ScoredTask> rank(List<Task> tasks)` (sorted best first), `double score(Task t, LocalDate today)` and `String reason(Task t, LocalDate today)`.

- [ ] **Step 1: Write the failing tests.** Use a fixed clock at `2026-11-24T12:00:00Z` (`ZoneOffset.UTC`), so today is 2026-11-24. Helper: `task(id, priority, dueDate)`.

```java
@Test void overdueHighOutranksEverything() {
    var r = scorer.rank(List.of(task("a", LOW, today), task("b", HIGH, today), task("c", HIGH, today.minusDays(1)), task("d", MEDIUM, null)));
    assertThat(r.get(0).task().getId()).isEqualTo("c");
}
@Test void samePrioritySoonerRanksHigher() { /* MEDIUM due +2 before MEDIUM due +5 */ }
@Test void sameDueDateHigherPriorityRanksHigher() { /* HIGH +3 before LOW +3 */ }
@Test void lowDueTodayBeatsHighDueIn30Days() { /* LOW today before HIGH +30 */ }
@Test void noDueDateSortsBelowDatedSamePriority() { /* MEDIUM +365 before MEDIUM null */ }
@Test void deterministic() { /* rank(shuffled copy) equals rank(original) by id order */ }
@Test void tieBreaksByDueDateThenCreatedAt() { /* equal scores: earlier createdAt first */ }
@Test void scoreIsBetween0And100() { /* every case above */ }
@Test void reasons() {
    assertThat(scorer.reason(task("a", HIGH, today.minusDays(2)), today)).isEqualTo("Overdue by 2 days · High priority");
    assertThat(scorer.reason(task("a", HIGH, today.minusDays(1)), today)).isEqualTo("Overdue by 1 day · High priority");
    assertThat(scorer.reason(task("a", MEDIUM, today), today)).isEqualTo("Due today · Medium priority");
    assertThat(scorer.reason(task("a", LOW, today.plusDays(1)), today)).isEqualTo("Due tomorrow · Low priority");
    assertThat(scorer.reason(task("a", LOW, today.plusDays(5)), today)).isEqualTo("Due in 5 days · Low priority");
    assertThat(scorer.reason(task("a", LOW, null), today)).isEqualTo("No due date · Low priority");
}
```

- [ ] **Step 2: Run them and confirm they fail.** `./mvnw -q test -Dtest=RuleBasedScorerTest`. Expected: compilation failure.

- [ ] **Step 3: Implement `RuleBasedScorer`.** Reference formula (it satisfies every property above; adjust it only if a test proves it wrong):

```
days = dueDate == null ? null : ChronoUnit.DAYS.between(today, dueDate)
urgency = days == null ? 0.0 : days < 0 ? 1.0 : 0.9 / (1 + days / 3.0)
score = round2(70 * urgency + 30 * priority.weight())
```

  The comparator sorts by score descending, then `dueDate` ascending (nulls last), then `createdAt` ascending (nulls last), then `id`.

- [ ] **Step 4: Run the tests and confirm they pass.** Expected: pass.

- [ ] **Step 5: Commit.** `git commit -m "feat: deterministic deadline/priority task scorer"`

---

### Task 5: Claude gateway and AI prioritizer

**Files:**
- Create: `…/ai/ClaudeGateway.java`, `…/ai/AnthropicClaudeGateway.java`, `…/ai/AiUnavailableException.java`
- Create: `…/priority/AiPrioritizer.java`, `…/priority/ClaudeAiPrioritizer.java`, `…/priority/AiRanking.java`, `…/priority/AiRankingResponse.java`, `…/priority/RankingValidator.java`
- Test: `…/priority/RankingValidatorTest.java`, `…/priority/ClaudeAiPrioritizerTest.java`, `…/ai/AnthropicClaudeGatewayTest.java`

**Interfaces:**
- Consumes: `AiProperties`, `ScoredTask`, `Task`.
- Produces:
  - `interface ClaudeGateway { boolean isEnabled(); <T> T complete(String systemPrompt, String userPrompt, Class<T> responseType); }`. `complete` throws `AiUnavailableException` (a `RuntimeException`) on any failure: disabled, missing key, timeout, API error, `stop_reason == refusal`, or no parseable output.
  - `record AiRanking(String taskId, int rank, String reason)`; `record AiRankingResponse(List<AiRanking> rankings)`.
  - `RankingValidator.isValid(List<AiRanking> rankings, Set<String> taskIds) → boolean` (static).
  - `interface AiPrioritizer { Optional<List<AiRanking>> rerank(List<ScoredTask> baseline, LocalDate today); }`. `ClaudeAiPrioritizer` returns `Optional.empty()` on any `AiUnavailableException` or failed validation, logging WARN with the reason only. Returned rankings are sorted by `rank`.

- [ ] **Step 1: Write the failing tests**

`RankingValidatorTest`, with ids `{"a","b","c"}`:
- `[a1,b2,c3]` → valid.
- Missing `c` → invalid.
- `a` twice → invalid.
- Unknown `z` → invalid.
- Ranks `[1,1,3]` → invalid.
- Ranks `[0,1,2]` → invalid.
- Blank reason → invalid.
- A reason over 200 characters → invalid.

`ClaudeAiPrioritizerTest` (mocked `ClaudeGateway`):
```java
@Test void returnsAiOrderWhenValid() { /* gateway returns rankings b1,a2 → Optional of [b,a] */ }
@Test void emptyWhenGatewayThrows() { when(gw.complete(any(), any(), eq(AiRankingResponse.class))).thenThrow(new AiUnavailableException("timeout")); /* empty */ }
@Test void emptyWhenOutputInvalid() { /* rankings missing a task → empty */ }
@Test void emptyWhenDisabledAndGatewayNotCalled() { when(gw.isEnabled()).thenReturn(false); /* empty; verify(gw, never()).complete(...) */ }
@Test void promptHasMinimalFieldsAndTruncatesDescription() {
    // task description = "x".repeat(1000); capture userPrompt
    // assert prompt contains task id, title, "2026-11-24" (today), formula score;
    // assert prompt does not contain "x".repeat(301); does not contain "ownerId"
}
```

`AnthropicClaudeGatewayTest`:
- `isEnabled()` is false when `apiKey` is blank or `enabled=false`.
- `complete(...)` throws `AiUnavailableException` when disabled (no network call is possible).

- [ ] **Step 2: Run them and confirm they fail.** `./mvnw -q test -Dtest='RankingValidatorTest,ClaudeAiPrioritizerTest,AnthropicClaudeGatewayTest'`. Expected: compilation failures.

- [ ] **Step 3: Implement**
  - **`AnthropicClaudeGateway` (`@Component`)**
    - When enabled, it builds `AnthropicOkHttpClient.builder().apiKey(key).timeout(Duration.ofSeconds(timeoutSeconds)).maxRetries(1).build()` once.
    - `complete` uses the class-based structured output: `MessageCreateParams.builder().model(model).maxTokens(16000L).system(systemPrompt).addUserMessage(userPrompt).outputConfig(responseType)`, with effort `LOW`. If the typed builder doesn't take both, set effort through `OutputConfig` and let the compiler decide.
    - It adds the refusal fallback with `.putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")` and `.putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))`.
    - It checks `stopReason` for a refusal before reading content, then returns the first typed text block's `.text()`.
    - Any SDK exception is wrapped in `AiUnavailableException`.
    - Log the configured model at INFO once at startup, or one line "AI disabled: no ANTHROPIC_API_KEY".
  - **`ClaudeAiPrioritizer`**
    - The user prompt is JSON (written with the Boot `JsonMapper`) of `{today, tasks:[{id,title,course,description(≤300 chars),dueDate,priority,formulaScore}]}`.
    - The system prompt says it ranks a student's open tasks and treats `formulaScore` as a strong baseline. It may move a task only when the title or description justifies it (e.g. an exam outweighs a reading). It must return every id exactly once, with ranks 1..N, and one reason per task of at most 20 words, written for the student.

- [ ] **Step 4: Run the tests and confirm they pass.** Expected: pass.

- [ ] **Step 5: Commit.** `git commit -m "feat: Claude gateway and AI re-ranking with output validation"`

---

### Task 6: Prioritization service, cache and endpoint

**Files:**
- Create: `…/priority/PrioritizationService.java`, `…/priority/RankingCache.java`, `…/priority/RankedTask.java`, `…/priority/PrioritizedResponse.java`, `…/priority/RankingSource.java`, `…/priority/PrioritizationController.java`
- Test: `…/priority/PrioritizationServiceTest.java`, `…/priority/RankingCacheTest.java`, `…/priority/PrioritizationControllerTest.java`

**Interfaces:**
- Consumes: `TaskService.openTasks`, `RuleBasedScorer.rank`, `AiPrioritizer.rerank`, `Clock`.
- Produces:
  - `enum RankingSource { AI, RULES }`, serialized as `"ai"`/`"rules"` via `@JsonValue`.
  - `record RankedTask(Task task, int rank, double score, String reason)`.
  - `record PrioritizedResponse(RankingSource source, Instant generatedAt, List<RankedTask> tasks)`.
  - `PrioritizationService.prioritize(String userId) → PrioritizedResponse`.
  - `RankingCache`: `Optional<PrioritizedResponse> get(String key)`, `void put(String key, PrioritizedResponse)`, `static String key(String userId, LocalDate today, List<Task> tasks)`. The key hashes the sorted `id + ":" + updatedAt` pairs. Caffeine backs it: `expireAfterWrite(24h)`, `maximumSize(1000)`.
  - `static final int AI_MAX_TASKS = 50` in `PrioritizationService`.
  - Endpoint: `GET /api/tasks/prioritized`. Spring prefers the literal path over `/api/tasks/{id}` across controllers, and the full-context test below pins it.

- [ ] **Step 1: Write the failing tests**

`PrioritizationServiceTest` (mocks for `TaskService` and `AiPrioritizer`, a real `RuleBasedScorer` and a real `RankingCache`, fixed clock):
```java
@Test void aiSuccessUsesAiOrderAndReasonsWithFormulaScores() { /* source AI; order from AI; score equals scorer.score; reason from AI */ }
@Test void aiEmptyFallsBackToRules() { /* source RULES; order equals scorer.rank; reasons are templates */ }
@Test void zeroTasksReturnsEmptyRulesWithoutCallingAi() { /* verify(ai, never()).rerank(...) */ }
@Test void moreThan50TasksSkipsAi() { /* 51 tasks → RULES, ai never called */ }
@Test void secondCallWithUnchangedTasksHitsCache() { /* ai.rerank called once over two prioritize calls; same generatedAt */ }
@Test void changedTaskUpdatedAtMissesCache() { /* ai called twice */ }
@Test void rulesResultsAreNotCached() { /* ai returns empty twice → rerank called twice */ }
@Test void newDayMissesCache() { /* advance the clock one day (mutable test Clock) → ai called again */ }
```

`RankingCacheTest`: the key is stable under task list order, and differs when one `updatedAt` changes or when the date changes.

`PrioritizationControllerTest`: with a token → 200 with `$.source == "ai"` and `$.tasks[0].rank == 1`; without a token → 401.

`ApiFlowIntegrationTest` covers the spec's register → login → create task → prioritized flow at the controller level.
- Setup: `@SpringBootTest @AutoConfigureMockMvc`. `@MockitoBean UserRepository` and `TaskRepository` are backed by in-memory `HashMap`s through Mockito `answer`s for `save`, `findByEmail`, `existsByEmail`, `findById`, `findByIdAndOwnerId`, `findByOwnerIdOrderByCreatedAtAsc` and `findByOwnerIdAndCompletedFalse`. AI is off through the test properties.
- Flow: register Ada, then log in and take the token. Create two tasks (HIGH due today, LOW with no date). `GET /api/tasks/prioritized` → 200 with `$.source == "rules"` and `$.tasks[0].task.priority == "High"`.
- Then register Bob and log in. `GET /api/tasks/{adaTaskId}` with Bob's token → 404. `GET /api/tasks/prioritized` with Bob's token → an empty `tasks` array.

- [ ] **Step 2: Run them and confirm they fail.** Expected: compilation failures.

- [ ] **Step 3: Implement.** `prioritize`:
  1. Get the open tasks; if none, return empty `RULES`.
  2. Rank them with the formula.
  3. If there are more than 50, or the cache misses and the AI returns empty, build a `RULES` response (rank = position + 1).
  4. Otherwise merge the AI order with the formula scores, build an `AI` response and cache it.
  5. Cache lookup happens before any AI call.

- [ ] **Step 4: Run the tests and confirm they pass.** `./mvnw -q test`. Expected: all pass.

- [ ] **Step 5: Commit.** `git commit -m "feat: prioritized tasks endpoint with AI-first ranking, fallback and caching"`

---

### Task 7: Greedy scheduler

**Files:**
- Create: `…/schedule/GreedyScheduler.java`, `…/schedule/StudySession.java`, `…/schedule/SessionType.java`
- Test: `…/schedule/GreedySchedulerTest.java`

**Interfaces:**
- Consumes: `RankedTask` (Task 6); `Clock`.
- Produces:
  - `enum SessionType { STUDY("Study"), REVIEW("Review"), WORK("Work") }` with `@JsonValue label()` and a case-insensitive `@JsonCreator fromLabel`.
  - `record StudySession(String taskId, String title, LocalDate date, String time, int durationMinutes, SessionType type)`, with `time` as `"HH:mm"`.
  - `GreedyScheduler.allocate(List<RankedTask> ranked, int hoursPerDay) → List<StudySession>`, sorted by date, then time.
  - `static LocalTime dayStart(int hoursPerDay)` = `hoursPerDay <= 5 ? 18:00 : (23 - hoursPerDay):00`.

**Plan decision (refines the spec):** an overdue task can be scheduled **today only**. Without this it would get no time at all. `ScheduleValidator` (Task 8) uses the same rule: a session's date must be ≤ `max(dueDate, today)`.

- [ ] **Step 1: Write the failing tests.** Fixed clock, today = 2026-11-24.

```java
@Test void giveEachTaskTwoOneHourBlocksInRankOrder() { /* 2 tasks, due +5, hoursPerDay 2 → day0: A 18:00, A 19:00; day1: B 18:00, B 19:00 */ }
@Test void taskDueTomorrowOrSoonerGetsOneBlock() { /* due +1 → exactly 1 session */ }
@Test void overdueTaskOnlyScheduledToday() { /* due -3 → 1 session dated today */ }
@Test void neverAfterDueDate() { /* due today, today full → task omitted */ }
@Test void respectsHoursPerDayAndWindow() { /* 10 tasks, hoursPerDay 1 → ≤1 session per day, all dates in [today, today+6] */ }
@Test void noDueDateUsesWholeWindow() { /* null due → scheduled */ }
@Test void dayStartFor8HoursIs1500() { assertThat(GreedyScheduler.dayStart(8)).isEqualTo(LocalTime.of(15, 0)); }
@Test void sessionsAreStudyType60Minutes() { /* all STUDY, 60 */ }
```

- [ ] **Step 2: Run them and confirm they fail.** Expected: compilation failure.

- [ ] **Step 3: Implement.** For each task in rank order, place the blocks it needs one at a time on the earliest day in `[today, min(today+6, max(due, today))]` that has capacity left. The slot time is `dayStart + hoursUsedThatDay`.

- [ ] **Step 4: Run the tests and confirm they pass.**

- [ ] **Step 5: Commit.** `git commit -m "feat: greedy fallback study scheduler"`

---

### Task 8: AI scheduler and validator

**Files:**
- Create: `…/schedule/AiScheduler.java`, `…/schedule/ClaudeAiScheduler.java`, `…/schedule/AiSession.java`, `…/schedule/AiScheduleResponse.java`, `…/schedule/ScheduleValidator.java`
- Test: `…/schedule/ScheduleValidatorTest.java`, `…/schedule/ClaudeAiSchedulerTest.java`

**Interfaces:**
- Consumes: `ClaudeGateway`, `AiUnavailableException` (Task 5); `RankedTask`; `StudySession`, `SessionType`.
- Produces:
  - `record AiSession(String date, String taskId, String time, int durationMinutes, String type)`; `record AiScheduleResponse(List<AiSession> sessions)`.
  - `ScheduleValidator.isValid(List<StudySession> sessions, Map<String, Task> openTasks, LocalDate start, int hoursPerDay) → boolean` (static).
  - `interface AiScheduler { Optional<List<StudySession>> plan(List<RankedTask> ranked, LocalDate start, int hoursPerDay); }`.
  - `ClaudeAiScheduler` converts `AiSession` to `StudySession`, with **`title` taken from the task, not from the AI**. If parsing fails (bad date, time or type) or validation fails, it returns `Optional.empty()`.

- [ ] **Step 1: Write the failing tests.** `ScheduleValidatorTest` uses start 2026-11-24, `hoursPerDay=2`, and an open task `a` due +3. Invalid cases are each one change from a valid base:
- Valid base passes.
- Date before start → invalid.
- Date after start+6 → invalid.
- `time` "06:30" → invalid.
- A session ending after 23:00 (e.g. "22:30" + 60) → invalid.
- Two sessions overlapping on one day → invalid.
- A day's total > 120 minutes → invalid.
- Unknown `taskId` → invalid.
- A session after `a`'s due date → invalid.
- An overdue task on today → **valid**.
- An overdue task on tomorrow → invalid.
- `durationMinutes` 15 → invalid.
- `durationMinutes` 200 → invalid.

  The allowed duration range is 30–180.

`ClaudeAiSchedulerTest` (mocked gateway):
- Valid output → sessions whose titles come from the tasks.
- Gateway throws → empty.
- `type` "Nap" → empty.
- Malformed `date` → empty.
- The prompt includes the 7 dates and `hoursPerDay`.

- [ ] **Step 2: Run them and confirm they fail.** Expected: compilation failures.

- [ ] **Step 3: Implement.**
  - The user prompt is JSON: `{dates:[7 ISO dates], hoursPerDay, tasks:[{id,title,course,description≤300,dueDate,priority,rank}]}`.
  - The system prompt describes every validator rule in plain words. Sessions should go to higher-ranked and sooner-due tasks first; use `Review` for exams and quizzes, `Work` for assignments and projects, and `Study` otherwise.

- [ ] **Step 4: Run the tests and confirm they pass.**

- [ ] **Step 5: Commit.** `git commit -m "feat: AI study schedule generation with validation"`

---

### Task 9: Schedule service, persistence and endpoints

**Files:**
- Create: `…/schedule/Schedule.java`, `…/schedule/ScheduleRepository.java`, `…/schedule/ScheduleService.java`, `…/schedule/ScheduleController.java`, `…/schedule/ScheduleResponse.java`, `…/schedule/ScheduleDay.java`, `…/schedule/SessionView.java`, `…/schedule/GenerateScheduleRequest.java`
- Test: `…/schedule/ScheduleServiceTest.java`, `…/schedule/ScheduleControllerTest.java`

**Interfaces:**
- Consumes: `PrioritizationService.prioritize`, `GreedyScheduler.allocate`, `AiScheduler.plan`, `TaskService.openTasks`, `RankingSource`, `NotFoundException`, `Clock`.
- Produces:
  - `Schedule` (`@Document("schedules")`): `id`, `@Indexed(unique=true) userId`, `RankingSource source`, `Instant generatedAt`, `LocalDate windowStart`, `int hoursPerDay`, `List<StudySession> sessions`.
  - `ScheduleRepository.findByUserId(String) → Optional<Schedule>`.
  - `record SessionView(String taskId, String title, String time, int durationMinutes, SessionType type)`.
  - `record ScheduleDay(LocalDate date, String name, List<SessionView> sessions)`, where `name` is the English day name ("Monday").
  - `record ScheduleResponse(RankingSource source, Instant generatedAt, boolean stale, List<ScheduleDay> days)`.
  - `record GenerateScheduleRequest(@Min(1) @Max(8) Integer hoursPerDay)`, where null means 2.
  - `ScheduleService.generate(String userId, int hoursPerDay) → ScheduleResponse` and `ScheduleService.latest(String userId) → ScheduleResponse`. `latest` throws `NotFoundException` when no schedule exists.
  - Endpoints: `POST /api/schedule/generate` (body optional; returns 200) and `GET /api/schedule`.

- [ ] **Step 1: Write the failing tests**

`ScheduleServiceTest` (mocks, fixed clock, today 2026-11-24 = Tuesday):
```java
@Test void generateUsesAiWhenAvailableAndPersistsReplacingPrevious() { /* source AI; repo.save with existing id reused; 7 days starting Tuesday */ }
@Test void generateFallsBackToGreedy() { /* ai empty → source RULES, sessions == greedy.allocate(...) */ }
@Test void alwaysSevenDaysEvenIfEmpty() { /* no tasks → 7 days, all sessions empty, stale false */ }
@Test void latestDropsPastDaysAndClosedTasksAndMarksStale() {
    // stored windowStart 2026-11-22 with sessions on 11-22 and 11-24 for open task a and completed task b
    // → days start at 11-24, only a's session remains, stale true
}
@Test void latestFreshWhenNothingDropped() { /* windowStart today, all tasks open → stale false */ }
@Test void latestMissingIsNotFound() { }
```

`ScheduleControllerTest`:
- POST with no body → 200 (and the service is called with 2).
- POST `{"hoursPerDay":9}` → 400 `validation_error`.
- POST `{"hoursPerDay":0}` → 400.
- GET with none saved → 404 `not_found`.
- No token → 401.

- [ ] **Step 2: Run them and confirm they fail.** Expected: compilation failures.

- [ ] **Step 3: Implement.**
  - `generate`: rank (`prioritize`), then `ai.plan(...)` or `greedy.allocate(...)`, then upsert the user's `Schedule` (reuse the existing document id), then map to a response with `stale=false`.
  - `latest`: drop days before today and sessions whose `taskId` isn't in `openTasks`. Set `stale` when `windowStart != today` or anything was dropped. Days run from `max(windowStart, today)` through `windowStart+6`.

- [ ] **Step 4: Run the tests and confirm they pass.** `./mvnw -q test`. Expected: the whole backend suite passes.

- [ ] **Step 5: Commit.** `git commit -m "feat: persisted weekly study schedule endpoints"`

---

### Task 10: Frontend API layer, auth and dates

**Files:**
- Modify: `src/services/api.js` (rewrite), `src/context/AuthContext.jsx`, `src/hooks/useTasks.js`, `src/components/TaskCard.jsx`, `src/pages/EditTask.jsx`
- Create: `src/utils/dates.js`, `src/utils/dates.test.js`
- Modify: `package.json` (add `vitest` as a devDependency, script `"test": "vitest run"`)

**Interfaces:**
- Consumes: the backend endpoints and JSON shapes from Tasks 2, 3, 6 and 9.
- Produces:
  - `api.js` default export with: `setUnauthorizedHandler(fn)`, `register({name,email,password})`, `login(email,password)`, `getMe()`, `getTasks()`, `getTask(id)`, `createTask(data)`, `updateTask(id,data)`, `deleteTask(id)`, `getPrioritized()`, `generateSchedule(hoursPerDay)`, `getSchedule()`, plus the existing `getGroups`, `createGroup`, `getProfile` and `updateProfile`.
    - The token is read from `localStorage` inside `api.js`, so callers stop passing it.
    - The base URL is `import.meta.env.VITE_API_URL ?? "http://localhost:8080/api"`.
    - Non-2xx responses throw an `Error` with `.status` and `.body`, and a 401 also calls the unauthorized handler.
    - A 204 resolves to `null`.
  - `dates.js`: `parseLocalDate(str) → Date | null` (local midnight; `null` for falsy input), `todayISO(now = new Date()) → "YYYY-MM-DD"` (local), `formatDueLabel(str, now = new Date()) → "Overdue" | "Today" | "Tomorrow" | weekday short name (within 6 days) | "Mon D" (e.g. "Dec 9")`.
  - Tasks use `id` everywhere (no `_id`).

- [ ] **Step 1: Write the failing test** `src/utils/dates.test.js`

```js
import { describe, it, expect } from "vitest";
import { parseLocalDate, formatDueLabel, todayISO } from "./dates";

describe("dates", () => {
  const now = new Date(2026, 10, 24, 20, 0); // Nov 24 2026 8pm local
  it("parses YYYY-MM-DD as local midnight, not UTC", () => {
    const d = parseLocalDate("2026-11-24");
    expect([d.getFullYear(), d.getMonth(), d.getDate(), d.getHours()]).toEqual([2026, 10, 24, 0]);
  });
  it("labels", () => {
    expect(formatDueLabel("2026-11-24", now)).toBe("Today");
    expect(formatDueLabel("2026-11-25", now)).toBe("Tomorrow");
    expect(formatDueLabel("2026-11-23", now)).toBe("Overdue");
    expect(formatDueLabel("2026-11-27", now)).toBe("Fri");
    expect(formatDueLabel("2026-12-09", now)).toBe("Dec 9");
  });
  it("todayISO is local", () => { expect(todayISO(now)).toBe("2026-11-24"); });
  it("null-safe", () => { expect(parseLocalDate("")).toBeNull(); });
});
```

- [ ] **Step 2: Run it and confirm it fails.** `npm install -D vitest && npx vitest run src/utils/dates.test.js`. Expected: FAIL (module not found).

- [ ] **Step 3: Implement** `dates.js`, then the API layer and wiring:
  - `AuthContext` calls `api.login` and `api.register`, keeps the same `{token,user}` storage, and on mount registers `api.setUnauthorizedHandler(() => { logout(); navigate("/") })`.
  - `useTasks` drops the `token` argument and uses `id`.
  - `TaskCard` calls `onEdit(task.id)`, uses `formatDueLabel`, and takes optional `rank` and `reason` props: show `#{rank}` before the title, and `reason` as a muted line under the description, using existing class names or a new `.taskCardReason` in `global.css`.
  - `EditTask` loads with `api.getTask(id)` instead of the in-memory list, so a direct URL works. It keeps the `"YYYY-MM-DD"` string as-is for the date input, and adds a "Mark complete" / "Reopen" button that PUTs `completed` toggled and returns to `/dashboard`.

- [ ] **Step 4: Run the checks and confirm they pass.** `npm test` and `npm run lint`. Expected: tests pass and there are no new lint errors in the touched files.

- [ ] **Step 5: Commit.** `git commit -m "feat(frontend): unified API client, 401 handling, local date utils, task ids"`

---

### Task 11: Frontend dashboard: ranking, schedule, completed

**Files:**
- Create: `src/hooks/usePrioritizedTasks.js`, `src/hooks/useSchedule.js`
- Modify: `src/pages/Dashboard.jsx`, `src/components/ScheduleCard.jsx`, `src/styles/global.css`

**Interfaces:**
- Consumes: `api.getPrioritized`, `api.getTasks`, `api.generateSchedule`, `api.getSchedule`, `formatDueLabel` and `todayISO`, and `TaskCard`'s `rank`/`reason` props (Task 10).
- Produces:
  - `usePrioritizedTasks() → { data /* PrioritizedResponse | null */, loading, error, refetch }`.
  - `useSchedule() → { schedule /* ScheduleResponse | null */, loading, generating, error, generate(hoursPerDay = 2) }`. `getSchedule` returning 404 → `schedule = null`, not an error.

- [ ] **Step 1: Implement the Dashboard**
  - **Header:** a ranking label: "Ranked by AI" when `source === "ai"`, otherwise "Ranked by rules (AI unavailable)".
  - **Today's focus:** ranked tasks whose `dueDate === todayISO()` or are overdue, in rank order.
  - **Upcoming:** the remaining ranked tasks. The chip filters and the select filter the ranked list (personal = no course, course = has course, shared = `isShared`). The sort select has options "AI priority" (default, backend order) and "Due date" (nulls last). Pass `rank` and `reason` to `TaskCard`.
  - **Completed (n):** collapsed by default, a toggle button, tasks from `api.getTasks()` filtered on `completed`. Clicking one opens EditTask.
  - **Generate study schedule:** calls `generate()`. It shows "Generating…" and is disabled while running, then shows an error line on failure. The week grid renders `schedule.days` in order. With no schedule, show the hint "No schedule yet. Click Generate study schedule." If `schedule.stale`, show "Schedule out of date. Regenerate?" next to the button.
  - **ScheduleCard** shows `day.name`, the short date, and for each session `title` and `time • durationMinutes min • type`.

- [ ] **Step 2: Lint.** `npm run lint`. Expected: no new errors.

- [ ] **Step 3: Verify manually in the browser** (backend running against Atlas or a local MongoDB, `npm run dev`). Each check must hold:
  - [ ] Register a new user → lands on `/dashboard`, and reloading stays logged in.
  - [ ] Create 4 tasks (one overdue High, one Low due today, one High due in 30 days, one with no date) → the order and reasons match the formula (with no API key, the label says rules).
  - [ ] A task due today shows "Today" in the browser (the date-shift check).
  - [ ] Generate a schedule → 7 days starting today, with sessions, and a reload keeps it.
  - [ ] Mark a task complete → it leaves the ranking, appears under Completed, the schedule shows the stale hint, and Reopen works.
  - [ ] Clear `localStorage.token` to a garbage value and reload → redirected to login.

- [ ] **Step 4: Commit.** `git commit -m "feat(frontend): AI-ranked dashboard, study schedule grid, completed section"`

---

### Task 12: README and end-to-end smoke check

**Files:**
- Modify: `README.md`
- Modify: `.claude/launch.json` (add a `backend` configuration if useful for previews)

- [ ] **Step 1: Rewrite the README setup section** to cover:
  - Prerequisites: JDK 21+, Node 20+, Docker (optional when using Atlas).
  - Setup:
    1. `cp backend/studenttaskmanager/.env.example backend/studenttaskmanager/.env` and set `JWT_SECRET`.
    2. `docker compose up -d`.
    3. `cd backend/studenttaskmanager && ./mvnw spring-boot:run`.
    4. `npm install && npm run dev`.
  - AI mode vs. rules mode (set or omit `ANTHROPIC_API_KEY`).
  - Test commands: `./mvnw test`, `npm test`.
  - A **How prioritization works** section: formula, Claude adjustment, validation, fallback, caching, and the 50-task limit.
  - An API endpoint table.
  - A note to rotate any previously committed Atlas credentials.
  - Keep the team credits and the course context.

- [ ] **Step 2: Run the full test suites.** `./mvnw test` (backend) and `npm test` (root). Expected: both pass. Record the backend test count; it goes into the resume bullet.

- [ ] **Step 3: Owner-run AI smoke check** (needs a real key; the owner runs it, since it costs a few cents): start the backend with `ANTHROPIC_API_KEY` set, load the dashboard, and confirm the label says "Ranked by AI", every task has a reason, and Generate gives `source: "ai"`. Then unset the key, restart, and confirm "Ranked by rules".

- [ ] **Step 4: Commit.** `git commit -m "docs: setup, architecture and AI prioritization guide"`
