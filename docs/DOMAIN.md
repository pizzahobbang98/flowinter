# Flowinter Domain Model

## 1. 개요

Flowinter의 핵심 업무 단위는 **Application(지원 건)** 이다.

Candidate는 사람 자체를 나타내고, Application은 그 사람이 특정 Job에 지원한 한 건을 나타낸다.

```text
Candidate
   │
   └── Application ─── Job
          ├── StageHistory
          ├── HRWorkItem
          └── InterviewerAssignment ─── InterviewerProfile
```

## 2. Job

채용공고 정보를 저장한다.

주요 정보:

- `id`
- `title`
- `departmentName`
- `jobCode`
- `status (OPEN / CLOSED)`

하나의 Job은 여러 Application을 가질 수 있다.

## 3. Candidate

지원자라는 사람의 최소 정보를 저장한다.

주요 정보:

- `id`
- `name`
- `email`

Candidate 자체에는 현재 채용 단계나 평가 점수를 저장하지 않는다.

## 4. Application

Candidate의 특정 Job 지원 한 건이다.

주요 정보:

- `id (UUID)`
- `applicationCode`
- `candidate`
- `job`
- `currentStage`
- `currentStageEnteredAt`

`applicationCode`는 HR과 Agent가 읽기 쉬운 지원번호다.

예:

```text
APP-2026-000002
```

### 활성 Application 규칙

Candidate는 과거 여러 Application 이력을 가질 수 있다.

하지만 동시에 활성 Application은 최대 1개만 허용한다.

- 활성: `DOCUMENT_REVIEW`, `INTERVIEW`, `DECISION`
- 종료: `HIRED`, `REJECTED`

기존 Application이 종료되면 다른 Job에 다시 지원할 수 있다.

## 5. ApplicationStage

| 단계 | 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 서류 검토 |
| `INTERVIEW` | 실제 사람 면접 운영 |
| `DECISION` | 최종 결정 대기 |
| `HIRED` | 채용 완료 |
| `REJECTED` | 불채용 완료 |

단계는 채용 프로세스의 위치를 나타낸다.

미처리 업무나 면접관 확정 상태는 별도 데이터로 관리한다.

## 6. StageHistory

Application의 단계 변경 이력을 저장한다.

주요 정보:

- `stage`
- `enteredAt`
- `exitedAt`

`exitedAt = null`이면 현재 해당 단계에 머물고 있다는 뜻이다.

Application의 `currentStage`와 `currentStageEnteredAt`은 빠른 화면 조회를 위한 현재 값이다.

## 7. HRWorkItem

HR이 확인하거나 처리해야 할 업무다.

주요 정보:

- `type`
- `status (PENDING / COMPLETED)`

예:

- 면접관 확정 확인
- 면접 일정 확인
- 피드백 확인
- 최종 결정 승인 확인

`PENDING` 업무 수가 Dashboard의 미처리 업무와 운영 리스크 분석에 사용된다.

## 8. InterviewerProfile

면접 가능한 직원 Directory다.

주요 정보:

- 이름
- 이메일
- 팀
- 직책
- 면접 가능 여부
- Google Calendar ID

`googleCalendarId`는 Calendar Availability에서 사용한다. 실제 값은 환경설정으로 주입하며 화면에 노출하지 않는다.

## 9. InterviewerAssignment

특정 Application에 실제 확정된 면접관을 저장한다.

하나의 Application은 여러 InterviewerAssignment를 가질 수 있다.

Assignment는 `InterviewerProfile`을 참조한다.

면접관은 채용팀이 확정한다. HR은 확정된 면접관을 확인하고 일정 조율을 진행한다.

## 10. Recruitment Risk Context

채용 운영 리스크 판단에는 다음 정보만 사용한다.

- `applicationStage`
- `hoursInCurrentStage`
- `pendingWorkItemCount`
- `interviewerAssigned`

지원자의 역량, 성격, 합격 가능성은 입력하지 않는다.

## 11. Calendar Availability Context

Calendar 조회 전 Spring Boot가 다음 정보를 만든다.

- `applicationCode`
- 확정 면접관의 `calendarIds`

다음 조건을 먼저 검증한다.

- Application 존재
- INTERVIEW 단계
- 확정 면접관 존재
- 모든 면접관 Calendar 설정 존재

통과한 경우에만 Hermes와 Agentria를 호출한다.

## 12. 운영 원칙

- Candidate와 Application을 구분한다.
- Application 단계와 HRWorkItem 상태를 섞지 않는다.
- 면접관 선정은 채용팀 책임이다.
- 일정 계산은 실제 Calendar 정보를 사용한다.
- HR의 최종 결정만 Application을 `HIRED` 또는 `REJECTED`로 이동시킨다.

## 13. 향후 확장

- 실제 Interview Entity와 상세 일정 모델
- Calendar Event 생성
- SLA / Deadline
- Reminder / Escalation
- ApplicationActivity / AuditLog
