# Flowinter Presentation Guide

발표는 기능을 많이 설명하기보다 **왜 만들었고, 어떤 흐름이 실제로 동작하는지** 짧게 보여주는 데 집중한다.

권장 분량: 8~10장

## 1. 표지

**Flowinter**
HR 채용 운영을 지원하는 AI Agent

## 2. 문제 정의

제목 예시:

> 지원자가 많아질수록 HR은 무엇을 놓치기 쉬운가?

핵심 내용:

- 오래 멈춘 지원 건 확인
- 미처리 업무 확인
- 면접관 확정 상태 확인
- 여러 면접관 일정 조율

한 줄 메시지:

> Flowinter는 지원자를 평가하는 AI가 아니라 HR의 채용 운영을 돕는 Agent입니다.

## 3. 핵심 기능

### Recruitment Risk Ability

> 오늘 HR이 무엇을 먼저 확인해야 하는가?

### Calendar Availability Ability

> 확정 면접관들이 언제 모두 가능한가?

### Human-in-the-loop

> 최종 확인과 선택은 HR 담당자가 수행합니다.

## 4. 시스템 구조

```text
HR Dashboard
    ↓
Spring Boot + PostgreSQL
    ↓
Hermes Agent
    ↓
Agentria
 ┌────────────────────────────┐
 │ Recruitment Risk Ability   │
 │ Calendar Availability      │
 └────────────────────────────┘
             ↓
      Google Calendar
```

설명:

- Next.js: HR 화면
- Spring Boot: 업무 상태와 규칙
- Hermes: Agent Orchestrator
- Agentria: Domain Ability
- Google Calendar: 실제 면접관 일정 데이터

## 5. 기능 1 - 채용 운영 리스크

추천 캡처:

- `오늘 업무 우선순위 분석` 결과

설명 포인트:

- 단계 지연
- 미처리 업무
- 면접관 확정 필요
- 확인이 필요한 이유
- 권장 조치

강조:

> 지원자의 역량이나 합격 가능성은 평가하지 않습니다.

## 6. 기능 2 - 면접 일정 조율

추천 캡처:

- 박민수 상세 화면
- 가능한 면접 시간 3개 선택 화면

흐름:

```text
면접관 확정
    ↓
실제 Google Calendar Busy 조회
    ↓
공통 가능 시간 계산
    ↓
HR이 최대 3개 선택
```

## 7. 전체 데모 흐름

```text
채용 운영 현황
    ↓
오늘 업무 우선순위 분석
    ↓
운영 리스크 확인
    ↓
면접 가능 시간 조회
    ↓
후보 시간 3개 선택
    ↓
지원자 안내 메일 준비
```

화면 캡처 중심으로 구성하고 설명 문장은 최소화한다.

## 8. Human-in-the-loop

### Agent가 하는 일

- 운영 리스크 판단
- 실제 Calendar 조회
- 공통 가능한 시간 계산

### HR이 하는 일

- 결과 확인
- 후보 시간 선택
- 메일 내용 확인
- 최종 채용 결정

한 줄 메시지:

> AI는 판단을 돕고, 최종 결정은 사람이 합니다.

## 9. 구현 및 검증

- Recruitment Risk Ability 실제 실행
- Calendar Availability Ability 실제 실행
- Hermes ↔ Agentria 연동
- Spring Boot ↔ Hermes 연동
- Google Calendar 실제 Busy 조회
- HR Dashboard E2E
- Gmail 작성 화면 연결

## 10. 향후 확장

- 지원자 일정 선택 화면
- HR 승인 후 Gmail 자동 발송
- 확정 일정 Calendar Event 생성
- 영업일/SLA 기반 지연 판단
- 실제 조직 인증과 권한 관리

마지막 문장:

> 이번 MVP에서는 핵심 Agent 동작과 Human-in-the-loop 흐름을 실제로 연결하는 데 집중했습니다.
