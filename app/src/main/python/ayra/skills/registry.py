"""Extensible skill registry with metadata, schema validation, and enable/disable controls."""

from __future__ import annotations

import threading
from dataclasses import dataclass, field, asdict
from typing import Any, Callable, Dict, List, Optional, Tuple

from ayra.contracts import RiskLevel


@dataclass
class SkillDefinition:
    skill_id: str
    name: str
    description: str
    action: str
    required_inputs: List[str] = field(default_factory=list)
    optional_inputs: List[str] = field(default_factory=list)
    outputs: List[str] = field(default_factory=list)
    required_permissions: List[str] = field(default_factory=list)
    risk_level: str = RiskLevel.LOW.value
    requires_confirmation: bool = False
    is_native: bool = True
    enabled: bool = True
    category: str = "device"
    local_handler: Optional[Callable[[Dict[str, Any]], Dict[str, Any]]] = field(
        default=None, repr=False, compare=False
    )

    def to_public_dict(self) -> Dict[str, Any]:
        data = asdict(self)
        data.pop("local_handler", None)
        return data


class SkillRegistry:
    def __init__(self) -> None:
        self._lock = threading.RLock()
        self._skills: Dict[str, SkillDefinition] = {}

    def register(self, skill: SkillDefinition) -> None:
        with self._lock:
            self._skills[skill.skill_id] = skill

    def get(self, skill_id: str) -> Optional[SkillDefinition]:
        with self._lock:
            return self._skills.get(skill_id)

    def set_enabled(self, skill_id: str, enabled: bool) -> bool:
        with self._lock:
            skill = self._skills.get(skill_id)
            if not skill:
                return False
            skill.enabled = bool(enabled)
            return True

    def sync_enabled_states(self, enabled_map: Dict[str, bool]) -> None:
        with self._lock:
            for sid, state in enabled_map.items():
                if sid in self._skills:
                    self._skills[sid].enabled = bool(state)

    def list_skills(self, enabled_only: bool = False) -> List[Dict[str, Any]]:
        with self._lock:
            skills = self._skills.values()
            if enabled_only:
                skills = [s for s in skills if s.enabled]
            return [s.to_public_dict() for s in skills]

    def validate_params(self, skill_id: str, params: Dict[str, Any]) -> Tuple[bool, str]:
        skill = self.get(skill_id)
        if not skill:
            return False, f"Unknown skill: {skill_id}"
        if not skill.enabled:
            return False, f"Skill '{skill.name}' is currently disabled."
        missing = [k for k in skill.required_inputs if k not in params or params[k] in (None, "")]
        if missing:
            return False, f"Missing required input(s) for {skill.name}: {', '.join(missing)}"
        return True, ""

    def to_gemini_function_declarations(self) -> List[Dict[str, Any]]:
        """Generate official Gemini functionDeclarations schema for enabled native/local skills."""
        declarations: List[Dict[str, Any]] = []
        with self._lock:
            for skill in self._skills.values():
                if not skill.enabled:
                    continue
                properties = {}
                for inp in skill.required_inputs + skill.optional_inputs:
                    properties[inp] = {
                        "type": "STRING",
                        "description": f"Parameter '{inp}' for {skill.name}",
                    }
                decl: Dict[str, Any] = {
                    "name": skill.skill_id,
                    "description": skill.description,
                }
                if properties:
                    decl["parameters"] = {
                        "type": "OBJECT",
                        "properties": properties,
                        "required": list(skill.required_inputs),
                    }
                declarations.append(decl)
        return declarations
