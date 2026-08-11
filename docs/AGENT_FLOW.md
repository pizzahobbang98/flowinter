# Flowinter Agent Flow

## 1. Agent Architecture

Flowinter의 Agent Architecture는 Candidate 상태와 Backend Domain Rule을 기준으로 다음 행동만 선택하는 **Bounded Agent** 구조다. Hermes는 무한히 자율 실행하거나 채용 결정을 내리지 않으며, 허용된 Action의 실행 결과를 확인한 뒤 다음 상태 또는 Human-in-the-loop Gate에서 멈춘다.

```text
HR / Mock Event
       │
       ▼
Spring Boot Backend (Source of Truth)
  ├─ Candidate 상태 및 Domain Rule 검증
  ├─ AgentRun / AgentAction 생성·감사
  └─ Hermes 실행 요청 또는 Event 처리
       │
       ▼
Hermes Agent (Main Agent / Orchestrator)
  ├─ 현재 상태와 선행조건 확인
  ├─ 다음 허용 Action 선택
  ├─ Agentria Ability 또는 External Tool 실행 요청
  └─ 결과 확인 후 Backend에 저장 요청
       │                         │
       ▼                         ▼
Agentria Bridge Skill         Backend Integration Boundary
       │                         ├─ Google Calendar
       ▼                         └─ Gmail
Agentria Ability REST API
       │
       ▼
검증 가능한 Structured JSON
```

MVP 1차 구현에서 Hermes는 Agentria Bridge Skill을 통해 Agentria Ability REST API를 호출한다. 향후 MCP로 교체할 수 있도록 Bridge와 Ability 호출 경계를 분리하지만, MCP는 MVP의 필수 요소가 아니다. Hermes는 Database에 직접 접근하거나 상태를 임의 변경하지 않으며, 모든 상태 변경은 Spring Boot Domain Service와 정의된 API/Integration Boundary를 통과한다.

Google Calendar 공통시간 조회와 Calendar Event 생성은 별도 Queue나 Message Broker 없이 동기 HTTP Integration으로 수행한다. Candidate 시간 선택과 Interviewer 평가는 각각 Mock Event API로 들어오며, Candidate·Interviewer 전용 Frontend는 제공하지 않는다.

## 2. Responsibility Boundary

| 주체 | 책임 | 할 수 없는 일 |
| --- | --- | --- |
| Hermes | Candidate 현재 상태 확인, 다음 Action 판단, Ability·Tool 실행 요청, 성공·실패 확인, 다음 단계 또는 중단 판단, AgentRun·AgentAction 흐름 생성 | 최종 합격·불합격 결정, Human Interview 자동 승인, 실제 Interviewer 자동 확정, `ON_HOLD` 자동 해제, HR Approval 대행 |
| Agentria | 재사용 가능한 Recruiting Domain 판단을 Structured JSON으로 반환 | Candidate 상태 변경, 외부 Tool 호출, HR 결정, Approval 생성 |
| Spring Boot | Candidate, Job, Assessment, InterviewPlan, Interview, InterviewAssignment, ScheduleSlot, Evaluation, Approval, AgentRun, AgentAction의 Source of Truth 관리 및 Domain Rule 검증 | Hermes 또는 Ability를 대신한 도메인 판단, LLM 응답을 검증 없이 상태 전이에 사용 |
| HR | Human Interview 진행·Interviewer 확정, Evaluation Summary 검토, `HIRED`·`ON_HOLD`·`REJECTED` 승인, `ON_HOLD` 재개 | Agent에 최종 의사결정 권한 위임 |
| Candidate / Interviewer | Candidate는 Schedule Slot 선택 Event, Interviewer는 Evaluation Event를 외부 Mock Event로 전달 | Flowinter MVP Frontend 사용 |
| Google Calendar / Gmail | Calendar 가용시간 조회·Event 생성, 일정·Kit·결과 안내 전달 | Candidate 상태나 Approval의 Source of Truth 보유 |

Hermes가 어떤 Action을 제안하거나 실행하더라도 Spring Boot가 현재 상태, 참조 관계, 중복 Event, Human Approval 조건을 검증한다. 유효하지 않은 Ability 결과나 Integration 결과는 Candidate 상태를 전이시키지 않는다.

## 3. Agentria Abilities

MVP의 Agentria Ability는 아래 3개로 고정한다. 각 결과는 Schema 검증 가능한 Structured JSON이어야 하며, Hermes는 결과를 해석해도 채용 결정을 내리지 않는다.

### 3.1 Interview Plan Ability

| 구분 | 내용 |
| --- | --- |
| Input | Candidate AI Assessment, Job 정보 |
| Output | `humanInterviewRecommended`, `competenciesToValidate`, `recommendedInterviewerRoles`, `recommendedDurationMinutes`, `reasons` |
| 책임 | AI 평가를 바탕으로 사람 면접에서 확인할 역량과 권장 면접 구성을 제안 |
| 경계 | `humanInterviewRecommended`는 추천일 뿐이다. Human Interview 진행과 실제 Interviewer 확정은 HR만 할 수 있다. |

### 3.2 Interview Kit Ability

| 구분 | 내용 |
| --- | --- |
| Input | Assessment, InterviewPlan, Job |
| Output | `candidateStrengths`, `validationPoints`, `recommendedQuestions`, `evaluationGuide` |
| 책임 | 면접관에게 전달할 강점, 추가 검증 지점, 질문, 평가 가이드 생성 |
| 경계 | Kit는 Interview의 JSON 산출물로 저장하며, 별도 Kit Entity나 Version History는 MVP에서 만들지 않는다. |

### 3.3 Evaluation Summary Ability

| 구분 | 내용 |
| --- | --- |
| Input | Assessment, InterviewPlan, Interviewer Evaluations |
| Output | `strengths`, `concerns`, `interviewerOpinions`, `conflicts`, `summary`, `recommendation` |
| 책임 | 필수 Interviewer 평가를 취합해 HR이 판단할 수 있는 근거를 구조화 |
| 경계 | `recommendation`은 참고 정보이며 최종 `HIRED`·`ON_HOLD`·`REJECTED` Decision이 아니다. 모든 필수 Evaluation이 있을 때만 호출할 수 있다. |

## 4. Agent Execution Model

Hermes 실행은 다음 원칙을 따른다.

1. Spring Boot가 Candidate 상태와 참조 데이터의 선행조건을 확인한다.
2. Hermes는 그 상태에서 허용된 Action 후보만 조회·선택한다.
3. Ability 또는 External Tool 결과를 검증하고, Backend에 저장 또는 상태 전이를 요청한다.
4. Action 성공·실패·대기 이유를 AgentAction에 기록한다.
5. Human Approval 또는 외부 Event 대기가 필요하면 Candidate 상태를 유지하고 AgentRun을 종료한다.

```text
AI_INTERVIEW_COMPLETED
  → Hermes: Interview Plan 필요 판단
  → CALL_INTERVIEW_PLAN_ABILITY
  → Backend 검증·저장
  → INTERVIEW_PLAN_READY
  → Gate 1: HR 확인 전까지 중단

HR Human Interview Confirm
  → HUMAN_INTERVIEW_CONFIRMED
  → Hermes Resume 또는 새 AgentRun
  → Scheduling Action 수행
```

`WAIT_FOR_EVALUATIONS`나 `WAITING_FOR_HUMAN`은 Candidate의 현재 상태와 Audit 화면의 대기 이유를 표현한다. 별도의 AgentAction 상태값을 추가하지 않는다. 대기 등록이 완료된 AgentAction은 기존 상태값인 `COMPLETED`로 기록하고, 실제 대기 대상과 재개 조건은 `outputSummary`에 남긴다.

## 5. End-to-End Scenario

Backend Developer Candidate `C001`의 Workflow는 아래 8단계로 진행한다. 이 8단계는 전체 업무 시나리오의 단계 수이며, HR의 직접 Domain Action은 AgentRun이 아니다. 외부 Event 처리와 Hermes 실행은 해당 시점의 AgentRun/AgentAction Audit으로 기록한다.

### Step 1. ViewinterHR Mock Assessment 수신

- `POST /api/mock/viewinter/assessments`가 유효한 Assessment를 수신한다.
- Spring Boot가 Assessment를 저장하고 Candidate를 `AI_INTERVIEW_COMPLETED`로 전이한다.
- 동일 `externalAssessmentId`는 중복 Workflow나 AgentRun을 만들지 않는다.
- Audit에는 `ASSESSMENT_RECEIVED` Trigger와 수신 결과를 남긴다.

### Step 2. HR Agent 실행과 Interview Plan 생성

- HR이 Candidate `C001`에 대한 AgentRun을 시작한다.
- Hermes는 `AI_INTERVIEW_COMPLETED`를 읽고 Interview Plan이 필요하다고 판단한다.
- `ANALYZE_ASSESSMENT` 후 `CALL_INTERVIEW_PLAN_ABILITY`를 실행한다.
- Spring Boot가 Structured JSON을 검증한 뒤 InterviewPlan을 저장하고 Candidate를 `INTERVIEW_PLAN_READY`로 전이한다.
- Hermes는 Human Interview를 추천할 수 있지만 확정하지 않는다. Gate 1에서 AgentRun을 종료한다.

### Step 3. HR Human Interview Confirm

- HR이 Interview Plan을 검토하고 Human Interview 진행 여부와 실제 Interviewer를 직접 확정한다.
- Spring Boot가 Interview와 InterviewAssignment를 생성하고 Candidate를 `HUMAN_INTERVIEW_CONFIRMED`로 전이한다.
- 이 단계는 HR 전용 Domain Action이며 Hermes가 대신 호출할 수 없다.

### Step 4. Scheduling AgentRun

- Hermes Resume 또는 새 AgentRun이 `HUMAN_INTERVIEW_CONFIRMED` Candidate를 처리한다.
- `CHECK_INTERVIEWER_CALENDAR`로 확정된 Interviewer의 공통 가능시간을 동기 HTTP로 조회한다.
- `CREATE_SCHEDULE_SLOTS`로 `PROPOSED` Slot을 저장하고 Candidate를 `SCHEDULING` → `SLOT_PROPOSED` → `CANDIDATE_SELECTION_PENDING`으로 전이한다.
- `SEND_SCHEDULE_EMAIL`은 Candidate에게 후보 시간 선택 안내를 전달한다.
- Candidate 선택 Event를 기다리므로 AgentRun을 종료한다.

### Step 5. Candidate Schedule Selection과 Interview Kit

- Candidate Schedule Mock Event가 하나의 `PROPOSED` Slot을 선택한다.
- `PROCESS_CANDIDATE_SELECTION`은 선택 Slot을 `SELECTED`로, 나머지 `PROPOSED` Slot을 `EXPIRED`로 기록한다. 이 시점에는 Candidate 상태를 아직 `SCHEDULED`로 바꾸지 않는다.
- `CREATE_CALENDAR_EVENT`가 선택 Slot을 기준으로 Google Calendar Event를 동기 생성한다.
- 생성 성공 시에만 Candidate를 `SCHEDULED`로 전이한다. 실패하면 선택 Slot은 유지하고 Candidate는 `CANDIDATE_SELECTION_PENDING`에 남는다.
- 성공 후 Hermes는 `CALL_INTERVIEW_KIT_ABILITY`를 실행해 Kit를 저장하고, `SEND_INTERVIEW_KIT_EMAIL`로 Interviewer에게 전달한다. Calendar Event는 Candidate와 Interviewer의 확정 일정 전달에 사용한다.

### Step 6. Interview Completion Mock Event

- `POST /api/mock/interviews/{interviewId}/complete`가 실제 사람 면접 완료 Event를 수신한다.
- Spring Boot가 `SCHEDULED` → `INTERVIEW_COMPLETED` → `EVALUATION_PENDING`을 순서대로 기록한다.
- `INTERVIEW_COMPLETED`는 완료 사실을 남기는 중간 상태이며, Event 처리의 최종 Candidate 상태는 `EVALUATION_PENDING`이다.
- `PROCESS_INTERVIEW_COMPLETION` Audit을 남기고 필수 Interviewer Evaluation 대기로 전환한다.

### Step 7. Interviewer Evaluation과 Summary 생성

- Interviewer Evaluation Mock Event를 수신할 때마다 Spring Boot는 해당 InterviewAssignment의 Evaluation을 저장한다.
- Summary 생성 전 새로운 `eventId`가 같은 Assignment에 들어오면 기존 Evaluation을 갱신한다. 같은 `eventId` 재전송은 멱등 처리하며 Evaluation Version History는 만들지 않는다.
- 필수 Evaluation이 일부만 수신되었다면 `WAIT_FOR_EVALUATIONS`를 기록하고 Candidate는 `EVALUATION_PENDING`을 유지한다. 이는 실패가 아니다.
- 모든 필수 Evaluation이 있으면 Hermes가 `CALL_EVALUATION_SUMMARY_ABILITY`를 실행하고 Summary를 저장한다.
- Candidate는 `EVALUATION_SUMMARIZED`를 거쳐 `APPROVAL_PENDING`이 되며 Gate 2에서 AgentRun을 종료한다.

### Step 8. HR Approval과 결과 안내

- HR만 `HIRED`, `ON_HOLD`, `REJECTED` 중 하나를 승인할 수 있다.
- `HIRED` 또는 `REJECTED`가 승인된 뒤에만 `SEND_RESULT_EMAIL`이 Gmail 결과 안내를 실행한다. 이메일 실패가 승인 Decision이나 Candidate 상태를 되돌리지는 않는다.
- `ON_HOLD`에서는 결과 이메일을 보내지 않는다. `ON_HOLD` → `APPROVAL_PENDING` 복귀는 HR 전용 Resume API로만 가능하다.

## 6. Human-in-the-loop Gates

| Gate | Candidate 상태 | Hermes의 역할 | 사람의 책임 | 재개 조건 |
| --- | --- | --- | --- | --- |
| Gate 1 | `INTERVIEW_PLAN_READY` | Interview Plan과 추천 근거 제공 후 중단 | HR이 Human Interview 진행 및 실제 Interviewer를 확정 | HR Human Interview Confirm 성공 |
| Gate 2 | `APPROVAL_PENDING` | Evaluation Summary와 참고 Recommendation 제공 후 중단 | HR이 `HIRED`, `ON_HOLD`, `REJECTED`를 결정 | HR Approval 성공 |

`ON_HOLD`는 추가 Human-in-the-loop 상태다. Hermes는 자동으로 재개할 수 없고, HR의 Resume 요청 후에만 `APPROVAL_PENDING`으로 복귀한다.

## 7. Agent Action Types

Action은 Audit Timeline에서 업무 의미가 분명한 수준으로 유지한다. Controller, DB Row 단위의 세부 작업을 각각 Action으로 분할하지 않는다.

| 구간 | Action Type | 의미 |
| --- | --- | --- |
| 상태·계획 | `READ_CANDIDATE_STATE` | Candidate 상태와 다음 Action의 선행조건 조회 |
| 상태·계획 | `ANALYZE_ASSESSMENT` | Assessment의 핵심 근거를 계획 입력으로 정리 |
| 상태·계획 | `CALL_INTERVIEW_PLAN_ABILITY` | Interview Plan Ability 호출 |
| 상태·계획 | `SAVE_INTERVIEW_PLAN` | 검증된 Plan 저장 및 상태 전이 요청 |
| Scheduling | `CHECK_INTERVIEWER_CALENDAR` | 확정 Interviewer의 공통 가능시간 조회 |
| Scheduling | `CREATE_SCHEDULE_SLOTS` | Candidate가 선택할 Slot 생성 |
| Scheduling | `SEND_SCHEDULE_EMAIL` | Candidate에게 Slot 선택 안내 전달 |
| 선택·확정 | `PROCESS_CANDIDATE_SELECTION` | Candidate Mock Event 검증 및 Slot 선택 기록 |
| 선택·확정 | `CREATE_CALENDAR_EVENT` | 선택 Slot으로 Google Calendar Event 생성 |
| Kit | `CALL_INTERVIEW_KIT_ABILITY` | Interview Kit Ability 호출 및 결과 검증 |
| Kit | `SEND_INTERVIEW_KIT_EMAIL` | Interviewer에게 Interview Kit 전달 |
| 완료·평가 | `PROCESS_INTERVIEW_COMPLETION` | 사람 면접 완료 Event와 상태 전이 기록 |
| 완료·평가 | `WAIT_FOR_EVALUATIONS` | 필수 Evaluation 수신 대기 이유 기록 |
| 완료·평가 | `CALL_EVALUATION_SUMMARY_ABILITY` | 모든 필수 Evaluation을 요약하는 Ability 호출 |
| 승인 | `REQUEST_HR_APPROVAL` | HR Dashboard에 Summary와 승인 필요 상태 제공 |
| 결과 안내 | `SEND_RESULT_EMAIL` | HR이 승인한 합격 또는 불합격 결과 전달 |

`SAVE_INTERVIEW_PLAN`, 상태 전이, Mock Event 검증은 Hermes의 직접 DB 수정이 아니라 Spring Boot API 또는 Domain Service 호출 결과로만 수행한다.

## 8. State-based Action Rules

| Candidate 상태 | Hermes가 실행하거나 기다릴 수 있는 Action | 상태 전이 또는 중단 규칙 |
| --- | --- | --- |
| `AI_INTERVIEW_COMPLETED` | `READ_CANDIDATE_STATE`, `ANALYZE_ASSESSMENT`, `CALL_INTERVIEW_PLAN_ABILITY`, `SAVE_INTERVIEW_PLAN` | 검증 성공 시 `INTERVIEW_PLAN_READY` |
| `INTERVIEW_PLAN_READY` | Gate 1 대기 | HR Confirm 전에는 Scheduling 또는 Interview 생성 금지 |
| `HUMAN_INTERVIEW_CONFIRMED` | `CHECK_INTERVIEWER_CALENDAR`, `CREATE_SCHEDULE_SLOTS` | Calendar 조회 시작 시 `SCHEDULING` |
| `SCHEDULING` | Calendar 조회 재시도 또는 완료 확인 | Slot 생성 성공 시 `SLOT_PROPOSED` |
| `SLOT_PROPOSED` | `SEND_SCHEDULE_EMAIL` | 안내 완료 후 `CANDIDATE_SELECTION_PENDING` |
| `CANDIDATE_SELECTION_PENDING` | Candidate Event 대기, 선택된 Slot의 `CREATE_CALENDAR_EVENT` 재시도 | Calendar 성공 전에는 `SCHEDULED` 금지 |
| `SCHEDULED` | Kit 미생성 시 `CALL_INTERVIEW_KIT_ABILITY`, `SEND_INTERVIEW_KIT_EMAIL`; 완료 Event 대기 | Interview Completion Event 전까지 평가 수집 금지 |
| `INTERVIEW_COMPLETED` | 완료 기록 직후 평가 대기 준비 | 중간 기록 상태로 즉시 `EVALUATION_PENDING` 전이 |
| `EVALUATION_PENDING` | `WAIT_FOR_EVALUATIONS`, 모든 필수 평가 수신 시 `CALL_EVALUATION_SUMMARY_ABILITY` | 일부 평가만 있으면 상태 유지 |
| `EVALUATION_SUMMARIZED` | `REQUEST_HR_APPROVAL` | 완료 시 `APPROVAL_PENDING` |
| `APPROVAL_PENDING` | Gate 2 대기 | Hermes는 Decision을 만들 수 없음 |
| `ON_HOLD` | HR Resume 대기 | HR만 `APPROVAL_PENDING`으로 복귀 가능 |
| `HIRED` | 필요 시 한 번의 `SEND_RESULT_EMAIL` 결과 확인·재시도 | Terminal State, 상태 변경 금지 |
| `REJECTED` | 필요 시 한 번의 `SEND_RESULT_EMAIL` 결과 확인·재시도 | Terminal State, 상태 변경 금지 |

## 9. Failure and Retry

| 상황 | AgentAction / 상태 처리 | 재시도 규칙 |
| --- | --- | --- |
| Agentria Ability 실패 | 해당 Ability Action을 `FAILED`로 기록하고 Candidate는 기존 상태를 유지 | HR이 Audit에서 원인을 확인한 뒤 새 AgentRun으로 재실행 가능 |
| Google Calendar 공통시간 조회 실패 | `CHECK_INTERVIEWER_CALENDAR`를 `FAILED`로 기록. Slot을 만들지 않으며 `SLOT_PROPOSED` 또는 `CANDIDATE_SELECTION_PENDING`으로 진행하지 않음 | 동일 Scheduling 맥락에서 재시도. 이미 `SCHEDULING`으로 진입했다면 그 상태를 유지 |
| Calendar Event 생성 실패 | `CREATE_CALENDAR_EVENT`를 `FAILED`로 기록. 선택 Slot은 `SELECTED`로 유지하고 Candidate는 `CANDIDATE_SELECTION_PENDING`에 유지 | `calendar:interview:{interviewId}` idempotencyKey로 안전하게 재시도 |
| 일정 또는 Kit Gmail 발송 실패 | 해당 메일 Action을 `FAILED`로 기록 | 업무 상태를 되돌리지 않고, 동일 메시지 목적의 Key로 재시도 가능 |
| 결과 Gmail 발송 실패 | `SEND_RESULT_EMAIL`을 `FAILED`로 기록 | HR Approval과 `HIRED`·`REJECTED` Decision은 유지하고, 결과 메일만 안전하게 재시도 |
| 필수 Evaluation 미수신 | `WAIT_FOR_EVALUATIONS`로 대기 이유 기록, Candidate `EVALUATION_PENDING` 유지 | 실패가 아니며 Event 수신 시 다시 평가 완료 여부 확인 |
| Summary 생성 후 Evaluation 정정 요청 | `INVALID_STATE_TRANSITION`으로 거부 | Summary와 Approval 판단 근거를 바꾸지 않음 |

## 10. Idempotency

모든 Key는 이메일 주소, 평가 원문, Secret을 포함하지 않는다. Mock Event는 동일 Event ID·동일 payload이면 기존 결과를 반환하고, 동일 ID·다른 payload이면 `DUPLICATE_EXTERNAL_EVENT`로 처리한다. 외부 Event의 처리 이력은 기존 Agent Audit `correlationId`(`mock:{eventType}:{eventId}`)로도 추적한다.

| 대상 | 중복 방지 기준 | 처리 방식 |
| --- | --- | --- |
| Interview Plan Ability | Candidate + 유효 Assessment | 같은 유효 Assessment에 Plan이 있으면 새 Plan을 만들지 않고 기존 결과를 사용 |
| Candidate Selection | `eventId`, `schedule_slots.candidate_selection_event_id` | 같은 Event는 Slot을 다시 선택하거나 다른 Slot을 만료시키지 않음 |
| Calendar Event 생성 | `calendar:interview:{interviewId}`, `interviews.calendar_event_id` | 같은 Interview에 Event 하나만 생성. 실패 Action은 같은 Key로 재시도 |
| Interview Kit 생성 | Interview + Kit 생성 완료 여부 | 같은 Interview에 Kit를 다시 생성하지 않고 저장된 Kit를 사용 |
| Interviewer Evaluation | `eventId` → `externalEventId`, InterviewAssignment | 같은 Event는 현재 Evaluation 반환. Summary 전 새로운 Event는 기존 Evaluation을 갱신하며 새 Row·Version을 만들지 않음 |
| Evaluation Summary 생성 | Interview + 모든 required Evaluation 존재 + Summary 생성 완료 여부 | Summary가 있으면 재생성하지 않음 |
| 일정 안내 이메일 | `schedule-email:interview:{interviewId}` | 같은 Interview의 같은 일정 안내는 한 번만 발송 |
| 결과 이메일 | `result-email:candidate:{candidateId}:{decision}` | `HIRED` 또는 `REJECTED` Decision별 한 번만 발송 |

## 11. Audit Timeline

HR Frontend는 Candidate별로 Trigger, Action, 실행 상태, 상태 전이 전후, 판단 근거 요약, 외부 참조, 재시도·멱등 여부를 시간순으로 보여야 한다. Raw Prompt, API Key, OAuth Token, 전체 이메일 본문은 노출하지 않는다.

아래는 `C001`의 예시 Timeline이다. `WAITING_FOR_HUMAN`과 `WAITING_FOR_EXTERNAL_EVENT`는 화면용 대기 표시이며, 별도 AgentAction Status가 아니다.

| 시각 | 구분 | 상태 | 표시할 정보 |
| --- | --- | --- | --- |
| 18:31:01 | `ASSESSMENT_RECEIVED` | `COMPLETED` | ViewinterHR Mock Assessment 수신, `AI_INTERVIEW_COMPLETED` |
| 18:31:04 | `CALL_INTERVIEW_PLAN_ABILITY` | `COMPLETED` | 추가 검증 역량 2개, 추천 역할 2개 |
| 18:31:06 | `INTERVIEW_PLAN_READY` | `WAITING_FOR_HUMAN` | Gate 1: HR Human Interview Confirm 필요 |
| 18:35:22 | `HR_INTERVIEW_CONFIRMED` | `COMPLETED` | 실제 Interviewer 2명 확정, `HUMAN_INTERVIEW_CONFIRMED` |
| 18:35:25 | `CHECK_INTERVIEWER_CALENDAR` | `COMPLETED` | 공통 가능시간 조회 성공 |
| 18:35:29 | `CREATE_SCHEDULE_SLOTS` | `COMPLETED` | `PROPOSED` Slot 3개 생성 |
| 18:35:31 | `SEND_SCHEDULE_EMAIL` | `COMPLETED` | Candidate Slot 선택 안내 발송 |
| 18:35:32 | `CANDIDATE_SELECTION_PENDING` | `WAITING_FOR_EXTERNAL_EVENT` | Candidate Mock Event 대기 |
| 19:02:14 | `PROCESS_CANDIDATE_SELECTION` | `COMPLETED` | `S001` 선택, Event ID 멱등 검증 완료 |
| 19:02:15 | `CREATE_CALENDAR_EVENT` | `COMPLETED` | Calendar Event ID 및 `SCHEDULED` 전이 |
| 19:02:18 | `CALL_INTERVIEW_KIT_ABILITY` | `COMPLETED` | Kit Structured JSON 저장 |
| 19:02:20 | `SEND_INTERVIEW_KIT_EMAIL` | `COMPLETED` | Interviewer 2명에게 Kit 전달 |
| 20:10:00 | `PROCESS_INTERVIEW_COMPLETION` | `COMPLETED` | `INTERVIEW_COMPLETED` → `EVALUATION_PENDING` |
| 20:18:03 | `WAIT_FOR_EVALUATIONS` | `WAITING_FOR_EXTERNAL_EVENT` | 필수 Evaluation 1/2 수신 |
| 20:25:41 | `CALL_EVALUATION_SUMMARY_ABILITY` | `COMPLETED` | 필수 Evaluation 2/2 수신, Summary 저장 |
| 20:25:44 | `REQUEST_HR_APPROVAL` | `WAITING_FOR_HUMAN` | Gate 2: HR 최종 Decision 필요 |
| 20:32:10 | `HR_APPROVED_HIRED` | `COMPLETED` | `HIRED` 승인 |
| 20:32:12 | `SEND_RESULT_EMAIL` | `COMPLETED` | 합격 결과 이메일 발송 |

## 12. MVP Simplifications

- MCP 전환은 향후 가능하지만 MVP의 필수 요구사항이 아니다.
- Candidate UI와 Interviewer UI는 제공하지 않으며 Mock Event API로 참여한다.
- Queue, Kafka, Redis, Message Broker를 추가하지 않는다.
- Rescheduling, Candidate 선택 Slot 변경·취소, Interview Cancellation은 지원하지 않는다.
- Candidate당 Human Interview는 하나만 운영한다.
- InterviewAssignment당 Evaluation은 하나만 유지하며, Summary 생성 전 정정만 허용한다.
- Evaluation Version History, Interview Kit Version History를 구현하지 않는다.
- Hermes는 완전 자율 Agent가 아니라 상태 기반의 제한된 Action만 수행한다.
- 최종 채용 Decision과 `ON_HOLD` 재개는 항상 HR이 수행한다.

## 13. Open Questions

MVP의 Domain Flow와 Human Approval 경계는 확정됐다. 실제 Hermes–Agentria 연결 구현 전에 다음 Integration 수준의 사항만 확정하면 된다.

- Agentria Bridge REST API의 인증 방식, timeout, 재시도 횟수와 오류 응답 계약
- 3개 Ability Structured JSON의 schema version, 필수 필드, 검증 실패 응답 규칙
- Queue 없이 AgentRun을 실행할 때의 backend 실행 방식과 운영자 재시도 정책(수동 재실행 범위, 최대 시도 횟수, Audit 표시 기준)
