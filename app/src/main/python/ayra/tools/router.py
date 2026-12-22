"""Tool router enforcing skill registration, enable flags, input schemas, and safety gating."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any, Dict, List

from ayra.contracts import PlanStep, SkillActionRequest
from ayra.skills.registry import SkillDefinition, SkillRegistry

_BLOCKED_PATTERNS = ("rm -rf", "su ", "chmod 777", "drop table", "delete from ")


@dataclass
class RouteDecision:
    allowed: bool
    is_native: bool
    skill: SkillDefinition | None = None
    reason: str = ""
    native_request: SkillActionRequest | None = None


class ToolRouter:
    def __init__(self, registry: SkillRegistry) -> None:
        self._registry = registry

    def route(self, request_id: str, task_id: str, step: PlanStep) -> RouteDecision:
        skill = self._registry.get(step.skill_id)
        if not skill:
            return RouteDecision(allowed=False, is_native=False, reason=f"Skill '{step.skill_id}' is not registered.")

        valid, err = self._registry.validate_params(step.skill_id, step.parameters)
        if not valid:
            return RouteDecision(allowed=False, is_native=skill.is_native, skill=skill, reason=err)

        # Reject shell-injection / dangerous strings in parameters
        for value in step.parameters.values():
            s = str(value).lower()
            if any(bad in s for bad in _BLOCKED_PATTERNS):
                return RouteDecision(
                    allowed=False,
                    is_native=skill.is_native,
                    skill=skill,
                    reason="Blocked unsafe parameter value detected by AYRA safety gate.",
                )

        if not skill.is_native:
            return RouteDecision(allowed=True, is_native=False, skill=skill)

        confirm_msg = self._confirmation_text(skill, step.parameters)
        req = SkillActionRequest(
            request_id=request_id,
            task_id=task_id,
            step_id=step.step_id,
            skill_id=skill.skill_id,
            action=skill.action,
            parameters=step.parameters,
            required_permissions=list(skill.required_permissions),
            requires_confirmation=skill.requires_confirmation,
            confirmation_prompt=confirm_msg,
            risk_level=skill.risk_level,
        )
        return RouteDecision(allowed=True, is_native=True, skill=skill, native_request=req)

    def _confirmation_text(self, skill: SkillDefinition, params: Dict[str, Any]) -> str:
        if skill.skill_id == "set_alarm":
            return f"Set alarm for {params.get('hour')}:{int(params.get('minute', 0)):02d} ({params.get('label', 'Alarm')})?"
        if skill.skill_id == "create_reminder":
            return f"Create reminder: '{params.get('title')}'?"
        if skill.skill_id == "read_notifications":
            return "Allow AYRA to inspect your recent notifications locally?"
        if skill.skill_id == "launch_intent":
            return f"Open {params.get('intent_type', 'intent')}: {params.get('target', '')}?"
        return f"Allow AYRA to run {skill.name}?"
