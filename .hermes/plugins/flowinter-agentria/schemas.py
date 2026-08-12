"""Tool schema exposed to Hermes."""

ANALYZE_RECRUITMENT_RISK = {
    "name": "analyze_recruitment_risk",
    "description": (
        "Analyze operational risk in an active recruitment process using the "
        "Flowinter Agentria Ability. Use this when evaluating stage delays, "
        "pending HR work items, or missing interviewer assignment. "
        "Returns a structured risk level, issue type, reason, and recommended action."
    ),
    "parameters": {
        "type": "object",
        "properties": {
            "applicationStage": {
                "type": "string",
                "description": (
                    "Current recruitment stage, for example INTERVIEW."
                ),
            },
            "hoursInCurrentStage": {
                "type": "integer",
                "description": (
                    "Number of hours the applicant has remained in the current stage."
                ),
            },
            "pendingWorkItemCount": {
                "type": "integer",
                "description": (
                    "Number of pending recruitment operation work items."
                ),
            },
            "interviewerAssigned": {
                "type": "boolean",
                "description": (
                    "Whether an interviewer has been assigned."
                ),
            },
        },
        "required": [
            "applicationStage",
            "hoursInCurrentStage",
            "pendingWorkItemCount",
            "interviewerAssigned",
        ],
    },
}
