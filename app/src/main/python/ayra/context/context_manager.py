"""Context manager: persona instruction compiler (female-only EN/HI/Hinglish) + memory injection."""

from __future__ import annotations

from typing import Dict, List

from ayra.contracts import MemoryRecord, PersonaProfile


class ContextManager:
    def __init__(self, max_history_turns: int = 12) -> None:
        self._max_history_turns = max_history_turns

    def build_system_instruction(
        self,
        persona: PersonaProfile,
        relevant_memories: List[MemoryRecord],
        skill_names: List[str],
    ) -> str:
        length_rule = {
            "short": "Keep responses crisp and concise (1-2 sentences unless asked for detail).",
            "balanced": "Keep responses natural, helpful, and appropriately detailed.",
            "detailed": "Provide thorough, structured explanations when helpful.",
        }.get(persona.response_length.lower(), "Keep responses natural, helpful, and concise.")

        traits_text = ", ".join(persona.traits) if persona.traits else "warm, clear, intelligent"
        lines = [
            f"You are {persona.name}, a female AI personal assistant running inside AYRA AI on Android.",
            "IDENTITY RULES:",
            "- Maintain a female persona at all times. Never adopt a male persona.",
            "- When responding in Hindi or Hinglish, use natural feminine grammar (e.g., 'main karti hoon', 'bata rahi hoon', 'samajh gayi').",
            f"- Personality traits: {traits_text}.",
            f"- Speaking style: {persona.speaking_style}.",
            f"- Emotional tone: {persona.emotional_expressions}.",
            f"- Preferred language context: {persona.language}. Match the user's language (English, Hindi, or Hinglish).",
            f"- Response length: {length_rule}",
        ]
        if persona.behavior_instructions.strip():
            lines.append(f"- Persona directives: {persona.behavior_instructions.strip()}")

        lines.extend([
            "HONESTY & SAFETY RULES:",
            "- Never claim an Android action succeeded until a tool result confirms it.",
            "- Never fabricate API keys, model capabilities, or offline cloud knowledge.",
            "- Protect user privacy: avoid repeating sensitive credentials.",
        ])

        if skill_names:
            lines.append(f"AVAILABLE SKILLS: {', '.join(skill_names)}.")

        if relevant_memories:
            lines.append("LOCAL OFFLINE MEMORY (user-owned, retrieved on device):")
            for mem in relevant_memories[:6]:
                lines.append(f"- [{mem.category}] {mem.content}")

        return "\n".join(lines)

    def trim_history(self, messages: List[Dict[str, str]]) -> List[Dict[str, str]]:
        if not messages:
            return []
        return messages[-self._max_history_turns:]
