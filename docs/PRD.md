# Flowinter PRD

## 1. Product Overview

- **Product Name**: Flowinter
- **One-line Description**: HR 담당자가 채용 프로세스의 지연, 병목, 담당자 미배정, 일정 문제와 처리해야 할 업무를 관리하는 채용 운영 시스템이다.
- **Product Goal**: 지원자 평가가 아닌 채용 운영의 진행 현황과 다음 조치를 명확히 하여, 담당자가 업무를 놓치지 않고 병목을 해소하도록 돕는다.

Flowinter는 GenesisLab/ViewinterHR 등 외부 평가 서비스의 기능을 재구현하지 않는다. 지원자 역량 평가, 점수화, 영상·음성·표정 평가, AI 면접 질문 추천, AI Interview Kit, AI 면접 계획, AI 평가 요약과 Viewinter Mock Assessment 연동은 MVP 범위 밖이다.

## 2. Problem Definition

채용 운영에서는 지원자 자체보다 특정 채용공고에 대한 **지원 건**이 업무의 단위다. 같은 지원자가 다른 공고에 지원하거나 과거 지원 이력이 있을 수 있으며, 각 지원 건은 서로 다른 단계, 담당자, 일정, 지연 사유와 결과를 가진다.

기존의 `Job 1:N Candidate` 모델은 사람과 지원 건을 구분하지 못한다. Flowinter v2는 Candidate와 Application을 분리하고, Application을 채용 운영의 핵심 단위로 사용한다.

## 3. Target Users

| 사용자 | 역할 | Flowinter에서의 책임 |
| --- | --- | --- |
| HR 담당자 | 주 사용자 | 지원 건의 단계, 업무, 담당자, 일정, 지연과 결정 상태를 관리한다. |
| Hiring Manager | 협업자 | 필요한 검토·결정 업무를 수행하거나 HR과 협의한다. |
| Interviewer | 협업자 | 배정된 실제 사람 면접과 관련 일정·피드백 업무에 참여한다. |
| Candidate | 외부 당사자 | 지원 건의 대상인 사람이며, Flowinter MVP의 직접 사용자는 아니다. |

## 4. Core Domain Model

```text
Candidate (사람) 1 ─── N Application (지원 건) N ─── 1 Job (채용공고)
                              ├─ 1:N StageHistory
                              ├─ 1:N HRWorkItem
                              └─ 1:N Interview
```

- **Candidate**는 사람의 최소 식별·연락처만 보관한다.
- **Application**은 Candidate가 특정 Job에 지원한 한 건이며, 현재 단계와 운영 이슈의 기준점이다.
- **StageHistory**는 단계 변경의 원본 이력이며 체류 시간·병목 분석의 근거다.
- **HRWorkItem**은 담당자가 처리해야 할 배정, 일정, 확인, 승인 업무를 표현한다.
- **Interview**는 AI 면접이 아닌 실제 사람 면접의 운영 정보다.

Candidate와 Application을 분리하는 이유는 복수 직무 동시 지원을 허용하기 위해서가 아니라 사람 자체와 특정 시점의 지원 기록을 분리하고, 재지원과 과거 지원 이력을 보존하기 위해서다. Candidate는 동시에 하나의 활성 Application만 가질 수 있다. 활성 Application은 `HIRED`, `REJECTED`가 아닌 현재 단계를 가진 Application이며, Job이 달라도 기존 활성 Application이 있으면 새 Application을 만들 수 없다. 종료 Application은 삭제하지 않으며, 종료 후에는 다른 Job에 새 Application을 만들 수 있다. 이 규칙은 초기 MVP에서 DB Unique Constraint 하나가 아니라 향후 Application Service 계층의 비즈니스 규칙으로 처리한다.

## 5. Core Features

### 5.1 Application Stage Tracking

HR은 Application의 현재 단계를 확인하고 변경한다. MVP의 고정 단계는 `DOCUMENT_REVIEW`, `INTERVIEW`, `DECISION`, `HIRED`, `REJECTED`다. `HIRED`와 `REJECTED`는 종료 단계다.

### 5.2 Stage History and Bottleneck Visibility

각 단계 변경은 StageHistory로 남긴다. HR은 단계 진입 시각과 체류 시간을 보고 지연과 병목을 식별한다. Application의 현재 단계와 단계 진입 시각은 조회 성능을 위한 현재 상태값이며, 이력의 원본은 StageHistory다.

### 5.3 HR Work Management

HRWorkItem은 다음과 같은 업무를 관리한다.

- 면접관 배정 필요
- 일정 확정 필요
- 피드백 미제출 확인
- 결정 승인 필요

업무는 Application에 연결되며, 담당자·기한·차단 사유 같은 상세 모델은 향후 확장 시 구체화한다.

### 5.4 Human Interview Operations

실제 사람 면접은 Application에 속한다. 면접관 배정과 일정 관리는 향후 연결하되, MVP 설계는 인터뷰 운영 현황을 Application의 전역 단계와 분리해 다룬다.

### 5.5 HR Decision

최종 채용 결정은 HR이 Application의 단계를 `HIRED` 또는 `REJECTED`로 전이하는 것으로 표현한다. 이는 해당 Application의 결과이며 Candidate 전체의 상태가 아니다. 초기 MVP는 별도 Decision Entity나 승인 이력을 구현하지 않는다.

## 6. MVP Scope

### In Scope

- Job 조회와 채용공고별 지원 건 관리 기반
- Candidate와 Application의 분리
- 고정 ApplicationStage와 StageHistory
- HRWorkItem 중심의 운영 업무 가시화
- 실제 사람 면접의 운영 정보 연결 기반
- 단계 체류 시간, 지연·병목 분석을 위한 데이터 기반
- HR의 명시적 채용 결과 기록

### Out of Scope

- AI 지원자 평가와 역량 점수화
- AI 면접 질문 추천, AI Interview Kit, AI 면접 계획
- AI 평가 요약, 영상·음성·표정 평가
- ViewinterHR 및 Viewinter Mock Assessment 연동
- 동적 RecruitmentPipeline / PipelineStage 커스터마이징
- Interviewer Entity와 InterviewerAssignment의 일정·역할·상태 상세 구현
- SLA / Deadline, Action Queue, Bottleneck Detector의 상세 구현
- 자동 Reminder / Escalation
- Candidate Portal, Interviewer Portal, 인증·권한 전체 구현

## 7. Operational Safeguards

- DB 비밀번호와 API Secret은 코드에 하드코딩하지 않고 Frontend에 노출하지 않는다.
- Candidate의 이름과 이메일은 개인정보로 취급하며, 로그에 전체 값을 불필요하게 출력하지 않는다.
- 인증·인가는 초기 MVP 구현 범위 밖일 수 있으나, 실제 서비스에서는 HR 사용자 인증과 권한 검사가 필요하다.
- StageHistory는 Application 단계 변경의 원본 이력이다. HRWorkItem 등의 상세 상태 변경은 모두 StageHistory에 넣지 않으며, 범용 ApplicationActivity / AuditLog는 향후 확장으로 검토한다.
- 동일 요청 재시도 시 중복 생성이 생기지 않도록 향후 멱등성을 고려한다. Reminder / Escalation 자동화가 추가되면 실행 결과와 실패 원인을 추적해야 한다.

## 8. Success Criteria

- HR이 Job별 Application 목록과 현재 단계를 확인할 수 있다.
- 지원 건별 단계 변경 이력과 현재 단계 체류 시간을 추적할 수 있다.
- 담당자가 처리해야 할 운영 업무를 Application과 연결해 식별할 수 있다.
- 면접 일정·담당자 미배정·결정 대기와 같은 병목의 기반 데이터를 확인할 수 있다.
- 동일 Candidate의 과거 Application 이력을 보존할 수 있다.

## 9. Future Extensions

- Interviewer Entity와 InterviewerAssignment의 일정·역할·상태 상세 모델
- SLA / Deadline
- HR Action Queue의 상세 정책
- Bottleneck Detector
- 자동 Reminder / Escalation
- RecruitmentPipeline 커스터마이징
- 범용 ApplicationActivity / AuditLog
- 필요 시 Decision 상세 이력 모델

## 9. Deprecated v1 Scope

다음 v1 설계는 Flowinter v2에서 사용하지 않는다: Assessment, InterviewPlan, Interview Kit, Evaluation Summary, `ANALYZE_ASSESSMENT`, `CALL_INTERVIEW_PLAN_ABILITY`, `CALL_INTERVIEW_KIT_ABILITY`, `CALL_EVALUATION_SUMMARY_ABILITY`, ViewinterHR Mock API, `AI_INTERVIEW_COMPLETED`, `INTERVIEW_PLAN_READY`, `EVALUATION_SUMMARIZED`.
