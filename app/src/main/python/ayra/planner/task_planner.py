"""Multi-step task planner converting classified intents into executable dependency plans."""

from __future__ import annotations

import uuid
from typing import List

from ayra.brain.intent_engine import IntentEngine, IntentResult
from ayra.contracts import IntentType, PlanStep
from ayra.skills.registry import SkillRegistry

_INTENT_TO_SKILL = {
    IntentType.OPEN_APP: "open_app",
    IntentType.SET_ALARM: "set_alarm",
    IntentType.CREATE_REMINDER: "create_reminder",
    IntentType.OPEN_SETTINGS: "open_settings",
    IntentType.GET_DEVICE_INFO: "device_info",
    IntentType.READ_NOTIFICATIONS: "read_notifications",
    IntentType.GET_TIME_DATE: "device_time_date",
    IntentType.CALCULATE: "safe_calculator",
    IntentType.MEMORY_SAVE: "memory_store",
    IntentType.MEMORY_SEARCH: "memory_store",
    IntentType.LAUNCH_INTENT: "launch_intent",
}


class TaskPlanner:
    def __init__(self, intent_engine: IntentEngine, skill_registry: SkillRegistry) -> None:
        self._intent_engine = intent_engine
        self._skill_registry = skill_registry

    def plan(self, intent_result: IntentResult) -> List[PlanStep]:
        if intent_result.intent == IntentType.MULTI_STEP:
            steps: List[PlanStep] = []
            prev_id: str | None = None
            for idx, clause in enumerate(intent_result.sub_clauses):
                sub = self._intent_engine._detect_single(clause)
                step = self._build_step(sub, index=idx, depends_on=[prev_id] if prev_id else [])
                if step:
                    steps.append(step)
                    prev_id = step.step_id
            return steps

        single = self._build_step(intent_result, index=0, depends_on=[])
        return [single] if single else []

    def _build_step(self, intent_result: IntentResult, index: int, depends_on: List[str]) -> PlanStep | None:
        skill_id = _INTENT_TO_SKILL.get(intent_result.intent)
        if not skill_id:
            return None
        skill = self._skill_registry.get(skill_id)
        if not skill:
            return None
        return PlanStep(
            step_id=f"step_{index + 1}_{uuid.uuid4().hex[:6]}",
            index=index,
            skill_id=skill.skill_id,
            action=skill.action,
            parameters=dict(intent_result.parameters),
            depends_on=depends_on,
            requires_confirmation=skill.requires_confirmation,
            risk_level=skill.risk_level,
            description=f"{skill.name}: {skill.description}",
        )
