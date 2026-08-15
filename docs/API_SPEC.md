# Flowinter API Specification

## 1. 기본 원칙

- Base URL: `/api`
- Application 내부 ID는 UUID를 사용한다.
- HR 화면과 Agent는 사람이 읽기 쉬운 `applicationCode`도 사용한다.
- `applicationCode` 형식 예: `APP-2026-000001`
- Candidate는 사람이고 Application은 지원 건이다.
- Controller에는 핵심 비즈니스 로직을 두지 않는다.
- API는 지원자 평가나 합격/불합격 추천을 제공하지 않는다.

## 2. ApplicationStage

| 값 | 의미 |
| --- | --- |
| `DOCUMENT_REVIEW` | 서류 검토 |
| `INTERVIEW` | 실제 사람 면접 운영 |
| `DECISION` | 최종 결정 대기 |
| `HIRED` | 채용 완료 |
| `REJECTED` | 불채용 완료 |

## 3. Application 조회

### `GET /api/applications`

진행 중인 Application 목록과 HR 운영 요약 정보를 반환한다.

주요 응답 정보:

- `applicationId`
- `applicationCode`
- `candidateName`
- `candidateEmail`
- `jobTitle`
- `currentStage`
- `hoursInCurrentStage`
- `pendingWorkItemCount`
- `interviewerAssigned`

### `GET /api/applications/by-code/{applicationCode}`

사람이 읽는 지원번호로 Application 한 건을 조회한다.

동명이인이 있어도 이름 대신 `applicationCode`로 정확한 지원 건을 찾는다.

## 4. HRWorkItem

Application별 미처리 업무를 조회한다.

Dashboard의 `미처리 업무` 상세 화면에서는 지원자 목록이 아니라 다음처럼 업무 중심으로 표시한다.

- 업무
- 관련 지원자
- 현재 단계
- 상태

## 5. 면접관 조회

### `GET /api/applications/{applicationId}/interviewer-candidates`

해당 팀에서 면접 가능한 직원 Directory를 조회한다.

이 목록은 HR이 임의로 면접관을 배정하기 위한 기능이 아니다.

### `GET /api/applications/{applicationId}/interviewers`

채용팀이 확정한 실제 면접관 Assignment를 조회한다.

## 6. 채용 운영 리스크 분석

### Compatibility API

`POST /api/recruitment-risks/analyze`

Request:

```json
{
  "applicationStage": "INTERVIEW",
  "hoursInCurrentStage": 73,
  "pendingWorkItemCount": 3,
  "interviewerAssigned": false
}
```

Response 예시:

```json
{
  "riskLevel": "HIGH",
  "issueType": "MULTIPLE_ISSUES",
  "reason": "STAGE_DELAY, PENDING_WORK, INTERVIEWER_NOT_ASSIGNED 위험이 모두 발생했습니다.",
  "recommendedAction": "현재 단계의 진행 상황과 지연 원인을 확인하고, 미처리 업무를 우선 처리하세요. 또한, 채용팀의 면접관 확정 여부를 확인해 주세요."
}
```

### Application DB 기반 API

`POST /api/applications/{applicationId}/recruitment-risks/analyze`

Request Body 없이 DB 상태에서 분석 Context를 만든다.

### 주요 상태코드

| 상태 | 의미 |
| --- | --- |
| `200` | 분석 성공 |
| `400` | 잘못된 입력 |
| `404` | Application 없음 |
| `502` | Hermes 또는 분석 처리 실패 |

## 7. 오늘 업무 우선순위 분석

`POST /api/recruitment-work-priorities/analyze`

현재 DB에서 확인이 필요한 Application을 모아 오늘 먼저 확인할 HR 업무를 정리한다.

이 결과는 지원자 평가 순위가 아니다.

주요 응답:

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
      "reason": "면접 단계가 3일 이상 진행되고 있으며, 미처리 업무 3건과 면접관 확정이 필요한 상태입니다.",
      "recommendedAction": "현재 단계의 진행 상황과 미처리 업무를 확인하고, 채용팀의 면접관 확정 여부를 확인해 주세요."
    }
  ]
}
```

## 8. Calendar Availability

### `POST /api/applications/by-code/{applicationCode}/calendar-availability`

확정 면접관들의 실제 Google Calendar를 기준으로 공통 가능한 면접 시간을 조회한다.

Request Body:

```json
{
  "searchStart": "2026-08-17T09:00:00+09:00",
  "searchEnd": "2026-08-21T18:00:00+09:00"
}
```

Frontend는 `searchStart`, `searchEnd`만 전달한다.

다음 값은 Backend가 관리한다.

- `durationMinutes = 60`
- `timezone = Asia/Seoul`
- `slotIntervalMinutes = 30`
- `holidayDates` = 신뢰할 수 있는 서버 설정
- `calendarIds` = 확정 면접관의 Calendar 설정

Response 예시:

```json
{
  "status": "COMPLETED",
  "timezone": "Asia/Seoul",
  "durationMinutes": 60,
  "availableSlots": [
    {
      "start": "2026-08-18T09:00:00+09:00",
      "end": "2026-08-18T10:00:00+09:00"
    }
  ]
}
```

빈 `availableSlots`도 정상 응답이다.

### 사전 검증 오류

| HTTP | 오류 | 의미 |
| --- | --- | --- |
| `404` | `APPLICATION_NOT_FOUND` | Application 없음 |
| `409` | `INVALID_APPLICATION_STAGE` | 면접 단계가 아님 |
| `409` | `INTERVIEWER_NOT_ASSIGNED` | 확정 면접관 없음 |
| `409` | `CALENDAR_NOT_CONFIGURED` | 면접관 Calendar 설정 없음 |
| `502` | Calendar/Hermes failure | 외부 조회 실패 |

## 9. Calendar 계산 규칙

- 월~금
- 09:00~12:00, 13:00~18:00
- 점심시간 제외
- 대한민국 공휴일 제외
- 확정 면접관의 Busy 제외
- 기본 면접 시간 60분
- 시작 후보 30분 간격

## 10. 지원자 안내 메일

현재 별도 Backend API가 없다.

Frontend가 선택한 후보 시간과 Application의 기존 정보를 사용해 Gmail 작성 화면을 연다.

자동 발송은 하지 않는다.

## 11. 제외 기능

- AI 지원자 평가 API
- AI 합격/불합격 추천 API
- AI 면접 질문 추천 API
- Gmail 자동 발송 API
- Calendar Event 자동 생성 API
