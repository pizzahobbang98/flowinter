# Flowinter PRD

## 1. Product Overview

- **Product Name**: Flowinter
- **One-line Description**: AI 면접 완료 이후의 Recruiting Operations를 연결·자동화하고, 최종 채용 판단은 사람이 수행하도록 지원하는 AI Recruiting Operations Agent입니다.
- **Background**: GenesisLab의 ViewinterHR는 서류 평가, AI 면접, 역량 평가 등 지원자 평가 단계의 AI/Agent화를 제공한다. 그러나 AI 평가가 완료된 뒤에도 추가 검증 항목 정리, 면접관 선정, 일정 조율, Interview Kit 작성, 평가 취합, HR 승인 요청 등 Recruiting Operations 업무는 여러 사람이 수작업으로 이어 간다.
- **Project Goal**: ViewinterHR의 평가 기능을 재구현하지 않고, ViewinterHR 형식의 AI 평가 결과를 시작점으로 Human Interview와 최종 HR 승인까지의 운영 흐름을 하나의 추적 가능한 Workflow로 관리한다.

## 2. Problem Definition

현재 채용 프로세스에서는 AI 평가 결과가 나온 뒤 HR 담당자가 결과를 해석하고, 추가 검증할 역량을 정리하며, 적합한 면접관을 찾고, 다수의 Calendar를 비교해 후보 시간을 제안해야 한다. 이후에도 면접 안내, 면접 질문 준비, 평가 취합, 승인 요청을 별도 도구와 메시지로 처리하므로 누락, 중복 일정 생성, 판단 근거의 분산, 진행 상태 불명확 문제가 발생한다.

ViewinterHR와 Flowinter의 책임 범위는 다음과 같이 분리한다.

| 구간 | 기존 AI 채용 평가 기능 (ViewinterHR) | Flowinter |
| --- | --- | --- |
| 지원자 평가 | 서류 평가, AI 면접, 역량 평가 수행 | 평가 결과를 Mock Adapter로 수신 |
| 평가 해석 이후 | 제공 범위가 아님 | 추가 검증 역량과 필요한 면접관 역할 도출 |
| 사람 면접 운영 | 제공 범위가 아님 | 면접관 후보 확인, 공통 가능시간 탐색, 일정 제안·확정 |
| 면접 후 의사결정 | 제공 범위가 아님 | 평가 취합·요약 및 HR 승인 요청 지원 |
| 최종 채용 결정 | 자동 결정하지 않음 | 사람이 승인한 결과만 반영·안내 |

Flowinter가 해결하는 구간은 `AI_INTERVIEW_COMPLETED` 이후부터 최종 HR 승인 결과 안내까지다. AI는 운영 판단을 보조하고 근거를 구조화하지만, 채용 합격·불합격의 최종 결정은 하지 않는다.

## 3. Target Users

채용 Workflow의 Target Actor는 HR 담당자, Hiring Manager, Interviewer, Candidate 네 명이다. 단, MVP에서 Web Frontend를 직접 사용하는 Frontend User는 **HR 담당자 한 명**으로 제한한다. Hiring Manager·Interviewer·Candidate는 Workflow에 참여하지만 Flowinter 화면을 사용하지 않는 External Actor다.

| 사용자 | 구분 | Pain Point | MVP 접점 및 기대효과 |
| --- | --- | --- | --- |
| HR 담당자 | **Frontend User** | 평가 결과 해석, 일정 조율, 평가 취합, 승인 요청을 수작업으로 추적해야 한다. | Flowinter Web Dashboard에서 전체 진행상태, AI 평가, Agent 판단 근거, 일정·Kit·평가요약·승인·실행 로그를 확인하고 운영 업무를 관리한다. |
| Hiring Manager / 부서장 | **External Actor** | 필요한 검증 역량과 적합한 면접 구성에 대한 정보를 제때 얻기 어렵다. | HR이 Dashboard에서 확인한 추천 면접관 및 검증 항목을 바탕으로 면접 구성 판단에 참여한다. 별도 MVP 화면은 제공하지 않는다. |
| Interviewer | **External Actor** | 면접 목적과 질문을 별도로 준비하고, 평가 결과가 서로 다른 형식으로 흩어진다. | Google Calendar와 Gmail으로 일정·Interview Kit을 전달받고, 면접 평가는 Mock API/Event로 제출된 것으로 처리한다. 별도 MVP 화면은 제공하지 않는다. |
| Candidate | **External Actor** | 가능한 면접시간을 이메일로 반복 조율해야 하며 확정 여부가 불명확할 수 있다. | 일정 선택은 Mock API/Event로 수신하고, 확정 일정 및 결과 안내는 Gmail으로 받는다. 별도 MVP 화면은 제공하지 않는다. |

## 4. User Scenario

Backend Developer 포지션에 지원한 지원자 김지원의 AI 면접과 역량 평가가 ViewinterHR에서 완료된다. Flowinter는 ViewinterHR Mock Adapter를 통해 평가 결과를 수신하고 후보자 상태를 `AI_INTERVIEW_COMPLETED`로 기록한다.

Hermes Agent는 Interview Plan Ability를 실행해 결과를 분석한다. 예를 들어 김지원은 Java·Spring 기반 구현 역량은 강점이지만, 대규모 트래픽 환경의 설계 판단과 협업 상황의 의사소통은 사람 면접에서 추가 검증이 필요하다는 구조화된 결과를 만든다. 이 결과를 바탕으로 Backend Tech Interviewer와 Hiring Manager 역할을 추천하고, HR 담당자는 Flowinter Web Dashboard에서 실제 면접관 후보와 Agent 판단 근거를 확인한다.

확정된 면접관들의 Google Calendar에서 공통 가능시간을 조회한 뒤, Flowinter는 후보 시간을 지원자에게 제안한다. MVP에서는 Candidate 전용 화면 없이 Candidate의 시간 선택을 외부 Mock API/Event로 수신한다. 선택 이벤트가 들어오면 해당 시간을 기준으로 Google Calendar Event를 한 번만 생성하고, 지원자와 면접관에게 Gmail로 안내한다. 동시에 Interview Kit Ability가 AI 평가의 주요 강점, 추가 검증 필요 영역, 추천 질문을 담은 Interview Kit를 생성한다. Interviewer는 별도 화면 대신 Calendar와 Gmail을 통해 일정 및 Kit을 전달받는다.

면접이 끝나면 각 면접관의 평가는 MVP에서 외부 Mock API/Event로 제출된 것으로 처리한다. Hermes Agent는 모든 필수 평가가 수신되었는지 확인하고 Evaluation Summary Ability를 실행하여 평가 요약과 판단 근거를 HR 담당자에게 제공한다. HR 담당자는 Flowinter Web Dashboard에서 요약을 확인하고 합격, 보류, 불합격을 직접 승인한다. 후보자의 상태는 이 승인 전까지 `APPROVAL_PENDING`으로 유지된다. 합격 또는 불합격이 승인된 경우에만 결과가 `HIRED` 또는 `REJECTED`로 확정되고 지원자에게 결과 안내 이메일을 발송한다. 보류는 `ON_HOLD`로 기록하며 결과 안내를 발송하지 않는다. 각 Agent 실행, 입력, 출력, 외부 작업 결과는 HR이 Candidate별 실행 이력으로 조회할 수 있다.

## 5. Core Features

### 5.1 ViewinterHR Mock AI 평가 결과 수신

- **Feature Name**: Mock Assessment Intake
- **Description**: 실제 ViewinterHR API 대신 Mock Adapter가 ViewinterHR 형식의 AI 면접·역량 평가 결과를 수신하고 후보자 Workflow의 시작점으로 등록한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent
- **Input**: Candidate 식별자, Job 식별자, AI 평가 결과 Mock 데이터
- **Output**: 저장된 AI 평가 결과, `AI_INTERVIEW_COMPLETED` 상태, 실행 이력
- **Acceptance Criteria**: Mock 데이터를 읽어 Candidate와 연결할 수 있고, 동일한 수신 요청은 중복된 평가 또는 Workflow를 만들지 않으며, 수신 이력이 기록된다.

### 5.2 추가 검증 역량 및 면접관 역할 계획

- **Feature Name**: Interview Planning
- **Description**: AI 평가 결과를 분석해 사람 면접에서 검증할 역량, 필요한 면접관 역할, 면접시간 정보를 구조화한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent, Hiring Manager (External Actor)
- **Input**: AI 평가 결과, Job 정보, 면접관 역할 정보
- **Output**: 추가 검증 역량 목록, 추천 면접관 역할, 면접 계획 Structured JSON
- **Acceptance Criteria**: Interview Plan Ability가 Structured JSON을 반환하고, 각 추가 검증 항목에는 AI 평가 근거가 포함되며, HR 담당자가 Dashboard에서 실제 면접관 후보를 확인할 수 있다.

### 5.3 공통 가능시간 탐색 및 지원자 시간 선택

- **Feature Name**: Interview Scheduling
- **Description**: 확정된 복수 면접관의 Calendar 공통 가능시간을 찾고, Candidate의 시간 선택을 외부 Mock API/Event로 수신한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent, Candidate (External Actor)
- **Input**: 면접관 목록, 각 Calendar 가능시간, 면접 소요 시간, 후보 시간 범위
- **Output**: 제안 시간 목록, 외부 이벤트로 수신한 Candidate 선택 시간, `SCHEDULED` 전 상태
- **Acceptance Criteria**: 복수 면접관 모두 가능한 시간만 제안하고, Candidate의 선택 Mock Event를 수신해 하나의 시간을 확정할 수 있으며, 선택·미선택 이력이 Candidate별로 기록된다. Candidate UI는 제공하지 않는다.

### 5.4 Calendar 일정 생성 및 이메일 안내

- **Feature Name**: Interview Confirmation
- **Description**: 지원자가 선택한 시간으로 Google Calendar Event를 생성하고 지원자와 면접관에게 Gmail 안내를 발송한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent, Candidate·Interviewer (External Actor)
- **Input**: 선택 시간, Candidate 정보, 면접관 정보, Interview Kit 요약 정보
- **Output**: Calendar Event 정보, 이메일 발송 결과, `SCHEDULED` 상태
- **Acceptance Criteria**: 선택된 시간에 Calendar Event가 생성되고 관련자에게 안내가 전송되며, Interviewer는 Calendar·Gmail로 일정과 Kit을 전달받는다. 동일한 확정 요청을 반복해도 Event와 안내가 중복 생성·발송되지 않는다.

### 5.5 Interview Kit 생성

- **Feature Name**: Interview Kit Generation
- **Description**: AI 평가 결과와 추가 검증 필요 역량을 바탕으로 면접관이 사용할 Interview Kit와 추천 질문을 생성한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent, Interviewer (External Actor)
- **Input**: AI 평가 결과, Interview Plan, Job 정보
- **Output**: 주요 강점, 추가 검증 필요 영역, 추천 면접 질문을 포함한 Interview Kit Structured JSON
- **Acceptance Criteria**: HR 담당자가 Dashboard에서 면접관별 Kit를 확인할 수 있고, Interviewer는 Gmail을 통해 Kit를 전달받는다. 모든 항목은 AI 평가 또는 Interview Plan의 근거와 연결된다.

### 5.6 면접 평가 취합 및 요약

- **Feature Name**: Evaluation Summary
- **Description**: 외부 Mock API/Event로 수신한 복수 면접관의 구조화된 평가를 취합하여 HR 담당자의 판단을 돕는 요약을 생성한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent, Interviewer (External Actor)
- **Input**: 외부 이벤트로 수신한 면접관별 평가, Interview Plan, AI 평가 결과
- **Output**: 평가 취합 결과, Evaluation Summary Structured JSON, `APPROVAL_PENDING` 상태
- **Acceptance Criteria**: 필수 면접관 평가 Mock Event의 수신 여부를 확인하고, 요약에는 면접관별 핵심 의견과 상충·추가 확인이 필요한 사항을 표시하며, HR 담당자가 Dashboard에서 원본 평가를 추적할 수 있다. Interviewer UI는 제공하지 않는다.

### 5.7 HR 승인 및 결과 안내

- **Feature Name**: Human Approval and Result Notification
- **Description**: HR 담당자가 Dashboard에서 최종 합격, 보류 또는 불합격을 직접 승인하고, 합격·불합격 승인 결과에 따라 Candidate에게 안내한다.
- **Actor**: HR 담당자 (Frontend User), Hermes Agent, Candidate (External Actor)
- **Input**: Evaluation Summary, HR 승인 결정 (`HIRED`, `ON_HOLD`, `REJECTED`), 결과 안내 템플릿
- **Output**: `HIRED`, `ON_HOLD` 또는 `REJECTED` 상태, 승인 기록, 결과 안내 발송 결과
- **Acceptance Criteria**: HR의 명시적 승인 전에는 최종 상태나 결과 안내가 생성되지 않는다. 합격·불합격은 승인 결과에 맞는 안내가 한 번만 발송되고, 보류는 `ON_HOLD` 상태와 승인 기록만 생성하며 결과 안내를 발송하지 않는다.

### 5.8 Agent 실행 이력 및 판단 근거 조회

- **Feature Name**: Agent Run Audit
- **Description**: Agent가 실행한 Ability·Tool, 입력·출력 요약, 상태 변화, 외부 작업 결과 및 판단 근거를 Candidate별로 기록·조회한다.
- **Actor**: HR 담당자 (Frontend User)
- **Input**: Hermes Agent 실행 이벤트, Ability 결과, Integration 작업 결과
- **Output**: Agent 실행 로그와 근거 조회 정보
- **Acceptance Criteria**: 각 자동화 단계에 실행 시각, 실행 대상, 결과, 상태 변화, 재시도 또는 중복 방지 결과가 남고, HR 담당자가 이를 조회할 수 있다.

## 6. Agent Responsibilities

| 담당 주체 | 책임 |
| --- | --- |
| **Hermes Agent** | 전체 Candidate Workflow 상태를 확인하고 다음에 실행할 Tool 또는 Agentria Ability를 결정한다. 실행 요청과 결과를 기록하며, 상태 전이를 조율한다. 최종 채용 결정을 내리거나 사람의 승인을 대체하지 않는다. |
| **Agentria Ability** | 재사용 가능한 도메인 판단을 Structured JSON으로 반환한다. `Interview Plan Ability`는 추가 검증 역량·면접관 역할·면접시간을 구조화하고, `Interview Kit Ability`는 Kit와 추천 질문을 생성하며, `Evaluation Summary Ability`는 면접관 평가를 취합·요약한다. |
| **Spring Boot Backend** | Candidate, Job, Interview, Interviewer, Evaluation, Approval, Agent Run 데이터를 관리한다. Domain Logic과 외부 Integration을 분리하고, Google Calendar·Gmail·Viewinter Mock Adapter의 호출을 관리한다. Controller에는 비즈니스 로직을 두지 않는다. |
| **사람** | HR 담당자는 면접관 후보와 최종 결정을 확인·승인한다. Hiring Manager는 직무 적합성 및 면접 구성 판단에 참여한다. Interviewer는 사람 면접과 평가 입력을 수행한다. Candidate는 제안 시간 중 면접시간을 선택한다. |

## 7. Workflow

MVP의 기본 상태 전이는 다음과 같다.

```text
AI_INTERVIEW_COMPLETED
→ INTERVIEW_PLAN_READY
→ HUMAN_INTERVIEW_REQUIRED
→ SCHEDULING
→ SLOT_PROPOSED
→ CANDIDATE_SELECTION_PENDING
→ SCHEDULED
→ INTERVIEW_COMPLETED
→ EVALUATION_PENDING
→ EVALUATION_SUMMARIZED
→ APPROVAL_PENDING
→ HIRED, ON_HOLD 또는 REJECTED
```

| 상태 | 의미 | 다음 전이 조건 |
| --- | --- | --- |
| `AI_INTERVIEW_COMPLETED` | ViewinterHR Mock 평가 결과가 수신됨 | Interview Plan 생성 |
| `INTERVIEW_PLAN_READY` | 추가 검증 역량과 추천 면접관 역할이 생성됨 | HR이 실제 면접관 후보 확인 |
| `HUMAN_INTERVIEW_REQUIRED` | 사람 면접 진행이 확정됨 | 면접관 Calendar 조회 시작 |
| `SCHEDULING` | 공통 가능시간을 탐색 중 | Candidate에게 시간 제안 |
| `SLOT_PROPOSED` | Candidate에게 후보 시간이 제안됨 | Candidate의 시간 선택 |
| `CANDIDATE_SELECTION_PENDING` | Candidate의 선택을 대기 중 | 하나의 시간 선택 |
| `SCHEDULED` | Calendar Event와 안내가 완료됨 | 사람 면접 완료 |
| `INTERVIEW_COMPLETED` | 사람 면접이 완료됨 | 면접관 평가 입력 시작 |
| `EVALUATION_PENDING` | 필수 면접관 평가를 대기 중 | 필수 평가 입력 완료 |
| `EVALUATION_SUMMARIZED` | Evaluation Summary가 생성됨 | HR 승인 요청 |
| `APPROVAL_PENDING` | 최종 HR 결정을 대기 중 | HR의 합격·보류·불합격 승인 |
| `HIRED` | 사람이 합격을 승인함 | 결과 안내 완료 |
| `ON_HOLD` | 사람이 보류를 승인함 | 추가 검토 후 HR이 최종 승인 |
| `REJECTED` | 사람이 불합격을 승인함 | 결과 안내 완료 |

모든 상태 전이와 외부 작업 요청은 Agent Run으로 기록한다. 동일한 AI 평가 수신, 일정 확정, 결과 안내 요청은 동일 식별자를 기준으로 중복 실행되지 않아야 한다.

## 8. MVP Scope

### In Scope

- HR 담당자만 사용하는 Web Frontend: HR Dashboard, Candidate List / Candidate Detail, Interview Management, Approval, Agent Run / Audit Log
- ViewinterHR Mock AI 평가 결과 수신
- AI 평가 결과 분석 및 추가 검증 역량 도출
- 면접관 역할 추천과 실제 면접관 후보 확인
- 복수 면접관 Calendar 공통 가능시간 검색
- Candidate의 면접시간 선택 Mock API/Event 수신
- Google Calendar 일정 생성 및 Gmail 안내
- Interview Kit 생성
- 면접관 평가 Mock API/Event 수신 및 평가요약 생성
- HR의 최종 합격·보류·불합격 승인과 합격·불합격 승인 후 결과 안내
- Agent 실행 로그와 판단 근거 조회

### Out of Scope

- 실제 ViewinterHR API 연동
- 실제 기업 HRIS 연동
- Candidate 전용 Web Frontend 또는 Candidate Portal
- Interviewer 전용 Web Frontend 또는 Interviewer Portal
- SMS 또는 카카오 알림톡
- 급여 및 처우협상
- Offer Letter 전자서명
- 온보딩 시스템
- AI에 의한 완전 자동 합격·불합격 결정

### Assumptions

- MVP에서는 ViewinterHR와의 연결을 Mock Adapter로 한정하며, 실제 API 계약은 정의하지 않는다.
- Google Calendar와 Gmail 사용에 필요한 조직 계정, 권한, 테스트 대상은 데모 전에 준비되어 있다고 가정한다. Interviewer는 이 두 채널로 일정과 Interview Kit을 수신한다.
- 면접관 추천 결과는 사람의 후보 확인을 거쳐야만 일정 탐색 대상으로 확정된다.
- Candidate 일정 선택은 외부 Mock API/Event로 처리한다. 향후 실제 서비스에서는 이메일 링크 또는 ATS Candidate Portal로 교체 가능한 Integration 경계로 설계한다.
- Interviewer 평가는 외부 Mock API/Event로 처리한다. 향후 기존 HRIS/ATS 또는 Interviewer Portal과 연동 가능한 Integration 경계로 설계한다.
- MVP는 하나의 Candidate와 하나의 Job에 대한 단일 Human Interview Workflow를 중심으로 검증한다. 재조율, 면접 취소, 다단계 면접 확장은 범위에 포함하지 않는다.

## 9. Non-functional Requirements

| 항목 | 요구사항 |
| --- | --- |
| **Security** | API Key와 Secret은 Frontend에 노출하지 않는다. 외부 Integration 호출은 Backend에서 관리하며, 필요한 권한을 가진 사용자만 Candidate·평가·승인 정보를 확인한다. |
| **Auditability** | 모든 Agent 행동, Ability 결과, 외부 Integration 요청·응답 요약, 상태 전이, HR 승인 결과를 기록한다. |
| **Idempotency** | AI 평가 수신, Calendar Event 생성, 이메일 발송 등 외부 작업은 동일 요청이 재실행되어도 중복 결과가 발생하지 않도록 식별·처리한다. |
| **Reliability** | 외부 연동 실패와 Agent 실행 실패를 상태 및 실행 이력에 남기고, 운영자가 실패 원인을 확인할 수 있어야 한다. |
| **Explainability** | 추가 검증 역량, 면접관 역할 추천, 평가요약에는 해당 판단의 입력 근거를 연결해 사용자가 확인할 수 있어야 한다. |
| **Privacy** | Candidate 개인정보와 면접 평가 정보는 업무에 필요한 사용자와 처리 범위에서만 다루며, 로그에도 불필요한 민감정보를 노출하지 않는다. |
| **Human-in-the-loop** | HR 담당자의 명시적 최종 승인 없이는 `HIRED` 또는 `REJECTED` 상태로 전이하거나 결과 안내를 발송할 수 없다. |
| **Structured JSON** | LLM 및 Ability의 결과는 파싱·검증 가능한 Structured JSON으로 처리한다. |

## 10. Success Criteria

데모에서 다음 조건을 모두 확인할 수 있으면 MVP는 성공으로 본다.

- ViewinterHR 형식의 Mock AI 평가 데이터를 Candidate에 연결해 읽을 수 있다.
- HR 담당자가 단일 Web Dashboard에서 Candidate의 전체 채용 진행상태와 AI 평가 결과를 확인할 수 있다.
- Interview Plan Ability가 추가 검증 역량, 추천 면접관 역할, 판단 근거를 Structured JSON으로 반환한다.
- HR 담당자가 Dashboard에서 Agent 실행, 판단 근거, 추가 검증 역량, 추천 면접관, Interview Kit를 확인할 수 있다.
- 복수 면접관 Calendar에서 공통 가능시간을 찾고 Candidate의 시간 선택 Mock Event를 처리할 수 있다.
- Candidate 선택 이벤트를 수신하면 Google Calendar Event가 한 번만 생성되고 지원자·면접관에게 Gmail 안내가 전송된다.
- Interviewer 평가 Mock Event를 취합하고, HR 담당자가 Dashboard에서 Evaluation Summary를 확인할 수 있다.
- HR 승인 전에는 최종 합격·보류·불합격 처리와 결과 안내가 수행되지 않는다.
- HR이 승인한 경우에만 `HIRED`, `ON_HOLD` 또는 `REJECTED` 상태가 생성된다. 합격·불합격 승인에 한해서 결과 안내가 생성된다.
- HR 담당자가 Candidate별 Agent 실행 이력, 상태 변화, 판단 근거, 외부 작업 결과를 확인할 수 있다.
