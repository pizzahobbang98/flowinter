# Flowinter Architecture

## 1. 목표

Flowinter는 HR 채용 운영을 돕는 AI Agent 시스템이다.

핵심 원칙은 다음과 같다.

- Spring Boot와 PostgreSQL이 업무 상태의 Source of Truth다.
- Hermes는 Agent Orchestrator다.
- Agentria는 재사용 가능한 Domain Ability를 실행한다.
- 지원자 평가와 최종 채용 결정은 자동화하지 않는다.
- 일정 계산은 실제 Google Calendar 데이터와 규칙 기반 로직을 사용한다.

## 2. 기술 구성

| 영역 | 기술 | 역할 |
| --- | --- | --- |
| Frontend | Next.js, TypeScript | HR Dashboard |
| Backend | Java 21, Spring Boot 3.5.16 | 도메인 규칙, REST API, Agent 호출 |
| Database | PostgreSQL | 채용 운영 데이터 저장 |
| Agent | Hermes Agent | 요청 조율과 Tool 실행 |
| Ability | Agentria | Recruitment Risk / Calendar Availability |
| External | Google Calendar | 면접관 Busy 조회 |
| External | Gmail | HR 검토용 메일 작성 화면 |

## 3. 전체 구조

```text
HR
 │
 ▼
Next.js HR Dashboard
 │ REST
 ▼
Spring Boot Backend
 ├──────────────► PostgreSQL
 │
 ▼
Hermes Gateway
 │
 ▼
flowinter-agentria Plugin
 │
 ├─ analyze_recruitment_risk
 │        │
 │        ▼
 │   Agentria Recruitment Risk Ability
 │
 └─ get_calendar_availability
          │
          ▼
      Agentria Calendar Availability Ability
          │
          ▼
      Google Calendar
```

Gmail은 현재 API 연동이 아니라 Frontend에서 Gmail 작성 화면을 여는 방식이다.

## 4. 컴포넌트 책임

| 컴포넌트 | 책임 | 하지 않는 일 |
| --- | --- | --- |
| Frontend | HR이 운영 상태를 확인하고 조회·선택 행동을 수행 | 직접 DB 접근, Secret 보관 |
| Spring Boot | 도메인 규칙 검증, DB Context 조립, Hermes 호출 | 지원자 평가, LLM 결과만으로 상태 자동 변경 |
| PostgreSQL | Application과 관련 운영 데이터 저장 | Agent 판단 수행 |
| Hermes | 적절한 Flowinter Tool 실행 | Agentria 결과의 riskLevel 재해석 |
| Agentria | 운영 리스크 판단, Calendar Busy 조회와 시간 계산 | 채용 결과 결정 |
| HR | 결과 확인, 후보 시간 선택, 메일 최종 확인 | Agent에 최종 채용 결정 위임 |

## 5. 주요 데이터 소유권

| Domain | Owner | 설명 |
| --- | --- | --- |
| Job | Spring Boot / PostgreSQL | 채용공고 |
| Candidate | Spring Boot / PostgreSQL | 사람 정보 |
| Application | Spring Boot / PostgreSQL | 지원 건과 현재 단계 |
| StageHistory | Spring Boot / PostgreSQL | 단계 변경 이력 |
| HRWorkItem | Spring Boot / PostgreSQL | 미처리 HR 업무 |
| InterviewerProfile | Spring Boot / PostgreSQL | 면접 가능 직원 Directory와 Calendar 설정 |
| InterviewerAssignment | Spring Boot / PostgreSQL | Application별 확정 면접관 |

## 6. Recruitment Risk 흐름

```text
Application 운영 상태
        ↓
Spring Boot Context
        ↓
Hermes
        ↓
analyze_recruitment_risk
        ↓
Agentria Recruitment Risk Ability
        ↓
riskLevel / issueType / reason / recommendedAction
        ↓
HR Dashboard
```

Ability 입력:

- `applicationStage`
- `hoursInCurrentStage`
- `pendingWorkItemCount`
- `interviewerAssigned`

운영 리스크만 판단하며 지원자의 역량을 평가하지 않는다.

## 7. Calendar Availability 흐름

```text
Application Code
      ↓
Spring Boot 사전 검증
      ├─ Application 존재 여부
      ├─ INTERVIEW 단계 여부
      ├─ 확정 면접관 존재 여부
      └─ Calendar 설정 여부
      ↓
Trusted Holiday Provider
      ↓
Hermes
      ↓
get_calendar_availability
      ↓
Agentria Calendar Availability Ability
      ↓
Google Calendar Busy 조회
      ↓
공통 가능한 시간 계산
      ↓
HR Dashboard
```

Spring Boot가 `holidayDates`를 신뢰할 수 있는 설정에서 전달한다. Frontend나 LLM이 공휴일을 임의로 만들지 않는다.

## 8. Calendar 계산 규칙

- Timezone: `Asia/Seoul`
- 근무일: 월~금
- 근무시간: 09:00~12:00, 13:00~18:00
- 점심시간: 12:00~13:00 제외
- 면접 시간 기본값: 60분
- 시작 후보 간격: 30분
- 대한민국 공휴일 제외
- 모든 확정 면접관의 Busy 시간 제외

## 9. Human-in-the-loop

```text
Agent가 하는 일
- 운영 리스크 판단
- 실제 Calendar 조회
- 공통 가능 시간 계산

HR이 하는 일
- 결과 확인
- 후보 시간 최대 3개 선택
- 지원자 안내 메일 최종 확인
- 최종 채용 결정
```

## 10. 프로젝트 구조

```text
flowinter/
├── .hermes/
│   └── plugins/
│       └── flowinter-agentria/
├── backend/
├── docs/
├── frontend/
├── .env.example
├── .gitignore
├── AGENTS.md
└── README.md
```

## 11. 보안 및 실행 원칙

- API Key와 DB 비밀번호는 환경변수로 관리한다.
- 실제 Secret은 저장소에 커밋하지 않는다.
- Calendar ID도 소스에 하드코딩하지 않는다.
- Candidate 이름과 이메일은 불필요하게 로그에 출력하지 않는다.
- 실제 서비스에서는 HR 사용자 인증과 권한 검사가 필요하다.

## 12. 향후 확장

- Gmail API 기반 승인 후 발송
- 확정 시간의 Calendar Event 생성
- 지원자의 시간 선택 화면
- SLA / Deadline
- Reminder / Escalation
- 조직 인증과 권한 관리
