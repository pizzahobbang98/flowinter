# Flowinter Architecture

## 1. Architecture Goals

Flowinter v2는 HR 채용 운영 시스템이다. Spring Boot와 PostgreSQL은 Candidate, Job, Application, StageHistory, HRWorkItem, 실제 사람 Interview의 Source of Truth가 된다.

이 문서는 v2 목표 아키텍처를 설명한다. 현재 구현 상태는 아래에 별도로 구분한다.

시스템은 다음을 보장한다.

- 사람(Candidate)과 지원 건(Application)을 분리한다.
- Application 단계 변경의 원본을 StageHistory에 남긴다.
- HR이 처리할 업무와 병목을 Application 기준으로 확인할 수 있게 한다.
- 지원자 평가와 최종 채용 결정은 자동화하지 않는다.
- 기존 구현된 Job Entity/Repository의 계약을 유지한다.

## 2. Technology Stack

| Layer | Technology | Responsibility |
| --- | --- | --- |
| Frontend | Next.js, TypeScript | HR Dashboard와 운영 현황 표시 |
| Backend | Java, Spring Boot, Spring Data JPA | Domain Rule, REST API, Application 운영 로직 |
| Database | PostgreSQL | Job, Candidate, Application, StageHistory, HRWorkItem, Interview 영속화 |

## 3. High-Level Architecture

```text
HR Dashboard (Next.js)
        │ REST API
        ▼
Spring Boot Backend
 ├─ Job Domain
 ├─ Candidate Domain
 ├─ Application Domain
 │   ├─ StageHistory
 │   └─ HRWorkItem
 └─ Interview Domain
        │
        ▼
PostgreSQL
```

Candidate는 사람 정보만 보관한다. Application은 Job과 Candidate를 연결하며, 현재 단계·단계 이력·운영 업무의 기준점이다.

### Current implementation status

현재 구현 완료:

- Job
- Candidate
- Application
- StageHistory
- Application Service (Application 생성 및 활성 Application 규칙 검증)
- Application stage transition Service
- HRWorkItem Entity / Repository
- InterviewerAssignment Entity / Repository
- InterviewerAssignment Service (Application별 Assignment 존재 조회)
- RecruitmentRiskContext 기반 Recruitment Risk Service 분석 (DB Context → 기존 Hermes 분석 경로)
- applicationId 기반 Recruitment Risk REST API
- active Application 기반 HR 운영 큐 조회 API (DB 운영 상태만 조회, Hermes 미호출)
- HR Dashboard의 명시적 Recruitment Risk 분석 action 및 Application별 결과 카드
- `demo` profile 기반의 재현 가능한 HR 운영 데이터 fixture (서버 시작 시 AI 호출 없음)

아직 미구현:

- Recruitment Risk 분석 이력 UI

## 4. Component Responsibilities

| Component | Responsibility | Does not do |
| --- | --- | --- |
| Frontend | HR이 Application 단계, 이력, 업무, 면접 운영 현황을 확인·처리 | 지원자 평가, 직접 DB 접근, 상태 규칙 구현 |
| Spring Boot | Domain Rule 검증, StageHistory 기록, HRWorkItem 관리, 실제 사람 Interview 운영 경계 | AI 평가·점수화·AI 면접 질문·AI 결정 |
| PostgreSQL | 운영 데이터와 이력의 영속화 | 업무 자동 실행 또는 채용 결정 |
| HR | 단계 이동, 운영 업무 처리, 실제 사람 면접 운영, 최종 결정 | 자동화에 최종 판단 위임 |
| Future Automation | 지연·미배정·기한 위험 알림과 업무 생성 보조 | 단계 자동 전이, 지원자 평가, 채용 결과 결정 |

## 5. Data Ownership

| Domain | Owner | Notes |
| --- | --- | --- |
| Job | Job Domain | 기존 구현과 `OPEN` / `CLOSED` 상태를 유지한다. |
| Candidate | Candidate Domain | `id`, `name`, `email`, timestamps만 보관한다. |
| Application | Application Domain | Candidate와 Job을 연결하는 운영 Aggregate다. |
| StageHistory | Application Domain | 단계 변경 이력의 원본이다. |
| HRWorkItem | Application Domain | 지원 건별로 필요한 HR 조치를 표현한다. |
| Interview | Interview Domain | Application에 속한 실제 사람 면접 운영 정보다. |

## 6. Operational Data Flow

1. Application Service는 Candidate와 Job을 연결해 Application을 만든다. Candidate는 `HIRED`, `REJECTED`가 아닌 활성 Application을 동시에 하나만 가질 수 있으므로, Job이 달라도 기존 활성 Application이 있으면 생성할 수 없다. 종료 Application은 보존하며, 이 규칙은 Application Service에서 검증한다.
2. Application은 `DOCUMENT_REVIEW`와 최초 StageHistory를 가진다.
3. HR은 단계별로 필요한 HRWorkItem을 확인·처리한다.
4. 실제 사람 면접이 필요하면 Application을 `INTERVIEW`로 이동하고 Interview 운영 정보를 연결한다.
5. HR은 `DECISION` 단계에서 `HIRED` 또는 `REJECTED`를 결정한다.
6. 모든 단계 이동은 StageHistory에 기록되어 지연과 병목 분석의 근거가 된다.

## 7. Future Integration and Automation Boundary

Calendar, 알림, HRIS/ATS 연동, Reminder, Escalation은 후속 확장이다. 도입 시에도 외부 결과는 Spring Boot Domain Service에서 검증·기록하며, 외부 시스템 또는 자동화가 Application 단계나 최종 결정을 임의로 바꾸지 못하게 한다.

### Cross-cutting principles

- DB 비밀번호와 API Secret은 코드에 하드코딩하지 않고 Frontend에 노출하지 않는다.
- Candidate의 이름과 이메일은 개인정보로 취급하며 로그에 전체 값을 불필요하게 출력하지 않는다.
- 인증·인가는 초기 MVP 구현 범위 밖일 수 있으나 실제 서비스에서는 HR 사용자 인증과 권한 검사가 필요하다.
- 테스트는 Domain/Service 단위, 실제 PostgreSQL Repository, Controller/API 통합 테스트로 나눈다. 상태 전이와 Candidate 전역 단일 활성 Application 규칙은 핵심 비즈니스 규칙으로 검증한다.
- 외부 시스템 또는 향후 자동화에는 실패·재시도 테스트를 별도로 고려한다. Reminder / Escalation이 추가되면 실행 결과와 실패 원인을 추적한다.
- StageHistory는 단계 이력의 원본이다. HRWorkItem 등의 상세 변경은 향후 ApplicationActivity / AuditLog로 확장할 수 있으며, 초기 MVP에서 별도 Audit Entity를 구현하지 않는다.

## 8. Repository Mapping

```text
backend/
├── .../job/          # implemented Job Entity / Repository
├── .../candidate/    # implemented Candidate Entity / Repository
├── .../application/  # implemented Application, StageHistory, HRWorkItem, InterviewerAssignment Entity / Repository
└── .../interview/    # future human Interview domain
```

Interview Entity와 일정 관련 모델은 아직 구현되지 않았다.

### Hermes project plugin

Flowinter uses the project-local Hermes plugin at `.hermes/plugins/flowinter-agentria/`. Set `HERMES_ENABLE_PROJECT_PLUGINS=1` when running Hermes so it discovers the plugin. Plugin source is version controlled, while secrets, Hermes credentials, runtime session data, and global Hermes configuration are intentionally not version controlled.

## 9. Explicitly Excluded v1 Architecture

Flowinter v2는 다음 v1 구성요소를 아키텍처 대상으로 사용하지 않는다.

- Agentria의 Assessment 기반 Interview Plan, Interview Kit, Evaluation Summary Ability
- ViewinterHR 및 Viewinter Mock Assessment Adapter
- AI 평가·점수화·영상/음성/표정 평가
- AI 면접 질문·면접 계획·평가 요약
- Assessment, InterviewPlan, AI Interview Kit, AI Evaluation Summary 저장 모델

## 10. Future Extensions

- Interviewer Entity와 InterviewerAssignment의 일정·역할·상태 상세 모델
- SLA / Deadline
- HR Action Queue의 상세 구현
- Bottleneck Detector
- 자동 Reminder / Escalation
- RecruitmentPipeline 커스터마이징
- 범용 ApplicationActivity / AuditLog
- 필요 시 Decision 상세 이력 모델

## 11. Open Questions

- Application 생성 시점과 생성 주체를 확정해야 한다.
- ApplicationStage의 되돌림·보류 규칙을 확정해야 한다.
- HRWorkItem의 담당자, 기한, 차단 사유, 상태 모델을 확정해야 한다.
- 실제 사람 면접의 일정 및 InterviewerAssignment 모델을 확정해야 한다.
