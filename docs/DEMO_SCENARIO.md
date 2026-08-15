# Flowinter Demo Scenario

## 1. 데모 목표

짧은 시연에서 두 가지를 보여준다.

1. Recruitment Risk Ability로 HR이 오늘 먼저 확인할 업무를 찾는다.
2. Calendar Availability Ability로 확정 면접관의 실제 Calendar를 조회해 면접 후보 시간을 찾는다.

마지막에는 HR이 후보 시간을 선택하고 지원자 안내 메일까지 준비한다.

## 2. 실행 순서

### 2.1 Hermes Gateway

WSL에서 실행한다.

```bash
export HERMES_ENABLE_PROJECT_PLUGINS=1
export AGENTRIA_API_KEY='...'
export API_SERVER_KEY='...'
hermes gateway run
```

기본 포트: `8642`

### 2.2 Backend

Windows PowerShell:

```powershell
cd C:\AI_AGENT\flowinter\backend
.\gradlew.bat bootRun --args='--spring.profiles.active=demo'
```

필요 환경변수:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `HERMES_BASE_URL`
- `HERMES_API_KEY`
- Demo Calendar ID 환경변수

기본 포트: `8080`

### 2.3 Frontend

```powershell
cd C:\AI_AGENT\flowinter\frontend
$env:BACKEND_BASE_URL = "http://localhost:8080"
npm run dev
```

브라우저:

```text
http://localhost:3000/dashboard
```

## 3. Demo A - 오늘 업무 우선순위 분석

1. Dashboard에서 운영 현황을 확인한다.
2. `오늘 업무 우선순위 분석`을 실행한다.
3. 우선 확인할 지원 건을 확인한다.
4. `확인이 필요한 이유`와 `권장 조치`를 설명한다.

예시 리스크 Application:

- 김지원
- Backend Engineer
- INTERVIEW
- 약 3일 경과
- 미처리 업무 3건
- 면접관 확정 필요

설명 포인트:

- 지원자의 역량을 평가한 것이 아니다.
- 단계 지연, 미처리 업무, 면접관 확정 상태만 분석한다.
- 결과는 HR이 어떤 운영 업무를 먼저 볼지 돕는 정보다.

## 4. Demo B - 면접 일정 조율

데모 Application:

```text
APP-2026-000002
박민수
Backend Engineer
INTERVIEW
면접관 확정 완료
```

1. 박민수 상세 화면을 연다.
2. `면접 일정 조율`에서 조회 기간을 입력한다.

```text
2026-08-17 09:00
~
2026-08-21 18:00
```

3. `가능 시간 조회`를 실행한다.
4. Backend Lead와 Senior Backend Engineer의 실제 Google Calendar Busy를 기준으로 공통 가능한 시간이 표시되는 것을 확인한다.
5. HR이 지원자에게 제안할 시간을 최대 3개 선택한다.
6. `지원자 안내 메일 초안 만들기`를 선택한다.
7. Gmail 작성 화면에서 지원자 이메일, 직무, 선택한 시간이 들어간 것을 확인한다.

검증 기준:

- `2026-08-17` 공휴일에는 후보 시간이 없어야 한다.
- 데모 Calendar Busy와 겹치는 시간은 후보에서 빠져야 한다.
- 검증에 사용한 기존 동일 조건에서는 50개의 공통 가능 시간이 반환되었다.

## 5. 발표용 한 줄 설명

### Recruitment Risk

> 현재 채용 단계와 미처리 업무, 면접관 확정 상태를 바탕으로 HR이 먼저 확인할 운영 업무를 정리합니다.

### Calendar Availability

> 확정 면접관들의 실제 Google Calendar를 조회해 모두가 참석할 수 있는 시간을 계산합니다.

### Human-in-the-loop

> Agent가 업무를 돕지만 후보 시간 선택과 메일 발송, 최종 채용 결정은 HR이 확인합니다.

## 6. 데모 주의사항

- `demo` profile로 Backend를 실행한다.
- Hermes Gateway가 실행 중이어야 한다.
- Spring의 `HERMES_API_KEY`와 Hermes의 `API_SERVER_KEY`가 맞아야 한다.
- Calendar ID와 API Key는 저장소에 넣지 않는다.
- Gmail은 자동 발송이 아니라 작성 화면만 연다.
