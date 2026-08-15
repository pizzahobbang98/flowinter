# Flowinter PRD

## 1. 제품 개요

- **제품명:** Flowinter
- **한 줄 설명:** HR 담당자가 채용 진행 상태를 확인하고, 지연·미처리 업무·면접 일정 조율을 빠르게 처리하도록 돕는 AI Agent
- **목표:** 지원자를 평가하는 것이 아니라 HR의 채용 운영 업무를 줄이고, 놓치기 쉬운 업무를 먼저 확인할 수 있게 한다.

Flowinter는 AI 지원자 평가, 역량 점수화, 합격/불합격 판단, AI 면접 질문 추천 기능을 제공하지 않는다.

## 2. 문제 정의

채용 지원자가 많아지면 HR은 다음 일을 반복해서 확인해야 한다.

- 어떤 지원 건이 오래 멈춰 있는가?
- 아직 처리하지 않은 업무가 있는가?
- 면접관이 확정되었는가?
- 확정된 면접관들이 언제 모두 가능한가?

Flowinter는 이 정보를 Application 단위로 모아 보여주고, Agent가 운영 상태를 분석해 다음 행동을 제안한다.

## 3. 주요 사용자

| 사용자 | 역할 |
| --- | --- |
| HR 담당자 | Flowinter의 주 사용자. 채용 진행 현황, 미처리 업무, 면접 일정 조율을 확인한다. |
| 채용팀 | 면접관을 선정하고 확정한다. |
| 면접관 | 실제 사람 면접에 참여한다. |
| 지원자 | 채용 대상자. MVP에서는 Flowinter 화면을 직접 사용하지 않는다. |

## 4. 핵심 도메인

```text
Candidate (사람)
   │
   └── Application (지원 건) ─── Job (채용공고)
          ├── StageHistory
          ├── HRWorkItem
          └── InterviewerAssignment ─── InterviewerProfile
```

- **Candidate:** 사람 정보
- **Application:** 특정 Job에 대한 지원 건
- **StageHistory:** 단계 변경 이력
- **HRWorkItem:** HR이 처리해야 할 업무
- **InterviewerProfile:** 면접 가능한 직원 정보
- **InterviewerAssignment:** 해당 Application에 확정된 면접관

Candidate는 과거 여러 Application 이력을 가질 수 있지만, 동시에 활성 Application은 최대 1개만 허용한다.

## 5. 핵심 기능

### 5.1 채용 진행 현황

HR Dashboard에서 다음 정보를 확인한다.

- 진행 중 지원자 수
- 진행 지연 지원자 수
- 미처리 업무 수
- 면접관 확정 필요 지원자 수
- 지원자별 현재 단계와 단계 경과 기간

### 5.2 채용 운영 리스크 분석

Recruitment Risk Ability는 다음 값을 사용한다.

- 현재 채용 단계
- 현재 단계 경과 시간
- 미처리 업무 수
- 면접관 확정 여부

결과는 `riskLevel`, `issueType`, 판단 근거, 권장 조치로 반환한다.

지원자의 역량이나 합격 가능성은 평가하지 않는다.

### 5.3 오늘 업무 우선순위 분석

Backend가 현재 DB에서 확인이 필요한 Application을 모으고, Hermes를 통해 오늘 먼저 확인할 업무를 정리한다.

이 결과는 지원자 순위가 아니라 **HR 업무 확인 순서**다.

### 5.4 면접 가능 시간 조회

면접관이 확정된 Application에서만 실행한다.

1. Spring Boot가 확정 면접관을 확인한다.
2. Hermes가 Calendar Availability Ability를 호출한다.
3. Agentria가 실제 Google Calendar Busy를 조회한다.
4. 근무시간, 점심시간, 공휴일, Busy 시간을 제외한다.
5. 모든 면접관이 공통으로 가능한 시간을 계산한다.

HR은 결과 중 지원자에게 제안할 시간을 최대 3개까지 선택한다.

### 5.5 지원자 안내 메일 준비

선택한 면접 후보 시간을 이용해 Gmail 작성 화면을 연다.

- 지원자 이메일
- 지원 직무
- 선택한 1~3개 시간

을 자동으로 채운다.

메일은 자동 발송하지 않는다. HR이 최종 내용을 확인한다.

## 6. MVP 범위

### 포함

- Candidate / Job / Application 분리
- ApplicationStage와 StageHistory
- HRWorkItem
- InterviewerProfile / InterviewerAssignment
- HR Dashboard
- Recruitment Risk Ability
- Calendar Availability Ability
- Hermes ↔ Agentria Plugin
- 실제 Google Calendar Busy 조회
- HR의 면접 후보 시간 최대 3개 선택
- Gmail 작성 화면 연결

### 제외

- AI 지원자 평가
- AI 합격/불합격 판단
- AI 면접 질문 추천
- 지원자용 Portal
- 면접관용 Portal
- Gmail API 자동 발송
- Google Calendar Event 자동 생성
- 자동 면접관 선정
- 영업일/SLA 정밀 계산
- 전체 인증·권한 시스템

## 7. 운영 원칙

- Spring Boot와 PostgreSQL이 업무 상태의 Source of Truth다.
- Hermes는 Agent Orchestrator다.
- Agentria는 Domain Ability를 실행한다.
- 면접관은 채용팀이 확정한다.
- HR은 확정 상태를 확인하고 일정 조율을 진행한다.
- AI는 운영을 돕지만 최종 결정은 사람이 한다.
- Secret과 Calendar ID는 환경변수로 관리한다.

## 8. 성공 기준

- HR이 현재 채용 운영 상태를 한 화면에서 확인할 수 있다.
- 운영 리스크가 있는 지원 건의 이유와 권장 조치를 확인할 수 있다.
- 확정 면접관의 실제 Calendar를 기준으로 공통 가능한 시간을 조회할 수 있다.
- HR이 후보 시간을 선택하고 지원자 안내 메일까지 준비할 수 있다.
- 전체 흐름에서 지원자 평가나 자동 채용 결정을 하지 않는다.

## 9. 향후 확장

- 지원자의 일정 선택 화면
- HR 승인 후 Gmail 자동 발송
- 확정 시간 Calendar Event 생성
- 영업일/SLA 기반 지연 판단
- Reminder / Escalation
- 조직 인증과 권한 관리
