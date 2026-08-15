# Flowinter Project Rules

## Project Purpose

Flowinter는 지원자를 평가하는 AI 시스템이 아니라,
HR 담당자의 채용 운영 업무를 지원하는 AI Agent 시스템이다.

AI는 운영 상태를 분석하고 필요한 조치를 제안할 수 있지만,
채용 의사결정과 주요 업무의 최종 확인은 사람이 수행한다.

## Architecture

- Frontend: Next.js + TypeScript
  - HR Dashboard를 제공한다.
  - 사용자에게 보이는 문구는 HR 담당자가 이해하기 쉬운 한국어를 사용한다.

- Backend: Spring Boot
  - 채용 도메인 규칙과 업무 상태의 Source of Truth다.
  - PostgreSQL에 상태를 저장한다.
  - 외부 Agent 결과만으로 임의의 상태 변경을 수행하지 않는다.

- Database: PostgreSQL

- Agent Orchestrator: Hermes Agent
  - Spring Boot에서 전달받은 요청을 적절한 Domain Ability와 연결한다.
  - 프로젝트용 Plugin은 `.hermes/plugins/flowinter-agentria`에서 관리한다.

- Domain Ability: Agentria
  - Recruitment Risk Ability
  - Calendar Availability Ability

- External Integration
  - Google Calendar: 확정된 면접관의 Busy 정보를 조회한다.
  - Gmail: HR이 검토할 지원자 안내 메일 작성 화면을 연다.

## Core Domain Rules

- Candidate는 사람을 의미한다.
- Application은 특정 채용공고에 대한 지원 건을 의미한다.
- 한 Candidate는 과거 여러 Application 이력을 가질 수 있다.
- 동시에 활성 상태인 Application은 최대 1개만 허용한다.
- 면접관을 선정하고 확정하는 주체는 채용팀이다.
- HR은 면접관을 임의로 선택하거나 배정하지 않는다.

## AI / Agent Rules

- 지원자의 역량, 성격, 적합도, 합격 가능성을 평가하지 않는다.
- AI가 합격 또는 불합격 결정을 내리지 않는다.
- Recruitment Risk Ability는 채용 운영 상태만 분석한다.
- Agentria가 반환한 구조화된 `riskLevel`을 Hermes가 임의로 다른 등급이나 점수로 바꾸지 않는다.
- 일정 계산처럼 정확성이 필요한 작업은 LLM 추측보다 실제 외부 데이터와 결정론적 로직을 우선한다.
- Calendar Availability Ability는 Google Calendar의 실제 Busy 정보를 바탕으로 공통 가능한 면접 시간을 계산한다.

## Human-in-the-loop

- AI Agent는 판단과 제안을 지원한다.
- HR 담당자는 결과를 확인하고 필요한 행동을 결정한다.
- 지원자 안내 메일은 자동 발송하지 않는다.
- HR 담당자가 메일 내용을 최종 확인한다.

## Development Rules

- Controller에 핵심 비즈니스 로직을 작성하지 않는다.
- API Key, 비밀번호, Calendar ID 등 민감한 값을 소스 코드에 하드코딩하지 않는다.
- 민감한 설정은 환경변수로 전달한다.
- API Key를 Frontend에 노출하지 않는다.
- 외부 서비스 연동과 도메인 로직의 책임을 분리한다.
- 주요 Domain Service에는 테스트를 작성한다.
- 사용자 화면에는 Hermes, Agentria, calendarId, errorCode 같은 내부 기술 용어를 노출하지 않는다.
