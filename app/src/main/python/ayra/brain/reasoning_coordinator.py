"""Reasoning coordinator deciding local execution vs Gemini LLM response vs hybrid."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Dict, List

from ayra.brain.intent_engine import IntentResult
from ayra.contracts import IntentType, PersonaProfile


@dataclass
class ReasoningDecision:
    requires_llm: bool
    use_planner: bool
    response_hint: str
    strategy: str


class ReasoningCoordinator:
    _TOOL_INTENTS = {
        IntentType.OPEN_APP,
        IntentType.SET_ALARM,
        IntentType.CREATE_REMINDER,
        IntentType.OPEN_SETTINGS,
        IntentType.GET_DEVICE_INFO,
        IntentType.READ_NOTIFICATIONS,
        IntentType.GET_TIME_DATE,
        IntentType.CALCULATE,
        IntentType.MEMORY_SAVE,
        IntentType.MEMORY_SEARCH,
        IntentType.LAUNCH_INTENT,
        IntentType.MULTI_STEP,
    }

    def decide(self, intent: IntentResult, persona: PersonaProfile, has_api_key: bool = True) -> ReasoningDecision:
        if intent.intent in self._TOOL_INTENTS:
            local_only = intent.intent in {IntentType.GET_TIME_DATE, IntentType.CALCULATE, IntentType.MEMORY_SAVE, IntentType.MEMORY_SEARCH}
            return ReasoningDecision(
                requires_llm=(not local_only and has_api_key and intent.confidence < 0.85),
                use_planner=True,
                response_hint=self._tool_hint(intent.intent, persona),
                strategy="hybrid_tool_execution",
            )

        return ReasoningDecision(
            requires_llm=True,
            use_planner=False,
            response_hint="",
            strategy="gemini_conversation",
        )

    def format_local_reply(self, tool_outputs: List[Dict], persona: PersonaProfile) -> str:
        hinglish = "hi" in persona.language.lower()
        lines: List[str] = []
        for out in tool_outputs:
            action = out.get("action", "")
            ok = out.get("ok", False)
            if not ok:
                err = out.get("error") or "Action could not be completed."
                lines.append(f"Main yeh complete nahi kar payi: {err}" if hinglish else f"I couldn't complete that: {err}")
                continue
            data = out.get("data", {})
            if action == "GET_TIME_DATE":
                msg = f"Abhi {data.get('time')} hain, aur aaj {data.get('date')} hai." if hinglish else f"It is {data.get('time')} on {data.get('date')}."
                lines.append(msg)
            elif action == "CALCULATE":
                msg = f"{data.get('expression')} ka result {data.get('result')} hai." if hinglish else f"{data.get('expression')} = {data.get('result')}."
                lines.append(msg)
            elif action == "MEMORY_OPERATION":
                op = data.get("operation", "")
                if op == "save":
                    lines.append("Theek hai, maine yeh locally save kar liya hai." if hinglish else "Got it — I saved that to your offline memory.")
                else:
                    lines.append(data.get("summary", "Memory check complete."))
        return " ".join(lines).strip()

    def _tool_hint(self, intent: IntentType, persona: PersonaProfile) -> str:
        return f"Executing {intent.value} using persona '{persona.name}'."
