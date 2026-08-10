# Flowinter Domain Model

## 1. Domain Overview

Flowinter는 ViewinterHR 형식의 AI 평가 결과를 수신한 뒤부터 Human Interview 운영과 HR 승인까지를 담당하는 Recruiting Operations Domain이다. 이 문서는 특정 외부 제품의 제공 범위를 단정하지 않고, **Flowinter 프로젝트에서 담당하는 영역**을 정의한다.

Candidate는 Workflow의 중심 Aggregate이며 하나의 Job에 지원한다. Candidate에 연결된 Assessment를 기반으로 Agent가 InterviewPlan을 생성할 수 있다. 이 Plan은 Human Interview의 필요성을 **추천**할 뿐이며, HR이 실제 Human Interview 진행과 면접관을 승인해야 Interview와 Scheduling이 시작된다.

MVP에서 Interview Kit과 Evaluation Summary는 독립 Aggregate가 아니다. 각각 InterviewPlan/Assessment를 근거로 생성되는 Interview의 산출물과 Evaluation들의 취합 산출물로 보관한다. 향후 재사용·버전 관리 요구가 커질 때에만 별도 Domain으로 분리한다.

```text
Job
└─ Candidate (Workflow Aggregate Root)
   ├─ Assessment (ViewinterHR Mock 결과)
   ├─ InterviewPlan (Agent 제안, HR 확인 대상)
   ├─ Interview
   │  ├─ ScheduleSlot
   │  ├─ Interviewer (배정 관계)
   │  ├─ Interview Kit 산출물
   │  └─ Evaluation (면접관별) → Evaluation Summary 산출물
   └─ Approval (HR 결정 이력)

Candidate
└─ AgentRun
   └─ AgentAction
```

- `Job`은 모집 포지션의 기준 정보를 제공한다.
- `Candidate`는 Candidate Status와 관련 Domain을 묶어 Workflow 일관성을 지킨다.
- `Interviewer`는 여러 Interview에 배정될 수 있다. MVP의 Interview–Interviewer 다대다 관계의 물리적 표현은 ERD에서 결정한다.
- `ScheduleSlot`은 Interview에 제안된 시간과 Candidate Mock Event의 선택 결과를 나타낸다.
- `Approval`은 보류를 포함한 HR 결정 이력을 남긴다. `ON_HOLD`는 재검토를 위해 `APPROVAL_PENDING`으로 돌아갈 수 있다.
- `AgentRun`과 `AgentAction`은 업무 데이터와 별도로 모든 Agent 실행과 근거를 추적한다.

## 2. Aggregate / Entity Definition

### 2.1 Job

- **Name**: Job
- **Purpose**: Candidate 평가와 InterviewPlan의 기준이 되는 채용 포지션 정보를 관리한다.
- **주요 필드**: `id`, `title`, `departmentName`, `jobCode`, `hiringManagerReference`, `requiredCompetencies`, `status`, `createdAt`, `updatedAt`
- **관계**: 하나의 Job은 여러 Candidate를 가진다. Candidate의 Assessment와 InterviewPlan은 Job을 참조한다.
- **생성 시점**: HR이 Candidate Workflow를 시작하기 전에 대상 포지션을 등록하거나 Mock 데이터와 함께 식별할 때 생성한다.
- **변경 가능한 상태**: `ACTIVE`, `CLOSED`. MVP에서는 `ACTIVE` Job만 새 Workflow를 시작할 수 있다.
- **책임**: 포지션명, 소속, 요구 역량 등 최소한의 직무 맥락을 제공한다. 지원자 평가 결과나 최종 채용 결정을 보관하지 않는다.

### 2.2 Candidate

- **Name**: Candidate
- **Purpose**: 하나의 지원자에 대한 Recruiting Operations Workflow와 Candidate Status를 관리하는 Aggregate Root다.
- **주요 필드**: `id`, `jobId`, `externalCandidateReference`, `displayName`, `email`, `status`, `statusChangedAt`, `createdAt`, `updatedAt`
- **관계**: 하나의 Candidate는 MVP에서 하나의 Assessment, 하나의 현재 InterviewPlan, 하나의 Human Interview, 여러 Approval 및 여러 AgentRun과 연결된다.
- **생성 시점**: ViewinterHR Mock Assessment를 처음 정상 수신하여 Candidate 식별자와 Job이 연결될 때 생성한다.
- **변경 가능한 상태**: 3절의 Candidate Status 전체. 상태 변경은 4절의 허용 Transition을 통해서만 수행한다.
- **책임**: Workflow 상태 전이, 관련 Domain의 소유 관계, 최종 결과 상태를 관리한다. 이메일 발송이나 Calendar 호출 같은 외부 작업의 세부 구현은 담당하지 않는다.

`displayName`과 `email`은 안내와 HR 식별에 필요한 최소 개인정보로 한정한다. 이력서 원문, 상세 주소, 주민등록번호 등 불필요한 개인정보는 이 Domain에 저장하지 않는다.

### 2.3 Assessment

- **Name**: Assessment
- **Purpose**: Flowinter가 수신한 ViewinterHR 형식의 AI 면접·역량 평가 결과와 수신 근거를 보관한다.
- **주요 필드**: `id`, `candidateId`, `source`, `externalReferenceId`, `completedAt`, `receivedAt`, `competencyResults`, `strengthSummary`, `concernSummary`, `structuredResult`, `payloadHash`, `status`
- **관계**: Candidate에 속하며 InterviewPlan의 입력 근거가 된다. 하나의 Candidate는 MVP에서 하나의 유효 Assessment를 가진다.
- **생성 시점**: ViewinterHR Mock Adapter가 유효한 평가 결과를 처음 수신할 때 생성한다.
- **변경 가능한 상태**: `RECEIVED`, `VALIDATED`, `INVALID`. 평가 내용 자체는 수신 후 변경하지 않으며, 검증 상태와 수신 메타데이터만 변경할 수 있다.
- **책임**: 외부 평가 결과의 출처와 구조화된 요약을 보존하고, 동일 수신 요청을 식별한다. 평가 결과로 채용 합격·불합격을 결정하지 않는다.

### 2.4 InterviewPlan

- **Name**: InterviewPlan
- **Purpose**: Assessment를 분석해 추가 검증 필요 역량, 추천 면접관 역할, 권장 면접시간을 구조화하고 HR의 Human Interview 승인 판단을 지원한다.
- **주요 필드**: `id`, `candidateId`, `assessmentId`, `planVersion`, `recommendedHumanInterview`, `verificationCompetencies`, `recommendedInterviewerRoles`, `recommendedDurationMinutes`, `reasoning`, `structuredResult`, `status`, `generatedAt`, `confirmedAt`, `confirmedByReference`
- **관계**: Candidate와 Assessment를 참조하며, HR 확인 후 Interview의 계획 근거가 된다.
- **생성 시점**: Hermes가 `CALL_INTERVIEW_PLAN_ABILITY`를 통해 Interview Plan Ability 결과를 검증·저장할 때 생성한다.
- **변경 가능한 상태**: `GENERATED`, `HR_CONFIRMED`, `SUPERSEDED`.
- **책임**: Agent의 추천과 근거를 보존한다. `recommendedHumanInterview`는 추천 정보일 뿐이며, 이 값만으로 Candidate를 `HUMAN_INTERVIEW_CONFIRMED`로 전이시킬 수 없다.

### 2.5 Interviewer

- **Name**: Interviewer
- **Purpose**: 추천 역할을 실제 사람과 연결하고 Calendar 및 Interview Kit 전달 대상을 식별한다.
- **주요 필드**: `id`, `displayName`, `email`, `role`, `departmentName`, `calendarReference`, `availabilityEnabled`, `status`, `createdAt`, `updatedAt`
- **관계**: 하나의 Interviewer는 여러 Interview에 배정될 수 있고, 한 Interview에는 여러 Interviewer가 배정될 수 있다. Interviewer별 Evaluation은 Interview에 연결된다.
- **생성 시점**: HR이 실제 면접관 후보를 관리하거나 배정 대상으로 선택할 때 생성 또는 식별한다.
- **변경 가능한 상태**: `ACTIVE`, `INACTIVE`. `ACTIVE`이면서 `availabilityEnabled`인 Interviewer만 공통 가능시간 탐색 대상이 될 수 있다.
- **책임**: 면접관 역할, Calendar 참조 정보, 최소 연락처를 제공한다. 면접관은 MVP에서 Flowinter Frontend를 사용하지 않는다.

### 2.6 Interview

- **Name**: Interview
- **Purpose**: HR이 확정한 Human Interview의 일정 조율, 진행, Kit, 평가 취합을 하나로 관리한다.
- **주요 필드**: `id`, `candidateId`, `interviewPlanId`, `assignedInterviewerReferences`, `durationMinutes`, `status`, `selectedScheduleSlotId`, `calendarEventReference`, `scheduledStartAt`, `scheduledEndAt`, `interviewKit`, `kitGeneratedAt`, `evaluationSummary`, `summaryGeneratedAt`, `createdAt`, `updatedAt`
- **관계**: Candidate와 InterviewPlan에 속하고, 여러 ScheduleSlot 및 Evaluation을 가진다. 여러 Interviewer와 배정 관계를 가진다. Approval은 이 Interview의 Evaluation Summary를 근거로 생성된다.
- **생성 시점**: HR이 Human Interview 진행과 실제 면접관을 함께 확인하여 Candidate가 `HUMAN_INTERVIEW_CONFIRMED` 상태가 될 때 생성한다.
- **변경 가능한 상태**: `PLANNING`, `SCHEDULING`, `SCHEDULED`, `COMPLETED`, `EVALUATION_PENDING`, `EVALUATION_SUMMARIZED`.
- **책임**: Candidate Status와 정합되는 Interview 진행 정보를 관리한다. `interviewKit`과 `evaluationSummary`는 Structured JSON으로 저장하고 각각의 입력 근거를 참조한다.

### 2.7 ScheduleSlot

- **Name**: ScheduleSlot
- **Purpose**: 공통 Calendar 가능시간으로 제안된 후보 시간과 Candidate Mock Event의 선택 결과를 관리한다.
- **주요 필드**: `id`, `interviewId`, `startAt`, `endAt`, `timezone`, `status`, `proposedAt`, `selectedAt`, `candidateSelectionExternalReference`, `createdAt`
- **관계**: 하나의 Interview에 여러 ScheduleSlot이 속한다. 선택된 Slot 하나만 Interview의 `selectedScheduleSlotId`가 될 수 있다.
- **생성 시점**: Hermes가 배정된 모든 Interviewer의 Calendar를 확인해 공통 가능시간을 계산할 때 생성한다.
- **변경 가능한 상태**: `PROPOSED`, `SELECTED`, `EXPIRED`, `UNAVAILABLE`. MVP에서는 `SELECTED` Slot만 Calendar Event 생성의 입력이 된다.
- **책임**: 시간 제안과 외부 Candidate 선택 Event의 연결을 담당한다. Candidate UI를 제공하거나 직접 UI 입력을 받지 않는다.

### 2.8 Evaluation

- **Name**: Evaluation
- **Purpose**: Interviewer가 제출한 Human Interview 평가를 구조화해 보관하고 Evaluation Summary의 입력으로 제공한다.
- **주요 필드**: `id`, `interviewId`, `interviewerId`, `externalReferenceId`, `submittedAt`, `competencyRatings`, `strengths`, `concerns`, `recommendation`, `structuredResult`, `status`, `payloadHash`
- **관계**: Interview와 Interviewer를 참조한다. 하나의 Interview는 필수 Interviewer별 Evaluation을 가진다.
- **생성 시점**: Interviewer Evaluation Mock API/Event를 유효하게 수신할 때 생성한다.
- **변경 가능한 상태**: `RECEIVED`, `VALIDATED`, `INVALID`. 수신된 평가 내용은 변경하지 않고, 정정 이벤트는 별도 외부 참조를 가진 새 수신으로 처리하는 정책을 ERD 전에 결정한다.
- **책임**: 면접관 평가의 출처·구조·수신 상태를 보존한다. 최종 결과를 자동 결정하지 않는다.

### 2.9 Approval

- **Name**: Approval
- **Purpose**: HR의 합격, 보류, 불합격 결정을 근거와 함께 이력으로 보관한다.
- **주요 필드**: `id`, `candidateId`, `interviewId`, `evaluationSummarySnapshot`, `decision`, `reason`, `approvedByReference`, `approvedAt`, `createdAt`
- **관계**: Candidate에 속하며 해당 Interview의 Evaluation Summary를 참조하거나 승인 시점의 Snapshot을 보관한다. Candidate는 보류 후 재승인될 수 있으므로 여러 Approval을 가진다.
- **생성 시점**: HR이 `APPROVAL_PENDING`에서 `HIRED`, `ON_HOLD`, `REJECTED` 중 하나를 명시적으로 승인할 때 생성한다.
- **변경 가능한 상태**: Approval 레코드는 생성 후 불변으로 취급한다. 보류 재검토 또는 새 최종 결정은 새 Approval 레코드로 남긴다.
- **책임**: Human-in-the-loop 결정의 주체·시각·근거를 증명한다. Agent는 Approval을 생성하거나 결정을 변경할 수 없다.

### 2.10 AgentRun

- **Name**: AgentRun
- **Purpose**: 하나의 Candidate에 대해 Hermes가 수행한 하나의 Agent 실행 세션을 기록한다.
- **주요 필드**: `id`, `candidateId`, `triggerType`, `triggerReference`, `status`, `workflowStatusBefore`, `workflowStatusAfter`, `startedAt`, `completedAt`, `requestedByReference`, `contextSummary`, `errorSummary`
- **관계**: Candidate에 속하며 하나 이상의 AgentAction을 가진다. Assessment, InterviewPlan, Interview 등은 필요한 경우 요약·참조로 연결한다.
- **생성 시점**: HR의 Agent 실행 요청 또는 허용된 외부 Event 수신으로 Hermes Orchestration이 시작될 때 생성한다.
- **변경 가능한 상태**: `PENDING`, `RUNNING`, `SUCCEEDED`, `FAILED`, `CANCELLED`.
- **책임**: 실행 세션의 시작·종료, 상태 변화, 오류 요약을 기록한다. 세부 행동은 AgentAction으로 분리한다.

### 2.11 AgentAction

- **Name**: AgentAction
- **Purpose**: AgentRun 내부에서 실행된 개별 Ability 호출, Domain 작업, 외부 Integration 작업의 처리와 판단 근거를 기록한다.
- **주요 필드**: `id`, `agentRunId`, `sequence`, `actionType`, `status`, `startedAt`, `completedAt`, `inputSummary`, `outputSummary`, `reason`, `errorMessage`, `externalReferenceId`
- **관계**: 하나의 AgentAction은 하나의 AgentRun에 속한다. 필요 시 Assessment, InterviewPlan, Interview, ScheduleSlot, Approval의 식별자를 요약으로 참조한다.
- **생성 시점**: Hermes가 하나의 Tool 또는 Ability 실행을 결정할 때 생성한다.
- **변경 가능한 상태**: `PENDING`, `RUNNING`, `SUCCEEDED`, `FAILED`, `SKIPPED`.
- **책임**: 실행 순서와 결과를 감사 가능하게 남긴다. `inputSummary`, `outputSummary`, `reason`, `errorMessage`에는 실제 개인정보와 Secret 전문을 저장하지 않는다.

MVP의 대표 `actionType`은 다음과 같다.

| actionType | 목적 |
| --- | --- |
| `ANALYZE_ASSESSMENT` | Assessment의 구조화된 결과를 분석한다. |
| `CALL_INTERVIEW_PLAN_ABILITY` | Interview Plan Ability를 실행한다. |
| `CHECK_INTERVIEWER_CALENDAR` | 확정된 Interviewer의 공통 가능시간을 탐색한다. |
| `SEND_SCHEDULE_REQUEST` | Candidate의 시간 선택을 위한 외부 요청 또는 Mock Event 대기 상태를 만든다. |
| `CREATE_CALENDAR_EVENT` | 선택된 ScheduleSlot으로 Google Calendar Event를 생성한다. |
| `GENERATE_INTERVIEW_KIT` | Interview Kit Ability를 실행한다. |
| `SUMMARIZE_EVALUATIONS` | Evaluation Summary Ability를 실행한다. |
| `REQUEST_HR_APPROVAL` | HR Dashboard에 승인 대기 상태와 근거를 제공한다. |
| `SEND_RESULT_EMAIL` | HR이 승인한 합격 또는 불합격 결과를 Gmail으로 안내한다. |

## 3. Candidate Status

다음 상태는 Candidate Aggregate의 공식 Workflow 상태다. `HUMAN_INTERVIEW_CONFIRMED`는 Agent 추천이 아닌 HR의 명시적 승인 이후에만 진입한다. `ON_HOLD`는 Terminal State가 아니다.

| 상태 | 의미 | 진입 조건 | 가능한 다음 상태 | 전이를 발생시키는 Actor |
| --- | --- | --- | --- | --- |
| `AI_INTERVIEW_COMPLETED` | 유효한 ViewinterHR Mock Assessment가 수신된 상태 | Assessment가 `VALIDATED`가 됨 | `INTERVIEW_PLAN_READY` | ViewinterHR Mock Event 수신, Hermes 기록 |
| `INTERVIEW_PLAN_READY` | 추가 검증 역량·추천 역할·근거를 가진 InterviewPlan이 생성된 상태 | InterviewPlan이 `GENERATED`로 저장됨 | `HUMAN_INTERVIEW_CONFIRMED` | Hermes Agent |
| `HUMAN_INTERVIEW_CONFIRMED` | HR이 Human Interview 진행과 실제 Interviewer 구성을 승인한 상태 | HR이 Plan과 Interviewer 배정을 확인함 | `SCHEDULING` | HR |
| `SCHEDULING` | 배정된 Interviewer의 공통 가능시간을 탐색 중인 상태 | HR 확인 후 Hermes가 Calendar 탐색을 시작함 | `SLOT_PROPOSED` | Hermes Agent |
| `SLOT_PROPOSED` | Candidate에게 제안할 ScheduleSlot이 생성된 상태 | 하나 이상의 `PROPOSED` ScheduleSlot이 생성됨 | `CANDIDATE_SELECTION_PENDING` | Hermes Agent |
| `CANDIDATE_SELECTION_PENDING` | Candidate의 선택 Mock Event를 대기하는 상태 | Schedule request Action이 성공함 | `SCHEDULED` | Candidate Mock Event, Hermes Agent |
| `SCHEDULED` | 선택 Slot에 대한 Calendar Event 및 일정 안내가 완료된 상태 | Candidate 선택 Event 검증 후 Calendar Event 생성 및 일정 안내가 성공함 | `INTERVIEW_COMPLETED` | Hermes Agent |
| `INTERVIEW_COMPLETED` | Human Interview가 종료된 상태 | HR이 면접 완료를 확인함 | `EVALUATION_PENDING` | HR |
| `EVALUATION_PENDING` | 필수 Interviewer의 Evaluation Mock Event를 대기하는 상태 | Interview 완료 후 평가 수집을 시작함 | `EVALUATION_SUMMARIZED` | Interviewer Mock Event, Hermes Agent |
| `EVALUATION_SUMMARIZED` | 모든 필수 평가를 기반으로 Evaluation Summary가 생성된 상태 | 필수 Evaluation이 검증되고 Summary Ability가 성공함 | `APPROVAL_PENDING` | Hermes Agent |
| `APPROVAL_PENDING` | HR의 최종 판단을 대기하는 상태 | 승인 요청 Action이 성공함 | `HIRED`, `ON_HOLD`, `REJECTED` | HR |
| `ON_HOLD` | HR이 추가 검토를 위해 결정을 보류한 상태 | HR이 보류 Approval을 생성함 | `APPROVAL_PENDING` | HR |
| `HIRED` | HR이 합격을 명시적으로 승인한 상태 | HR이 합격 Approval을 생성함 | 없음 (Terminal) | HR |
| `REJECTED` | HR이 불합격을 명시적으로 승인한 상태 | HR이 불합격 Approval을 생성함 | 없음 (Terminal) | HR |

## 4. State Transition Rules

허용되는 Candidate Status Transition은 다음과 같다.

```text
AI_INTERVIEW_COMPLETED
→ INTERVIEW_PLAN_READY
→ HUMAN_INTERVIEW_CONFIRMED
→ SCHEDULING
→ SLOT_PROPOSED
→ CANDIDATE_SELECTION_PENDING
→ SCHEDULED
→ INTERVIEW_COMPLETED
→ EVALUATION_PENDING
→ EVALUATION_SUMMARIZED
→ APPROVAL_PENDING
→ HIRED | ON_HOLD | REJECTED

ON_HOLD
→ APPROVAL_PENDING
```

- `INTERVIEW_PLAN_READY → HUMAN_INTERVIEW_CONFIRMED`는 HR만 실행할 수 있다. Hermes Agent는 Human Interview를 추천할 수 있지만 진행 여부를 최종 결정할 수 없다.
- `HUMAN_INTERVIEW_CONFIRMED → SCHEDULING` 이전에는 실제 Interviewer 배정이 완료되어야 한다.
- `CANDIDATE_SELECTION_PENDING → SCHEDULED`는 유효한 Candidate 선택 Mock Event, 선택 Slot 검증, Calendar Event 생성, 일정 안내 완료가 모두 충족될 때만 허용한다.
- `EVALUATION_PENDING → EVALUATION_SUMMARIZED`는 모든 필수 Interviewer Evaluation이 `VALIDATED`일 때만 허용한다.
- `APPROVAL_PENDING → HIRED | ON_HOLD | REJECTED`는 HR의 명시적인 Approval 생성과 함께만 허용한다.
- `ON_HOLD → APPROVAL_PENDING`은 추가 검토를 마친 HR이 재결정을 요청할 때만 허용한다. 기존 Approval은 변경하지 않고 이력을 유지한다.
- `HIRED`와 `REJECTED`는 Terminal State다. 이후에는 Candidate Status Transition이나 결과 이메일의 재발송을 허용하지 않는다.
- 위 목록에 없는 전이와 중간 단계를 건너뛰는 전이는 허용하지 않는다. 예를 들어 `INTERVIEW_PLAN_READY → SCHEDULED`, `SLOT_PROPOSED → HIRED`, `ON_HOLD → HIRED`는 모두 거부한다.

## 5. Agent Domain

`AgentRun`은 Candidate에 대한 하나의 Agent 실행 세션이고, `AgentAction`은 그 세션 안에서 실제로 실행된 한 건의 행동이다. 하나의 AgentRun은 여러 Action을 순서대로 가지며, Action의 성공 여부와 이유를 합쳐 Run의 최종 결과를 만든다.

```text
Candidate
└─ AgentRun (한 번의 Orchestration 세션)
   ├─ AgentAction: ANALYZE_ASSESSMENT
   ├─ AgentAction: CALL_INTERVIEW_PLAN_ABILITY
   └─ AgentAction: REQUEST_HR_APPROVAL
```

AgentRun은 `triggerType`과 `triggerReference`로 HR Dashboard의 실행 요청인지, Assessment·Candidate 선택·Evaluation Mock Event인지 구분한다. AgentAction은 최소한 `actionType`, `status`, `startedAt`, `completedAt`, `inputSummary`, `outputSummary`, `reason`, `errorMessage`, `externalReferenceId`를 가져야 한다.

Agent는 판단과 작업을 제안·실행·기록하지만 다음의 권한을 갖지 않는다.

- Human Interview 진행 여부의 최종 확정
- 실제 Interviewer 배정의 최종 확정
- `HIRED`, `ON_HOLD`, `REJECTED` Approval 생성
- HR 승인 없이 결과 이메일 발송

## 6. Idempotency Boundary

외부 Event 수신과 부수 효과가 있는 작업은 Domain 식별자와 외부 참조를 조합한 Idempotency Key로 한 번만 처리한다. 키 값 자체에 이메일 주소, 평가 원문, Secret을 포함하지 않는다.

| 중복 방지 대상 | 개념적 Idempotency Key | 처리 기준 |
| --- | --- | --- |
| ViewinterHR Mock Assessment 수신 | `Assessment.source + Assessment.externalReferenceId` | 동일 키의 수신은 기존 Assessment와 AgentRun을 반환하고 새 Candidate Workflow를 만들지 않는다. |
| Candidate 선택 Event 처리 | `Interview.id + ScheduleSlot.id + candidateSelectionExternalReference` | `PROPOSED` Slot 하나만 `SELECTED`로 만들며, 같은 선택 Event는 재처리하지 않는다. |
| Google Calendar Event 생성 | `Interview.id + CREATE_CALENDAR_EVENT` | Interview의 `calendarEventReference`가 존재하면 새 Event를 만들지 않는다. |
| Gmail 일정 안내 발송 | `Interview.id + recipientReference + SCHEDULE_NOTIFICATION` | 동일 Interview·수신자·안내 유형에는 한 번만 발송한다. |
| Interviewer Evaluation Event 수신 | `Interview.id + Interviewer.id + Evaluation.externalReferenceId` | 동일 Event는 기존 Evaluation을 반환하며 중복 평가를 만들지 않는다. |
| HR 결과 안내 발송 | `Approval.id + Candidate.id + RESULT_NOTIFICATION` | `HIRED` 또는 `REJECTED` Approval에만 한 번 발송하며 `ON_HOLD`에는 발송하지 않는다. |

## 7. Human-in-the-loop Boundary

| 주체 | 허용된 책임 | 허용되지 않는 책임 |
| --- | --- | --- |
| **Hermes Agent** | 다음 Tool/Ability 제안 및 실행, AI 평가 분석, 검증 역량·면접관 역할 추천, Calendar 공통시간 탐색, Interview Kit 생성, 평가요약 생성, 다음 행동 제안, 실행 기록 | Human Interview 진행 여부 최종 결정, 실제 Interviewer 확정, 최종 합격·보류·불합격 결정 |
| **Agentria Ability** | Interview Plan, Interview Kit, Evaluation Summary를 Structured JSON으로 생성하고 입력 근거를 반환 | HR 승인 또는 Candidate Status의 최종 결정 |
| **HR** | Human Interview 진행 확인, 실제 Interviewer 확정, Agent 결과 검토, 최종 합격·보류·불합격 결정, 보류 재검토 요청 | Agent의 판단 근거 없이 자동으로 처리되었다고 가정하거나 Agent에 최종 의사결정 권한을 위임 |
| **Candidate Mock Event** | 제안 Slot 중 시간 선택 이벤트 전달 | Flowinter Frontend에서 일정 선택 |
| **Interviewer Mock Event** | 구조화된 Evaluation 제출 이벤트 전달 | Flowinter Frontend에서 평가 제출 |

## 8. Domain Invariants

- 유효한 Assessment 없이 Candidate는 `AI_INTERVIEW_COMPLETED` 또는 그 이후 상태가 될 수 없다.
- HR이 Human Interview 진행과 실제 Interviewer를 확인하지 않으면 `HUMAN_INTERVIEW_CONFIRMED` 또는 `SCHEDULING`으로 전이할 수 없다.
- HR Approval 없이 Candidate는 `HIRED` 또는 `REJECTED`가 될 수 없다.
- Candidate가 유효한 ScheduleSlot을 선택하기 전에는 Google Calendar Event를 생성할 수 없다.
- 하나의 Interview에는 선택된 ScheduleSlot 하나와 Google Calendar Event 하나만 존재할 수 있다.
- 모든 필수 Interviewer Evaluation이 `VALIDATED`가 아니면 Evaluation Summary를 생성할 수 없다.
- `ON_HOLD` 상태에서는 결과 이메일을 발송할 수 없으며, 재결정하려면 `APPROVAL_PENDING`으로 먼저 돌아가야 한다.
- 동일한 최종 결과 이메일은 동일 Approval과 Candidate 조합에 대해 한 번만 전송할 수 있다.
- AgentRun 및 AgentAction은 입력·출력 요약과 판단 근거를 남겨야 하며, 개인정보와 Secret 전문을 로그에 저장할 수 없다.
- LLM/Ability 산출물은 검증 가능한 Structured JSON이어야 하며, 검증 실패한 산출물은 Candidate 상태를 전이시킬 수 없다.

## 9. Open Questions

- 하나의 Candidate가 재평가를 받거나 동일 Job에 재지원할 때 Assessment와 InterviewPlan의 버전을 어떻게 분리할지 결정이 필요하다.
- Interview–Interviewer 다대다 배정 관계를 별도 연결 Entity로 만들지, MVP에서 Interview 내 참조 목록으로 시작할지 ERD 단계에서 결정해야 한다.
- 면접관별 필수 Evaluation 판정 규칙, 평가 항목·점수 체계, 정정 Evaluation 수신 시 최신값 처리 정책이 필요하다.
- ScheduleSlot의 제안 개수, 만료 규칙, 시간대, Calendar 공통 가능시간의 기준 및 Candidate 선택 Mock Event 계약을 정해야 한다.
- `ON_HOLD` 이후 재검토를 시작할 수 있는 HR 권한과 Approval 사유의 필수 여부를 정해야 한다.
- AgentRun/AgentAction, Assessment, Evaluation의 보관 기간과 개인정보 마스킹 수준을 ERD 및 보안 설계 전에 확정해야 한다.
