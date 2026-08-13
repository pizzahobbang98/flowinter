# Demo Scenario

## Start the demo

Configure the usual backend database environment variables (`DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`), then start the backend with the demo profile.

```powershell
cd backend
.\gradlew.bat bootRun --args='--spring.profiles.active=demo'
```

In a second terminal, start the frontend.

```powershell
cd frontend
npm run dev
```

Open [http://localhost:3000/dashboard](http://localhost:3000/dashboard).

The `demo` profile creates data only when the matching demo Candidate/Job/Application does not already exist. It does not remove existing database data and it does not call Hermes or Agentria during startup.

To demonstrate **Analyze Risk**, run Hermes with the existing project plugin setup, including `HERMES_ENABLE_PROJECT_PLUGINS=1` and the configured Agentria credential. This is only needed after a user explicitly selects the analysis action.

## Three-minute walkthrough

1. Open the HR Dashboard and point out the active Application summary.
2. Find **김지원 · Backend Engineer** in the operations queue.
3. Explain that this Application is in **Interview**, has spent about **73 hours** in the stage, has **3 pending** work items, and has **no interviewer assigned**.
4. Contrast it with the assigned, recent interview for 박민수; the Document Review for 이서연; and the Decision-stage Application for 최유진.
5. Select **Analyze Risk** for 김지원.
6. The existing `RecruitmentRiskContext → Hermes → flowinter-agentria → Agentria` path performs the analysis only after this explicit action.
7. Review the **Operational Risk Analysis** card with the HR user. It is an operational signal for human review, not a hiring decision.

The fixture also creates a rejected Application for 윤종료. It remains in the database but is excluded from the active operations queue.
