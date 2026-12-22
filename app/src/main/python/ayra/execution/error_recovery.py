"""Error categorization and bounded retry/backoff policy."""

from __future__ import annotations

from dataclasses import dataclass


@dataclass
class RetryPolicy:
    max_attempts: int = 2
    base_delay_ms: int = 250


class ErrorRecovery:
    def __init__(self, policy: RetryPolicy | None = None) -> None:
        self._policy = policy or RetryPolicy()

    def should_retry(self, error_text: str, attempt: int) -> tuple[bool, int]:
        if attempt >= self._policy.max_attempts:
            return False, 0
        low = (error_text or "").lower()
        transient = any(tok in low for tok in ("timeout", "temporar", "busy", "lock", "interrupted"))
        if not transient:
            return False, 0
        return True, self._policy.base_delay_ms * (2 ** max(0, attempt - 1))

    def classify(self, error_text: str) -> str:
        low = (error_text or "").lower()
        if "permission" in low:
            return "PERMISSION_DENIED"
        if "disabled" in low:
            return "SKILL_DISABLED"
        if "missing required" in low or "invalid" in low:
            return "VALIDATION_ERROR"
        if "unsafe" in low or "blocked" in low:
            return "SAFETY_BLOCKED"
        if "not found" in low or "unknown" in low:
            return "NOT_FOUND"
        return "EXECUTION_FAILED"
