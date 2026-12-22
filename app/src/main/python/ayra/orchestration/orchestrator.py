"""Orchestrator connecting Intent, Memory, Context, Planner, ExecutionManager, and Validator."""

from __future__ import annotations

import uuid
from typing import Any, Dict, List

from ayra.agent.state_manager import AgentStateManager
from ayra.brain.intent_engine import IntentEngine
from ayra.brain.reasoning_coordinator import ReasoningCoordinator
from ayra.context.context_manager import ContextManager
from ayra.contracts import BridgeResponse, IntentType, MemoryRecord, PersonaProfile, TaskStatus
from ayra.execution.execution_manager import ExecutionManager
from ayra.execution.result_validator import ResultValidator
from ayra.memory.intelligence import MemoryIntelligence
from ayra.memory.retriever import MemoryRetriever
from ayra.planner.task_planner import TaskPlanner
from ayra.skills.registry import SkillRegistry


class AgentOrchestrator:
    def __init__(
        self,
        intent_engine: IntentEngine,
        reasoning: ReasoningCoordinator,
        planner: TaskPlanner,
        executor: ExecutionManager,
        validator: ResultValidator,
        memory_intel: MemoryIntelligence,
        memory_retriever: MemoryRetriever,
        context_manager: ContextManager,
        skill_registry: SkillRegistry,
        state_manager: AgentStateManager,
    ) -> None:
        self._intent = intent_engine
        self._reasoning = reasoning
        self._planner = planner
        self._executor = executor
        self._validator = validator
        self._memory_intel = memory_intel
        self._memory_retriever = memory_retriever
        self._context = context_manager
        self._skills = skill_registry
        self._state = state_manager

    def process_turn(self, payload: Dict[str, Any]) -> BridgeResponse:
        request_id = str(payload.get("request_id") or uuid.uuid4().hex)
        task_id = str(payload.get("task_id") or f"task_{uuid.uuid4().hex[:10]}")
        user_text = str(payload.get("text") or "").strip()
        has_api_key = bool(payload.get("has_api_key", False))
        auto_extract = bool(payload.get("auto_extract_memory", True))
        persona = PersonaProfile.from_dict(payload.get("persona"))

        enabled_map = payload.get("enabled_skills")
        if isinstance(enabled_map, dict):
            self._skills.sync_enabled_states(enabled_map)

        memories = [MemoryRecord.from_dict(m) for m in payload.get("memories", []) if isinstance(m, dict)]
        intent_res = self._intent.detect(user_text)
        self._state.start_task(task_id, intent=intent_res.intent.value)
        self._state.update(task_id, progress_msg=f"Detected intent: {intent_res.intent.value} ({intent_res.confidence:.2f})")

        relevant = self._memory_retriever.rank(user_text, memories, top_k=6)
        extracted = self._memory_intel.extract_candidates(
            user_text=user_text,
            existing_memories=memories,
            auto_extract_enabled=auto_extract,
        )

        enabled_skill_names = [s["skill_id"] for s in self._skills.list_skills(enabled_only=True)]
        system_instruction = self._context.build_system_instruction(persona, relevant, enabled_skill_names)
        decision = self._reasoning.decide(intent_res, persona, has_api_key=has_api_key)

        if not decision.use_planner:
            self._state.update(task_id, status=TaskStatus.COMPLETED.value)
            return BridgeResponse(
                ok=True,
                request_id=request_id,
                task_id=task_id,
                status=TaskStatus.COMPLETED.value,
                intent=intent_res.intent.value,
                confidence=intent_res.confidence,
                reply_hint="",
                system_instruction=system_instruction,
                relevant_memories=[m.to_dict() for m in relevant],
                extracted_memories=[m.to_dict() for m in extracted],
                progress=[f"Prepared persona context and {len(relevant)} memory item(s)."],
                requires_llm=True,
                metadata={"strategy": decision.strategy, "function_declarations": self._skills.to_gemini_function_declarations()},
            )

        steps = self._planner.plan(intent_res)
        exec_summary = self._executor.execute_plan(request_id, task_id, steps)
        reply_hint = self._reasoning.format_local_reply(exec_summary["local_outputs"], persona)

        # If memory_store ran natively, surface extracted memories cleanly
        if intent_res.intent == IntentType.MEMORY_SAVE and intent_res.parameters.get("content"):
            save_content = str(intent_res.parameters["content"]).strip()
            if save_content and not any(self._memory_intel.is_duplicate(save_content, m.content) for m in extracted):
                from ayra.contracts import MemoryCategory
                from ayra.utils.text_utils import extract_keywords
                extracted.append(
                    MemoryRecord(
                        id=uuid.uuid4().hex,
                        category=MemoryCategory.INSTRUCTIONS.value,
                        content=save_content,
                        keywords=extract_keywords(save_content),
                        importance=0.95,
                        source="explicit_command",
                    )
                )

        return BridgeResponse(
            ok=exec_summary["status"] != TaskStatus.FAILED.value,
            request_id=request_id,
            task_id=task_id,
            status=exec_summary["status"],
            intent=intent_res.intent.value,
            confidence=intent_res.confidence,
            reply_hint=reply_hint,
            system_instruction=system_instruction,
            steps=exec_summary["steps"],
            native_actions=exec_summary["native_actions"],
            relevant_memories=[m.to_dict() for m in relevant],
            extracted_memories=[m.to_dict() for m in extracted],
            progress=exec_summary["progress"],
            requires_llm=bool(decision.requires_llm or (not reply_hint and not exec_summary["native_actions"])),
            metadata={"strategy": decision.strategy, "function_declarations": self._skills.to_gemini_function_declarations()},
        )

    def verify_native_result(self, payload: Dict[str, Any]) -> Dict[str, Any]:
        task_id = str(payload.get("task_id") or "")
        ok, err = self._validator.validate_native_callback(payload)
        if task_id:
            self._state.update(
                task_id,
                status=TaskStatus.COMPLETED.value if ok else TaskStatus.FAILED.value,
                progress_msg=f"Native verification: {'OK' if ok else err}",
                error=None if ok else err,
            )
        return {
            "ok": ok,
            "task_id": task_id,
            "verified": ok,
            "error": None if ok else err,
            "summary": str(payload.get("message") or ("Completed successfully." if ok else err)),
        }
