"""Top-level AYRA AI Brain assembling all Python subsystems."""

from __future__ import annotations

import platform
import sys
import threading
import time
from typing import Any, Dict, List

from ayra import __version__
from ayra.agent.state_manager import AgentStateManager
from ayra.brain.intent_engine import IntentEngine
from ayra.brain.reasoning_coordinator import ReasoningCoordinator
from ayra.context.context_manager import ContextManager
from ayra.contracts import MemoryRecord, PersonaProfile
from ayra.execution.error_recovery import ErrorRecovery
from ayra.execution.execution_manager import ExecutionManager
from ayra.execution.result_validator import ResultValidator
from ayra.memory.intelligence import MemoryIntelligence
from ayra.memory.retriever import MemoryRetriever
from ayra.orchestration.orchestrator import AgentOrchestrator
from ayra.planner.task_planner import TaskPlanner
from ayra.skills.builtin_skills import register_builtin_skills
from ayra.skills.registry import SkillRegistry
from ayra.tools.router import ToolRouter


class AyraBrain:
    def __init__(self) -> None:
        self.started_at_ms = int(time.time() * 1000)
        self.state_manager = AgentStateManager()
        self.skill_registry = SkillRegistry()
        register_builtin_skills(self.skill_registry)

        self.intent_engine = IntentEngine()
        self.reasoning = ReasoningCoordinator()
        self.context_manager = ContextManager()
        self.memory_intel = MemoryIntelligence()
        self.memory_retriever = MemoryRetriever()
        self.router = ToolRouter(self.skill_registry)
        self.validator = ResultValidator()
        self.recovery = ErrorRecovery()
        self.planner = TaskPlanner(self.intent_engine, self.skill_registry)
        self.execution_manager = ExecutionManager(
            router=self.router,
            validator=self.validator,
            recovery=self.recovery,
            state_manager=self.state_manager,
        )
        self.orchestrator = AgentOrchestrator(
            intent_engine=self.intent_engine,
            reasoning=self.reasoning,
            planner=self.planner,
            executor=self.execution_manager,
            validator=self.validator,
            memory_intel=self.memory_intel,
            memory_retriever=self.memory_retriever,
            context_manager=self.context_manager,
            skill_registry=self.skill_registry,
            state_manager=self.state_manager,
        )

    def health(self) -> Dict[str, Any]:
        return {
            "ok": True,
            "engine": "AYRA Python Brain",
            "version": __version__,
            "python_version": sys.version.split()[0],
            "platform": platform.platform(),
            "started_at_ms": self.started_at_ms,
            "skills_registered": len(self.skill_registry.list_skills()),
            "skills_enabled": len(self.skill_registry.list_skills(enabled_only=True)),
            "state": self.state_manager.snapshot(),
        }

    def handle_task(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        return self.orchestrator.process_turn(payload).to_dict()

    def build_live_context(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        persona = PersonaProfile.from_dict(payload.get("persona"))
        memories = [MemoryRecord.from_dict(m) for m in payload.get("memories", []) if isinstance(m, dict)]
        query = str(payload.get("query") or "")
        enabled_map = payload.get("enabled_skills")
        if isinstance(enabled_map, dict):
            self.skill_registry.sync_enabled_states(enabled_map)
        relevant = self.memory_retriever.rank(query, memories, top_k=6)
        enabled_names = [s["skill_id"] for s in self.skill_registry.list_skills(enabled_only=True)]
        return {
            "ok": True,
            "system_instruction": self.context_manager.build_system_instruction(persona, relevant, enabled_names),
            "relevant_memories": [m.to_dict() for m in relevant],
            "function_declarations": self.skill_registry.to_gemini_function_declarations(),
        }

    def extract_memories(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        text = str(payload.get("text") or "")
        enabled = bool(payload.get("auto_extract_enabled", True))
        existing = [MemoryRecord.from_dict(m) for m in payload.get("memories", []) if isinstance(m, dict)]
        items = self.memory_intel.extract_candidates(text, existing_memories=existing, auto_extract_enabled=enabled)
        return {"ok": True, "extracted": [m.to_dict() for m in items]}

    def retrieve_memories(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        query = str(payload.get("query") or "")
        top_k = int(payload.get("top_k", 8))
        category = payload.get("category")
        existing = [MemoryRecord.from_dict(m) for m in payload.get("memories", []) if isinstance(m, dict)]
        ranked = self.memory_retriever.rank(query, existing, top_k=top_k, category_filter=category)
        return {"ok": True, "results": [m.to_dict() for m in ranked]}

    def route_tool_call(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        """Validate & route a Gemini Live toolCall through AYRA's Python safety gate."""
        from ayra.contracts import PlanStep
        import uuid

        request_id = str(payload.get("request_id") or uuid.uuid4().hex)
        task_id = str(payload.get("task_id") or f"tool_{uuid.uuid4().hex[:8]}")
        skill_id = str(payload.get("name") or "")
        args = payload.get("args") if isinstance(payload.get("args"), dict) else {}
        skill = self.skill_registry.get(skill_id)
        if not skill:
            return {"ok": False, "allowed": False, "error": f"Unknown tool/skill: {skill_id}"}

        step = PlanStep(
            step_id=f"tc_{uuid.uuid4().hex[:6]}",
            index=0,
            skill_id=skill_id,
            action=skill.action,
            parameters=args,
            requires_confirmation=skill.requires_confirmation,
            risk_level=skill.risk_level,
            description=skill.description,
        )
        decision = self.router.route(request_id, task_id, step)
        if not decision.allowed:
            return {"ok": False, "allowed": False, "error": decision.reason}
        if not decision.is_native and skill.local_handler:
            raw = skill.local_handler(args)
            ok, err = self.validator.validate_step_result(raw)
            return {"ok": ok, "allowed": True, "is_native": False, "result": raw, "error": err or None}
        return {
            "ok": True,
            "allowed": True,
            "is_native": True,
            "native_action": decision.native_request.to_dict() if decision.native_request else None,
        }


_brain_lock = threading.Lock()
_brain_instance: AyraBrain | None = None


def get_brain() -> AyraBrain:
    global _brain_instance
    if _brain_instance is None:
        with _brain_lock:
            if _brain_instance is None:
                _brain_instance = AyraBrain()
    return _brain_instance
