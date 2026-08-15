# Flowinter

> HR 채용 운영의 지연과 미처리 업무를 발견하고,
> 실제 면접관 일정까지 연결해 다음 업무를 지원하는 AI Agent

Flowinter는 지원자의 역량이나 합격 가능성을 평가하는 AI가 아닙니다.

채용 과정에서 발생하는 진행 지연, 미처리 업무,
면접관 확정 상태와 같은 운영 리스크를 분석하고,
면접관이 확정된 이후에는 실제 Google Calendar를 조회하여
공통 가능한 면접 시간을 계산합니다.

AI Agent는 HR의 판단을 지원하며,
최종 업무 확인과 결정은 HR 담당자가 수행합니다.

## Core Features

### 1. 채용 운영 리스크 분석

Recruitment Risk Ability는 다음 운영 정보를 기반으로
HR이 먼저 확인할 업무를 판단합니다.

- 현재 채용 단계
- 현재 단계 경과 시간
- 미처리 업무 수
- 면접관 확정 여부

지원자의 역량이나 합격 가능성은 평가하지 않습니다.

### 2. 면접 가능 시간 조회

Calendar Availability Ability는
확정된 면접관들의 실제 Google Calendar Busy 정보를 조회합니다.

- 근무시간 반영
- 점심시간 제외
- 공휴일 제외
- 여러 면접관의 Busy 시간 제외
- 공통 가능한 면접 시간 계산

HR은 계산된 후보 중 최대 3개를 선택할 수 있습니다.

### 3. 지원자 안내 메일 준비

HR이 선택한 면접 후보 시간을 이용하여
지원자에게 보낼 Gmail 작성 화면을 준비합니다.

메일은 자동 발송하지 않으며,
HR 담당자가 내용을 최종 확인합니다.

## Architecture

```text
HR
 │
 ▼
Next.js HR Dashboard
 │
 ▼
Spring Boot
 │
 ├──── PostgreSQL
 │
 ▼
Hermes Agent
 │
 ├── analyze_recruitment_risk
 │        │
 │        ▼
 │     Agentria
 │     Recruitment Risk Ability
 │
 └── get_calendar_availability
          │
          ▼
       Agentria
       Calendar Availability Ability
          │
          ▼
       Google Calendar
```

| Component | Responsibility |
|---|---|
| Next.js | HR Dashboard |
| Spring Boot | 도메인 규칙 및 업무 상태 Source of Truth |
| PostgreSQL | 채용 운영 데이터 저장 |
| Hermes | Agent Orchestrator |
| Agentria | Domain Ability 실행 |
| Google Calendar | 실제 면접관 Busy 정보 조회 |
| Gmail | HR 검토용 메일 작성 화면 |

## Project Structure

```text
flowinter/
├── .hermes/
│   └── plugins/
│       └── flowinter-agentria/    # Hermes ↔ Agentria Plugin
├── backend/                       # Spring Boot
├── frontend/                      # Next.js HR Dashboard
├── docs/                          # 설계 및 API 문서
├── .env.example                   # 환경변수 예시
├── AGENTS.md                      # 프로젝트 개발 규칙
└── README.md
```

## Run

### Backend

```powershell
cd backend
.\gradlew.bat bootRun --args='--spring.profiles.active=demo'
```

### Frontend

```powershell
cd frontend
npm run dev
```

자세한 Hermes, Agentria, Google Calendar 설정과 실행 방법은
별도 에이전트 구동 안내 자료를 참고합니다.

## Documents

자세한 설계 내용은 `docs/`에서 확인할 수 있습니다.

- `PRD.md` - 제품 목적과 범위
- `ARCHITECTURE.md` - 시스템 구조
- `AGENT_FLOW.md` - Hermes / Agentria 실행 흐름
- `API_SPEC.md` - Backend API
- `DOMAIN.md` - 도메인 모델
- `ERD.md` - 데이터 모델
- `DEMO_SCENARIO.md` - 데모 실행 흐름
- `PRESENTATION.md` - 발표 구성
