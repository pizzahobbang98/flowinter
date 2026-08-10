# Flowinter Project Rules

## Architecture

- Frontend: Next.js + TypeScript
- Backend: Spring Boot
- Database: PostgreSQL
- Main agent: Hermes Agent
- Domain workflow: Agentria Ability

## Rules

- Controllers must not contain business logic.
- External integrations must be isolated under integration/.
- Never expose API keys to frontend.
- LLM responses must use structured JSON.
- Final hiring decision always requires human approval.
- Every agent action must be recorded.
- Add tests for domain services.