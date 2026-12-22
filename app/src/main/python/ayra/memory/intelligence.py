"""Memory extraction, category classification, sensitivity guard, and duplicate detection."""

from __future__ import annotations

import re
import time
import uuid
from typing import List, Optional, Tuple

from ayra.contracts import MemoryCategory, MemoryRecord
from ayra.utils.text_utils import (
    contains_sensitive_secret,
    extract_keywords,
    jaccard_similarity,
    normalize_text,
    tokenize,
)

_EXTRACTION_RULES: List[Tuple[re.Pattern, str, float]] = [
    (re.compile(r"(?i)\b(?:remember that|yaad rakh(?:na|lo)|always call me|from now on|note that|don't forget)\b(.+)"), MemoryCategory.INSTRUCTIONS.value, 0.92),
    (re.compile(r"(?i)\b(?:my name is|mera naam|i am called)\s+([a-zA-Z0-9\s]{2,40})"), MemoryCategory.IMPORTANT_FACTS.value, 0.90),
    (re.compile(r"(?i)\b(?:i prefer|i like|i love|i dislike|i hate|my favorite|mujhe pasand)\b(.+)"), MemoryCategory.PREFERENCES.value, 0.80),
    (re.compile(r"(?i)\b(?:i am working on|i'm building|my project|working on project|main bana raha|mera project)\b(.+)"), MemoryCategory.PROJECTS.value, 0.84),
    (re.compile(r"(?i)\b(?:we decided|i decided|final decision|decided to|maine decide kiya)\b(.+)"), MemoryCategory.DECISIONS.value, 0.82),
    (re.compile(r"(?i)\b(?:every day i|every morning|remind me regularly|my routine|daily task|har roz)\b(.+)"), MemoryCategory.TASKS.value, 0.78),
]


class MemoryIntelligence:
    def __init__(self, duplicate_threshold: float = 0.72) -> None:
        self._duplicate_threshold = duplicate_threshold

    def extract_candidates(
        self,
        user_text: str,
        existing_memories: Optional[List[MemoryRecord]] = None,
        auto_extract_enabled: bool = True,
    ) -> List[MemoryRecord]:
        if not auto_extract_enabled:
            return []

        cleaned = normalize_text(user_text)
        if len(cleaned) < 8 or len(cleaned) > 500:
            return []

        if contains_sensitive_secret(cleaned):
            return []
        if cleaned.endswith("?") and "remember" not in cleaned.lower():
            return []

        candidates: List[MemoryRecord] = []
        seen_contents: List[str] = []

        for pattern, category, importance in _EXTRACTION_RULES:
            match = pattern.search(cleaned)
            if not match:
                continue
            snippet = cleaned
            if category == MemoryCategory.IMPORTANT_FACTS.value and "naam" in cleaned.lower():
                snippet = f"User identity statement: {cleaned}"
            elif category == MemoryCategory.INSTRUCTIONS.value:
                inner = normalize_text(match.group(1)).strip(" .,:;-")
                if len(inner) >= 4:
                    snippet = inner

            if len(snippet) < 6:
                continue

            if any(self.is_duplicate(snippet, prev) for prev in seen_contents):
                continue

            if existing_memories and any(self.is_duplicate(snippet, m.content) for m in existing_memories):
                continue

            seen_contents.append(snippet)
            candidates.append(
                MemoryRecord(
                    id=uuid.uuid4().hex,
                    category=category,
                    content=snippet,
                    keywords=extract_keywords(snippet),
                    importance=importance,
                    created_at=int(time.time() * 1000),
                    last_accessed_at=int(time.time() * 1000),
                    access_count=0,
                    source="auto_extraction",
                )
            )

        return candidates

    def is_duplicate(self, text_a: str, text_b: str) -> bool:
        a = normalize_text(text_a).lower()
        b = normalize_text(text_b).lower()
        if not a or not b:
            return False
        if a == b:
            return True
        ta, tb = tokenize(a), tokenize(b)
        if not ta or not tb:
            return False
        return jaccard_similarity(ta, tb) >= self._duplicate_threshold
