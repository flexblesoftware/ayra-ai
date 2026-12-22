"""Offline hybrid memory retrieval: keyword overlap, cosine TF similarity, recency decay, importance."""

from __future__ import annotations

import math
import time
from typing import List, Optional

from ayra.contracts import MemoryRecord
from ayra.utils.text_utils import cosine_similarity_counts, jaccard_similarity, tokenize


class MemoryRetriever:
    def __init__(self, half_life_days: float = 30.0) -> None:
        self._half_life_ms = half_life_days * 86400.0 * 1000.0

    def rank(
        self,
        query: str,
        memories: List[MemoryRecord],
        top_k: int = 6,
        min_score: float = 0.14,
        category_filter: Optional[str] = None,
    ) -> List[MemoryRecord]:
        if not memories:
            return []

        now_ms = int(time.time() * 1000)
        q_tokens = tokenize(query, remove_stopwords=True)
        q_lower = query.strip().lower()

        scored: List[MemoryRecord] = []
        for mem in memories:
            if category_filter and mem.category.lower() != category_filter.lower():
                continue

            doc_tokens = tokenize(f"{mem.content} {' '.join(mem.keywords)}", remove_stopwords=True)
            if not q_tokens:
                # If empty query (e.g. listing), rank purely by importance + recency
                recency = self._recency_weight(now_ms, mem.last_accessed_at or mem.created_at)
                mem.score = round(0.6 * max(0.0, min(1.0, mem.importance)) + 0.4 * recency, 4)
                scored.append(mem)
                continue

            cos_sim = cosine_similarity_counts(q_tokens, doc_tokens)
            jac_sim = jaccard_similarity(q_tokens, doc_tokens)
            substring_boost = 0.20 if (q_lower and len(q_lower) >= 3 and q_lower in mem.content.lower()) else 0.0
            recency = self._recency_weight(now_ms, mem.last_accessed_at or mem.created_at)
            importance = max(0.0, min(1.0, mem.importance))
            access_boost = min(0.08, math.log1p(max(0, mem.access_count)) * 0.025)

            relevance = (0.50 * cos_sim) + (0.25 * jac_sim) + substring_boost
            if relevance <= 0.01 and mem.category != "Instructions":
                continue

            total = (0.62 * relevance) + (0.20 * importance) + (0.14 * recency) + access_boost
            if total >= min_score or (mem.category == "Instructions" and importance >= 0.85):
                mem.score = round(min(1.0, total), 4)
                scored.append(mem)

        scored.sort(key=lambda m: (m.score, m.importance, m.created_at), reverse=True)
        return scored[: max(1, top_k)]

    def _recency_weight(self, now_ms: int, timestamp_ms: int) -> float:
        age = max(0, now_ms - timestamp_ms)
        return math.exp(-math.log(2.0) * (age / self._half_life_ms))
