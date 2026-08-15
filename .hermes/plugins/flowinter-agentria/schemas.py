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

GET_CALENDAR_AVAILABILITY = {
    "name": "get_calendar_availability",
    "description": (
        "Query confirmed interviewers' Google Calendar busy times through "
        "the Flowinter Agentria Calendar Availability Ability and calculate "
        "common available interview slots. "
        "Use deterministic calendar data and interval calculation; "
        "do not guess or invent availability."
    ),
    "parameters": {
        "type": "object",
        "properties": {
            "calendarIds": {
                "type": "array",
                "items": {"type": "string"},
                "description": (
                    "Google Calendar IDs of all confirmed interviewers."
                ),
            },
            "searchStart": {
                "type": "string",
                "description": (
                    "Search start in ISO 8601 format, for example "
                    "2026-08-17T09:00:00+09:00."
                ),
            },
            "searchEnd": {
                "type": "string",
                "description": (
                    "Search end in ISO 8601 format, for example "
                    "2026-08-21T18:00:00+09:00."
                ),
            },
            "durationMinutes": {
                "type": "integer",
                "description": "Required interview duration in minutes.",
            },
            "timezone": {
                "type": "string",
                "description": (
                    "Calendar timezone. Current Flowinter MVP supports Asia/Seoul."
                ),
            },
            "slotIntervalMinutes": {
                "type": "integer",
                "description": (
                    "Interval between possible interview slot start times in minutes."
                ),
            },
            "holidayDates": {
                "type": "array",
                "items": {"type": "string"},
                "description": (
                    "Holiday dates excluded from interview scheduling, "
                    "formatted as YYYY-MM-DD."
                ),
            },
        },
        "required": [
            "calendarIds",
            "searchStart",
            "searchEnd",
            "durationMinutes",
            "timezone",
            "slotIntervalMinutes",
            "holidayDates",
        ],
    },
}