"""Local step execution manager with retry policy, cancellation awareness, and validation."""

from __future__ import annotations

import time
from typing import Any, Dict, List

from ayra.agent.state_manager import AgentStateManager
from ayra.contracts import PlanStep, TaskStatus
from ayra.execution.error_recovery import ErrorRecovery
from ayra.execution.result_validator import ResultValidator
from ayra.tools.router import ToolRouter


class ExecutionManager:
    def __init__(
        self,
        router: ToolRouter,
        validator: ResultValidator,
        recovery: ErrorRecovery,
        state_manager: AgentStateManager,
    ) -> None:
        self._router = router
        self._validator = validator
        self._recovery = recovery
        self._state = state_manager

    def execute_plan(
        self,
        request_id: str,
        task_id: str,
        steps: List[PlanStep],
    ) -> Dict[str, Any]:
        native_requests: List[Dict[str, Any]] = []
        local_outputs: List[Dict[str, Any]] = []
        progress: List[str] = []
        completed_ids = set()
        failed_count = 0

        self._state.update(task_id, status=TaskStatus.RUNNING.value, total_steps=len(steps), completed_steps=0)

        for step in steps:
            if self._state.is_cancelled(task_id):
                step.status = TaskStatus.CANCELLED.value
                progress.append(f"Cancelled before step {step.index + 1} ({step.skill_id}).")
                break

            if any(dep not in completed_ids for dep in step.depends_on):
                step.status = TaskStatus.FAILED.value
                step.error = "Prerequisite step did not complete."
                failed_count += 1
                progress.append(f"Skipped {step.skill_id}: prerequisite incomplete.")
                continue

            decision = self._router.route(request_id, task_id, step)
            if not decision.allowed:
                step.status = TaskStatus.FAILED.value
                step.error = decision.reason
                failed_count += 1
                progress.append(f"Blocked {step.skill_id}: {decision.reason}")
                continue

            if decision.is_native and decision.native_request:
                step.status = (
                    TaskStatus.AWAITING_CONFIRMATION.value
                    if decision.native_request.requires_confirmation
                    else TaskStatus.AWAITING_NATIVE_ACTION.value
                )
                native_requests.append(decision.native_request.to_dict())
                progress.append(f"Dispatched native action '{step.action}' to Android.")
                continue

            # Python-native execution with bounded retry
            handler = decision.skill.local_handler if decision.skill else None
            if handler is None:
                step.status = TaskStatus.FAILED.value
                step.error = f"No handler attached for '{step.skill_id}'."
                failed_count += 1
                continue

            last_err = ""
            success = False
            result_data: Dict[str, Any] = {}
            while True:
                step.attempts += 1
                try:
                    raw = handler(step.parameters)
                    ok, val_err = self._validator.validate_step_result(raw)
                    if ok:
                        success = True
                        result_data = raw
                        break
                    last_err = val_err
                except Exception as exc:
                    last_err = str(exc)

                retry, delay_ms = self._recovery.should_retry(last_err, step.attempts)
                if not retry:
                    break
                time.sleep(min(delay_ms, 500) / 1000.0)

            if success:
                step.status = TaskStatus.COMPLETED.value
                step.result = result_data
                completed_ids.add(step.step_id)
                local_outputs.append({"action": step.action, "ok": True, "data": result_data})
                progress.append(f"Completed '{step.skill_id}' locally in Python.")
                self._state.update(task_id, completed_steps=len(completed_ids))
            else:
                step.status = TaskStatus.FAILED.value
                step.error = last_err
                failed_count += 1
                local_outputs.append({"action": step.action, "ok": False, "error": last_err})
                progress.append(f"Step '{step.skill_id}' failed: {last_err}")

        if self._state.is_cancelled(task_id):
            final_status = TaskStatus.CANCELLED.value
        elif native_requests:
            has_confirm = any(r.get("requires_confirmation") for r in native_requests)
            final_status = (
                TaskStatus.AWAITING_CONFIRMATION.value
                if has_confirm
                else TaskStatus.AWAITING_NATIVE_ACTION.value
            )
        elif failed_count == 0 and steps:
            final_status = TaskStatus.COMPLETED.value
        elif failed_count > 0 and completed_ids:
            final_status = TaskStatus.PARTIAL.value
        elif failed_count > 0:
            final_status = TaskStatus.FAILED.value
        else:
            final_status = TaskStatus.COMPLETED.value

        self._state.update(task_id, status=final_status)
        return {
            "status": final_status,
            "native_actions": native_requests,
            "local_outputs": local_outputs,
            "progress": progress,
            "steps": [s.to_dict() for s in steps],
        }
