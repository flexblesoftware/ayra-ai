"""Thread-safe agent execution state manager and cancellation registry."""

from __future__ import annotations

import threading
import time
from dataclasses import dataclass, field
from typing import Dict, List, Optional

from ayra.contracts import TaskStatus


@dataclass
class TaskState:
    task_id: str
    status: str = TaskStatus.PENDING.value
    intent: str = "unknown"
    started_at: int = field(default_factory=lambda: int(time.time() * 1000))
    updated_at: int = field(default_factory=lambda: int(time.time() * 1000))
    cancelled: bool = False
    progress: List[str] = field(default_factory=list)
    completed_steps: int = 0
    total_steps: int = 0
    last_error: Optional[str] = None

    def to_dict(self) -> dict:
        return {
            "task_id": self.task_id,
            "status": self.status,
            "intent": self.intent,
            "started_at": self.started_at,
            "updated_at": self.updated_at,
            "cancelled": self.cancelled,
            "progress": list(self.progress[-20:]),
            "completed_steps": self.completed_steps,
            "total_steps": self.total_steps,
            "last_error": self.last_error,
        }


class AgentStateManager:
    def __init__(self, max_history: int = 64) -> None:
        self._lock = threading.RLock()
        self._tasks: Dict[str, TaskState] = {}
        self._order: List[str] = []
        self._max_history = max_history

    def start_task(self, task_id: str, intent: str = "unknown") -> TaskState:
        with self._lock:
            state = TaskState(task_id=task_id, status=TaskStatus.PLANNING.value, intent=intent)
            self._tasks[task_id] = state
            self._order.append(task_id)
            while len(self._order) > self._max_history:
                old = self._order.pop(0)
                self._tasks.pop(old, None)
            return state

    def update(
        self,
        task_id: str,
        status: Optional[str] = None,
        progress_msg: Optional[str] = None,
        completed_steps: Optional[int] = None,
        total_steps: Optional[int] = None,
        error: Optional[str] = None,
    ) -> Optional[TaskState]:
        with self._lock:
            state = self._tasks.get(task_id)
            if not state:
                return None
            if state.cancelled and status != TaskStatus.CANCELLED.value:
                return state
            if status is not None:
                state.status = status
            if progress_msg:
                state.progress.append(progress_msg)
            if completed_steps is not None:
                state.completed_steps = completed_steps
            if total_steps is not None:
                state.total_steps = total_steps
            if error is not None:
                state.last_error = error
            state.updated_at = int(time.time() * 1000)
            return state

    def cancel(self, task_id: str) -> bool:
        with self._lock:
            state = self._tasks.get(task_id)
            if not state:
                return False
            state.cancelled = True
            state.status = TaskStatus.CANCELLED.value
            state.progress.append("Task cancelled by user.")
            state.updated_at = int(time.time() * 1000)
            return True

    def is_cancelled(self, task_id: str) -> bool:
        with self._lock:
            state = self._tasks.get(task_id)
            return bool(state and state.cancelled)

    def get(self, task_id: str) -> Optional[dict]:
        with self._lock:
            state = self._tasks.get(task_id)
            return state.to_dict() if state else None

    def snapshot(self) -> dict:
        with self._lock:
            active = [
                t.to_dict()
                for t in self._tasks.values()
                if t.status in {
                    TaskStatus.PENDING.value,
                    TaskStatus.PLANNING.value,
                    TaskStatus.RUNNING.value,
                    TaskStatus.AWAITING_NATIVE_ACTION.value,
                    TaskStatus.AWAITING_CONFIRMATION.value,
                    TaskStatus.VERIFYING.value,
                }
            ]
            return {
                "tracked_tasks": len(self._tasks),
                "active_count": len(active),
                "active_tasks": active,
            }
