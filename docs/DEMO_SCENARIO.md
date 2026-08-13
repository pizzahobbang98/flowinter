# 데모 시나리오

## 데모 실행

기존 backend DB 환경 변수(`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)를 설정한 뒤 demo profile로 backend를 실행합니다.

```powershell
cd backend
.\gradlew.bat bootRun --args='--spring.profiles.active=demo'
```

다른 터미널에서 frontend를 실행합니다.

```powershell
cd frontend
npm run dev
```

브라우저에서 [http://localhost:3000/dashboard](http://localhost:3000/dashboard)를 엽니다.

`demo` profile은 같은 demo Candidate/Job/Application이 없을 때만 데이터를 생성합니다. 기존 DB 데이터를 삭제하지 않으며 서버 시작 중 Hermes나 Agentria를 호출하지 않습니다. Demo 환경은 다양한 직무와 운영 상태를 가진 30건 이상의 진행 중 Application을 제공합니다.

**운영 리스크 분석**을 시연하려면 `HERMES_ENABLE_PROJECT_PLUGINS=1` 및 Agentria credential이 설정된 기존 Hermes project plugin 환경을 실행합니다. 이는 사용자가 분석 버튼을 명시적으로 선택한 뒤에만 필요합니다.

## 3분 시연 흐름

1. HR 채용 운영 대시보드에서 진행 중 지원자 요약을 확인합니다.
2. 지원자 운영 큐에서 **김지원 · Backend Engineer**를 찾습니다.
3. 이 지원 건이 **면접** 단계에서 약 **73시간** 체류했고, **3건 대기** 업무가 있으며, 면접관이 **미배정** 상태임을 설명합니다.
4. 박민수의 최근 면접·배정 완료 사례, 이서연의 서류 검토 사례, 최유진의 최종 결정 사례와 다양한 직무의 운영 큐를 비교합니다.
5. 김지원의 **운영 리스크 분석**을 선택합니다.
6. 기존 `RecruitmentRiskContext → Hermes → flowinter-agentria → Agentria` 경로가 이 명시적 action 이후에만 분석을 수행합니다.
7. HR 담당자와 **채용 운영 리스크 분석** 카드를 확인합니다. 이는 최종 채용 결정이 아닌 운영 검토 보조 신호입니다.

Fixture는 윤종료의 REJECTED Application도 생성합니다. DB에는 남지만 진행 중 지원자 운영 큐에서는 제외됩니다.
