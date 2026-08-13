# Flowinter ERD

## 1. ERD Overview

Flowinter v2의 데이터 모델은 HR 채용 운영을 위한 Application 중심 모델이다. Candidate는 사람 자체를, Job은 채용공고를, Application은 특정 Candidate의 특정 Job 지원 건을 표현한다.

이 문서는 v2 목표 데이터 모델이며 SQL DDL, JPA Entity, DB migration을 생성하거나 기존 구현된 Job 테이블을 변경하지 않는다.

## 2. Mermaid ER Diagram

```mermaid
erDiagram
    candidates ||--o{ applications : submits
    jobs ||--o{ applications : receives
    applications ||--o{ stage_histories : records
    applications ||--o{ hr_work_items : requires
    applications ||--o{ interviewer_assignments : assigns
    interviewer_profiles ||--o{ interviewer_assignments : confirms
    applications ||--o{ interviews : operates

    candidates {
        UUID id PK
        VARCHAR name
        VARCHAR email
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    jobs {
        UUID id PK
        VARCHAR title
        VARCHAR department_name
        VARCHAR job_code UK
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    applications {
        UUID id PK
        VARCHAR application_code UK
        UUID candidate_id FK
        UUID job_id FK
        VARCHAR current_stage
        TIMESTAMPTZ current_stage_entered_at
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    stage_histories {
        UUID id PK
        UUID application_id FK
        VARCHAR stage
        TIMESTAMPTZ entered_at
        TIMESTAMPTZ exited_at NULL
    }

    hr_work_items {
        UUID id PK
        UUID application_id FK
        VARCHAR type
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    interviewer_assignments {
        UUID id PK
        UUID application_id FK
        UUID interviewer_profile_id FK
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }

    interviewer_profiles {
        UUID id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR department_name
        VARCHAR role_title
        BOOLEAN interviewer_eligible
    }

    interviews {
        UUID id PK
        UUID application_id FK
    }
```

## 3. Table Definitions

### 3.1 jobs

- **Purpose**: 채용공고의 기준 정보를 저장한다.
- **Current implementation**: 기존 Java `Job` Entity와 `JobStatus(OPEN, CLOSED)` 구현을 유지한다.
- **Primary Key**: `id UUID`
- **사람 친화적 식별자**: `application_code VARCHAR NOT NULL UNIQUE`. 예: `APP-2026-000001`. UUID는 시스템 내부 식별자이며, HR/Hermes는 동명이인 또는 여러 지원 이력을 정확히 식별할 때 applicationCode를 사용한다. `CandidateCode`는 현재 MVP 범위에 없다.
- **주요 Column**: `title`, `department_name`, `job_code`, `status`, `created_at`, `updated_at`
- **관계**: `jobs 1:N applications`

### 3.2 candidates

- **Purpose**: 지원자라는 사람 자체의 최소 식별·연락처를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `name VARCHAR NOT NULL`
  - `email VARCHAR NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: 없음
- **관계**: `candidates 1:N applications`
- **Constraints**: `email` 단독 Unique는 두지 않는다. 재지원 및 동일 연락처의 운영 정책은 후속 비즈니스 규칙에서 다룬다.
- **Excluded in MVP**: `job_id`, `status`, `status_changed_at`, `external_candidate_reference`, 평가·인터뷰 관련 컬럼

### 3.3 applications

- **Purpose**: Candidate가 특정 Job에 지원한 한 건이며, 채용 운영의 핵심 Aggregate를 저장한다.
- **Primary Key**: `id UUID`
- **주요 Column**:
  - `candidate_id UUID NOT NULL`
  - `job_id UUID NOT NULL`
  - `current_stage VARCHAR NOT NULL`
  - `current_stage_entered_at TIMESTAMPTZ NOT NULL`
  - `created_at TIMESTAMPTZ NOT NULL`
  - `updated_at TIMESTAMPTZ NOT NULL`
- **Foreign Key**: `candidate_id -> candidates.id`, `job_id -> jobs.id`
- **Indexes**: `idx_applications_candidate_stage (candidate_id, current_stage)`, `idx_applications_job_stage (job_id, current_stage)`, `idx_applications_current_stage (current_stage)`
- **관계**: StageHistory, HRWorkItem, Interview의 기준점이다.
- **Domain Rule**: 재지원과 과거 지원 이력을 보존한다. Candidate는 `HIRED`, `REJECTED`가 아닌 현재 단계를 가진 활성 Application을 동시에 하나만 가질 수 있다. Job이 달라도 기존 활성 Application이 있으면 새 Application을 만들 수 없고, 종료 후에는 다른 Job에 새 Application을 만들 수 있다. 같은 Candidate의 과거 재지원을 막는 Unique Constraint는 추가하지 않는다. Application Service가 `existsByCandidateIdAndCurrentStageIn(...)` 조회 결과로 생성 가능 여부를 판단한다.

### 3.4 stage_histories

- **Purpose**: Application 단계 변경의 원본 이력을 저장한다.
- **Primary Key**: `id UUID`
- **핵심 관계**: `application_id -> applications.id`
- **주요 Column**: `stage VARCHAR NOT NULL`, `entered_at TIMESTAMPTZ NOT NULL`, `exited_at TIMESTAMPTZ NULL`.
- **의미**: 한 행은 하나의 Application이 하나의 단계에 머문 구간이다. `exited_at`이 `NULL`이면 현재 해당 단계에 머무르는 구간이며, 체류 시간은 종료 시각(진행 중이면 현재 시각)과 `entered_at`의 차이로 계산한다.
- **향후 확장**: 변경 주체와 사유는 초기 StageHistory 물리 스키마에 포함하지 않으며, 필요 시 `ApplicationActivity` 또는 `AuditLog`로 관리한다.
- **원칙**: Application의 `current_stage`, `current_stage_entered_at`은 빠른 조회를 위한 현재 값이다. 변경 이력과 단계 체류 시간의 원본은 StageHistory다.

### 3.5 hr_work_items

- **Purpose**: HR이 처리해야 할 운영 업무를 Application에 연결한다.
- **Primary Key**: `id UUID`
- **핵심 관계**: `application_id -> applications.id`
- **주요 Column**: `type VARCHAR NOT NULL`, `status VARCHAR NOT NULL`, `created_at TIMESTAMPTZ NOT NULL`, `updated_at TIMESTAMPTZ NOT NULL`.
- **Status**: `PENDING`, `COMPLETED`. `PENDING`인 행이 향후 Application별 `pendingWorkItemCount`에 포함된다.
- **Type**: 업무 유형 enum은 아직 확정하지 않아 문자열로 저장한다.
- **Indexes**: `idx_hr_work_items_application_status (application_id, status)`는 Application별 pending 업무 count 조회를 지원한다.
- **업무 예시**: 면접관 배정 필요, 일정 확정 필요, 피드백 미제출 확인, 결정 승인 필요.
- **Scope**: 담당자, 기한, 차단 사유와 자동 생성 규칙은 아직 구현하지 않는다.

### 3.6 interviews

- **Purpose**: AI 면접이 아닌 실제 사람 면접의 운영 정보를 Application 기준으로 관리한다.
- **핵심 관계**: `application_id -> applications.id`
- **Scope**: InterviewerAssignment의 최소 저장 모델은 구현했으며, Interview Entity와 상세 일정 모델은 후속 확장으로 둔다.

### 3.7 interviewer_assignments

- **Purpose**: 실제 사람 면접에 필요한 면접관의 Application별 배정을 저장한다.
- **Primary Key**: `id UUID`
- **핵심 관계**: `application_id -> applications.id`, `interviewer_profile_id -> interviewer_profiles.id`
- **주요 Column**: `interviewer_profile_id UUID NOT NULL`, `created_at TIMESTAMPTZ NOT NULL`, `updated_at TIMESTAMPTZ NOT NULL`.
- **식별 방식**: 실제 `InterviewerProfile` FK를 저장한다. 면접관 선정은 채용 대상 팀의 책임이며 HR은 확정 Assignment를 조회해 일정 조율을 수행한다.
- **Indexes**: `idx_interviewer_assignments_application (application_id)`는 Application별 Assignment 존재 여부 조회를 지원한다.
- **Scope**: Assignment 상태, 역할, 우선순위, 일정·Calendar 식별자, 자동 배정은 구현하지 않는다.

## 4. ApplicationStage

MVP의 `applications.current_stage`와 StageHistory의 `stage`는 Java Enum과 `VARCHAR` 저장을 전제로 하며, 동적 Pipeline Entity는 아직 도입하지 않는다.

| 값 | 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 지원 서류·기본 정보 검토와 다음 조치 판단 |
| `INTERVIEW` | 실제 사람 면접의 배정·일정·진행 관리 |
| `DECISION` | HR의 최종 결정 대기 |
| `HIRED` | 해당 Application의 채용 완료 종료 단계 |
| `REJECTED` | 해당 Application의 불채용 종료 단계 |

`HIRED`와 `REJECTED`는 Candidate 전체가 아닌 Application의 종료 단계다. 세부 일정·면접관 배정·업무 완료 상태를 ApplicationStage에 추가하지 않는다.

## 5. Relationship and Index Principles

- Candidate는 Job을 직접 참조하지 않고 Application을 통해 Job과 연결된다.
- Job은 Candidate 컬렉션이 아니라 Application 관계를 통해 지원 이력을 가진다.
- Candidate의 Application/활성 Application 조회에는 `(candidate_id, current_stage)`, Job별 Application 조회에는 `(job_id, current_stage)`, stage 전역 조회에는 `(current_stage)` 인덱스를 사용한다.
- `stage_histories.application_id`, `hr_work_items.application_id` 인덱스는 각 도메인의 조회 요구가 구현될 때 별도로 검토한다.
- `interviewer_assignments.application_id`는 Application별 Assignment 존재 여부 조회를 위해 인덱싱한다.
- StageHistory 체류 시간 분석을 위해 `application_id`와 진입 시각 기준 조회를 지원해야 한다.
- Candidate 전역 단일 활성 Application 제약은 Service 계층에서 먼저 정의한다. 동일 Candidate·Job 조합으로 범위를 좁히지 않는다.

## 6. Future Extensions

- Interviewer Entity와 InterviewerAssignment의 일정·역할·상태 상세 모델
- SLA / Deadline
- HR Action Queue의 상세 필드와 담당자 모델
- Bottleneck Detector
- 자동 Reminder / Escalation
- RecruitmentPipeline 및 PipelineStage 커스터마이징
- 범용 ApplicationActivity / AuditLog
- 필요 시 Decision 상세 이력 모델

## 7. Deprecated v1 Tables and Columns

다음 v1 설계는 Flowinter v2 대상 ERD에서 제거한다.

- `assessments`
- `interview_plans`
- AI Interview Kit JSON
- AI Evaluation Summary JSON
- ViewinterHR Mock Assessment 식별자와 점수·추천 컬럼
- Candidate의 `job_id`, `status`, `status_changed_at`

기존 v1의 Assessment, InterviewPlan, AI Ability 산출물과 Candidate 상태는 GenesisLab/ViewinterHR와 겹치는 평가 중심 기능이므로 v2 물리 모델의 기준이 아니다.
