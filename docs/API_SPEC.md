# Flowinter API Specification

## 1. API Design Principles

- 모든 API는 REST 스타일과 JSON 요청·응답을 사용하며 Base Path는 `/api`이다.
- API는 Entity를 직접 노출하지 않고, HR Dashboard와 Detail 화면에 필요한 Response DTO 관점으로 응답을 구성한다.
- MVP의 Web Frontend User는 HR 담당자 한 명이다. Candidate와 Interviewer는 별도 Frontend를 사용하지 않으며, 일정 선택·사람 면접 완료·면접관 평가는 Mock Event API를 통해 외부 Event로 처리한다.
- Agent는 분석·추천·외부 작업을 수행할 수 있으나, Human Interview 진행 확정, 면접관 확정, 최종 `HIRED`·`ON_HOLD`·`REJECTED` 결정은 HR 전용 API로만 수행한다.
- 외부 Event 및 외부 Side Effect는 Idempotency를 적용한다. 같은 외부 Event는 중복 Domain 데이터나 Workflow를 만들지 않는다.
- ViewinterHR, Candidate, Interviewer Mock API 및 Google Calendar·Gmail 연동은 Domain API와 분리된 Adapter 경계로 취급한다.
- Agent 실행은 비동기 완료를 전제한다. Agent 실행 시작 API의 성공 응답은 AgentRun이 생성되었음을 의미하며, Agent Workflow의 즉시 완료를 보장하지 않는다. 단, Calendar 공통시간 조회와 Calendar Event 생성은 MVP에서 별도 Queue나 Message Broker 없이 요청 처리 안에서 동기 HTTP Integration으로 실행한다.
- LLM/Ability 산출물은 Structured JSON으로 보관·전달하며, Raw Prompt, API Key, OAuth Token, 전체 이메일 본문은 API 응답에 포함하지 않는다.

## 2. Common Conventions

| 항목 | MVP 규칙 |
| --- | --- |
| Base URL | `/api` |
| Content-Type | 요청·응답 본문이 있는 API는 `application/json` |
| Timestamp Format | ISO-8601 문자열. 요청은 `Z` 또는 명시적 Offset을 허용한다. 예: `2026-08-10T09:00:00Z`, `2026-08-18T15:00:00+09:00` |
| 시간 표시 | 저장·응답은 UTC 기준이며, HR Frontend 표시 시 Asia/Seoul로 변환한다. `ScheduleSlot.timezone`에는 제안 기준 시간대를 함께 제공한다. |
| ID 표현 | 모든 식별자는 문자열로 응답한다. 예: `C001`, `I001`, UUID 형식 AgentRun ID |
| 상태값 | DB에는 `VARCHAR`, Spring Boot에는 `EnumType.STRING` 기반 Java Enum을 사용한다. PostgreSQL Native ENUM은 사용하지 않는다. |
| Candidate 이메일 | `email`은 연락처 필드이며 Candidate 식별자가 아니다. 단일 Unique 및 `(jobId, email)` 복합 Unique를 모두 두지 않는다. |
| 선택 ScheduleSlot | `interviews.selected_schedule_slot_id`는 사용하지 않는다. `schedule_slots.status = SELECTED`인 Row로 선택된 일정을 조회하며, Interview당 `SELECTED` Slot은 최대 하나여야 한다. |
| 외부 참조 | Calendar Event ID는 `interviews.calendar_event_id VARCHAR(255)`에 보관한다. Gmail Message ID 등의 일반 외부 참조는 `agent_actions.external_reference_id`를 사용하며 최대 `VARCHAR(500)`을 고려한다. |
| 목록 응답 | 단순 MVP 목록 응답은 배열 또는 `items` 배열을 사용한다. Demo Seed Data 규모가 작으므로 Candidate, Interview, AgentRun 목록에는 Pagination을 구현하지 않는다. `page`, `size`, `totalElements` 기반 Pagination은 Production 확장사항이다. |
| 인증 | 인증·권한 체계의 전체 구현은 MVP 범위 밖이다. 단, 명세상 HR 전용 Write API는 HR 담당자만 호출 가능한 경계로 정의한다. |

### Common Status Values

| 구분 | 값 |
| --- | --- |
| Job Status | `OPEN`, `CLOSED` |
| Candidate Status | `AI_INTERVIEW_COMPLETED`, `INTERVIEW_PLAN_READY`, `HUMAN_INTERVIEW_CONFIRMED`, `SCHEDULING`, `SLOT_PROPOSED`, `CANDIDATE_SELECTION_PENDING`, `SCHEDULED`, `INTERVIEW_COMPLETED`, `EVALUATION_PENDING`, `EVALUATION_SUMMARIZED`, `APPROVAL_PENDING`, `ON_HOLD`, `HIRED`, `REJECTED` |
| AgentRun Status | `PENDING`, `RUNNING`, `COMPLETED`, `FAILED` |
| AgentAction Status | `PENDING`, `RUNNING`, `COMPLETED`, `FAILED`, `SKIPPED` |
| ScheduleSlot Status | `PROPOSED`, `SELECTED`, `EXPIRED`, `UNAVAILABLE` |
| Approval Decision | `HIRED`, `ON_HOLD`, `REJECTED` |
| Evaluation Recommendation | `PASS`, `HOLD`, `FAIL` |

## 3. Common Error Response

모든 오류 응답은 다음 형식을 사용한다. 상세한 내부 예외, Secret, OAuth Token, Raw Prompt는 포함하지 않는다.

```json
{
  "code": "INVALID_STATE_TRANSITION",
  "message": "현재 Candidate 상태에서는 해당 작업을 수행할 수 없습니다.",
  "timestamp": "2026-08-10T09:00:00Z"
}
```

| Error Code | HTTP Status | 의미 |
| --- | --- | --- |
| `RESOURCE_NOT_FOUND` | `404` | 대상 Job, Candidate, Interview, Slot, AgentRun 등을 찾을 수 없음 |
| `INVALID_STATE_TRANSITION` | `409` | 현재 Candidate 또는 Interview 상태에서 허용되지 않는 작업 |
| `DUPLICATE_EXTERNAL_EVENT` | `409` | 다른 요청 내용으로 이미 처리된 외부 Event ID를 재사용함 |
| `DUPLICATE_RESOURCE` | `409` | Unique 제약을 위반하는 새 Domain 데이터 생성 시도 |
| `VALIDATION_ERROR` | `400` | 필수값, Enum 값, 참조 관계 등 요청 형식이 유효하지 않음 |
| `HUMAN_APPROVAL_REQUIRED` | `403` | HR 승인 전용 작업을 Agent 또는 비HR Actor가 수행하려 함 |
| `EXTERNAL_INTEGRATION_FAILED` | `502` | Mock/Google Calendar/Gmail 등 외부 Adapter 작업 실패 |
| `AGENT_EXECUTION_FAILED` | `500` | AgentRun 또는 AgentAction 실행 실패 |

## 4. Endpoint Summary

| # | Method | Path | Actor | Purpose |
| ---: | --- | --- | --- | --- |
| 1 | `GET` | `/api/dashboard` | HR | 전체 채용 진행 현황 조회 |
| 2 | `GET` | `/api/jobs` | HR | Demo Seed Job 목록 조회 |
| 3 | `GET` | `/api/jobs/{jobId}` | HR | Job 상세 조회 |
| 4 | `GET` | `/api/candidates` | HR | Candidate 목록 조회 |
| 5 | `GET` | `/api/candidates/{candidateId}` | HR | Candidate Detail 조회 |
| 6 | `POST` | `/api/mock/viewinter/assessments` | ViewinterHR Mock Adapter | AI 평가 Mock Event 수신 |
| 7 | `POST` | `/api/candidates/{candidateId}/agent-runs` | HR | Hermes Agent 실행 시작 |
| 8 | `GET` | `/api/candidates/{candidateId}/agent-runs` | HR | Candidate별 AgentRun 이력 조회 |
| 9 | `GET` | `/api/agent-runs/{agentRunId}` | HR | AgentRun 및 AgentAction Timeline 조회 |
| 10 | `GET` | `/api/candidates/{candidateId}/interview-plan` | HR | Interview Plan 조회 |
| 11 | `POST` | `/api/candidates/{candidateId}/human-interview/confirm` | HR | Human Interview 및 실제 면접관 확정 |
| 12 | `GET` | `/api/interviewers` | HR | Demo Seed Interviewer 목록 조회 |
| 13 | `POST` | `/api/interviews/{interviewId}/schedule/search` | HR | 공통 가능시간 탐색 및 Slot 제안 |
| 14 | `GET` | `/api/interviews/{interviewId}/schedule-slots` | HR | ScheduleSlot 목록 조회 |
| 15 | `POST` | `/api/mock/candidate/schedule-selections` | Candidate Mock Adapter | Candidate 시간 선택 Event 수신 |
| 16 | `GET` | `/api/interviews` | HR | Interview 목록 조회 |
| 17 | `GET` | `/api/interviews/{interviewId}` | HR | Interview 상세 조회 |
| 18 | `GET` | `/api/interviews/{interviewId}/kit` | HR | Interview Kit 조회 |
| 19 | `POST` | `/api/mock/interviews/{interviewId}/complete` | Interview Completion Mock Adapter | 사람 면접 완료 Event 수신 |
| 20 | `POST` | `/api/mock/interviewer/evaluations` | Interviewer Mock Adapter | Interviewer Evaluation Event 수신·정정 |
| 21 | `GET` | `/api/interviews/{interviewId}/evaluation-summary` | HR | Evaluation Summary 조회 |
| 22 | `POST` | `/api/candidates/{candidateId}/approvals` | HR | 최종 합격·보류·불합격 결정 |
| 23 | `POST` | `/api/candidates/{candidateId}/approvals/resume` | HR | `ON_HOLD`에서 `APPROVAL_PENDING`으로 복귀 |
| 24 | `GET` | `/api/candidates/{candidateId}/approvals` | HR | Approval History 조회 |

MVP의 최종 Endpoint 수는 **24개**다. 목록에서 동일 경로인 AgentRun 조회 API는 Agent Audit 영역에서도 재사용한다.

## 5. Endpoint Details

### 5.1 HR Dashboard

#### `GET /api/dashboard`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | 전체 채용 진행 현황을 Dashboard 카드에 필요한 최소 집계로 조회한다. |
| Preconditions | 없음 |
| Request | 없음 |
| Response | `200 OK` |
| State Transition | 없음 |
| Idempotency | Read-only |
| Error Cases | `EXTERNAL_INTEGRATION_FAILED` 등 외부 연동 오류와 무관하게 Flowinter DB 기준 집계를 반환한다. |

```json
{
  "totalCandidates": 10,
  "humanInterviewPending": 3,
  "scheduling": 2,
  "approvalPending": 1
}
```

`humanInterviewPending`은 `INTERVIEW_PLAN_READY` 상태의 Candidate 수, `scheduling`은 `SCHEDULING`, `SLOT_PROPOSED`, `CANDIDATE_SELECTION_PENDING` 상태의 합계, `approvalPending`은 `APPROVAL_PENDING` 상태의 Candidate 수로 정의한다.

### 5.2 Job 조회

#### `GET /api/jobs`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Demo Seed Job 목록을 조회한다. Job 생성·수정·삭제 API는 제공하지 않는다. |
| Preconditions | 없음 |
| Request | 없음 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | 없음 |

```json
{
  "items": [
    {
      "id": "J001",
      "title": "Backend Developer",
      "departmentName": "Platform",
      "jobCode": "BE-001",
      "status": "OPEN"
    }
  ]
}
```

#### `GET /api/jobs/{jobId}`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | 선택한 Job의 최소 상세 정보를 조회한다. |
| Preconditions | `jobId` 존재 |
| Request | Path: `jobId` |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

### 5.3 Candidate 조회

#### `GET /api/candidates`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Candidate List 화면용 목록을 조회한다. |
| Preconditions | 없음 |
| Request | 선택 Query: `status`, `jobId`. MVP에서는 `page`, `size`를 받지 않는다. |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `VALIDATION_ERROR`(알 수 없는 상태값), `RESOURCE_NOT_FOUND`(존재하지 않는 `jobId` 정책을 적용하는 경우) |

```json
{
  "items": [
    {
      "id": "C001",
      "name": "김지원",
      "email": "j.support@example.test",
      "job": {
        "id": "J001",
        "title": "Backend Developer"
      },
      "status": "INTERVIEW_PLAN_READY",
      "updatedAt": "2026-08-10T09:00:00Z"
    }
  ]
}
```

#### `GET /api/candidates/{candidateId}`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Candidate Detail 화면에 필요한 Candidate, Job, Assessment, InterviewPlan, Interview, 현재 상태 및 최신 Approval 정보를 조회한다. 불필요한 Entity 전체 또는 민감 원문은 반환하지 않는다. |
| Preconditions | `candidateId` 존재 |
| Request | Path: `candidateId` |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

```json
{
  "id": "C001",
  "name": "김지원",
  "email": "j.support@example.test",
  "status": "INTERVIEW_PLAN_READY",
  "job": {
    "id": "J001",
    "title": "Backend Developer"
  },
  "assessment": {
    "externalAssessmentId": "viewinter-assessment-001",
    "scores": {
      "problemSolving": 91,
      "communication": 87
    },
    "completedAt": "2026-08-10T08:30:00Z"
  },
  "interviewPlan": {
    "id": "IP001",
    "recommendedHumanInterview": true,
    "status": "READY"
  },
  "interview": null,
  "latestApproval": null
}
```

### 5.4 ViewinterHR Mock Assessment Event

#### `POST /api/mock/viewinter/assessments`

| 항목 | 내용 |
| --- | --- |
| Actor | ViewinterHR Mock Adapter |
| Description | ViewinterHR 형식의 AI 평가 Mock Event를 수신해 Assessment를 생성하고 Candidate Workflow를 시작한다. 실제 ViewinterHR API 계약을 의미하지 않는다. |
| Preconditions | `candidateId`, `jobId`가 존재하고 Candidate의 `jobId`와 요청 `jobId`가 일치해야 한다. Candidate에 다른 Assessment가 이미 존재하면 새 Event는 허용하지 않는다. |
| State Transition | 신규 처리 시 Candidate: 초기 상태 → `AI_INTERVIEW_COMPLETED` |
| Response | 신규 처리 `201 Created`, 동일 Event 재전송 `200 OK` |
| Idempotency | `externalAssessmentId`가 idempotency key이며 `assessments.external_assessment_id UNIQUE`로 보장한다. 동일 ID·동일 payload는 기존 Assessment를 반환하고 새 AgentRun이나 상태 전이를 만들지 않는다. 동일 ID·다른 payload는 `409 DUPLICATE_EXTERNAL_EVENT`다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `VALIDATION_ERROR`, `DUPLICATE_EXTERNAL_EVENT`, `DUPLICATE_RESOURCE` |

```json
{
  "externalAssessmentId": "viewinter-assessment-001",
  "candidateId": "C001",
  "jobId": "J001",
  "scores": {
    "problemSolving": 91,
    "communication": 87,
    "collaboration": 89,
    "database": 68
  }
}
```

```json
{
  "assessmentId": "A001",
  "candidateId": "C001",
  "status": "AI_INTERVIEW_COMPLETED",
  "idempotent": false
}
```

### 5.5 AgentRun

#### `POST /api/candidates/{candidateId}/agent-runs`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | HR이 Candidate에 대해 Hermes Agent 실행을 시작한다. Hermes 호출과 실제 Action 실행은 후속 구현에서 처리한다. |
| Preconditions | `candidateId` 존재, Candidate가 Terminal State(`HIRED`, `REJECTED`)가 아님 |
| Request | 선택 본문: `triggerType`. 생략 시 `HR_MANUAL` |
| Response | `202 Accepted` |
| State Transition | API 수락 자체는 Candidate 상태를 즉시 바꾸지 않는다. Hermes는 현재 Candidate 상태에 맞는 Action만 실행하고, 완료된 Action이 정의된 상태 전이를 수행한다. |
| Idempotency | 새 HR 실행 요청은 별도 AgentRun으로 기록한다. 동일 작업의 외부 Side Effect 중복 방지는 각 AgentAction의 nullable `idempotencyKey`로 처리한다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `INVALID_STATE_TRANSITION`, `AGENT_EXECUTION_FAILED` |

```json
{
  "triggerType": "HR_MANUAL"
}
```

```json
{
  "agentRunId": "AR001",
  "candidateId": "C001",
  "status": "PENDING"
}
```

#### `GET /api/candidates/{candidateId}/agent-runs`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Candidate별 AgentRun 이력을 최신순으로 조회한다. |
| Preconditions | `candidateId` 존재 |
| Request | Path: `candidateId`. MVP에서는 `page`, `size`를 받지 않는다. |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

#### `GET /api/agent-runs/{agentRunId}`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | 하나의 AgentRun과 내부 AgentAction Timeline을 조회한다. `inputSummary`, `outputSummary`, `reason`, `errorMessage`는 정제된 요약만 제공한다. |
| Preconditions | `agentRunId` 존재 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

```json
{
  "id": "AR001",
  "candidateId": "C001",
  "interviewId": null,
  "triggerType": "HR_MANUAL",
  "status": "COMPLETED",
  "startedAt": "2026-08-10T09:00:00Z",
  "completedAt": "2026-08-10T09:00:05Z",
  "actions": [
    {
      "actionType": "CALL_INTERVIEW_PLAN_ABILITY",
      "status": "COMPLETED",
      "reason": "AI 평가에서 추가 검증 필요 역량이 확인됨",
      "inputSummary": {
        "assessmentId": "A001"
      },
      "outputSummary": {
        "recommendedRoleCount": 2
      },
      "startedAt": "2026-08-10T09:00:01Z",
      "completedAt": "2026-08-10T09:00:04Z"
    }
  ]
}
```

### 5.6 Interview Plan 및 Human Interview Confirm

#### `GET /api/candidates/{candidateId}/interview-plan`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Agentria Interview Plan Ability의 Structured JSON 결과를 HR 검토용 DTO로 조회한다. |
| Preconditions | `candidateId`와 InterviewPlan 존재 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

```json
{
  "id": "IP001",
  "candidateId": "C001",
  "recommendedHumanInterview": true,
  "additionalVerificationCompetencies": [
    {
      "name": "High Traffic System Design",
      "reason": "AI 평가에서 데이터베이스 역량의 추가 검증이 권장됨"
    }
  ],
  "recommendedInterviewerRoles": [
    "BACKEND_TECH_INTERVIEWER",
    "HIRING_MANAGER"
  ],
  "recommendedDurationMinutes": 60,
  "reasoning": "기술 설계 판단과 협업 의사소통을 사람 면접에서 확인하도록 추천합니다."
}
```

#### `POST /api/candidates/{candidateId}/human-interview/confirm`

| 항목 | 내용 |
| --- | --- |
| Actor | HR only |
| Description | HR이 Human Interview 진행 여부와 실제 Interviewer를 확정한다. Agent는 이 API를 호출하거나 HR 결정을 대체할 수 없다. 성공 시 Interview 및 InterviewAssignment를 생성한다. |
| Preconditions | Candidate 상태가 `INTERVIEW_PLAN_READY`, 모든 `interviewerIds`가 존재하고 중복되지 않음 |
| Request | 확정할 `interviewerIds` 배열 |
| Response | `201 Created` |
| State Transition | `INTERVIEW_PLAN_READY` → `HUMAN_INTERVIEW_CONFIRMED` |
| Idempotency | Candidate당 MVP Interview는 하나이므로 동일 Candidate에 이미 Interview가 있으면 새 Interview를 만들지 않는다. 동일한 `interviewerIds` 구성의 재전송은 기존 Interview를 `200 OK`로 반환하고, 다른 구성의 재확정·면접관 변경 요청은 `409 INVALID_STATE_TRANSITION`으로 거절한다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `VALIDATION_ERROR`, `INVALID_STATE_TRANSITION`, `DUPLICATE_RESOURCE`, `HUMAN_APPROVAL_REQUIRED` |

```json
{
  "interviewerIds": [
    "INT001",
    "INT002"
  ]
}
```

```json
{
  "interviewId": "I001",
  "candidateId": "C001",
  "status": "HUMAN_INTERVIEW_CONFIRMED",
  "assignments": [
    {
      "interviewerId": "INT001",
      "required": true
    },
    {
      "interviewerId": "INT002",
      "required": true
    }
  ]
}
```

### 5.7 Interviewer 조회

#### `GET /api/interviewers`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | 실제 면접관 후보 확인을 위한 Demo Seed Interviewer 목록을 조회한다. Interviewer CRUD는 제공하지 않는다. |
| Preconditions | 없음 |
| Request | 선택 Query: `role` |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `VALIDATION_ERROR`(알 수 없는 `role`) |

### 5.8 Scheduling

#### `POST /api/interviews/{interviewId}/schedule/search`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | 확정된 Interviewer의 공통 가능시간을 탐색하고 `PROPOSED` ScheduleSlot을 생성한다. |
| Preconditions | Interview 존재, Candidate 상태 `HUMAN_INTERVIEW_CONFIRMED`, HR 확정 InterviewAssignment가 하나 이상 존재 |
| Request | 선택 본문: 검색 기간 `from`, `to`. 생략 시 Demo 기본 기간을 사용한다. |
| Response | `200 OK` 및 생성된 Slot 목록 |
| State Transition | `HUMAN_INTERVIEW_CONFIRMED` → `SCHEDULING` → `SLOT_PROPOSED` → `CANDIDATE_SELECTION_PENDING` |
| Idempotency | 같은 Interview에 이미 유효한 `PROPOSED` Slot 묶음이 있으면 해당 목록을 반환하고 다시 생성하지 않는다. Slot 자체는 `(interview_id, start_at, end_at)`로 중복을 방지한다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `INVALID_STATE_TRANSITION`, `EXTERNAL_INTEGRATION_FAILED` |

MVP에서는 별도 Queue나 Message Broker를 사용하지 않는다. 이 API는 구현 단계에서 Google Calendar와 **동기 HTTP Integration**으로 확정된 Interviewer의 공통 가능시간을 조회하고, 성공한 요청 안에서 Slot 목록을 바로 반환한다. 조회 실패는 `AgentAction`에 기록하고 `502 EXTERNAL_INTEGRATION_FAILED`를 반환하며 Candidate를 `SLOT_PROPOSED` 이후 상태로 전이하지 않는다.

```json
{
  "from": "2026-08-17T00:00:00Z",
  "to": "2026-08-21T23:59:59Z"
}
```

```json
{
  "interviewId": "I001",
  "candidateStatus": "CANDIDATE_SELECTION_PENDING",
  "slots": [
    {
      "id": "S001",
      "startAt": "2026-08-18T05:00:00Z",
      "endAt": "2026-08-18T06:00:00Z",
      "timezone": "Asia/Seoul",
      "expiresAt": "2026-08-16T15:00:00Z",
      "status": "PROPOSED"
    }
  ]
}
```

#### `GET /api/interviews/{interviewId}/schedule-slots`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Interview의 현재 및 과거 ScheduleSlot을 조회한다. |
| Preconditions | `interviewId` 존재 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

### 5.9 Candidate Schedule Selection Mock Event

#### `POST /api/mock/candidate/schedule-selections`

| 항목 | 내용 |
| --- | --- |
| Actor | Candidate Mock Adapter |
| Description | Candidate가 외부 채널에서 제안 시간을 선택한 것으로 가정한 Mock Event를 수신한다. Candidate Portal이나 Candidate UI는 제공하지 않는다. |
| Preconditions | 신규 Event의 `slotId`가 `PROPOSED`, Candidate·Interview·Slot의 관계가 서로 일치, Candidate 상태가 `CANDIDATE_SELECTION_PENDING`. 이전 Calendar 생성 실패를 재시도하는 동일 Event에서는 해당 Slot이 이미 `SELECTED`일 수 있다. |
| Response | 신규 처리 `200 OK`, 동일 Event 재전송 `200 OK` |
| State Transition | Candidate Selection Event 수신 → 선택 Slot `SELECTED` 및 나머지 `PROPOSED` Slot `EXPIRED` → Google Calendar Event 동기 생성 → 생성 성공 시 `CANDIDATE_SELECTION_PENDING` → `SCHEDULED`. Slot 선택만으로는 Candidate 상태를 `SCHEDULED`로 변경하지 않는다. |
| Idempotency | `eventId`를 `schedule_slots.candidate_selection_event_id`에 저장하고 UNIQUE로 보장한다. 동일 ID·동일 payload는 현재 처리 결과를 반환하고, 동일 ID·다른 payload는 `409 DUPLICATE_EXTERNAL_EVENT`다. Calendar 생성은 `calendar:interview:{interviewId}` Action key로 중복을 막는다. 실패한 Calendar Action은 같은 `idempotencyKey`로 안전하게 재시도하며 Event를 중복 생성하지 않는다. 일정 안내 메일은 `schedule-email:interview:{interviewId}` Action key를 사용한다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `VALIDATION_ERROR`, `INVALID_STATE_TRANSITION`, `DUPLICATE_EXTERNAL_EVENT`, `EXTERNAL_INTEGRATION_FAILED` |

Calendar Event 생성은 구현 단계에서 별도 Queue나 Message Broker 없이 **동기 HTTP Integration**으로 처리한다. 생성 실패 시 Slot의 `SELECTED` 기록은 유지하되 Candidate는 `CANDIDATE_SELECTION_PENDING`에 남기고 `SCHEDULED`로 전이하지 않는다. 실패 원인과 시도 결과는 `CREATE_CALENDAR_EVENT` AgentAction에 기록하며, 동일 `calendar:interview:{interviewId}` idempotencyKey로 재시도한다. Calendar Event 생성 성공 후 Candidate를 `SCHEDULED`로 전이하고, Gmail 일정 안내는 별도의 멱등 Action으로 처리한다.

```json
{
  "eventId": "candidate-selection-001",
  "candidateId": "C001",
  "interviewId": "I001",
  "slotId": "S001"
}
```

```json
{
  "interviewId": "I001",
  "selectedSlotId": "S001",
  "calendarEventId": "calendar-event-001",
  "candidateStatus": "SCHEDULED",
  "idempotent": false
}
```

### 5.10 Interview 및 Interview Kit 조회

#### `GET /api/interviews`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Interview Management 화면용 목록을 조회한다. |
| Preconditions | 없음 |
| Request | 선택 Query: `status`. MVP에서는 `page`, `size`를 받지 않는다. |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `VALIDATION_ERROR`(알 수 없는 상태값) |

#### `GET /api/interviews/{interviewId}`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Candidate, Interviewer Assignment, 선택 Slot, `calendarEventId`, Interview Kit, Evaluation 진행 현황 및 Evaluation Summary를 조회한다. |
| Preconditions | `interviewId` 존재 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

#### `GET /api/interviews/{interviewId}/kit`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | `interviews.interview_kit_json`에 보관된 Interview Kit를 조회한다. 별도 Interview Kit CRUD API는 제공하지 않는다. |
| Preconditions | `interviewId` 존재, Interview Kit 생성 완료 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND`(Interview 또는 Kit 없음) |

```json
{
  "interviewId": "I001",
  "strengths": ["Java·Spring 구현 역량"],
  "additionalVerificationAreas": ["High Traffic System Design"],
  "recommendedQuestions": [
    "대규모 트래픽 환경에서 데이터베이스 병목을 어떻게 진단하고 개선하겠습니까?"
  ],
  "reasoning": "Assessment와 Interview Plan의 추가 검증 역량을 근거로 생성됨"
}
```

### 5.11 Interview Completion Mock Event

#### `POST /api/mock/interviews/{interviewId}/complete`

| 항목 | 내용 |
| --- | --- |
| Actor | Interview Completion Mock Adapter |
| Description | Candidate와 Interviewer 전용 Frontend가 없는 MVP에서 실제 사람 면접이 완료된 사실을 외부 Mock Event로 수신한다. |
| Preconditions | 신규 Event 기준 `interviewId` 존재, Candidate 상태 `SCHEDULED`. 이미 처리된 동일 Event는 현재 상태와 무관하게 멱등 결과를 반환한다. |
| Response | 신규 처리 `200 OK`, 동일 Event 재전송 `200 OK` |
| State Transition | `SCHEDULED` → `INTERVIEW_COMPLETED` → `EVALUATION_PENDING`. `INTERVIEW_COMPLETED`는 면접 완료 사실을 기록하는 중간 상태이며, 이후 필수 Interviewer Evaluation을 기다리므로 요청의 최종 Candidate 상태는 `EVALUATION_PENDING`이다. |
| Idempotency | `eventId`를 Interview Completion Event의 idempotency key로 사용한다. 동일 ID·동일 payload는 상태 전이와 Agent Audit을 다시 만들지 않고 기존 처리 결과를 반환한다. 동일 ID·다른 payload는 `409 DUPLICATE_EXTERNAL_EVENT`다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `VALIDATION_ERROR`, `INVALID_STATE_TRANSITION`, `DUPLICATE_EXTERNAL_EVENT` |

```json
{
  "eventId": "interview-completed-001",
  "completedAt": "2026-08-18T15:00:00+09:00"
}
```

```json
{
  "interviewId": "I001",
  "completedAt": "2026-08-18T06:00:00Z",
  "candidateStatus": "EVALUATION_PENDING",
  "idempotent": false
}
```

### 5.12 Interviewer Evaluation Mock Event

#### `POST /api/mock/interviewer/evaluations`

| 항목 | 내용 |
| --- | --- |
| Actor | Interviewer Mock Adapter |
| Description | Interviewer가 외부 채널 또는 향후 HRIS/ATS·Interviewer Portal에서 평가를 제출한 것으로 가정한 Mock Event를 수신한다. Interviewer UI는 제공하지 않는다. |
| Preconditions | 신규 Event 기준 해당 `interviewId`와 `interviewerId` 조합의 InterviewAssignment 존재, Candidate 상태 `EVALUATION_PENDING`, Evaluation Summary 미생성. 이미 처리된 동일 Event는 Summary 생성 이후에도 멱등 결과를 반환한다. |
| Response | 최초 Evaluation 생성 `201 Created`, 새로운 `eventId`에 의한 기존 Evaluation 정정 `200 OK`, 동일 Event 재전송 `200 OK` |
| State Transition | Evaluation 수신·정정 중에는 `EVALUATION_PENDING`을 유지한다. 마지막 required Evaluation 수신 자체는 Summary를 생성하지 않으며, Hermes가 Summary를 완료하면 `EVALUATION_PENDING` → `EVALUATION_SUMMARIZED` → `APPROVAL_PENDING`으로 전이한다. |
| Correction | MVP에서는 InterviewAssignment 하나당 Evaluation 하나만 유지한다. Evaluation Summary 생성 전 같은 InterviewAssignment에 새로운 `eventId`가 오면 기존 Evaluation의 점수·추천·의견과 최신 `externalEventId`를 갱신한다. Evaluation Summary 생성 이후 새로운 Event ID의 생성·정정 요청은 `409 INVALID_STATE_TRANSITION`으로 거부한다. Evaluation Version History는 구현하지 않는다. |
| Idempotency | 요청의 `eventId`를 Evaluation의 `externalEventId`로 취급한다. 같은 `eventId`와 같은 payload의 재전송은 갱신 없이 현재 Evaluation을 반환한다. 같은 `eventId`와 다른 payload는 `409 DUPLICATE_EXTERNAL_EVENT`다. 새로운 `eventId`는 Summary 생성 전 정정 Event로 처리하며 새 Evaluation Row를 추가하지 않는다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `INVALID_STATE_TRANSITION`, `DUPLICATE_EXTERNAL_EVENT`, `VALIDATION_ERROR` |

```json
{
  "eventId": "evaluation-event-001",
  "interviewId": "I001",
  "interviewerId": "INT001",
  "overallScore": 4,
  "recommendation": "PASS",
  "scores": {
    "java": 4,
    "spring": 5,
    "database": 3
  },
  "comment": "Spring 이해도는 높으나 DB 실무경험은 추가 확인이 필요"
}
```

```json
{
  "evaluationId": "E001",
  "interviewId": "I001",
  "interviewerId": "INT001",
  "requiredEvaluationsReceived": 1,
  "requiredEvaluationsTotal": 2,
  "idempotent": false
}
```

#### `GET /api/interviews/{interviewId}/evaluation-summary`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | `interviews.evaluation_summary_json`에 보관된 Evaluation Summary를 조회한다. 별도 Evaluation Summary CRUD는 제공하지 않는다. |
| Preconditions | `interviewId` 존재, 모든 required InterviewAssignment에 Evaluation 존재, Summary 생성 완료 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND`, `INVALID_STATE_TRANSITION`(필수 평가 또는 Summary 미완료) |

### 5.13 Human Approval

#### `POST /api/candidates/{candidateId}/approvals`

| 항목 | 내용 |
| --- | --- |
| Actor | HR only |
| Description | HR이 Evaluation Summary를 검토한 뒤 최종 합격, 보류 또는 불합격을 직접 결정한다. Agent는 이 API를 호출할 수 없다. |
| Preconditions | Candidate 상태 `APPROVAL_PENDING`, Interview와 Evaluation Summary 존재, `decision`과 `reason`이 모두 제공됨 |
| Response | `201 Created` |
| State Transition | `APPROVAL_PENDING` → `HIRED` / `ON_HOLD` / `REJECTED` |
| Idempotency | 각 요청은 Approval History에 append한다. Terminal 결정(`HIRED`, `REJECTED`) 후에는 재결정할 수 없다. `HIRED`·`REJECTED`의 결과 메일은 `result-email:candidate:{candidateId}:{decision}` Action key로 한 번만 전송한다. `ON_HOLD`에서는 결과 메일을 전송하지 않는다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `VALIDATION_ERROR`, `INVALID_STATE_TRANSITION`, `HUMAN_APPROVAL_REQUIRED`, `EXTERNAL_INTEGRATION_FAILED` |

```json
{
  "decision": "HIRED",
  "reason": "기술 역량과 협업 역량이 채용 기준을 충족합니다."
}
```

```json
{
  "approvalId": "AP001",
  "candidateId": "C001",
  "decision": "HIRED",
  "candidateStatus": "HIRED",
  "resultNotification": {
    "status": "SENT"
  }
}
```

#### `POST /api/candidates/{candidateId}/approvals/resume`

| 항목 | 내용 |
| --- | --- |
| Actor | HR only |
| Description | HR이 추가 검토 후 `ON_HOLD` Candidate를 다시 승인 대기 상태로 복귀시킨다. Agent는 이 API를 호출할 수 없다. |
| Preconditions | Candidate 상태 `ON_HOLD` |
| Request | 없음 |
| Response | `200 OK` |
| State Transition | `ON_HOLD` → `APPROVAL_PENDING` |
| Idempotency | 이미 `APPROVAL_PENDING` 또는 Terminal State인 Candidate에는 적용하지 않는다. 재시도 요청은 상태가 이미 바뀐 경우 `409 INVALID_STATE_TRANSITION`이다. |
| Error Cases | `RESOURCE_NOT_FOUND`, `INVALID_STATE_TRANSITION`, `HUMAN_APPROVAL_REQUIRED` |

#### `GET /api/candidates/{candidateId}/approvals`

| 항목 | 내용 |
| --- | --- |
| Actor | HR |
| Description | Candidate의 Approval append 이력을 오래된 순으로 조회한다. 별도 ApprovalHistory Entity는 사용하지 않는다. |
| Preconditions | `candidateId` 존재 |
| Response | `200 OK` |
| State Transition / Idempotency | 없음 / Read-only |
| Error Cases | `RESOURCE_NOT_FOUND` |

## 6. Mock Event APIs

MVP에서는 외부 Actor의 실제 UI 또는 실제 API 대신 아래 **4종류**의 Mock Event API를 사용한다. 이 경계는 향후 외부 시스템 Adapter로 교체 가능해야 하며, Candidate·Interviewer Portal을 추가하는 의미는 아니다.

| API | 외부 Actor | 역할 | Idempotency Key |
| --- | --- | --- | --- |
| `POST /api/mock/viewinter/assessments` | ViewinterHR Mock Adapter | AI 평가 완료 Event 수신 | `externalAssessmentId` |
| `POST /api/mock/candidate/schedule-selections` | Candidate Mock Adapter | Candidate 시간 선택 Event 수신 | `eventId` → `candidateSelectionEventId` |
| `POST /api/mock/interviews/{interviewId}/complete` | Interview Completion Mock Adapter | 실제 사람 면접 완료 Event 수신 | `eventId` |
| `POST /api/mock/interviewer/evaluations` | Interviewer Mock Adapter | Interviewer 평가 제출 Event 수신 | `eventId` → `externalEventId` |

Mock Event API는 아래 공통 규칙을 적용한다.

- Event ID가 처음 수신되면 Domain 상태와 Agent Audit을 한 번만 갱신한다.
- Event Idempotency 확인은 상태 전이 Preconditions보다 먼저 수행한다. 이미 성공 처리된 동일 Event ID와 동일 payload를 재수신하면 현재 Domain 상태와 무관하게 기존 처리 결과를 `200 OK`로 반환한다.
- Candidate Schedule Selection Event의 Domain 선택 처리는 중복하지 않지만, 이전 Calendar 생성이 실패했다면 동일 Calendar Action idempotencyKey로 미완료 Side Effect를 재시도할 수 있다.
- 동일 Event ID에 다른 payload가 오면 외부 발신자의 데이터 충돌로 보고 `409 DUPLICATE_EXTERNAL_EVENT`를 반환한다.
- Event가 참조한 Candidate, Interview, Slot, Interviewer Assignment의 관계가 맞지 않으면 `400 VALIDATION_ERROR` 또는 `409 INVALID_STATE_TRANSITION`을 반환한다.
- Interviewer Evaluation만 Summary 생성 전에 새로운 Event ID로 같은 InterviewAssignment의 현재 Evaluation을 정정할 수 있다. 이는 새 Evaluation이나 Version History를 생성하지 않는다.
- 처리한 외부 Event ID는 새 기술이나 Evaluation Version Table을 추가하지 않고 기존 Agent Audit의 고유 `correlationId`(`mock:{eventType}:{eventId}`)로도 추적한다. 따라서 Evaluation Row가 최신 `externalEventId`로 갱신된 뒤 과거 Event가 재전송되어도 중복 처리하지 않는다.

## 7. Agent APIs

Agent API는 HR이 Agent 실행을 요청하고, 결과와 판단 근거를 조회하는 데 한정한다.

| API | 용도 | Agent가 할 수 있는 일 | Agent가 할 수 없는 일 |
| --- | --- | --- | --- |
| `POST /api/candidates/{candidateId}/agent-runs` | AgentRun 시작 | Assessment 분석, Ability 호출, 일정 탐색, Kit 생성, 평가 요약, 다음 행동 제안 | Human Interview 확정, 면접관 확정, 합격·보류·불합격 결정 |
| `GET /api/candidates/{candidateId}/agent-runs` | Candidate별 Audit Log 조회 | 실행 상태·요약 확인 | 상태·결정 변경 |
| `GET /api/agent-runs/{agentRunId}` | Action Timeline 및 판단 근거 조회 | Action별 근거·외부 참조 확인 | Raw Prompt, Secret, 전체 이메일 원문 노출 |

AgentAction 중 외부 Side Effect가 있는 Action은 다음 `idempotencyKey` 규칙을 사용한다. 순수 분석 Action은 Key가 `null`일 수 있다.

| Action Type | idempotencyKey |
| --- | --- |
| `CREATE_CALENDAR_EVENT` | `calendar:interview:{interviewId}` |
| `SEND_SCHEDULE_EMAIL` | `schedule-email:interview:{interviewId}` |
| `SEND_RESULT_EMAIL` | `result-email:candidate:{candidateId}:{decision}` |

`agent_actions.idempotency_key`는 nullable이며 값이 존재하는 Row 사이에서는 UNIQUE여야 한다. `CREATE_CALENDAR_EVENT` 실패는 AgentAction에 기록하고 같은 Key로 재시도한다. Gmail Message ID 등 외부 참조값은 필요 시 `externalReferenceId`에 저장하며 최대 `VARCHAR(500)`을 고려한다.

## 8. Human Approval APIs

다음 Write API는 HR만 수행할 수 있다. Hermes Agent는 분석 결과를 제안하거나 다음 행동을 추천할 수 있지만, 해당 Endpoint를 대신 호출할 수 없다.

| API | HR 책임 | 허용 상태 | 결과 상태 |
| --- | --- | --- | --- |
| `POST /api/candidates/{candidateId}/human-interview/confirm` | Human Interview 진행 및 실제 Interviewer 확정 | `INTERVIEW_PLAN_READY` | `HUMAN_INTERVIEW_CONFIRMED` |
| `POST /api/candidates/{candidateId}/approvals` | 합격·보류·불합격 최종 결정 및 사유 입력 | `APPROVAL_PENDING` | `HIRED`, `ON_HOLD`, `REJECTED` |
| `POST /api/candidates/{candidateId}/approvals/resume` | 보류 해제 후 추가 검토 재개 | `ON_HOLD` | `APPROVAL_PENDING` |

`reason`은 세 Decision(`HIRED`, `ON_HOLD`, `REJECTED`) 모두에서 필수다. `HIRED` 또는 `REJECTED`만 Candidate 결과 안내 메일을 보낼 수 있으며, `ON_HOLD`에서는 결과 이메일을 보내지 않는다.

## 9. State Transition Mapping

| Trigger API 또는 Action | Actor | Preconditions | Candidate State Transition |
| --- | --- | --- | --- |
| `POST /api/mock/viewinter/assessments` | ViewinterHR Mock Adapter | 신규 Assessment Event | 초기 상태 → `AI_INTERVIEW_COMPLETED` |
| `CALL_INTERVIEW_PLAN_ABILITY` 완료 | Hermes Agent | `AI_INTERVIEW_COMPLETED` | `AI_INTERVIEW_COMPLETED` → `INTERVIEW_PLAN_READY` |
| `POST /api/candidates/{candidateId}/human-interview/confirm` | HR | `INTERVIEW_PLAN_READY` | `INTERVIEW_PLAN_READY` → `HUMAN_INTERVIEW_CONFIRMED` |
| `POST /api/interviews/{interviewId}/schedule/search` | HR | `HUMAN_INTERVIEW_CONFIRMED` | `HUMAN_INTERVIEW_CONFIRMED` → `SCHEDULING` → `SLOT_PROPOSED` → `CANDIDATE_SELECTION_PENDING` |
| `POST /api/mock/candidate/schedule-selections` 수신 | Candidate Mock Adapter | `CANDIDATE_SELECTION_PENDING`, Slot `PROPOSED` | Candidate 상태 유지, Slot `PROPOSED` → `SELECTED` |
| Google Calendar Event 동기 생성 성공 | Candidate Mock Adapter / Hermes Action | Slot `SELECTED`, Candidate `CANDIDATE_SELECTION_PENDING` | `CANDIDATE_SELECTION_PENDING` → `SCHEDULED` |
| `POST /api/mock/interviews/{interviewId}/complete` | Interview Completion Mock Adapter | `SCHEDULED` | `SCHEDULED` → `INTERVIEW_COMPLETED` → `EVALUATION_PENDING` |
| `SUMMARIZE_EVALUATIONS` 완료 | Hermes Agent | 모든 required Evaluation 존재 | `EVALUATION_PENDING` → `EVALUATION_SUMMARIZED` → `APPROVAL_PENDING` |
| `POST /api/candidates/{candidateId}/approvals` | HR | `APPROVAL_PENDING` | `APPROVAL_PENDING` → `HIRED` / `ON_HOLD` / `REJECTED` |
| `POST /api/candidates/{candidateId}/approvals/resume` | HR | `ON_HOLD` | `ON_HOLD` → `APPROVAL_PENDING` |

`HIRED`, `REJECTED`는 Terminal State다. 중간 상태를 건너뛰는 전이는 허용하지 않으며, 특히 `INTERVIEW_PLAN_READY`에서 `SCHEDULED`로 직접 전이할 수 없다. `ON_HOLD`는 Terminal State가 아니지만 HR 전용 Resume API로만 복귀할 수 있다.

## 10. Idempotency Strategy

| 대상 작업 | Domain Boundary | Key / Unique Constraint | 중복 요청 처리 |
| --- | --- | --- | --- |
| Mock Assessment 수신 | `Assessment` | `externalAssessmentId`, `assessments.external_assessment_id UNIQUE` | 같은 payload는 기존 Assessment 반환, Workflow 재생성 금지 |
| Candidate 시간 선택 | `ScheduleSlot` | `eventId`, `schedule_slots.candidate_selection_event_id UNIQUE` | 같은 payload는 선택 결과 반환, Slot 재선택·Event 재생성 금지 |
| Calendar Event 생성 | `Interview` + `AgentAction` | `interviews.calendar_event_id UNIQUE`, `calendar:interview:{interviewId}` | 같은 Interview에 Event 하나만 생성. 실패는 같은 Key로 재시도하며 성공 전에는 Candidate를 `SCHEDULED`로 전이하지 않음 |
| 일정 안내 Gmail 발송 | `AgentAction` | `schedule-email:interview:{interviewId}` | 같은 Interview에 일정 안내 한 번만 발송 |
| Interview Completion 수신 | Interview Completion Event Audit | `eventId` | 같은 payload는 기존 완료 결과 반환, 면접 완료 상태 전이 재실행 금지 |
| Interviewer Evaluation 수신·정정 | `Evaluation` | `eventId` → `externalEventId`; `interview_assignment_id UNIQUE` | 같은 Event는 현재 Evaluation 반환. Summary 전 새로운 Event는 기존 Evaluation 갱신, Summary 후 수정 거부 |
| 결과 안내 Gmail 발송 | `AgentAction` | `result-email:candidate:{candidateId}:{decision}` | 최종 Decision별 결과 안내 한 번만 발송 |

`idempotencyKey`가 필요한 Action은 Side Effect가 있는 Action으로 한정하며, 순수 분석 Action에는 `null`을 허용한다. 결과 이메일은 HR이 `HIRED` 또는 `REJECTED`를 승인한 뒤에만 실행할 수 있다.

## 11. MVP API Scope

### In Scope

- HR Dashboard 조회
- Demo Seed Job·Interviewer 조회
- Candidate List 및 Candidate Detail 조회
- ViewinterHR Mock Assessment 수신
- HR의 AgentRun 시작 및 Audit Log 조회
- Interview Plan 조회
- HR의 Human Interview / Interviewer 확정
- Google Calendar 동기 HTTP Integration 기반 공통 가능시간 탐색·Event 생성, Slot 조회, Candidate Schedule Mock Event 처리
- Interview Completion Mock Event 처리
- Interview·Interview Kit·Evaluation Summary 조회
- Interviewer Evaluation Mock Event 수신 및 Summary 생성 전 정정 처리
- HR Approval, `ON_HOLD` Resume, Approval History 조회

### Out of Scope

- Job, Candidate, Interviewer의 전체 CRUD
- Candidate 전용 Frontend 또는 Candidate Portal API
- Interviewer 전용 Frontend 또는 Interviewer Portal API
- 실제 ViewinterHR, HRIS, ATS API 계약 및 연동
- 실제 Gmail API 호출 구현
- SMS, 카카오 알림톡, Offer Letter, 온보딩 관련 API
- 완전 자동 합격·불합격 결정을 위한 Agent API
- 인증·권한 시스템 전체 구현
- Candidate, Interview, AgentRun 목록의 Pagination. Production 확장 시 추가한다.
- 대량 목록을 위한 고도화된 검색·Pagination·정렬 API
- 다단계 면접 API
- Candidate가 `SELECTED`한 ScheduleSlot의 변경·취소·재조율과 Interview Reschedule·Cancellation API

## 12. Open Questions Before Implementation

없음. 기존 Open Question은 본 명세에서 모두 확정했으며, Production 확장사항은 MVP Open Question으로 취급하지 않는다.
