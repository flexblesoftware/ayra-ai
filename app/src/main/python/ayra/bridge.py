"""JSON bridge invoked directly by Kotlin via Chaquopy (off the Android main thread)."""

from __future__ import annotations

import json
import traceback
from typing import Any, Dict

from ayra.brain.ayra_brain import get_brain
from ayra.utils.text_utils import redact_secrets


def _dumps(obj: Dict[str, Any]) -> str:
    return json.dumps(obj, ensure_ascii=False)


def _loads(raw: str) -> Dict[str, Any]:
    if not raw or not raw.strip():
        return {}
    parsed = json.loads(raw)
    if not isinstance(parsed, dict):
        raise ValueError("Bridge payload must be a JSON object.")
    return parsed


def _safe_exec(fn) -> str:
    try:
        return _dumps(fn())
    except Exception as exc:
        return _dumps({
            "ok": False,
            "error": {
                "code": type(exc).__name__,
                "message": redact_secrets(str(exc)),
                "trace": redact_secrets(traceback.format_exc(limit=3)),
            },
        })


def health_check() -> str:
    return _safe_exec(lambda: get_brain().health())


def process_task(payload_json: str) -> str:
    return _safe_exec(lambda: get_brain().handle_task(_loads(payload_json)))


def build_live_context(payload_json: str) -> str:
    return _safe_exec(lambda: get_brain().build_live_context(_loads(payload_json)))


def extract_memories(payload_json: str) -> str:
    return _safe_exec(lambda: get_brain().extract_memories(_loads(payload_json)))


def retrieve_memories(payload_json: str) -> str:
    return _safe_exec(lambda: get_brain().retrieve_memories(_loads(payload_json)))


def list_skills() -> str:
    return _safe_exec(lambda: {"ok": True, "skills": get_brain().skill_registry.list_skills()})


def set_skill_enabled(skill_id: str, enabled: bool) -> str:
    return _safe_exec(lambda: {
        "ok": get_brain().skill_registry.set_enabled(str(skill_id), bool(enabled)),
        "skill_id": str(skill_id),
        "enabled": bool(enabled),
    })


def route_tool_call(payload_json: str) -> str:
    return _safe_exec(lambda: get_brain().route_tool_call(_loads(payload_json)))


def verify_native_result(payload_json: str) -> str:
    return _safe_exec(lambda: get_brain().orchestrator.verify_native_result(_loads(payload_json)))


def cancel_task(task_id: str) -> str:
    return _safe_exec(lambda: {"ok": get_brain().state_manager.cancel(str(task_id)), "task_id": str(task_id)})


def get_task_status(task_id: str) -> str:
    return _safe_exec(lambda: {"ok": True, "state": get_brain().state_manager.get(str(task_id))})
