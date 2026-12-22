"""Rule-based + pattern-scored intent processor supporting English, Hindi, and Hinglish."""

from __future__ import annotations

import re
from dataclasses import dataclass, field
from typing import Any, Dict, List

from ayra.contracts import IntentType
from ayra.utils.text_utils import normalize_text


@dataclass
class IntentResult:
    intent: IntentType
    confidence: float
    parameters: Dict[str, Any] = field(default_factory=dict)
    sub_clauses: List[str] = field(default_factory=list)


class IntentEngine:
    _MULTI_SPLIT = re.compile(r"\s+(?:and then|then|aur phir|uske baad|and also)\s+", re.IGNORECASE)

    def detect(self, text: str) -> IntentResult:
        cleaned = normalize_text(text)
        if not cleaned:
            return IntentResult(IntentType.UNKNOWN, 0.0)

        parts = [p.strip() for p in self._MULTI_SPLIT.split(cleaned) if p.strip()]
        if len(parts) > 1:
            return IntentResult(
                intent=IntentType.MULTI_STEP,
                confidence=0.84,
                sub_clauses=parts,
            )

        return self._detect_single(cleaned)

    def _detect_single(self, text: str) -> IntentResult:
        low = text.lower()

        if re.search(r"\b(remember that|save memory|yaad rakhna|yaad rakh lo)\b", low):
            cleaned_fact = re.sub(
                r"(?i)^(please\s+|ayra\s+)?(remember that|save memory|yaad rakhna|yaad rakh lo)\s*[:,\-]?\s*",
                "",
                text,
            ).strip()
            return IntentResult(
                IntentType.MEMORY_SAVE,
                0.93,
                {"operation": "save", "content": cleaned_fact or text},
            )

        if re.search(r"\b(what do you remember|search memory|recall|mere baare mein kya yaad)\b", low):
            query = re.sub(r"(?i).*(remember about|search memory for|recall|yaad hai)\s*", "", text).strip()
            return IntentResult(
                IntentType.MEMORY_SEARCH,
                0.88,
                {"operation": "search", "query": query},
            )

        alarm_match = re.search(
            r"(?i)\b(?:set (?:an )?alarm|alarm laga(?:o|do)?)\b.*?(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.|baje)?",
            text,
        )
        if alarm_match:
            hour = int(alarm_match.group(1))
            minute = int(alarm_match.group(2) or 0)
            meridiem = (alarm_match.group(3) or "").replace(".", "").lower()
            if meridiem == "pm" and hour < 12:
                hour += 12
            elif meridiem == "am" and hour == 12:
                hour = 0
            label_match = re.search(r"(?i)(?:for|called|named|label)\s+([a-zA-Z0-9\s]+)$", text)
            label = label_match.group(1).strip() if label_match else "AYRA Alarm"
            return IntentResult(
                IntentType.SET_ALARM,
                0.92,
                {"hour": hour % 24, "minute": min(59, max(0, minute)), "label": label},
            )

        rem_match = re.search(r"(?i)\b(?:remind me to|create (?:a )?reminder|set (?:a )?timer|yaad dila(?:na|do))\b\s*(.*)", text)
        if rem_match:
            body = rem_match.group(1).strip() or "Reminder from AYRA"
            mins_match = re.search(r"(?i)(\d+)\s*(?:minute|min|minutes)", text)
            params: Dict[str, Any] = {"title": body}
            if mins_match:
                params["minutes_from_now"] = int(mins_match.group(1))
            return IntentResult(IntentType.CREATE_REMINDER, 0.87, params)

        settings_match = re.search(r"(?i)\b(?:open|go to|kholo)\s+(wifi|wi-fi|bluetooth|sound|volume|display|brightness|battery|apps|accessibility|notifications?|settings?)\b", text)
        if settings_match:
            target = settings_match.group(1).lower().replace("-", "")
            if "setting" in target:
                for k in ["wifi", "bluetooth", "sound", "display", "battery", "apps", "notification", "accessibility"]:
                    if k in low:
                        target = k
                        break
            return IntentResult(IntentType.OPEN_SETTINGS, 0.90, {"target": target})

        app_match = re.search(r"(?i)\b(?:open|launch|start|kholo)\s+([a-zA-Z0-9][a-zA-Z0-9 ._\-]{1,40})", text)
        if app_match and "settings" not in low:
            app_name = app_match.group(1).strip()
            app_name = re.sub(r"(?i)\s+(app|please|pls|now|karo|kardo)$", "", app_name).strip()
            if app_name.startswith("http"):
                return IntentResult(IntentType.LAUNCH_INTENT, 0.89, {"intent_type": "url", "target": app_name})
            return IntentResult(IntentType.OPEN_APP, 0.89, {"app_name": app_name})

        if re.search(r"(?i)\b(read|check|show|any)\s+(?:my\s+)?notifications?\b|\bnotification(?:s)?\s+(?:padho|batao|dikhao)\b", text):
            return IntentResult(IntentType.READ_NOTIFICATIONS, 0.90, {"limit": 5})

        if re.search(r"(?i)\b(battery|device info|phone info|storage|ram|android version|phone model|device status)\b", text):
            return IntentResult(IntentType.GET_DEVICE_INFO, 0.86, {})

        if re.search(r"(?i)\b(what time|current time|time kya|what day|today's date|aaj ki date|kya time|kitne baje)\b", text):
            return IntentResult(IntentType.GET_TIME_DATE, 0.93, {})

        calc_match = re.search(r"(?i)(?:calculate|compute|what is|solve|kitna hota hai)?\s*(\(?[-+]?\d+(?:\.\d+)?(?:\s*[+\-*/×÷^%]\s*\(?\s*[-+]?\d+(?:\.\d+)?\s*\)?)+\)?)", text)
        if calc_match:
            expr = calc_match.group(1).strip()
            if re.search(r"[+\-*/×÷^%]", expr):
                return IntentResult(IntentType.CALCULATE, 0.91, {"expression": expr})

        url_match = re.search(r"(https?://[^\s]+)", text)
        if url_match:
            return IntentResult(IntentType.LAUNCH_INTENT, 0.84, {"intent_type": "url", "target": url_match.group(1)})

        return IntentResult(IntentType.CONVERSATION, 0.60, {})
