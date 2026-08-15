# Flowinter ERD

## 1. 개요

현재 Flowinter MVP는 Application을 중심으로 채용 운영 데이터를 저장한다.

Candidate는 사람을, Job은 채용공고를, Application은 특정 지원 한 건을 나타낸다.

## 2. Mermaid ERD

```mermaid
erDiagram
    candidates ||--o{ applications : submits
    jobs ||--o{ applications : receives
    applications ||--o{ stage_histories : records
    applications ||--o{ hr_work_items : requires
    applications ||--o{ interviewer_assignments : has
    interviewer_profiles ||--o{ interviewer_assignments : assigned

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
        TIMESTAMPTZ exited_at
    }

    hr_work_items {
        UUID id PK
        UUID application_id FK
        VARCHAR type
        VARCHAR status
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
        VARCHAR google_calendar_id UK
    }

    interviewer_assignments {
        UUID id PK
        UUID application_id FK
        UUID interviewer_profile_id FK
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }
}
```

- `stage_histories.exited_at`은 현재 단계가 진행 중이면 `NULL`입니다.
- `interviewer_profiles.google_calendar_id`는 Calendar가 연결되지 않은 경우 `NULL`일 수 있습니다.

## 3. 주요 테이블

### jobs

채용공고 정보를 저장한다.

- `id`: UUID PK
- `job_code`: 사람이 읽기 쉬운 공고 코드
- `status`: `OPEN`, `CLOSED`

> `application_code`는 jobs가 아니라 applications 테이블에 저장한다.

### candidates

지원자라는 사람 정보를 저장한다.

- `id`
- `name`
- `email`

Candidate는 Job이나 현재 채용 단계를 직접 갖지 않는다.

### applications

특정 Candidate의 특정 Job 지원 한 건이다.

- `id`: 내부 UUID
- `application_code`: HR/Hermes가 사용하는 지원번호
- `candidate_id`
- `job_id`
- `current_stage`
- `current_stage_entered_at`

예:

```text
APP-2026-000002
```

Candidate는 동시에 활성 Application을 최대 1개만 가질 수 있다. 이 규칙은 Service 계층에서 검증한다.

### stage_histories

Application의 단계 변경 이력을 저장한다.

`exited_at = NULL`이면 현재 단계 구간이다.

### hr_work_items

Application에 연결된 HR 운영 업무다.

- `status`: `PENDING`, `COMPLETED`

`PENDING` 업무가 미처리 업무 수에 포함된다.

### interviewer_profiles

면접 가능한 직원 Directory다.

- 이름
- 이메일
- 팀
- 직책
- 면접 가능 여부
- `google_calendar_id`

`google_calendar_id`는 nullable이며 Calendar Availability가 필요한 Demo Profile에 설정한다.

### interviewer_assignments

Application에 확정된 면접관을 연결한다.

- `application_id`
- `interviewer_profile_id`

HR은 이 Assignment를 읽어 확정 면접관의 일정 조율을 진행한다.

## 4. ApplicationStage

| 값 | 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 서류 검토 |
| `INTERVIEW` | 면접 운영 |
| `DECISION` | 최종 결정 대기 |
| `HIRED` | 채용 완료 |
| `REJECTED` | 불채용 완료 |

## 5. 주요 관계

- Candidate 1:N Application
- Job 1:N Application
- Application 1:N StageHistory
- Application 1:N HRWorkItem
- Application 1:N InterviewerAssignment
- InterviewerProfile 1:N InterviewerAssignment

## 6. 현재 ERD에 없는 항목

아래 항목은 현재 MVP의 물리 테이블 기준에서 제외한다.

- 상세 Interview 일정 Entity
- Calendar Event 저장 모델
- Gmail 발송 이력
- SLA / Deadline
- 범용 AuditLog

필요하면 후속 버전에서 추가한다.
