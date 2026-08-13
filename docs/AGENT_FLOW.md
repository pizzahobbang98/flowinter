# Flowinter Operational Flow

## 1. Purpose

Flowinter v2의 운영 흐름은 지원자를 평가하거나 채용 결과를 추천하는 흐름이 아니다. HR 담당자가 Application별 단계, 지연, 병목, 담당자 미배정, 일정 문제와 처리 업무를 확인하고 조치하는 흐름이다.

Application이 운영의 기준점이며 Candidate는 사람 자체를 표현한다.

```text
HR
 │ 단계 변경·업무 처리·결정
 ▼
Spring Boot Backend (Source of Truth)
 ├─ Application 현재 단계 갱신
 ├─ StageHistory 기록
 ├─ HRWorkItem 관리
 └─ Interview 운영 정보 연결
 │
 ▼
HR Dashboard
 └─ 지연·병목·미배정·일정 문제와 다음 업무 표시
```

## 2. Responsibility Boundary

| 주체 | 책임 | 할 수 없는 일 |
| --- | --- | --- |
| HR | 단계 변경, 업무 처리·배정, 확정 면접관 확인 및 일정 조율, 최종 채용 결정 | 팀을 대신해 면접관을 선정하거나 자동화에 최종 채용 결정을 위임 |
| 채용 대상 팀 | 면접관 선정 및 확정 | HR에게 면접관 선정 책임 전가 |
| Spring Boot | Application, StageHistory, HRWorkItem, Interview의 Source of Truth와 Domain Rule 검증 | 지원자 역량 평가·점수화·AI 추천 |
| Candidate | 지원 건의 대상인 사람 | Flowinter MVP Frontend 사용 |
| Interviewer | 실제 사람 면접에 참여 | AI 면접관 역할 수행 |
| 향후 운영 자동화 | 지연·미배정·마감 위험을 감지하고 알림 또는 업무 생성을 보조 | 단계 자동 전이, 지원자 평가, 채용 결과 결정 |

## 3. Core Operational Flow

### Step 1. Candidate and Application Registration

- Candidate는 사람의 최소 정보로 식별한다.
- HR은 Candidate와 Job을 연결하는 Application을 등록한다.
- Candidate는 `HIRED`, `REJECTED`가 아닌 활성 Application을 동시에 하나만 가질 수 있다. Job이 달라도 기존 활성 Application이 있으면 새 Application을 등록할 수 없으며, 종료 Application은 보존한다. 이 규칙은 Application Service에서 검증한다.
- Application은 `DOCUMENT_REVIEW`에서 시작하고, 현재 단계 진입 시각을 기록한다.
- 최초 단계 이력은 StageHistory에 기록한다.

### Step 2. Document Review and Work Identification

- HR은 지원 건을 검토하고 필요한 다음 업무를 HRWorkItem으로 식별한다.
- 업무 예시는 담당자 검토 요청, 면접관 배정, 일정 확정 요청이다.
- 업무 미배정 또는 장기 미처리는 Application의 병목 신호가 될 수 있다.

### Step 3. Human Interview Operations

- HR이 실제 사람 면접을 진행하기로 하면 Application을 `INTERVIEW` 단계로 옮긴다.
- 변경은 StageHistory에 남긴다.
- Interview는 Application에 속한다. 채용 대상 팀이 확정한 InterviewerAssignment는 Application과 InterviewerProfile의 관계로 저장하며, HR은 이를 확인해 일정 조율을 수행한다. 일정 세부 상태는 향후 일정 관리 확장으로 다룬다.

### Step 4. Decision Preparation

- 필요한 면접과 후속 업무가 완료되면 Application을 `DECISION` 단계로 옮긴다.
- 결정 승인, 누락 피드백 확인 같은 남은 조치는 HRWorkItem으로 관리한다.

### Step 5. HR Decision

- HR만 Application을 `HIRED` 또는 `REJECTED` 종료 단계로 이동시킬 수 있다.
- 종료 단계 이동도 StageHistory에 기록한다.
- 이 결과는 Candidate 전체가 아니라 해당 Application에만 적용된다.
- 초기 MVP는 별도 Decision Entity 없이 이 단계 전이로 최종 결과를 표현한다.

## 4. ApplicationStage Rules

| ApplicationStage | 운영 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 기본 검토와 다음 조치 결정 |
| `INTERVIEW` | 실제 사람 면접의 배정·일정·진행 |
| `DECISION` | HR 최종 결정 대기 |
| `HIRED` | 채용 완료 종료 |
| `REJECTED` | 불채용 완료 종료 |

단계는 프로세스의 위치를 표현한다. 일정 후보 선택, 면접관 배정, 업무 완료, 피드백 제출 여부는 각각 Interview 또는 HRWorkItem의 상세 상태로 관리하며 ApplicationStage에 추가하지 않는다.

## 5. StageHistory and Bottleneck Analysis

StageHistory는 단계 변경 이력의 원본이다. Application의 `currentStage`와 `currentStageEnteredAt`은 목록·대시보드 조회를 위한 현재 값이다.

```text
Application.currentStage = INTERVIEW
Application.currentStageEnteredAt = 2026-08-11T09:00:00Z

StageHistory
  DOCUMENT_REVIEW: entered 2026-08-09T09:00:00Z, exited 2026-08-11T09:00:00Z
  INTERVIEW:       entered 2026-08-11T09:00:00Z, exited null
```

이력으로 단계 체류 시간, 반복 이동, 지연 패턴을 분석하고 향후 SLA 계산의 근거를 만든다.

## 6. Future Automation Boundary

자동화는 다음 운영 보조로만 확장할 수 있다.

- 장기 체류 Application 감지
- 미배정 HRWorkItem 감지
- 일정 확정 지연 감지
- 피드백 미제출 알림
- 기한 임박 Reminder와 Escalation

자동화는 지원자 평가, 점수화, AI 질문 추천, 면접 계획, Interview Kit 생성, 평가 요약, 단계 자동 전이, 최종 채용 결정을 수행하지 않는다.

## 7. Deprecated v1 Agent Flow

다음 v1 흐름과 Action은 v2에서 사용하지 않는다.

- ViewinterHR Mock Assessment 수신
- Assessment와 InterviewPlan 생성
- `ANALYZE_ASSESSMENT`
- `CALL_INTERVIEW_PLAN_ABILITY`
- `CALL_INTERVIEW_KIT_ABILITY`
- `CALL_EVALUATION_SUMMARY_ABILITY`
- AI Interview Kit과 AI Evaluation Summary 생성
- `AI_INTERVIEW_COMPLETED`, `INTERVIEW_PLAN_READY`, `EVALUATION_SUMMARIZED` 상태 전이

## 8. Failure and Operational History

- StageHistory는 Application 단계 변경의 원본 이력이며 HRWorkItem 등의 상세 상태 변경을 모두 기록하지 않는다.
- 동일 요청 재시도에서 중복 생성이 생기지 않도록 향후 멱등성을 고려한다.
- Reminder / Escalation 같은 자동화가 추가되면 실행 결과와 실패 원인을 추적해야 한다.
- 범용 ApplicationActivity / AuditLog는 과도한 Audit Entity를 지금 구현하지 않고 향후 확장으로 둔다.

## 9. Future Extensions

- Interviewer Entity와 InterviewerAssignment의 일정·역할·상태 상세 모델
- SLA / Deadline
- Action Queue 상세 모델
- Bottleneck Detector
- 자동 Reminder / Escalation
- RecruitmentPipeline 커스터마이징
- 범용 ApplicationActivity / AuditLog
- 필요 시 Decision 상세 이력 모델
