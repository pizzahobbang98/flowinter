# Flowinter Agent Flow

## 1. 목적

Flowinter의 Agent는 지원자를 평가하지 않는다.

HR 담당자가 채용 운영 중 놓치기 쉬운 업무를 확인하고, 면접 일정 조율을 빠르게 진행하도록 돕는다.

Spring Boot와 PostgreSQL이 업무 상태의 Source of Truth다. Hermes와 Agentria는 이 상태를 바탕으로 판단과 외부 도구 실행을 돕는다.

## 2. 책임 구분

| 주체 | 책임 |
| --- | --- |
| HR | 결과 확인, 후보 시간 선택, 메일 최종 확인, 최종 채용 결정 |
| 채용팀 | 면접관 선정과 확정 |
| Spring Boot | 도메인 규칙 검증, DB Context 조립, Agent 호출 |
| Hermes | Flowinter Tool 선택과 실행 |
| Agentria | Recruitment Risk / Calendar Availability Ability 실행 |
| Google Calendar | 실제 면접관 Busy 정보 제공 |

## 3. 채용 운영 리스크 흐름

### 입력

- 현재 채용 단계
- 현재 단계 경과 시간
- 미처리 업무 수
- 면접관 확정 여부

### 실행

```text
HR이 업무 우선순위 분석 실행
        ↓
Spring Boot가 현재 Application 상태 조회
        ↓
Hermes
        ↓
analyze_recruitment_risk
        ↓
Agentria Recruitment Risk Ability
        ↓
운영 리스크 판단
        ↓
HR Dashboard에 이유와 권장 조치 표시
```

### 원칙

- 지원자 평가를 하지 않는다.
- `HIGH`를 임의의 점수나 다른 등급으로 바꾸지 않는다.
- 면접관 미확정 시 HR에게 직접 배정하라고 안내하지 않는다.
- 채용팀의 면접관 확정 여부를 확인하도록 안내한다.

## 4. 오늘 업무 우선순위 분석

Backend가 현재 DB에서 다음 조건을 확인한다.

- 단계 지연
- 미처리 업무
- 면접관 확정 필요

확인이 필요한 Application을 모아 Hermes에 전달하고, HR이 먼저 볼 업무를 정리한다.

이 순서는 **지원자 순위가 아니라 HR 업무 확인 순서**다.

## 5. Calendar Availability 흐름

### 실행 조건

Calendar 조회 전 Spring Boot가 다음을 확인한다.

1. Application이 존재하는가?
2. 현재 단계가 `INTERVIEW`인가?
3. 확정 면접관이 있는가?
4. 모든 확정 면접관에 Calendar 설정이 있는가?

하나라도 만족하지 않으면 Agentria를 호출하지 않는다.

### 실행

```text
HR이 조회 기간 입력
      ↓
Spring Boot 사전 검증
      ↓
확정 면접관 Calendar ID 조회
      ↓
공휴일 목록 준비
      ↓
Hermes
      ↓
get_calendar_availability
      ↓
Agentria Calendar Availability Ability
      ↓
면접관별 Google Calendar Busy 조회
      ↓
근무시간 / 점심시간 / 공휴일 / Busy 제외
      ↓
공통 가능한 면접 시간 계산
      ↓
HR Dashboard 표시
```

## 6. Calendar Ability 내부 흐름

```text
Ability Input
→ Validate Availability Request
→ Check Valid Request
→ Initialize Request State
→ Get Current Calendar
→ Normalize Calendar Times
→ Get Calendar Busy
→ Collect Busy & Advance
→ Continue Calendar Loop
→ Calculate Availability
→ Build Availability Response
→ Ability Output
```

여러 면접관이 있으면 Calendar 조회 구간을 반복한다.

## 7. 면접 후보 시간 선택

Calendar Ability는 가능한 시간을 모두 반환한다.

HR은 그중 지원자에게 제안할 시간을 최대 3개 선택한다.

AI가 임의로 3개를 추천하거나 자동 선택하지 않는다.

## 8. 지원자 안내 메일

```text
선택한 1~3개 시간
      ↓
Frontend가 메일 제목/본문 생성
      ↓
Gmail 작성 화면 열기
      ↓
HR 최종 확인
```

현재 MVP는 Gmail API로 자동 발송하지 않는다.

## 9. 실패 처리

Calendar 조회는 Spring Boot에서 다음 오류를 구분한다.

- Application 없음
- 잘못된 단계
- 면접관 미확정
- Calendar 설정 없음
- Hermes/외부 조회 실패

외부 Agent가 실패해도 Application 단계나 DB 상태를 자동 변경하지 않는다.

## 10. 향후 확장

- 지원자 일정 선택 화면
- HR 승인 후 자동 메일 발송
- 확정 시간 Calendar Event 생성
- Reminder / Escalation
- SLA 기반 운영 알림
