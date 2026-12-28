# feedback-insights-agent

A Spring Boot 3 / Java 17 service for customer feedback. Analysts store and search reviews. A tool-calling agent
answers questions about them, and anything that changes data is queued until a manager approves it.

It is a small demo, built to show how a Java service handles JPA, JWT roles, tenant isolation and an LLM tool loop
with guardrails. It is not a product.

## What it does

| Area | Detail |
|---|---|
| API | `POST /api/auth/login`, `POST/GET /api/feedback`, `GET /api/feedback/recent`, `GET /api/feedback/sentiment`, `POST /api/agent/ask`, `GET /api/approvals`, `POST /api/approvals/{id}/approve` and `/reject` |
| Auth | Stateless JWT (HS256, Spring Security resource server). Roles `ANALYST` and `MANAGER`; only managers can list or decide approvals (`@PreAuthorize`). Passwords are BCrypt hashes. |
| Tenancy | Each user belongs to one business, taken from the signed token. Every repository query is filtered by that id, so one business cannot read or approve another's rows. |
| Persistence | Spring Data JPA + Hibernate, Flyway migration `V1__init.sql`, H2 (PostgreSQL mode) by default, PostgreSQL with `--spring.profiles.active=postgres`. |
| N+1 control | Tags are a lazy collection. `FeedbackService.recentWithTags` loads them with a two-query pattern (page the ids, then one join fetch). `NPlusOneTest` counts the SQL statements Hibernate really prepares: 11 for the naive listing of 10 rows (1 + 10), 2 for the fix with 40 rows. |
| Agent loop | `AgentService` calls a `ChatModel`, validates every proposed tool call against the tool's JSON schema, runs read-only tools, and **queues** state-changing tools as `PendingAction`s. It caps the number of steps, truncates tool output, fences tool output as untrusted data, de-duplicates repeated proposals and writes every attempt to an audit table. |
| Approval | `create_followup_task` only runs when a manager approves. Execution re-checks that the feedback belongs to the approver's business, whatever the model asked for. |
| Models | `ScriptedChatModel` (default): a deterministic stand-in so the service runs offline. It is **not** an LLM. `AnthropicChatModel` (`agent.model=anthropic`): talks to the Anthropic Messages API with tool use. It is tested against a local stub HTTP server; it has not been run against the live API in this repository. |

## Run it

Needs JDK 17 and Maven.

```bash
mvn test                      # 31 tests, no external services
mvn spring-boot:run           # H2 in memory, demo data seeded
```

Demo users (password `demo-pass`, development only): `acme-analyst`, `acme-manager`, `globex-analyst`, `globex-manager`.

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'content-type: application/json' \
  -d '{"username":"acme-analyst","password":"demo-pass"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")

curl -s "localhost:8080/api/feedback?maxRating=2&size=2" -H "Authorization: Bearer $TOKEN"
curl -s -X POST localhost:8080/api/agent/ask -H "Authorization: Bearer $TOKEN" -H 'content-type: application/json' \
  -d '{"question":"follow up with unhappy customers"}'
# log in as acme-manager, then: POST /api/approvals/1/approve
```

### PostgreSQL

```bash
psql -c "create user feedback password 'feedback'" -c "create database feedback owner feedback"
DB_URL=jdbc:postgresql://localhost:5432/feedback mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

The same demo flow (login, search, agent proposal, manager approval, row in `followup_task`) was run against a local
PostgreSQL 17 while writing this. Tests use H2 only.

### Real model

```bash
export ANTHROPIC_API_KEY=...          # never commit this
mvn spring-boot:run -Dspring-boot.run.arguments=--agent.model=anthropic
```

Set `APP_JWT_SECRET` (32+ bytes) for anything other than local use; the built-in default is for development.

## Tests

31 tests (JUnit 5, Mockito-free: real Spring context, MockMvc, AssertJ):

- `AuthAndRolesTest`: login, 401s, manager-only endpoints.
- `FeedbackApiTest`: validation, sentiment, filters and paging, tenant isolation.
- `NPlusOneTest`: statement counts with Hibernate statistics.
- `AgentServiceTest`: unknown tool, invalid input, queue-not-execute, de-duplication, step cap, model failure,
  truncation, a prompt-injection scenario where the model tries to act on another business's feedback (the proposal is
  queued, the search never exposes foreign rows, and approval is refused with status `FAILED`), approve-once.
- `ApprovalFlowTest`: the same flow over HTTP.
- `AnthropicChatModelTest`: request shape, tool-result grouping, response parsing, HTTP errors, missing key.
- `SchemaValidatorTest`, `DemoSeederTest`.

## Limits

- The sentiment classifier is a small word list, there to give the demo something to filter on.
- The default agent is scripted. The live-model path is only covered by stub-server tests.
- Rate limiting, refresh tokens and a UI are out of scope.
- Demo data is invented.
