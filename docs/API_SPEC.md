# Flowinter API Specification

## 1. API Design Principles

Flowinter v2 API는 HR 채용 운영을 위해 Candidate, Job, Application, StageHistory, HRWorkItem, 실제 사람 Interview를 관리하는 경계를 정의한다.

- Candidate는 사람 정보이며 채용 단계 상태를 갖지 않는다.
- Application은 Job별 지원 건과 현재 운영 단계를 표현한다.
- 단계 변경은 StageHistory를 반드시 남긴다.
- HRWorkItem은 담당자가 처리할 운영 업무를 표현한다.
- 최종 채용 결정은 HR만 수행한다.
- API는 AI 평가, 점수화, AI 면접 계획·질문·Kit·평가 요약을 제공하지 않는다.
- ViewinterHR 및 Viewinter Mock Assessment API는 제공하지 않는다.
- REST 방식을 유지하고 HTTP 상태코드와 오류 응답 형식을 일관되게 사용한다. Validation 실패와 비즈니스 규칙 위반은 구분한다.
- Controller에는 핵심 비즈니스 로직을 두지 않는다.

이 문서는 v2 목표 API 설계다. 현재 구현된 Job Entity/Repository 또는 아직 구현되지 않은 Controller·Service의 존재를 의미하지 않는다.

## 2. Common Conventions

| 항목 | 규칙 |
| --- | --- |
| Base URL | `/api` |
| Timestamp | ISO-8601 UTC 문자열 |
| ID | UUID 문자열 |
| Application Code | HR/Hermes가 사용하는 공식 지원번호. `APP-2026-000001` 형식, `UNIQUE NOT NULL` |
| Application Stage | DB `VARCHAR`, Java `EnumType.STRING` 기반 Enum |
| Candidate email | 연락처이며 Candidate 또는 Application의 단일 Unique 제약 기준이 아님 |
| Decision authority | `HIRED`, `REJECTED` 종료 단계 이동은 HR의 명시적 결정만 허용 |

### ApplicationStage Values

| 값 | 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 서류·기본 정보 검토 |
| `INTERVIEW` | 실제 사람 면접 운영 |
| `DECISION` | HR 결정 대기 |
| `HIRED` | 채용 완료 |
| `REJECTED` | 불채용 완료 |

### Active Application Rule

Candidate는 `HIRED`, `REJECTED`가 아닌 Application을 동시에 하나만 가질 수 있다. Job이 달라도 기존 활성 Application이 있으면 새 Application 생성은 비즈니스 규칙 위반이다. 종료 Application은 보존하며 종료 후에는 다른 Job에 새 Application을 만들 수 있다. 초기 MVP는 이 규칙을 DB Unique Constraint 하나가 아니라 Application Service 계층에서 검증한다.

## 3. Target Endpoint Summary

| Resource | 목표 API 역할 |
| --- | --- |
| `/api/jobs` | 채용공고 조회 |
| `/api/candidates` | Candidate 최소 정보 조회 |
| `/api/applications` | Job별 지원 건 목록 및 운영 현황 조회 |
| `/api/applications/{applicationId}` | Application, Candidate, Job, 현재 단계, 열린 업무, 실제 면접 현황 조회 |
| `/api/applications/{applicationId}/stage-transitions` | HR의 단계 변경과 StageHistory 기록 |
| `/api/applications/{applicationId}/work-items` | Application에 필요한 HR 운영 업무 조회·관리 |
| `/api/applications/{applicationId}/interviewer-candidates` | 대상 팀의 면접 가능 구성원 Directory 조회 |
| `/api/applications/{applicationId}/interviewers` | 팀이 확정한 면접관 조회 |
| `/api/applications/{applicationId}/interviews` | 실제 사람 면접 운영 정보 조회·관리 |
| `/api/recruitment-risks/analyze` | 채용 운영 리스크 분석 |
| `/api/applications/{applicationId}/recruitment-risks/analyze` | Application DB 상태 기반 채용 운영 리스크 분석 |
| `/api/recruitment-work-priorities/analyze` | 현재 DB 상태 기반 오늘 확인할 HR 업무 우선순위 분석 |

## 4. Application Read Model

`GET /api/applications`는 active Application(`DOCUMENT_REVIEW`, `INTERVIEW`, `DECISION`)만 대상으로 Job, 현재 단계, 단계 체류 시간, pending HRWorkItem 수, 면접관 배정 여부를 기준으로 HR이 운영 현황을 확인할 수 있는 목록을 제공한다. 응답은 생성 시각 오름차순(동일 시각이면 Application ID 오름차순)이며, 내부 UUID인 `applicationId`와 사람이 읽는 공식 지원번호 `applicationCode`(`APP-2026-000001`) 및 Candidate 이름·이메일과 Job 제목을 포함한다. Candidate email은 운영 큐 테이블이 아닌 선택된 Application의 상세 UI에서만 사용한다. 이 목록 조회는 DB 운영 상태만 읽으며 Recruitment Risk 분석이나 Hermes 호출을 실행하지 않는다. 향후 `jobId`, `stage`, 담당자, 기한 초과 여부 기반 조회를 확장할 수 있다.

`GET /api/applications/by-code/{applicationCode}`는 공식 지원번호로 하나의 Application을 조회한다. 동명이인이나 여러 지원 이력이 있을 때 이름만으로 임의 선택하지 않고 `applicationCode`를 사용한다. 성공 응답에는 `applicationId`, `applicationCode`, `candidateName`, `candidateEmail`, `jobTitle`, `currentStage`와 기존 운영 요약 필드가 포함되며, 코드가 없으면 `404 Not Found` ProblemDetail을 반환한다.

`GET /api/applications/{applicationId}`는 다음 관점의 정보를 제공한다.

- Candidate의 최소 식별·연락처
- Job 정보
- Application의 현재 단계와 단계 진입 시각
- StageHistory
- 열린 HRWorkItem
- 실제 사람 Interview 운영 현황
- 현재 종료 단계

## 5. Stage Transition Contract

`POST /api/applications/{applicationId}/stage-transitions`는 HR의 명시적 단계 변경을 기록한다.

- Application의 `currentStage`와 `currentStageEnteredAt`을 갱신한다.
- 기존 단계 구간의 `exitedAt`을 설정하고, 새 StageHistory에 `stage`, `enteredAt`, `exitedAt = null`을 기록한다.
- `HIRED`, `REJECTED`는 Application 종료 단계다.
- HR이 `HIRED`, `REJECTED`로 전이시키는 것이 초기 MVP의 최종 의사결정이다. 별도 Decision Entity나 Decision 이력 API는 구현하지 않는다.
- 일정 세부 상태, 면접관 배정 상태, WorkItem 완료 상태를 ApplicationStage 값으로 표현하지 않는다.

세부 Request/Response DTO 및 상태 전이 제약은 Service·Controller 구현 전에 별도로 확정한다.

## 6. HR Work Item Contract

HRWorkItem은 Application에 연결된 운영 업무다. 예를 들어 면접관 배정, 일정 확정, 피드백 확인, 결정 승인을 표현한다.

업무의 담당자, 기한, 차단 사유, 상태와 자동 생성 규칙은 향후 확장으로 둔다. 이 API 명세는 해당 상세 모델을 현재 구현하도록 요구하지 않는다.

## 7. Interview Contract

면접관 선정은 채용 대상 팀의 책임이다. Flowinter는 팀이 확정한 `InterviewerAssignment`를 운영 데이터로 관리하며, HR은 확정 면접관을 확인한 뒤 일정 조율을 담당한다. `GET /api/applications/{applicationId}/interviewer-candidates`는 대상 팀의 `interviewerEligible=true` 구성원 Directory 조회용이며 HR의 선택 후보 목록이 아니다. `GET /api/applications/{applicationId}/interviewers`는 실제 확정 Assignment만 반환한다. 면접관 배정·변경 API와 Calendar 일정 모델은 후속 설계 대상이다.

## 8. Recruitment Risk Analysis

두 API는 현재 함께 제공된다. 두 API 모두 면접 질문 추천 API가 아니며, 면접 질문·추천·가이드를 생성하지 않는다.

### Existing Compatibility API

`POST /api/recruitment-risks/analyze`는 특정 Application Entity나 DB 조회에 연결하지 않은 채, 전달된 채용 운영 데이터를 Hermes Agent에 분석 요청한다. 기존 E2E 호환을 위해 유지한다.

### Request

```json
{
  "applicationStage": "INTERVIEW",
  "hoursInCurrentStage": 72,
  "pendingWorkItemCount": 3,
  "interviewerAssigned": false
}
```

| 필드 | 타입 | 규칙 |
| --- | --- | --- |
| `applicationStage` | string | 필수, 공백 불가 |
| `hoursInCurrentStage` | integer | 필수, 0 이상 |
| `pendingWorkItemCount` | integer | 필수, 0 이상 |
| `interviewerAssigned` | boolean | 필수 |

### Application DB-Based API

`POST /api/applications/{applicationId}/recruitment-risks/analyze`는 Request Body 없이 path의 `applicationId`를 사용한다. Service 계층이 DB에서 RecruitmentRiskContext를 조립한 뒤 기존 Hermes 분석 경로를 재사용한다. 이 API는 기존 수동 입력 API를 대체하지 않는다.

### Response

성공 시 HTTP `200 OK`와 다음 구조를 반환한다.

```json
{
  "riskLevel": "HIGH",
  "issueType": "MULTIPLE_ISSUES",
  "reason": "면접 단계에서 72시간 동안 머물러 있으며, 처리 대기 업무 3건과 면접관 미배정 상태가 함께 확인됩니다.",
  "recommendedAction": "면접관 배정 상태와 처리 대기 업무 3건의 진행 여부를 확인한 뒤, 면접 일정 진행 가능 여부를 점검하세요."
}
```

`riskLevel`과 `issueType`은 필수 응답값이다. `reason`과 `recommendedAction`은 선택 응답값이며, 누락되거나 `null`이어도 성공 응답으로 처리한다. 자연어 필드는 제공된 운영 Context만 근거로 한국어로 작성하며, 지원자 평가나 채용 의사결정을 포함하지 않는다.

| HTTP 상태 | 의미 |
| --- | --- |
| `200 OK` | 유효한 요청의 채용 운영 리스크 분석 결과 |
| `400 Bad Request` | 필수 입력 누락, 공백 단계 값, 음수 시간 또는 음수 대기 업무 수 |
| `404 Not Found` | Application DB 기반 API에서 `applicationId`에 해당하는 Application 없음 |
| `502 Bad Gateway` | Hermes 또는 분석 결과 처리 실패 |

## 9. Recruitment Work Priority Analysis

`POST /api/recruitment-work-priorities/analyze`는 Request Body 없이 현재 DB의 active Application을 기준으로 오늘 확인이 필요한 HR 업무를 분석한다. Backend가 단계 지연, 미처리 HR 업무, 면접관 배정 필요 조건에 해당하는 후보를 선별한 뒤 한 번의 Hermes 요청으로 최대 5건을 제안한다. 이 API는 지원자 평가·점수·순위·합격/불합격 추천이 아니며 결과를 저장하지 않는다.

성공 시 HTTP `200 OK`와 다음 구조를 반환한다. 후보가 없으면 `priorities`는 빈 배열이다.

```json
{
  "priorities": [
    {
      "applicationId": "UUID",
      "candidateName": "김지원",
      "jobTitle": "Backend Engineer",
      "currentStage": "INTERVIEW",
      "hoursInCurrentStage": 73,
      "pendingWorkItemCount": 3,
      "interviewerAssigned": false,
      "reason": "면접 단계에서 장시간 경과했고 여러 업무가 남아 있습니다.",
      "recommendedAction": "면접관 배정과 남은 업무를 확인하세요."
    }
  ]
}
```

`candidateName`, `jobTitle`, 단계·시간·업무·면접관 상태는 AI가 만든 값이 아니라 Backend가 현재 후보 Context에서 재결합한 실제 데이터다. `applicationId`와 `reason`, `recommendedAction`의 순서는 AI가 제안한 업무 확인 순서를 유지한다.

| HTTP 상태 | 의미 |
| --- | --- |
| `200 OK` | 현재 DB 상태 기반 업무 우선순위 분석 결과 또는 후보 없음 |
| `502 Bad Gateway` | Hermes 또는 분석 결과 처리 실패 |

## 10. Explicitly Removed v1 APIs

다음 v1 API와 관련 상태 전이는 Flowinter v2에서 제거한다.

- `POST /api/mock/viewinter/assessments`
- Assessment 조회·수신 API
- InterviewPlan 조회·생성·확정 API
- AI Interview Kit 조회 API
- AI Evaluation Summary 조회·생성 API
- Candidate 기반 AgentRun의 AI 평가·추천 Action API
- `AI_INTERVIEW_COMPLETED`, `INTERVIEW_PLAN_READY`, `EVALUATION_SUMMARIZED` 전이

## 11. Future API Extensions

- InterviewerAssignment REST API와 상세 일정 모델
- SLA / Deadline
- Action Queue 상세 조회·배정
- Bottleneck Detector
- 자동 Reminder / Escalation
- RecruitmentPipeline 커스터마이징
- 범용 ApplicationActivity / AuditLog
- 필요 시 Decision 상세 이력 모델

## 12. Open Questions Before Implementation

- Application 생성의 주체와 최소 입력값을 어느 API에서 확정할지 결정이 필요하다.
- `DOCUMENT_REVIEW → INTERVIEW → DECISION` 외의 되돌림·보류 규칙을 Service 계층 설계 전에 확정해야 한다.
- HRWorkItem의 담당자 표현, 기한, 차단 사유 및 상태값을 구체화해야 한다.
- 실제 사람 면접의 일정·면접관 배정 상세 모델을 확정해야 한다.
