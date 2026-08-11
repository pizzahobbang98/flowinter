# Flowinter ERD

## 1. ERD Overview

Flowinter의 ERD는 ViewinterHR 형식의 Mock AI 평가 결과가 수신된 이후부터 Human Interview 운영, Evaluation 취합, HR Approval, Agent 실행 감사까지를 추적하기 위한 MVP 데이터 모델이다.

PRD와 DOMAIN.md를 Source of Truth로 사용하며, 8월 21일까지 구현 가능한 범위를 유지하기 위해 Candidate당 Assessment, InterviewPlan, Human Interview를 각각 1개로 제한한다. Interview Kit과 Evaluation Summary는 별도 Entity가 아니라 `interviews`의 JSONB 산출물로 관리한다.

이 ERD는 실제 PostgreSQL 구현을 고려한 타입과 제약을 제안하지만, 아직 SQL DDL이나 Migration을 작성하지 않는다.

## 2. Mermaid ER Diagram

```mermaid
erDiagram
    jobs ||--o{ candidates : has
    candidates ||--|| assessments : has
    candidates ||--|| interview_plans : has
    candidates ||--|| interviews : has
    candidates ||--o{ approvals : has
    candidates ||--o{ agent_runs : has

    assessments ||--|| interview_plans : informs
    interview_plans ||--|| interviews : creates_basis_for

    interviews ||--o{ interview_assignments : has
    interviewers ||--o{ interview_assignments : assigned_to
    interview_assignments ||--o| evaluations : receives

    interviews ||--o{ schedule_slots : proposes
    interviews ||--o{ approvals : reviewed_by
    interviews ||--o{ agent_runs : tracked_in

    agent_runs ||--o{ agent_actions : contains

    jobs {
        UUID id PK
        VARCHAR title
        VARCHAR department_name
        VARCHAR job_code UK
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    candidates {
        UUID id PK
        UUID job_id FK
        VARCHAR name
        VARCHAR email
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    assessments {
        UUID id PK
        UUID candidate_id FK,UK
        VARCHAR external_assessment_id UK
        VARCHAR source
        TIMESTAMPTZ completed_at
        TIMESTAMPTZ received_at
        JSONB scores
        JSONB structured_result
        VARCHAR status
    }

    interview_plans {
        UUID id PK
        UUID candidate_id FK,UK
        UUID assessment_id FK,UK
        BOOLEAN recommended_human_interview
        JSONB competencies
        JSONB recommended_roles
        JSONB structured_result
        VARCHAR status
        TIMESTAMPTZ generated_at
        TIMESTAMPTZ confirmed_at
    }

    interviewers {
        UUID id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR role
        VARCHAR department_name
        VARCHAR calendar_reference
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    interviews {
        UUID id PK
        UUID candidate_id FK,UK
        UUID interview_plan_id FK,UK
        UUID selected_schedule_slot_id FK
        VARCHAR status
        INTEGER duration_minutes
        VARCHAR calendar_event_id UK
        TIMESTAMPTZ scheduled_start_at
        TIMESTAMPTZ scheduled_end_at
        JSONB interview_kit_json
        JSONB evaluation_summary_json
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    interview_assignments {
        UUID id PK
        UUID interview_id FK
        UUID interviewer_id FK
        VARCHAR role
        BOOLEAN required
        BOOLEAN confirmed_by_hr
        TIMESTAMPTZ created_at
    }

    schedule_slots {
        UUID id PK
        UUID interview_id FK
        TIMESTAMPTZ start_at
        TIMESTAMPTZ end_at
        VARCHAR timezone
        TIMESTAMPTZ expires_at
        VARCHAR status
        VARCHAR candidate_selection_event_id UK
        TIMESTAMPTZ created_at
    }

    evaluations {
        UUID id PK
        UUID interview_assignment_id FK,UK
        VARCHAR external_event_id UK
        INTEGER overall_score
        VARCHAR recommendation
        JSONB scores
        TEXT comment
        TIMESTAMPTZ submitted_at
        TIMESTAMPTZ updated_at
    }

    approvals {
        UUID id PK
        UUID candidate_id FK
        UUID interview_id FK
        VARCHAR decision
        TEXT reason
        VARCHAR approved_by
        TIMESTAMPTZ approved_at
        TIMESTAMPTZ created_at
    }

    agent_runs {
        UUID id PK
        UUID candidate_id FK
        UUID interview_id FK
        VARCHAR trigger_type
        VARCHAR status
        VARCHAR correlation_id UK
        TIMESTAMPTZ started_at
        TIMESTAMPTZ completed_at
    }

    agent_actions {
        UUID id PK
        UUID agent_run_id FK
        VARCHAR action_type
        VARCHAR status
        TIMESTAMPTZ started_at
        TIMESTAMPTZ completed_at
        JSONB input_summary
        JSONB output_summary
        TEXT reason
        TEXT error_message
        VARCHAR external_reference_id
        VARCHAR idempotency_key UK
    }
```

## 3. Table Definitions

### 3.1 jobs

- **목적**: Candidate가 지원한 채용 포지션의 최소 기준 정보를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `title VARCHAR NOT NULL`
  - `department_name VARCHAR NULL`
  - `job_code VARCHAR NULL`
  - `status VARCHAR NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: 없음
- **Nullable 여부**: `department_name`, `job_code`는 MVP Mock 데이터에 없을 수 있어 Nullable
- **상태값**: `OPEN`, `CLOSED`
- **UNIQUE Constraint**: `job_code`는 값이 있는 경우 Unique 권장
- **중요한 Index**: `idx_jobs_status(status)`
- **관계**: `jobs 1:N candidates`

### 3.2 candidates

- **목적**: Candidate Workflow의 중심 Aggregate Root와 현재 상태를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `job_id UUID NOT NULL`
  - `name VARCHAR NOT NULL`
  - `email VARCHAR NOT NULL`
  - `status VARCHAR NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `job_id -> jobs.id`
- **Nullable 여부**: 모든 주요 필드는 NOT NULL
- **UNIQUE Constraint**: MVP에서는 Candidate 중복 판정 기준을 Assessment의 `external_assessment_id`에 둔다. `email` 단독 Unique는 재지원 가능성을 막을 수 있어 두지 않는다.
- **중요한 Index**: `idx_candidates_status(status)`, `idx_candidates_job_id(job_id)`
- **관계**: Job에 속하며 Assessment, InterviewPlan, Interview를 각각 1개 가진다. Approval과 AgentRun은 여러 개 가질 수 있다.

### 3.3 assessments

- **목적**: ViewinterHR Mock AI 평가 결과와 중복 수신 방지 식별자를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `candidate_id UUID NOT NULL`
  - `external_assessment_id VARCHAR NOT NULL`
  - `source VARCHAR NOT NULL`
  - `completed_at TIMESTAMPTZ NULL`
  - `received_at TIMESTAMPTZ NOT NULL`
  - `scores JSONB NULL`
  - `structured_result JSONB NOT NULL`
  - `status VARCHAR NOT NULL`
- **Foreign Key**: `candidate_id -> candidates.id`
- **Nullable 여부**: `completed_at`, `scores`는 Mock payload에 따라 Nullable
- **UNIQUE Constraint**: `candidate_id UNIQUE`, `external_assessment_id UNIQUE`
- **중요한 Index**: `idx_assessments_candidate_id(candidate_id)`
- **관계**: Candidate와 1:1이며 InterviewPlan의 입력 근거가 된다.

### 3.4 interview_plans

- **목적**: Agent가 생성한 추가 검증 역량, 추천 면접관 역할, Human Interview 추천 근거를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `candidate_id UUID NOT NULL`
  - `assessment_id UUID NOT NULL`
  - `recommended_human_interview BOOLEAN NOT NULL`
  - `competencies JSONB NOT NULL`
  - `recommended_roles JSONB NOT NULL`
  - `structured_result JSONB NOT NULL`
  - `status VARCHAR NOT NULL`
  - `generated_at TIMESTAMPTZ NOT NULL`
  - `confirmed_at TIMESTAMPTZ NULL`
- **Foreign Key**: `candidate_id -> candidates.id`, `assessment_id -> assessments.id`
- **Nullable 여부**: `confirmed_at`은 HR 확인 전까지 Nullable
- **UNIQUE Constraint**: `candidate_id UNIQUE`, `assessment_id UNIQUE`
- **중요한 Index**: `idx_interview_plans_candidate_id(candidate_id)`
- **관계**: Candidate 및 Assessment와 1:1이며, HR 확인 후 Interview 생성의 근거가 된다.

### 3.5 interviewers

- **목적**: 실제 면접관 후보와 Calendar/Gmail 전달 대상을 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `name VARCHAR NOT NULL`
  - `email VARCHAR NOT NULL`
  - `role VARCHAR NOT NULL`
  - `department_name VARCHAR NULL`
  - `calendar_reference VARCHAR NULL`
  - `status VARCHAR NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: 없음
- **Nullable 여부**: `department_name`, `calendar_reference`는 Nullable
- **UNIQUE Constraint**: `email UNIQUE`
- **중요한 Index**: `idx_interviewers_role(role)`, `idx_interviewers_status(status)`
- **관계**: InterviewAssignment를 통해 Interview와 N:M 관계를 가진다.

### 3.6 interviews

- **목적**: HR이 확정한 Human Interview의 일정, Calendar Event, Interview Kit, Evaluation Summary를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `candidate_id UUID NOT NULL`
  - `interview_plan_id UUID NOT NULL`
  - `selected_schedule_slot_id UUID NULL`
  - `status VARCHAR NOT NULL`
  - `duration_minutes INTEGER NOT NULL`
  - `calendar_event_id VARCHAR NULL`
  - `scheduled_start_at TIMESTAMPTZ NULL`
  - `scheduled_end_at TIMESTAMPTZ NULL`
  - `interview_kit_json JSONB NULL`
  - `evaluation_summary_json JSONB NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `candidate_id -> candidates.id`, `interview_plan_id -> interview_plans.id`, `selected_schedule_slot_id -> schedule_slots.id`
- **Nullable 여부**: Scheduling 전에는 `selected_schedule_slot_id`, `calendar_event_id`, `scheduled_start_at`, `scheduled_end_at`, `interview_kit_json`, `evaluation_summary_json`이 Nullable
- **UNIQUE Constraint**: `candidate_id UNIQUE`, `interview_plan_id UNIQUE`, `calendar_event_id UNIQUE`는 값이 있는 경우 Unique
- **중요한 Index**: `idx_interviews_candidate_id(candidate_id)`, `idx_interviews_status(status)`
- **관계**: Candidate와 1:1이며, ScheduleSlot과 InterviewAssignment를 여러 개 가진다.

### 3.7 interview_assignments

- **목적**: Interview와 Interviewer의 다대다 배정 관계와 필수 참여 여부를 표현하는 Association Entity다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `interview_id UUID NOT NULL`
  - `interviewer_id UUID NOT NULL`
  - `role VARCHAR NOT NULL`
  - `required BOOLEAN NOT NULL`
  - `confirmed_by_hr BOOLEAN NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `interview_id -> interviews.id`, `interviewer_id -> interviewers.id`
- **Nullable 여부**: 모든 주요 필드는 NOT NULL
- **UNIQUE Constraint**: `(interview_id, interviewer_id) UNIQUE`
- **중요한 Index**: `idx_interview_assignments_interview_id(interview_id)`, `idx_interview_assignments_interviewer_id(interviewer_id)`
- **관계**: Interview N:M Interviewer를 연결하며, Evaluation과 1:0..1 관계를 가진다.

### 3.8 schedule_slots

- **목적**: Interview에 대해 제안된 공통 가능시간과 Candidate 선택 Mock Event를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `interview_id UUID NOT NULL`
  - `start_at TIMESTAMPTZ NOT NULL`
  - `end_at TIMESTAMPTZ NOT NULL`
  - `timezone VARCHAR NOT NULL`
  - `expires_at TIMESTAMPTZ NOT NULL`
  - `status VARCHAR NOT NULL`
  - `candidate_selection_event_id VARCHAR NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `interview_id -> interviews.id`
- **Nullable 여부**: `candidate_selection_event_id`는 선택 전까지 Nullable
- **UNIQUE Constraint**: `candidate_selection_event_id UNIQUE`는 값이 있는 경우 Unique, `(interview_id, start_at, end_at) UNIQUE`
- **중요한 Index**: `idx_schedule_slots_interview_id(interview_id)`, `idx_schedule_slots_status(status)`
- **관계**: Interview에 종속된다. 선택된 Slot은 `interviews.selected_schedule_slot_id`로 참조된다.

### 3.9 evaluations

- **목적**: Interviewer Evaluation Mock Event로 수신한 면접 평가를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `interview_assignment_id UUID NOT NULL`
  - `external_event_id VARCHAR NOT NULL`
  - `overall_score INTEGER NULL`
  - `recommendation VARCHAR NOT NULL`
  - `scores JSONB NULL`
  - `comment TEXT NULL`
  - `submitted_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `interview_assignment_id -> interview_assignments.id`
- **Nullable 여부**: `overall_score`, `scores`, `comment`는 Mock 평가 형태에 따라 Nullable
- **UNIQUE Constraint**: `interview_assignment_id UNIQUE`, `external_event_id UNIQUE`
- **중요한 Index**: `idx_evaluations_interview_assignment_id(interview_assignment_id)`
- **관계**: InterviewAssignment 하나당 최대 하나의 Evaluation만 가진다. Evaluation Summary 생성 전까지만 수정 가능하다.

### 3.10 approvals

- **목적**: HR의 `HIRED`, `ON_HOLD`, `REJECTED` 결정을 Append 방식으로 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `candidate_id UUID NOT NULL`
  - `interview_id UUID NOT NULL`
  - `decision VARCHAR NOT NULL`
  - `reason TEXT NULL`
  - `approved_by VARCHAR NOT NULL`
  - `approved_at TIMESTAMPTZ NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `candidate_id -> candidates.id`, `interview_id -> interviews.id`
- **Nullable 여부**: `reason`은 Nullable. 단, `ON_HOLD`의 사유 필수 여부는 Open Question으로 남긴다.
- **UNIQUE Constraint**: 없음. `ON_HOLD` 이후 재결정이 가능하므로 Candidate는 여러 Approval을 가질 수 있다.
- **중요한 Index**: `idx_approvals_candidate_id(candidate_id)`, `idx_approvals_interview_id(interview_id)`
- **관계**: Candidate 및 Interview와 N:1 관계다.

### 3.11 agent_runs

- **목적**: Candidate에 대한 Hermes Agent 실행 세션을 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `candidate_id UUID NOT NULL`
  - `interview_id UUID NULL`
  - `trigger_type VARCHAR NOT NULL`
  - `status VARCHAR NOT NULL`
  - `correlation_id VARCHAR NOT NULL`
  - `started_at TIMESTAMPTZ NOT NULL`
  - `completed_at TIMESTAMPTZ NULL`
- **Foreign Key**: `candidate_id -> candidates.id`, `interview_id -> interviews.id`
- **Nullable 여부**: `interview_id`는 Assessment 수신 또는 Interview 생성 전 실행에서는 Nullable, `completed_at`은 실행 중 Nullable
- **UNIQUE Constraint**: `correlation_id UNIQUE`
- **중요한 Index**: `idx_agent_runs_candidate_id(candidate_id)`, `idx_agent_runs_interview_id(interview_id)`, `idx_agent_runs_status(status)`
- **관계**: Candidate와 1:N이며 AgentAction을 여러 개 가진다.

### 3.12 agent_actions

- **목적**: AgentRun 내부의 개별 Ability, Tool, 외부 Integration 행동과 판단 근거를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `agent_run_id UUID NOT NULL`
  - `action_type VARCHAR NOT NULL`
  - `status VARCHAR NOT NULL`
  - `started_at TIMESTAMPTZ NOT NULL`
  - `completed_at TIMESTAMPTZ NULL`
  - `input_summary JSONB NULL`
  - `output_summary JSONB NULL`
  - `reason TEXT NULL`
  - `error_message TEXT NULL`
  - `external_reference_id VARCHAR NULL`
  - `idempotency_key VARCHAR NULL`
- **Foreign Key**: `agent_run_id -> agent_runs.id`
- **Nullable 여부**: `completed_at`, `input_summary`, `output_summary`, `reason`, `error_message`, `external_reference_id`, `idempotency_key`는 실행 유형에 따라 Nullable
- **UNIQUE Constraint**: `idempotency_key UNIQUE`는 값이 있는 경우 Unique
- **중요한 Index**: `idx_agent_actions_agent_run_id(agent_run_id)`, `idx_agent_actions_action_type(action_type)`, `idx_agent_actions_status(status)`
- **관계**: AgentRun과 1:N 관계다.

## 4. Relationship Rules

- **Job 1:N Candidate**: 하나의 채용 포지션에 여러 지원자가 연결된다.
- **Candidate 1:1 Assessment**: MVP에서는 Candidate당 ViewinterHR Mock Assessment를 하나만 수신한다.
- **Candidate 1:1 InterviewPlan**: MVP에서는 하나의 Assessment에서 하나의 InterviewPlan만 생성한다.
- **Candidate 1:1 Interview**: MVP에서는 Candidate당 Human Interview를 하나만 운영한다.
- **Candidate 1:N Approval**: `ON_HOLD` 이후 재검토와 최종 결정을 남기기 위해 Approval은 Append 방식으로 쌓는다.
- **Candidate 1:N AgentRun**: HR 실행, Mock Event 수신, Agent Orchestration이 여러 번 발생할 수 있다.
- **Assessment 1:1 InterviewPlan**: InterviewPlan은 특정 Assessment 하나의 분석 결과다.
- **InterviewPlan 1:1 Interview**: HR이 Human Interview와 Interviewer를 확정하면 Plan을 근거로 Interview가 생성된다.
- **Interview N:M Interviewer → InterviewAssignment**: 여러 면접관이 하나의 Interview에 참여하고, 한 면접관은 여러 Interview에 참여할 수 있다.
- **Interview 1:N ScheduleSlot**: 하나의 Interview에 여러 후보 시간이 제안된다.
- **InterviewAssignment 1:0..1 Evaluation**: MVP에서는 배정된 면접관별 평가를 최대 하나만 받는다.
- **Interview 1:N Approval**: 동일 Interview 결과에 대해 보류 후 재결정이 가능하다.
- **AgentRun 1:N AgentAction**: 하나의 Agent 실행 세션은 여러 개별 행동으로 구성된다.

## 5. Constraints

- **동일 Candidate Assessment 중복 방지**: `assessments.external_assessment_id UNIQUE`로 동일 Mock Assessment 중복 수신을 막고, `assessments.candidate_id UNIQUE`로 Candidate당 Assessment 1개를 보장한다.
- **Candidate당 InterviewPlan 1개**: `interview_plans.candidate_id UNIQUE`, `interview_plans.assessment_id UNIQUE`로 MVP 범위를 고정한다.
- **Candidate당 Human Interview 1개**: `interviews.candidate_id UNIQUE`, `interviews.interview_plan_id UNIQUE`로 단일 Human Interview를 보장한다.
- **동일 Interview + Interviewer 중복 배정 방지**: `interview_assignments(interview_id, interviewer_id) UNIQUE`로 같은 면접관의 중복 배정을 막는다.
- **동일 InterviewAssignment Evaluation 중복 방지**: `evaluations.interview_assignment_id UNIQUE`로 배정 1건당 Evaluation 최대 1개를 보장한다.
- **동일 Evaluation Event 중복 방지**: `evaluations.external_event_id UNIQUE`로 Mock Interviewer Evaluation Event 재처리를 막는다.
- **동일 Candidate Schedule Event 중복 방지**: `schedule_slots.candidate_selection_event_id UNIQUE`로 Candidate 선택 Mock Event 재처리를 막는다.
- **동일 Interview Slot 중복 방지**: `schedule_slots(interview_id, start_at, end_at) UNIQUE`로 같은 시간 후보를 중복 생성하지 않는다.
- **동일 Calendar Event 중복 생성 방지**: `interviews.calendar_event_id UNIQUE`와 Application Rule `interview_id + CREATE_CALENDAR_EVENT` Idempotency로 Interview당 Calendar Event를 최대 하나만 생성한다.
- **Result Email 중복 방지**: `agent_actions.idempotency_key UNIQUE`에 `Candidate + Decision + RESULT_NOTIFICATION` 개념 키를 저장해 동일 결과 이메일을 한 번만 실행한다.
- **Agent Run 추적 중복 방지**: `agent_runs.correlation_id UNIQUE`로 실행 세션 추적 식별자의 중복을 막는다.
- **Terminal State 보호**: `HIRED`, `REJECTED` 이후 Candidate Status 변경과 결과 이메일 재발송은 Domain Service에서 거부한다.
- **ON_HOLD 비 Terminal 처리**: `ON_HOLD`는 `APPROVAL_PENDING`으로만 복귀할 수 있고, HR만 복귀시킬 수 있다.

## 6. JSONB Fields

| Table | Field | 용도 | JSONB로 두는 이유 |
| --- | --- | --- | --- |
| `assessments` | `scores` | Mock AI 평가의 역량별 점수 또는 세부 평가 항목 | MVP에서는 평가 항목 구조가 고정되지 않았고 검색·조인 요구가 낮다. |
| `assessments` | `structured_result` | ViewinterHR 형식 Mock 평가 원문 중 Flowinter에 필요한 구조화 결과 | 외부 Mock payload 변화에 대응하되 개인정보 전체 원문 저장은 피한다. |
| `interview_plans` | `competencies` | 추가 검증 필요 역량 목록 | Ability가 Structured JSON으로 반환하는 배열 구조이며 별도 조회 축이 아직 없다. |
| `interview_plans` | `recommended_roles` | 추천 면접관 역할 목록 | 역할 추천과 근거가 함께 묶이는 구조라 MVP에서는 JSONB가 단순하다. |
| `interview_plans` | `structured_result` | Interview Plan Ability 전체 산출물 | LLM/Ability 응답 검증 결과를 보존하기 위함이다. |
| `interviews` | `interview_kit_json` | 주요 강점, 추가 검증 영역, 추천 질문 | Kit Version 관리가 MVP 범위 밖이므로 별도 Table을 만들지 않는다. |
| `interviews` | `evaluation_summary_json` | 복수 평가 취합 요약과 판단 근거 | Evaluation Summary 별도 Entity와 Version History가 MVP 범위 밖이다. |
| `evaluations` | `scores` | 면접관별 세부 평가 점수 | 평가 항목이 직무별로 달라질 수 있고 MVP 검색 요구는 `overall_score`, `recommendation` 중심이다. |
| `agent_actions` | `input_summary` | Sanitized 실행 입력 요약 | 입력 구조가 Action별로 달라 별도 Table보다 JSONB가 적합하다. |
| `agent_actions` | `output_summary` | Sanitized 실행 출력 요약 | Ability/Tool별 출력 구조가 다르며 감사 목적의 요약 저장이 핵심이다. |

과도한 JSONB 사용을 피하기 위해 Candidate, Job, Interview, Approval의 핵심 조회·상태 필드는 일반 Column으로 둔다. AgentAction의 JSONB에는 OAuth Token, API Key, 전체 이메일 본문, 불필요한 Candidate 개인정보를 저장하지 않는다.

## 7. Index Strategy

MVP 조회 패턴은 HR Dashboard 중심이다. 상태별 Candidate 목록, Candidate Detail, Interview 진행상태, Agent 실행 이력 조회에 필요한 Index만 우선 제안한다.

- `idx_candidates_status(status)`: HR Dashboard에서 상태별 Candidate를 조회한다.
- `idx_candidates_job_id(job_id)`: Job별 Candidate 목록을 조회한다.
- `idx_assessments_candidate_id(candidate_id)`: Candidate Detail에서 Assessment를 조회한다.
- `idx_interview_plans_candidate_id(candidate_id)`: Candidate Detail에서 InterviewPlan을 조회한다.
- `idx_interviews_candidate_id(candidate_id)`: Candidate의 Human Interview를 조회한다.
- `idx_interviews_status(status)`: Interview Management에서 진행상태별 Interview를 조회한다.
- `idx_interview_assignments_interview_id(interview_id)`: Interview별 면접관 배정을 조회한다.
- `idx_schedule_slots_interview_id(interview_id)`: Interview별 제안 Slot과 선택 Slot을 조회한다.
- `idx_approvals_candidate_id(candidate_id)`: Candidate별 Approval History를 조회한다.
- `idx_agent_runs_candidate_id(candidate_id)`: Candidate별 Agent 실행 이력을 조회한다.
- `idx_agent_actions_agent_run_id(agent_run_id)`: AgentRun Detail에서 Action 목록을 조회한다.

JSONB 내부 필드 검색 Index는 MVP에서 만들지 않는다. Demo 조회가 JSONB 내부 조건 검색을 요구하게 되면 해당 필드만 별도 Column으로 승격하는 것을 우선 검토한다.

## 8. Data Lifecycle Example

Candidate `C001`이 Backend Developer 포지션에 지원한 뒤 Flowinter MVP Workflow를 통과하는 Row 생성 흐름은 다음과 같다.

1. **Job 준비**: `jobs`에 Backend Developer 포지션 Row가 존재한다.
2. **Mock Assessment 수신**: `candidates`에 `C001` Row가 생성되고 상태가 `AI_INTERVIEW_COMPLETED`가 된다. `assessments`에 `external_assessment_id`를 가진 AI 평가 Row가 생성된다.
3. **InterviewPlan 생성**: Hermes가 Interview Plan Ability를 실행하고 `interview_plans` Row를 생성한다. Candidate 상태는 `INTERVIEW_PLAN_READY`가 된다.
4. **HR Human Interview 확인**: HR이 Human Interview 진행과 실제 면접관 구성을 승인하면 `interviews` Row가 생성되고 Candidate 상태는 `HUMAN_INTERVIEW_CONFIRMED`가 된다.
5. **Interviewer 배정**: 확정된 면접관 수만큼 `interview_assignments` Row가 생성된다. 같은 Interview에 동일 Interviewer는 중복 배정되지 않는다.
6. **ScheduleSlot 생성**: Hermes가 Calendar 공통 가능시간을 계산하고 `schedule_slots`에 여러 `PROPOSED` Row를 생성한다. Candidate 상태는 `SLOT_PROPOSED` 이후 `CANDIDATE_SELECTION_PENDING`이 된다.
7. **Candidate 선택 Event 처리**: Mock Event의 `eventId`가 선택된 `schedule_slots.candidate_selection_event_id`에 저장되고 해당 Slot은 `SELECTED`가 된다. 같은 Interview의 나머지 `PROPOSED` Slot은 `EXPIRED`가 된다.
8. **Calendar Event 생성**: 선택 Slot 기준으로 Google Calendar Event를 만들고 `interviews.calendar_event_id`, `scheduled_start_at`, `scheduled_end_at`, `selected_schedule_slot_id`를 저장한다. Candidate 상태는 `SCHEDULED`가 된다.
9. **Interview Kit 생성**: Interview Kit Ability 산출물을 `interviews.interview_kit_json`에 저장한다.
10. **Evaluation 수신**: 면접 종료 후 InterviewAssignment별 Mock Evaluation Event가 들어오면 `evaluations` Row가 생성되거나 Summary 생성 전까지 수정된다.
11. **Evaluation Summary 생성**: 모든 필수 Evaluation이 모이면 Evaluation Summary Ability 결과를 `interviews.evaluation_summary_json`에 저장하고 Candidate 상태를 `EVALUATION_SUMMARIZED` 후 `APPROVAL_PENDING`으로 전이한다.
12. **HR Approval**: HR이 `ON_HOLD`, `HIRED`, `REJECTED` 중 하나를 승인하면 `approvals` Row가 생성된다. `ON_HOLD`는 추후 HR이 `APPROVAL_PENDING`으로 되돌릴 수 있고, `HIRED` 또는 `REJECTED`는 Terminal State다.
13. **Agent Audit**: 위 과정에서 Hermes 실행마다 `agent_runs` Row가 생성되고, 각 Ability/Tool/Integration 작업마다 `agent_actions` Row가 생성된다.

## 9. MVP Simplifications

- Candidate당 Assessment 1개만 사용한다.
- Candidate당 InterviewPlan 1개만 사용한다.
- Candidate당 Human Interview 1개만 사용한다.
- InterviewAssignment당 Evaluation은 최대 1개만 사용한다.
- Interview Kit은 별도 Entity로 만들지 않고 `interviews.interview_kit_json`에 저장한다.
- Evaluation Summary는 별도 Entity로 만들지 않고 `interviews.evaluation_summary_json`에 저장한다.
- 재지원, 재평가, 재응시, Version History는 구현하지 않는다.
- Approval History Entity를 별도로 만들지 않고 `approvals` 자체를 Append 방식 결정 기록으로 사용한다.
- Candidate 전용 Frontend와 Interviewer 전용 Frontend는 만들지 않는다.
- Production 수준의 개인정보 보관기간, 삭제 정책, 마스킹 자동화는 MVP Out of Scope이며 보안 설계 고려사항으로 남긴다.

## 10. Open Questions

- Candidate `email`을 MVP에서 Unique로 둘지, 재지원 가능성을 고려해 중복 허용할지 최종 결정이 필요하다. 현재 ERD는 중복 허용으로 제안한다.
- `ON_HOLD` Approval에서 `reason`을 DB NOT NULL로 강제할지, Application Validation으로만 처리할지 결정이 필요하다.
- Candidate Status와 Interview Status 값을 PostgreSQL `ENUM`으로 둘지 `VARCHAR`와 Application Enum 검증으로 시작할지 결정이 필요하다.
- `interviews.selected_schedule_slot_id`의 FK 순환 구조를 실제 JPA Entity에서 단방향 참조로 표현할지, 선택 여부를 `schedule_slots.status`만으로 판단할지 결정이 필요하다.
- Calendar/Gmail 외부 참조값의 정확한 길이와 형식은 Mock 구현과 Google Integration 설계 시 확정해야 한다.
- AgentAction `idempotency_key`를 모든 Action에 요구할지, 외부 부수 효과가 있는 Action에만 요구할지 구현 단계에서 확정해야 한다.
