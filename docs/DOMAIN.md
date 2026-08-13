# Flowinter Domain Model

## 1. Domain Overview

Flowinter v2는 HR 담당자가 채용 운영에서 발생하는 지연, 병목, 담당자 미배정, 일정 문제와 처리 업무를 관리하는 Domain이다. 지원자 평가나 AI 면접 서비스가 아니며, 채용 운영의 핵심 단위는 사람 자체가 아니라 특정 Job에 대한 **Application**이다.

```text
Job
└─ Application (채용 운영 Aggregate)
   ├─ Candidate (지원자 참조)
   ├─ StageHistory
   ├─ HRWorkItem
   └─ Interview (실제 사람 면접)
```

## 2. Aggregate / Entity Definition

### 2.1 Job

- **Purpose**: 채용공고의 기준 정보를 관리한다.
- **Current implementation**: 기존 `Job` Entity, `JobStatus(OPEN, CLOSED)`, Repository 구현을 유지한다.
- **관계**: 하나의 Job은 여러 Application을 가질 수 있다.
- **책임**: 공고의 제목, 부서, 코드, 공개 상태를 제공한다. 지원자나 운영 상태를 직접 소유하지 않는다.

### 2.2 Candidate

- **Purpose**: 지원자라는 사람 자체의 최소 식별·연락처를 관리한다.
- **MVP 필드**: `id`, `name`, `email`, `createdAt`, `updatedAt`
- **관계**: 하나의 Candidate는 여러 Application을 가질 수 있다.
- **책임**: 사람 정보를 표현한다. Job 참조, 채용 단계, 평가 점수, 인터뷰 상태, `statusChangedAt`은 갖지 않는다.
- **Excluded in MVP**: `externalCandidateReference`. 실제 ATS 연동 요구가 생길 때 외부 제공자와 식별자 모델을 별도로 검토한다.

### 2.3 Application

- **Purpose**: Candidate가 특정 Job에 지원한 한 건이며, 채용 운영의 핵심 Aggregate다.
- **식별자**: `id(UUID)`는 시스템 내부 식별자이고, `applicationCode`는 HR/Hermes가 사용하는 사람이 읽을 수 있는 공식 지원번호다. `applicationCode`는 `APP-2026-000001` 형식으로 저장하며 `UNIQUE`, `NOT NULL`이다.
- **관계**: 하나의 Application은 하나의 Candidate와 하나의 Job을 참조한다. Candidate와 Job은 각각 여러 Application을 가질 수 있다.
- **핵심 상태**: `currentStage`, `currentStageEnteredAt`.
- **책임**: 현재 채용 단계, Application Service가 처리하는 허용된 단계 변경, 관련 HRWorkItem과 실제 사람 면접 운영의 기준점을 제공한다.
- **Domain Rule**: 재지원과 과거 지원 이력은 보존한다. Candidate는 동시에 하나의 활성 Application만 가질 수 있으며, 활성은 `HIRED`, `REJECTED`가 아닌 현재 단계를 뜻한다. Job이 달라도 기존 활성 Application이 있으면 새 Application을 만들 수 없다. 종료 후에는 다른 Job에 새 Application을 만들 수 있다. 이 규칙은 DB Unique Constraint가 아니라 Application Service가 `ApplicationRepository.existsByCandidateIdAndCurrentStageIn(...)`으로 확인해 생성 시 검증한다.
- **식별 원칙**: 동일 이름의 Candidate 또는 Application이 여러 개일 수 있으므로 HR/Hermes는 이름만으로 특정 지원 건을 선택하지 않고 `applicationCode`를 사용한다. `CandidateCode`는 현재 MVP 범위에 없다.

### 2.4 ApplicationStage

MVP는 동적 RecruitmentPipeline Entity를 구현하지 않고 다음 고정 단계를 사용한다.

| 단계 | 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 지원 서류·기본 정보 검토와 다음 조치 판단 단계 |
| `INTERVIEW` | 실제 사람 면접의 배정·일정·진행을 관리하는 단계 |
| `DECISION` | HR의 최종 결정이 필요한 단계 |
| `HIRED` | 해당 Application의 채용 완료 종료 단계 |
| `REJECTED` | 해당 Application의 불채용 종료 단계 |

`DOCUMENT_REVIEW`는 AI 평가 완료를 전제로 하지 않는 초기 운영 단계를 뜻하므로 기존 `AI_INTERVIEW_COMPLETED`와 충돌하지 않는다. `HIRED`, `REJECTED`는 Candidate 전체가 아닌 Application의 종료 단계다.

Java `ApplicationStage.isTerminal()`은 `HIRED`, `REJECTED`만 종료 상태로 판단하고, `activeStages()`는 `DOCUMENT_REVIEW`, `INTERVIEW`, `DECISION`을 반환한다. Application Service는 이 활성 단계 집합으로 Candidate의 기존 활성 Application 존재 여부를 확인한다.

### 2.5 StageHistory

- **Purpose**: Application의 단계 변경 이력을 기록한다.
- **관계**: 하나의 Application은 여러 StageHistory를 가진다.
- **책임**: 하나의 Application이 하나의 단계에 머문 구간을 `stage`, `enteredAt`, `exitedAt`으로 보존한다. `exitedAt`이 `null`이면 현재 해당 단계에 머무르는 구간이며, 체류 시간은 종료 시각(진행 중이면 현재 시각)과 진입 시각의 차이로 계산한다.
- **Source of Truth**: StageHistory가 실제 단계 변경 이력의 원본이다. Application의 `currentStage`, `currentStageEnteredAt`은 빠른 조회를 위한 현재 상태값이다.
- **Current implementation**: Application Service의 stage transition은 현재 열린 StageHistory를 종료하고, 동일 timestamp로 다음 StageHistory와 Application의 현재 stage snapshot을 갱신한다.
- **향후 확장**: 변경 주체와 사유는 초기 StageHistory 물리 스키마에 저장하지 않으며, 필요 시 `ApplicationActivity` 또는 `AuditLog`로 확장한다.

### 2.6 HRWorkItem

- **Purpose**: HR 담당자가 처리해야 할 채용 운영 업무를 표현한다.
- **관계**: 하나의 Application은 여러 HRWorkItem을 가질 수 있다.
- **예시**: 면접관 배정 필요, 일정 확정 필요, 피드백 미제출 확인, 결정 승인 필요.
- **Current implementation**: `id`, `application`, `type`, `status`, `createdAt`, `updatedAt`을 저장한다. `type`은 업무 유형 enum이 아직 확정되지 않아 문자열로 저장하며, status는 `PENDING`, `COMPLETED`를 사용한다.
- **책임**: 어떤 지원 건에 어떤 운영 조치가 필요한지 드러낸다. `PENDING`인 HRWorkItem이 향후 해당 Application의 `pendingWorkItemCount` 대상이다. 담당자, 기한, 차단 사유, SLA 같은 상세 필드는 향후 확장 시 구체화한다.

### 2.7 Interview

- **Purpose**: AI 면접이 아닌 실제 사람 면접의 운영 정보를 관리한다.
- **관계**: Interview는 하나의 Application에 속한다.
- **책임**: Application의 `INTERVIEW` 단계에서 필요한 실제 면접 운영 정보를 제공한다.
- **Future extension**: InterviewerAssignment의 일정·역할·상태와 일정 관리의 상세 모델은 후속 설계에서 연결한다.

### 2.8 InterviewerAssignment

- **Purpose**: 특정 Application의 실제 사람 면접에 면접관이 배정되었음을 저장한다.
- **관계**: 하나의 Application은 여러 InterviewerAssignment를 가질 수 있으며, Assignment는 Application과 InterviewerProfile을 각각 `ManyToOne`으로 참조한다.
- **Current implementation**: `id`, `application`, `interviewerProfile`, `createdAt`, `updatedAt`을 저장한다. Assignment는 실제 InterviewerProfile을 참조하므로 이름·이메일·부서·직책을 일관되게 조회할 수 있다.
- **Current implementation**: `InterviewerAssignmentService`는 Application 존재를 확인한 뒤 Assignment 존재 여부를 boolean으로 조회한다. 이 값은 아직 Recruitment Risk에 연결하지 않는다.
- **운영 책임**: 면접관 선정은 채용 대상 팀이 수행한다. HR은 확정된 Assignment를 확인하고 후속 일정 조율을 수행한다.
- **Scope**: Assignment 상태·역할·일정·자동 배정은 구현하지 않는다.

## 3. Operational Principles

- Candidate에는 채용 프로세스 상태를 두지 않는다.
- Application의 단계와 HRWorkItem의 업무 상태를 혼용하지 않는다. 단계는 채용 프로세스의 위치이고, WorkItem은 사람이 처리해야 할 조치다.
- 지연과 병목은 StageHistory의 체류 시간 및 향후 WorkItem의 기한·차단 정보로 분석한다.
- 실제 사람 면접의 일정·배정 세부 상태는 Application의 전역 단계가 아니라 Interview 및 향후 관련 도메인에서 관리한다.
- HR의 명시적 결정만 Application을 `HIRED` 또는 `REJECTED` 종료 단계로 이동시킨다.
- 초기 MVP는 별도 Decision Entity 없이 `HIRED`, `REJECTED` StageHistory 전이로 최종 결과를 기록한다.
- HRWorkItem 등의 상태 변경을 StageHistory에 기록하지 않는다. 범용 ApplicationActivity / AuditLog가 필요해지면 별도 확장으로 도입한다.

## 4. Future Extensions

- Interviewer Entity와 InterviewerAssignment의 일정·역할·상태 상세 모델
- SLA / Deadline
- HR Action Queue의 상세 상태와 담당자 모델
- Bottleneck Detector
- 자동 Reminder / Escalation
- 동적 RecruitmentPipeline / PipelineStage 커스터마이징
- 범용 ApplicationActivity / AuditLog
- 필요 시 Decision 상세 이력 모델

## 5. Deprecated v1 Design

Flowinter v2는 다음 v1 도메인과 상태·Action을 사용하지 않는다.

- Assessment
- InterviewPlan
- AI Interview Kit
- AI Evaluation Summary
- `ANALYZE_ASSESSMENT`
- `CALL_INTERVIEW_PLAN_ABILITY`
- `CALL_INTERVIEW_KIT_ABILITY`
- `CALL_EVALUATION_SUMMARY_ABILITY`
- ViewinterHR Mock Assessment 연동
- `AI_INTERVIEW_COMPLETED`
- `INTERVIEW_PLAN_READY`
- `EVALUATION_SUMMARIZED`

이 항목들은 GenesisLab/ViewinterHR와 겹치는 지원자 평가·추천 기능이므로 v2 Domain의 구현 대상이 아니다.
