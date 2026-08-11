# Flowinter Project Rules

## Architecture

- Frontend: Next.js + TypeScript
- Backend: Spring Boot
- Database: PostgreSQL
- Main agent: Hermes Agent
- Domain workflow: Job → Candidate → Application → StageHistory / HRWorkItem / Interview → operational automation

## Rules

- Controllers must not contain business logic.
- External integrations must be isolated under integration/.
- Never expose API keys to frontend.
- If an LLM is introduced in the future, its responses must use structured JSON and must not evaluate candidates or make hiring decisions.
- Final hiring decision always requires human approval.
- Every operational automation action must be recorded.
- Add tests for domain services.
