"""Agentria REST API client for Flowinter."""

import json
import os
import time
import uuid
from urllib import request, error


AGENTRIA_API_URL = (
    "https://ability-worker.agentria.io/"
    "api/ability/4-z1yUnwTfB6dFRRQ_HB1"
)

POLL_INTERVAL_SECONDS = 1
MAX_WAIT_SECONDS = 60


def _post_ability(api_key: str, params: dict) -> str:
    """Start an Agentria Ability execution and return request_id."""

    boundary = f"----flowinter-{uuid.uuid4().hex}"

    params_json = json.dumps(
        params,
        ensure_ascii=False,
        separators=(",", ":"),
    )

    body = (
        f"--{boundary}\r\n"
        'Content-Disposition: form-data; name="params_json"\r\n'
        "\r\n"
        f"{params_json}\r\n"
        f"--{boundary}--\r\n"
    ).encode("utf-8")

    req = request.Request(
        AGENTRIA_API_URL,
        data=body,
        method="POST",
        headers={
            "X-API-KEY": api_key,
            "Content-Type": f"multipart/form-data; boundary={boundary}",
        },
    )

    with request.urlopen(req, timeout=15) as response:
        payload = json.loads(response.read().decode("utf-8"))

    if not isinstance(payload, str) or not payload:
        raise RuntimeError(f"Unexpected Agentria request response: {payload}")

    return payload

def _get_result(api_key: str, request_id: str) -> dict:
    """Poll Agentria until the Ability execution finishes."""

    result_url = f"{AGENTRIA_API_URL}/{request_id}/result"
    deadline = time.monotonic() + MAX_WAIT_SECONDS

    while time.monotonic() < deadline:
        req = request.Request(
            result_url,
            method="GET",
            headers={"X-API-KEY": api_key},
        )

        try:
            with request.urlopen(req, timeout=15) as response:
                payload = json.loads(response.read().decode("utf-8"))

        except error.HTTPError as exc:
            # Agentria may return 404 briefly before the async request
            # becomes available through the result endpoint.
            if exc.code == 404:
                time.sleep(POLL_INTERVAL_SECONDS)
                continue
            raise

        status = payload.get("status")

        if status == "COMPLETED":
            result_text = payload.get("results", {}).get("result")

            if isinstance(result_text, str):
                try:
                    parsed_result = json.loads(result_text)
                except json.JSONDecodeError:
                    parsed_result = {"rawResult": result_text}
            else:
                parsed_result = result_text

            return {
                "requestId": request_id,
                "status": status,
                "result": parsed_result,
            }

        if status in {"FAILURE", "CANCELED"}:
            return {
                "requestId": request_id,
                "status": status,
                "error": payload.get("failure_reason"),
            }

        time.sleep(POLL_INTERVAL_SECONDS)

    raise TimeoutError(
        f"Agentria execution did not finish within {MAX_WAIT_SECONDS} seconds"
    )

def analyze_recruitment_risk(args: dict, **kwargs) -> str:
    """Analyze recruitment operational risk through Agentria."""

    try:
        api_key = os.environ.get("AGENTRIA_API_KEY")

        if not api_key:
            return json.dumps(
                {"error": "AGENTRIA_API_KEY is not configured"},
                ensure_ascii=False,
            )

        params = {
            "applicationStage": args.get("applicationStage"),
            "hoursInCurrentStage": args.get("hoursInCurrentStage"),
            "pendingWorkItemCount": args.get("pendingWorkItemCount"),
            "interviewerAssigned": args.get("interviewerAssigned"),
        }

        if not params["applicationStage"]:
            return json.dumps(
                {"error": "applicationStage is required"},
                ensure_ascii=False,
            )

        request_id = _post_ability(api_key, params)
        result = _get_result(api_key, request_id)

        return json.dumps(result, ensure_ascii=False)

    except error.HTTPError as exc:
        return json.dumps(
            {
                "error": "Agentria HTTP error",
                "statusCode": exc.code,
                "message": str(exc),
            },
            ensure_ascii=False,
        )

    except error.URLError as exc:
        return json.dumps(
            {
                "error": "Could not connect to Agentria",
                "message": str(exc.reason),
            },
            ensure_ascii=False,
        )

    except Exception as exc:
        return json.dumps(
            {
                "error": "Agentria tool execution failed",
                "message": str(exc),
            },
            ensure_ascii=False,
        )
