"""Text normalization, safe math evaluation, tokenization, similarity, and redaction helpers."""

from __future__ import annotations

import ast
import math
import operator
import re
from collections import Counter
from typing import Iterable, List, Set

STOPWORDS: Set[str] = {
    "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
    "to", "of", "in", "on", "at", "for", "with", "by", "from", "as",
    "and", "or", "but", "if", "then", "so", "that", "this", "these", "those",
    "i", "me", "my", "you", "your", "it", "its", "we", "our", "they", "their",
    "do", "does", "did", "can", "could", "will", "would", "shall", "should",
    "have", "has", "had", "please", "pls", "ayra", "hai", "hain", "ho", "ka",
    "ki", "ke", "ko", "se", "me", "mein", "par", "pe", "aur", "ya", "mera",
    "meri", "mere", "tum", "tera", "teri", "aap", "kya", "kar", "karo", "kardo",
}

_SECRET_PATTERNS = [
    re.compile(r"AIza[0-9A-Za-z_\-]{20,}"),
    re.compile(r"(?i)(api[_\- ]?key|password|passwd|secret|token)\s*[:=]\s*\S+"),
    re.compile(r"\b\d{12,16}\b"),
]


def normalize_text(text: str) -> str:
    if not text:
        return ""
    return re.sub(r"\s+", " ", text.strip())


def tokenize(text: str, remove_stopwords: bool = True) -> List[str]:
    lowered = text.lower()
    raw = re.findall(r"[a-z0-9\u0900-\u097f]+", lowered)
    if not remove_stopwords:
        return raw
    return [tok for tok in raw if len(tok) > 1 and tok not in STOPWORDS]


def extract_keywords(text: str, limit: int = 12) -> List[str]:
    tokens = tokenize(text, remove_stopwords=True)
    counts = Counter(tokens)
    return [word for word, _ in counts.most_common(limit)]


def jaccard_similarity(a: Iterable[str], b: Iterable[str]) -> float:
    sa, sb = set(a), set(b)
    if not sa and not sb:
        return 0.0
    inter = len(sa & sb)
    union = len(sa | sb)
    return inter / union if union else 0.0


def cosine_similarity_counts(a: List[str], b: List[str]) -> float:
    if not a or not b:
        return 0.0
    ca, cb = Counter(a), Counter(b)
    common = set(ca.keys()) & set(cb.keys())
    dot = sum(ca[k] * cb[k] for k in common)
    mag_a = math.sqrt(sum(v * v for v in ca.values()))
    mag_b = math.sqrt(sum(v * v for v in cb.values()))
    if mag_a == 0.0 or mag_b == 0.0:
        return 0.0
    return dot / (mag_a * mag_b)


def contains_sensitive_secret(text: str) -> bool:
    return any(p.search(text) for p in _SECRET_PATTERNS)


def redact_secrets(text: str) -> str:
    result = text
    result = re.sub(r"AIza[0-9A-Za-z_\-]{20,}", "[REDACTED_KEY]", result)
    result = re.sub(
        r"(?i)(api[_\- ]?key|password|passwd|secret|token)(\s*[:=]\s*)\S+",
        r"\1\2[REDACTED]",
        result,
    )
    return result


_ALLOWED_BIN_OPS = {
    ast.Add: operator.add,
    ast.Sub: operator.sub,
    ast.Mult: operator.mul,
    ast.Div: operator.truediv,
    ast.FloorDiv: operator.floordiv,
    ast.Mod: operator.mod,
    ast.Pow: operator.pow,
}
_ALLOWED_UNARY_OPS = {
    ast.UAdd: operator.pos,
    ast.USub: operator.neg,
}


def safe_calculate(expression: str) -> float:
    """Safely evaluate simple arithmetic expressions without calling eval()."""
    cleaned = expression.strip().replace("×", "*").replace("÷", "/").replace("^", "**")
    if len(cleaned) > 120 or not re.fullmatch(r"[0-9+\-*/().%\s]+", cleaned):
        raise ValueError("Expression contains unsupported characters.")

    def _eval(node: ast.AST) -> float:
        if isinstance(node, ast.Expression):
            return _eval(node.body)
        if isinstance(node, ast.Constant) and isinstance(node.value, (int, float)):
            return float(node.value)
        if isinstance(node, ast.BinOp) and type(node.op) in _ALLOWED_BIN_OPS:
            left = _eval(node.left)
            right = _eval(node.right)
            if isinstance(node.op, ast.Pow) and abs(right) > 100:
                raise ValueError("Exponent too large.")
            return float(_ALLOWED_BIN_OPS[type(node.op)](left, right))
        if isinstance(node, ast.UnaryOp) and type(node.op) in _ALLOWED_UNARY_OPS:
            return float(_ALLOWED_UNARY_OPS[type(node.op)](_eval(node.operand)))
        raise ValueError("Unsupported arithmetic syntax.")

    parsed = ast.parse(cleaned, mode="eval")
    return _eval(parsed)
