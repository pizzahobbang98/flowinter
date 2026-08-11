# Flowinter Architecture

## 1. Architecture Goals

Flowinter MVP는 ViewinterHR 형식의 Assessment 수신 이후부터 Human Interview 운영, Evaluation Summary, HR 승인까지를 추적하는 Recruiting Operations 시스템이다. 이 문서는 기존 PRD, Domain Model, ERD, API Specification, Agent Flow를 Source of Truth로 하며 다음을 보장한다.

- HR만 사용하는 Web UI와 Spring Boot Backend를 명확히 분리한다.
- Spring Boot가 Candidate 상태, Human Approval, Idempotency, Audit의 Source of Truth가 된다.
- Hermes는 제한된 Action을 조율하는 Main Agent이며 Database에 직접 접근하거나 Business State를 임의 변경하지 않는다.
- Agentria는 3개 Recruiting Domain Ability의 Structured JSON 결과만 제공한다.
- Calendar·Gmail·Mock Event는 Domain API와 분리된 Integration Boundary로 처리한다.
- Queue, Microservice 분할, Candidate/Interviewer Portal 없이 데모 가능한 MVP 구조를 유지한다.

## 2. Technology Stack

| 영역 | MVP 기술 | 용도 |
| --- | --- | --- |
| Frontend | Next.js, TypeScript | HR 전용 Dashboard, Candidates, Candidate Detail, Interviews, Approvals, Agent Runs/Audit 화면 |
| Backend | Java, Spring Boot, Spring Data JPA, Spring WebClient | REST API, Domain Rule, State Machine, AgentRun 처리, Integration Client |
| Database | PostgreSQL | Business Data, 상태, Approval, AgentRun, AgentAction 영속화 |
| Main Agent | Hermes Agent | 상태 기반 다음 Action 판단 및 Tool/Ability 실행 조율 |
| Recruiting Domain | Agentria Ability | Interview Plan, Interview Kit, Evaluation Summary Structured JSON |
| External Integration | Google Calendar, Gmail | 가용시간 조회, Event 생성, 일정·Kit·결과 안내 |
| Development | Git, Codex | 변경 이력 관리 및 개발 보조 |

MVP에서는 Kafka, Redis, Kubernetes, Vector Database, RAG, Microservices, Candidate Portal, Interviewer Portal을 사용하지 않는다.

## 3. High-Level Architecture

```text
HR Browser
    │ HTTPS / REST
    ▼
Next.js (HR Web UI)
    │ REST only
    ▼
Spring Boot (Application Backend / Source of Truth)
    ├── PostgreSQL
    │     └── Candidate, Interview, Evaluation, Approval,
    │         AgentRun, AgentAction and related Domain Data
    │
    ├── HermesClient ── HTTP ──► Hermes Agent Process / Runs API
    │                                ├── Agentria Bridge Skill ── REST ──► Agentria Ability API
    │                                └── Google Workspace Tool Request ──► Google Calendar / Gmail
    │
    └── Integration Boundary
          └── ViewinterHR / Candidate / Interviewer Mock Event Adapters

Hermes execution result / external reference
    └──────────────────────────────────────────────► Spring Boot Domain Service
                                                         └── validates, persists, and transitions state
```

Next.js는 Hermes, Agentria, Google API 또는 PostgreSQL을 직접 호출하지 않는다. 모든 Frontend 요청은 Spring Boot REST API를 통한다.

Hermes는 Calendar/Gmail 사용을 조율하거나 Hermes Google Workspace Skill을 통해 실행할 수 있다. 이 경우에도 Google 결과는 Spring Boot Integration Boundary와 Domain Service에 반환되어 검증·감사되며, Candidate 상태 변경은 Spring Boot만 수행한다. Spring Boot가 Integration 설정과 결과 기록을 관리하고, Hermes는 외부 작업의 실행 주체가 아니라 오케스트레이션 책임을 갖는다.

## 4. Component Responsibilities

| Component | 핵심 책임 | 금지 또는 비책임 |
| --- | --- | --- |
| Next.js | HR 화면 렌더링, Spring Boot API 호출, AgentRun 상태 Polling | Secret 보관, Hermes·Agentria·Google 직접 호출, 상태 규칙 구현 |
| Spring Boot | REST API, Domain Rule, Candidate State Machine, JPA/PostgreSQL, AgentRun/Action, Human Approval, Idempotency, Integration Boundary | Hermes의 도메인 판단 대체, Controller 내 Business Logic |
| PostgreSQL | Candidate, Job, Assessment, InterviewPlan, Interview, Interviewer, InterviewAssignment, ScheduleSlot, Evaluation, Approval, AgentRun, AgentAction 영속화 | 외부 작업 실행, 채용 의사결정 |
| Hermes | 현재 Candidate 상태 확인, 다음 Action 판단, Ability·Tool 실행 조율, Human Gate 중단 | DB 직접 변경, Interview 자동 확정, 최종 Decision, `ON_HOLD` 자동 재개 |
| Agentria | 3개 Ability의 Domain 판단과 Structured JSON 반환 | 상태 전이, Approval, Google 호출 |
| Google Calendar | Interviewer Availability 조회, Interview Event 생성 | Candidate 상태·Idempotency Source of Truth |
| Gmail | Candidate 일정 안내, Interview 안내, Interview Kit, 최종 결과 이메일 | Candidate 상태·Approval Source of Truth |
| ViewinterHR Mock Adapter | ViewinterHR 형식 Assessment Event 수신 | 실제 ViewinterHR API 계약 제공 |

## 5. Hermes Architecture

Hermes는 Spring Boot와 분리된 Agent Process/Service로 실행한다. Spring Boot의 `integration/hermes/HermesClient`가 Hermes Runs API를 호출하고 결과를 Polling한다.

```text
Spring Boot
  └─ HermesClient
       ├─ POST /v1/runs
       │    └─ Hermes run_id 반환
       └─ GET /v1/runs/{run_id}
            └─ RUNNING / COMPLETED / FAILED 및 Action 결과
```

`run_id`는 AgentRun의 Trigger/Integration Reference 또는 Hermes 호출 AgentAction의 `externalReferenceId`로 저장해 Audit에서 추적한다. Hermes의 요청·응답은 Spring Boot가 검증한 Candidate 식별자, 현재 상태, 허용 Action, 필요한 최소 Domain Context만 포함한다. Raw Prompt, API Key, OAuth Token, 전체 이메일 본문은 전달·저장·응답하지 않는다.

권장 Backend Integration 구조는 다음과 같다. 이는 구현 책임 배치이며 실제 Java 코드를 의미하지 않는다.

```text
backend/.../integration/
├── hermes/
│   ├── HermesClient
│   ├── HermesProperties
│   └── Hermes DTO
├── agentria/
│   └── Agentria 호출 경계
├── google/
│   └── Calendar / Gmail 결과 검증 및 기록 경계
└── viewinter/
    └── ViewinterHR Mock Adapter
```

Hermes는 Bounded Agent다. Spring Boot가 제공한 현재 상태에서 허용된 Action만 선택하고, `INTERVIEW_PLAN_READY`와 `APPROVAL_PENDING`에서는 사람의 입력을 기다리며 실행을 종료한다.

## 6. Agentria Architecture

Agentria는 Hermes가 Agentria Bridge Skill을 통해 호출하는 REST Integration이다. MVP Ability는 다음 세 개로 고정한다.

| Ability | Input | 검증 후 저장되는 핵심 Output |
| --- | --- | --- |
| Interview Plan | Assessment, Job | `humanInterviewRecommended`, `competenciesToValidate`, `recommendedInterviewerRoles`, `recommendedDurationMinutes`, `reasons` |
| Interview Kit | Assessment, InterviewPlan, Job | `candidateStrengths`, `validationPoints`, `recommendedQuestions`, `evaluationGuide` |
| Evaluation Summary | Assessment, InterviewPlan, Interviewer Evaluations | `strengths`, `concerns`, `interviewerOpinions`, `conflicts`, `summary`, `recommendation` |

MVP 호출 모델은 Async Execution + Polling이다.

```text
Hermes
  → Agentria Bridge Skill
  → POST Ability API
  ← request_id
  → Status Polling (약 2초 간격)
  ← COMPLETED + Structured JSON
  → Hermes
  → Spring Boot 검증·저장
```

- Application Policy Polling Interval: 약 2초
- Application Policy Maximum Wait: 약 60초
- 위 값은 Flowinter MVP의 Application Policy이며 Agentria 플랫폼의 공식 제한을 의미하지 않는다.

Agentria 오류는 호출 경계에서 아래처럼 분류한다. 실제 HTTP Error Mapping은 공식 API 응답 계약이 확정된 시점에 결정한다.

| 응답 | Flowinter 분류 |
| --- | --- |
| `400` | Invalid Input |
| `401`, `403` | Authentication / Permission 오류 |
| `404` | Ability Not Found |
| `5xx`, 최대 대기 초과 | External Integration Failure |

## 7. Backend AgentRun Execution

MVP에서는 Kafka나 Message Queue 없이 Spring `TaskExecutor` 기반 Background Task로 Hermes 실행을 시작한다.

```text
HR
  → POST /api/candidates/{candidateId}/agent-runs
  → Spring Boot: AgentRun PENDING 생성
  ← 202 Accepted + agentRunId

Spring TaskExecutor Background Task
  → HermesClient: POST /v1/runs
  ← run_id
  → AgentRun RUNNING 및 Integration Reference 기록
  → HermesClient: GET /v1/runs/{run_id} Polling
  → 결과 검증·AgentAction 기록·Domain Service 호출
  → AgentRun COMPLETED 또는 FAILED

Next.js
  → GET /api/agent-runs/{agentRunId} (약 1~2초 Polling)
  ← Run 상태와 정제된 Action Timeline
```

`202 Accepted`는 AgentRun 생성만 보장하며 Workflow 완료를 의미하지 않는다. Human Gate 또는 외부 Event 대기는 정상적인 Run 종료/대기 맥락으로 기록한다. Application Process가 장애로 종료되면 실행 중 Task의 완전한 복구를 보장하지 않는다. 이는 Queue를 두지 않는 MVP 제한이며, 운영자는 Audit 화면에서 `FAILED` 또는 미완료 Run을 확인해 `triggerType: RETRY`로 새 AgentRun을 요청할 수 있다.

Calendar 공통시간 조회와 Calendar Event 생성은 API 명세대로 별도 Queue 없이 해당 요청 흐름에서 동기 HTTP Integration으로 처리한다. Calendar Event 생성 성공 전에는 Candidate를 `SCHEDULED`로 전이하지 않는다.

## 8. Structured JSON Contract

모든 Agentria Ability 결과는 다음 공통 Envelope를 가진다.

```json
{
  "schemaVersion": "1.0",
  "data": {}
}
```

MVP에서 사용하는 Schema는 `InterviewPlanSchema v1.0`, `InterviewKitSchema v1.0`, `EvaluationSummarySchema v1.0`이다. Spring Boot는 결과 저장 전 `schemaVersion`, 필수 필드, Enum/배열/참조 관계를 검증한다.

검증에 실패하면 해당 AgentAction은 `FAILED`가 되고 Candidate Business State는 다음 상태로 전이하지 않는다. MVP는 Schema Registry나 Schema Migration Framework를 구현하지 않으며, `1.0`만 사용한다.

## 9. External Integration

| Integration | 호출 주체와 경계 | 처리 내용 | 상태 규칙 |
| --- | --- | --- | --- |
| ViewinterHR Mock | Spring Boot `integration/viewinter` | Assessment Event 수신 | 유효한 신규 Event만 `AI_INTERVIEW_COMPLETED` 시작점으로 사용 |
| Candidate Mock Event | Spring Boot Mock API | Slot 선택 Event 수신 | Slot만 먼저 `SELECTED`; Calendar Event 성공 전에는 `SCHEDULED` 금지 |
| Interview Completion Mock Event | Spring Boot Mock API | 실제 사람 면접 완료 기록 | `SCHEDULED` → `INTERVIEW_COMPLETED` → `EVALUATION_PENDING` |
| Interviewer Evaluation Mock Event | Spring Boot Mock API | 평가 수신 및 Summary 전 정정 | Assignment당 현재 Evaluation 하나만 유지 |
| Google Calendar | Hermes Tool 조율 + Spring Boot 결과 검증·기록 | 공통 가능시간 조회, Event 생성 | 생성 실패 시 선택 Slot 유지, `CANDIDATE_SELECTION_PENDING` 유지 |
| Gmail | Hermes Tool 조율 + Spring Boot 결과 검증·기록 | 일정, Kit, 최종 결과 안내 | 이메일 실패가 이미 승인된 Decision을 되돌리지 않음 |

Calendar/Gmail은 OAuth 2.0 기반 서버 측 Integration으로 설계한다. Hermes Google Workspace Skill을 사용하는 경우에도 Skill은 Integration 구현 경계일 뿐이며, 성공 여부·외부 참조값·상태 전이는 Spring Boot Domain Service가 확정한다.

## 10. Data Flow

Candidate `C001`의 전체 데이터 흐름은 다음과 같다.

1. ViewinterHR Mock이 Assessment Event를 Spring Boot로 전달한다.
2. Spring Boot가 PostgreSQL에 Assessment와 Candidate 상태 `AI_INTERVIEW_COMPLETED`를 저장하고 Audit을 남긴다.
3. HR이 AgentRun API를 호출하면 Spring Boot가 `PENDING` AgentRun을 만들고 TaskExecutor가 Hermes Run을 시작한다.
4. Hermes가 Agentria Interview Plan Ability를 호출하고, 결과가 Spring Boot로 반환된다.
5. Spring Boot가 Structured JSON을 검증·저장한 뒤 Candidate를 `INTERVIEW_PLAN_READY`로 전이한다. Gate 1에서 Hermes는 멈춘다.
6. HR이 Interviewer를 확정하면 Spring Boot가 Interview/Assignment를 저장하고 `HUMAN_INTERVIEW_CONFIRMED`로 전이한다.
7. 새 Hermes Run이 Calendar 가용시간을 조회하고 Spring Boot가 ScheduleSlot을 저장해 `CANDIDATE_SELECTION_PENDING`까지 진행한다.
8. Candidate Mock Event가 선택 Slot을 전달한다. Spring Boot가 Slot을 `SELECTED`로 기록하고 Calendar Event 생성을 조율한다.
9. Calendar Event 성공 결과가 Spring Boot에 기록되면 Candidate가 `SCHEDULED`가 된다. Hermes는 Interview Kit Ability 결과를 저장하고 Gmail/Calendar로 면접 정보를 전달한다.
10. Interview Completion Mock Event가 Spring Boot에서 `EVALUATION_PENDING`까지 상태를 전이한다.
11. Interviewer Evaluation Mock Events가 PostgreSQL에 저장된다. 필수 평가가 모두 모일 때까지 Hermes는 Summary를 생성하지 않는다.
12. 모든 필수 평가가 있으면 Hermes가 Evaluation Summary Ability를 호출하고 Spring Boot가 Summary와 `APPROVAL_PENDING`을 기록한다. Gate 2에서 Hermes는 멈춘다.
13. HR Approval이 Spring Boot에서 `HIRED`, `ON_HOLD`, `REJECTED` 중 하나를 확정한다.
14. `HIRED` 또는 `REJECTED`만 Gmail 결과 안내를 실행하고 외부 Message ID를 Audit에 기록한다. `ON_HOLD`에는 결과 이메일을 보내지 않는다.

## 11. Human-in-the-loop

```text
Gate 1
INTERVIEW_PLAN_READY
  → Hermes STOP
  → HR Confirm: Human Interview + 실제 Interviewer
  → HUMAN_INTERVIEW_CONFIRMED

Gate 2
APPROVAL_PENDING
  → Hermes STOP
  → HR Decision
  → HIRED | ON_HOLD | REJECTED

ON_HOLD
  → HR Resume only
  → APPROVAL_PENDING
```

Hermes와 Agentria는 Recommendation과 근거를 제공할 뿐 Human Interview 확정, 최종 Approval, `ON_HOLD` Resume를 수행할 수 없다.

## 12. Failure and Retry

| Failure Boundary | Candidate State | AgentRun / AgentAction | Retry |
| --- | --- | --- | --- |
| Hermes Failure | 현재 상태 유지 | Run `FAILED`, 호출·원인 Action `FAILED` | HR이 새 `RETRY` AgentRun 요청 |
| Agentria Failure 또는 최대 대기 초과 | Ability 호출 전 상태 유지 | Ability Action `FAILED`, Run `FAILED` | HR이 Audit 확인 후 새 Run 실행 |
| Structured JSON Validation Failure | 다음 상태 전이 금지 | 검증 Action `FAILED`, Run `FAILED` | 수정된 Ability 결과로 새 Run 실행 |
| Calendar Availability Failure | `SCHEDULING` 또는 이전 유효 상태 유지, Slot 미생성 | `CHECK_INTERVIEWER_CALENDAR` `FAILED` | HR 재실행 또는 새 Run |
| Calendar Event Failure | `CANDIDATE_SELECTION_PENDING`, 선택 Slot `SELECTED` 유지 | `CREATE_CALENDAR_EVENT` `FAILED` | 동일 `calendar:interview:{interviewId}` Key로 안전하게 재시도 |
| Gmail Failure | 이미 확정된 Candidate 상태 유지 | 해당 이메일 Action `FAILED` | 같은 목적의 Idempotency Key로 재시도 |
| Spring Background Task Failure | 현재 저장 완료 상태 유지 | AgentRun `FAILED`, 실패 원인 기록 | HR이 새 Run을 요청; Process 장애의 자동 복구는 보장하지 않음 |

MVP는 자동 무한 재시도를 하지 않는다. Side Effect 재시도만 기존 `idempotencyKey`로 중복 Calendar Event·이메일 발송을 막는다. 동일 Mock Event는 Event ID와 payload를 기준으로 멱등 처리하고, Event 처리 이력은 Agent Audit `correlationId`로 추적한다.

## 13. Security Boundary

| 경계 | 보관 또는 접근 원칙 |
| --- | --- |
| Frontend | Secret, OAuth Token, Agentria API Key를 보관하지 않는다. Spring Boot API만 호출한다. |
| Spring Boot | Business Data, Domain Rule, Integration 설정을 서버 측에서 관리한다. |
| Hermes | Agent 실행 설정과 최소 실행 Context만 사용한다. DB 직접 접근 권한을 갖지 않는다. |
| Agentria | 서버 측 `X-API-KEY`로만 호출한다. Key는 Frontend·Audit·Repository에 노출하지 않는다. |
| Google | OAuth Token은 서버 측 Integration에만 두며 Frontend·Agent Audit에 기록하지 않는다. |
| Repository | 실제 Secret 값을 저장하지 않는다. `.env.example`에는 변수 이름만 둔다. |
| Audit | Raw OAuth Token, API Key, Raw Prompt, 전체 이메일 본문, 불필요한 개인정보를 저장하지 않는다. |

Candidate 개인정보는 식별과 안내에 필요한 최소 범위만 처리하고, Audit에는 정제된 입력·출력 요약과 판단 근거만 남긴다.

## 14. Repository Mapping

| 경로 | Architecture 책임 |
| --- | --- |
| `frontend/` | Next.js HR Web UI |
| `backend/` | Spring Boot Application Backend |
| `backend/.../candidate` | Candidate Domain / Application |
| `backend/.../interview` | Interview, Assignment, Slot Domain / Application |
| `backend/.../evaluation` | Evaluation과 Summary Domain / Application |
| `backend/.../approval` | HR Approval Domain / Application |
| `backend/.../agent` | AgentRun, AgentAction, Hermes 결과 처리 |
| `backend/.../integration/hermes` | Hermes HTTP Integration (`HermesClient`, Properties, DTO) |
| `backend/.../integration/agentria` | Agentria Integration Boundary |
| `backend/.../integration/viewinter` | ViewinterHR Mock Adapter |
| `backend/.../integration/google` | Calendar/Gmail 결과 검증·기록 Integration Boundary |
| `agents/hermes/` | Hermes 설정 및 Skill |
| `agents/hermes/skills/agentria-bridge/` | Agentria Ability 호출 Bridge Skill |
| `agents/agentria/` | Ability 설계 산출물 |
| `mocks/viewinter/` | Mock Assessment Data |
| `infra/` | PostgreSQL Local Infrastructure |
| `docs/` | PRD, Domain, ERD, API, Agent Flow, Architecture 문서 |

## 15. Local Development Topology

```text
Browser
  └─ http://localhost:3000  Next.js
       └─ http://localhost:8080  Spring Boot
            ├─ PostgreSQL (Docker)
            └─ Hermes Local Process / API Server
                 ├─ Agentria External SaaS / API
                 └─ Google External APIs
```

로컬 Runtime Process는 **4개**로 본다: Next.js 개발 서버, Spring Boot Application, PostgreSQL Docker Container, Hermes Local Process/API Server. Agentria와 Google은 외부 서비스이므로 로컬 Process 수에 포함하지 않는다. Production Deployment, 고가용성, Kubernetes 구성은 MVP 범위 밖이다.

## 16. MVP Limitations

- 실제 ViewinterHR API를 연동하지 않고 Mock Adapter만 사용한다.
- Candidate Portal과 Interviewer Portal을 제공하지 않는다.
- Rescheduling, 선택 Slot 변경·취소, Interview Cancellation을 지원하지 않는다.
- Kafka, Redis, Message Queue, Microservice 분리를 사용하지 않는다.
- Application Process 장애 시 실행 중 AgentRun의 완전한 자동 복구를 보장하지 않는다.
- Candidate당 Human Interview는 하나만 운영한다.
- InterviewAssignment당 Evaluation은 하나만 유지하며 Summary 생성 전 정정만 허용한다.
- Structured JSON Schema Version은 `1.0`만 사용하고 Registry/Migration을 구현하지 않는다.
- Production 수준 IAM, 개인정보 보관기간, 삭제·마스킹 Lifecycle을 구현하지 않는다.
- Pagination, 대규모 검색·정렬, Production Deployment 설계는 MVP 확장사항이다.

## 17. Implementation Order

1. Spring Boot Initialize
2. PostgreSQL
3. Domain Entity
4. Repository
5. Service
6. REST API
7. Mock Viewinter
8. Next.js Initialize
9. HR Frontend
10. Agentria Ability
11. Hermes
12. Hermes ↔ Agentria
13. Google Calendar
14. Gmail
15. End-to-End Test
16. Demo

각 단계에서 Domain State Machine, Human Approval, Agent Audit, Idempotency 규칙을 먼저 통과시킨 뒤 외부 Integration을 연결한다.

## 18. Open Questions

구현 직전에 실제 계약이 필요한 문제만 남긴다.

- Hermes Runs API의 실제 인증 방식, 결과 callback 지원 여부, 상태값·오류 응답 계약
- Agentria Ability API의 실제 Request/Response schema와 최종 HTTP Error Mapping
- Google OAuth 조직 계정의 Token 소유·갱신 방식과 Hermes Skill 사용 시 Spring Boot Integration Boundary 간 위임 모델
