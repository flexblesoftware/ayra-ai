"""Honest task/step result validator — never lets a failed or malformed result appear successful."""

from __future__ import annotations

from typing import Any, Dict, Tuple


class ResultValidator:
    def validate_step_result(self, result: Any) -> Tuple[bool, str]:
        if not isinstance(result, dict):
            return False, "Handler returned a non-dictionary response."
        if result.get("ok") is not True:
            err = str(result.get("error") or "Execution reported failure.")
            return False, err
        return True, ""

    def validate_native_callback(self, payload: Dict[str, Any]) -> Tuple[bool, str]:
        if not isinstance(payload, dict):
            return False, "Malformed native result payload."
        if payload.get("success") is not True:
            return False, str(payload.get("error") or "Native Android action failed.")
        return True, ""
