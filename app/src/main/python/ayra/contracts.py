"""Typed request, response, skill, memory, and execution contracts for Kotlin <-> Python bridge."""

from __future__ import annotations

from dataclasses import dataclass, field, asdict
from enum import Enum
from typing import Any, Dict, List, Optional
import time
import uuid


class TaskStatus(str, Enum):
    PENDING = "pending"
    PLANNING = "planning"
    RUNNING = "running"
    AWAITING_CONFIRMATION = "awaiting_confirmation"
    AWAITING_NATIVE_ACTION = "awaiting_native_action"
    VERIFYING = "verifying"
    COMPLETED = "completed"
    PARTIAL = "partial"
    FAILED = "failed"
    CANCELLED = "cancelled"


class IntentType(str, Enum):
    OPEN_APP = "open_app"
    SET_ALARM = "set_alarm"
    CREATE_REMINDER = "create_reminder"
    OPEN_SETTINGS = "open_settings"
    GET_DEVICE_INFO = "get_device_info"
    READ_NOTIFICATIONS = "read_notifications"
    GET_TIME_DATE = "get_time_date"
    CALCULATE = "calculate"
    MEMORY_SAVE = "memory_save"
    MEMORY_SEARCH = "memory_search"
    MEMORY_DELETE = "memory_delete"
    WEB_INTENT = "web_intent"
    LAUNCH_INTENT = "launch_intent"
    CONVERSATION = "conversation"
    MULTI_STEP = "multi_step"
    UNKNOWN = "unknown"


class RiskLevel(str, Enum):
    LOW = "low"
    MEDIUM = "medium"
    HIGH = "high"


class MemoryCategory(str, Enum):
    PREFERENCES = "Preferences"
    PROJECTS = "Projects"
    INSTRUCTIONS = "Instructions"
    IMPORTANT_FACTS = "Important Facts"
    DECISIONS = "Decisions"
    TASKS = "Tasks"
    CONVERSATION_CONTEXT = "Conversation Context"


@dataclass
class BridgeError:
    code: str
    message: str
    recoverable: bool = False
    retry_after_ms: int = 0
    details: Dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class MemoryRecord:
    id: str
    category: str
    content: str
    keywords: List[str] = field(default_factory=list)
    importance: float = 0.5
    created_at: int = field(default_factory=lambda: int(time.time() * 1000))
    last_accessed_at: int = field(default_factory=lambda: int(time.time() * 1000))
    access_count: int = 0
    source: str = "extraction"
    score: float = 0.0

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)

    @staticmethod
    def from_dict(data: Dict[str, Any]) -> "MemoryRecord":
        return MemoryRecord(
            id=str(data.get("id") or uuid.uuid4().hex),
            category=str(data.get("category") or MemoryCategory.CONVERSATION_CONTEXT.value),
            content=str(data.get("content") or ""),
            keywords=[str(k) for k in data.get("keywords", []) if str(k).strip()],
            importance=float(data.get("importance", 0.5)),
            created_at=int(data.get("created_at", int(time.time() * 1000))),
            last_accessed_at=int(data.get("last_accessed_at", int(time.time() * 1000))),
            access_count=int(data.get("access_count", 0)),
            source=str(data.get("source") or "extraction"),
            score=float(data.get("score", 0.0)),
        )


@dataclass
class PersonaProfile:
    id: str
    name: str
    description: str = ""
    traits: List[str] = field(default_factory=list)
    behavior_instructions: str = ""
    speaking_style: str = "Warm, concise, natural female voice"
    language: str = "en-IN"
    emotional_expressions: str = "gentle, empathetic"
    response_length: str = "balanced"
    gender: str = "female"  # Enforced female-only invariant

    def __post_init__(self) -> None:
        if self.gender.lower().strip() != "female":
            raise ValueError("AYRA enforces female-only personas.")

    @staticmethod
    def from_dict(data: Optional[Dict[str, Any]]) -> "PersonaProfile":
        if not data:
            return PersonaProfile(
                id="friendly",
                name="Ayra (Friendly)",
                description="Warm, supportive female companion and personal assistant.",
                traits=["warm", "helpful", "expressive", "clear"],
                behavior_instructions="Be supportive, natural, and concise. Use respectful feminine phrasing when speaking Hindi or Hinglish.",
                speaking_style="Friendly and approachable",
                language="en-IN",
                emotional_expressions="warm, encouraging",
                response_length="balanced",
                gender="female",
            )
        return PersonaProfile(
            id=str(data.get("id") or "custom"),
            name=str(data.get("name") or "Ayra"),
            description=str(data.get("description") or ""),
            traits=[str(t) for t in data.get("traits", [])],
            behavior_instructions=str(data.get("behavior_instructions") or ""),
            speaking_style=str(data.get("speaking_style") or "Natural female tone"),
            language=str(data.get("language") or "en-IN"),
            emotional_expressions=str(data.get("emotional_expressions") or "warm"),
            response_length=str(data.get("response_length") or "balanced"),
            gender="female",
        )


@dataclass
class PlanStep:
    step_id: str
    index: int
    skill_id: str
    action: str
    parameters: Dict[str, Any] = field(default_factory=dict)
    depends_on: List[str] = field(default_factory=list)
    requires_confirmation: bool = False
    risk_level: str = RiskLevel.LOW.value
    description: str = ""
    status: str = TaskStatus.PENDING.value
    result: Optional[Dict[str, Any]] = None
    error: Optional[str] = None
    attempts: int = 0

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class SkillActionRequest:
    request_id: str
    task_id: str
    step_id: str
    skill_id: str
    action: str
    parameters: Dict[str, Any]
    required_permissions: List[str]
    requires_confirmation: bool
    confirmation_prompt: str
    risk_level: str

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)


@dataclass
class BridgeResponse:
    ok: bool
    request_id: str
    task_id: str
    status: str
    intent: str = IntentType.CONVERSATION.value
    confidence: float = 0.0
    reply_hint: str = ""
    system_instruction: str = ""
    steps: List[Dict[str, Any]] = field(default_factory=list)
    native_actions: List[Dict[str, Any]] = field(default_factory=list)
    relevant_memories: List[Dict[str, Any]] = field(default_factory=list)
    extracted_memories: List[Dict[str, Any]] = field(default_factory=list)
    progress: List[str] = field(default_factory=list)
    requires_llm: bool = True
    error: Optional[Dict[str, Any]] = None
    metadata: Dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> Dict[str, Any]:
        return asdict(self)
