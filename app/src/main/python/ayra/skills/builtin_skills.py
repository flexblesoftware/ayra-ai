"""Built-in AYRA skills: Python-native utilities and Android native automation bridges."""

from __future__ import annotations

import datetime
from typing import Any, Dict

from ayra.contracts import RiskLevel
from ayra.skills.registry import SkillDefinition, SkillRegistry
from ayra.utils.text_utils import safe_calculate


def _handle_time_date(_: Dict[str, Any]) -> Dict[str, Any]:
    now = datetime.datetime.now()
    return {
        "ok": True,
        "date": now.strftime("%A, %d %B %Y"),
        "time": now.strftime("%I:%M %p"),
        "iso": now.isoformat(timespec="seconds"),
    }


def _handle_calculate(params: Dict[str, Any]) -> Dict[str, Any]:
    expr = str(params.get("expression", "")).strip()
    if not expr:
        return {"ok": False, "error": "No mathematical expression provided."}
    try:
        value = safe_calculate(expr)
        formatted = str(int(value)) if value.is_integer() else f"{value:.6f}".rstrip("0").rstrip(".")
        return {"ok": True, "expression": expr, "result": formatted, "numeric": value}
    except Exception as exc:
        return {"ok": False, "error": str(exc)}


def register_builtin_skills(registry: SkillRegistry) -> None:
    registry.register(
        SkillDefinition(
            skill_id="device_time_date",
            name="Clock & Calendar Info",
            description="Get current local date, day, and time directly from the device.",
            action="GET_TIME_DATE",
            outputs=["date", "time", "iso"],
            is_native=False,
            category="utility",
            local_handler=_handle_time_date,
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="safe_calculator",
            name="Precision Calculator",
            description="Safely evaluate arithmetic expressions inside Python without eval().",
            action="CALCULATE",
            required_inputs=["expression"],
            outputs=["result", "numeric"],
            is_native=False,
            category="utility",
            local_handler=_handle_calculate,
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="open_app",
            name="Open Installed App",
            description="Launch an installed Android app by display name or package name.",
            action="OPEN_APP",
            required_inputs=["app_name"],
            outputs=["launched", "package_name"],
            risk_level=RiskLevel.LOW.value,
            requires_confirmation=False,
            is_native=True,
            category="automation",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="set_alarm",
            name="Set Alarm",
            description="Set a native Android alarm using AlarmClock intent.",
            action="SET_ALARM",
            required_inputs=["hour", "minute"],
            optional_inputs=["label"],
            outputs=["scheduled"],
            required_permissions=["com.android.alarm.permission.SET_ALARM"],
            risk_level=RiskLevel.MEDIUM.value,
            requires_confirmation=True,
            is_native=True,
            category="automation",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="create_reminder",
            name="Create Reminder / Timer",
            description="Create a calendar event reminder or countdown timer via Android intents.",
            action="CREATE_REMINDER",
            required_inputs=["title"],
            optional_inputs=["minutes_from_now", "time_text"],
            outputs=["created"],
            risk_level=RiskLevel.MEDIUM.value,
            requires_confirmation=True,
            is_native=True,
            category="automation",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="open_settings",
            name="Open System Settings",
            description="Open a supported Android settings page (wifi, bluetooth, sound, display, apps, main).",
            action="OPEN_SETTINGS",
            required_inputs=["target"],
            outputs=["opened"],
            risk_level=RiskLevel.LOW.value,
            requires_confirmation=False,
            is_native=True,
            category="system",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="device_info",
            name="Device Diagnostics",
            description="Read local Android model, OS version, battery level, and memory metrics.",
            action="GET_DEVICE_INFO",
            outputs=["manufacturer", "model", "android_version", "battery_percent", "ram_available_mb"],
            risk_level=RiskLevel.LOW.value,
            requires_confirmation=False,
            is_native=True,
            category="system",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="read_notifications",
            name="Read Notifications",
            description="Read recent notifications only when user explicitly grants Notification Access.",
            action="READ_NOTIFICATIONS",
            optional_inputs=["limit"],
            outputs=["notifications"],
            required_permissions=["android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"],
            risk_level=RiskLevel.HIGH.value,
            requires_confirmation=True,
            is_native=True,
            category="privacy_gated",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="memory_store",
            name="Offline Memory Manager",
            description="Save, search, or remove explicit facts/preferences in local Room memory.",
            action="MEMORY_OPERATION",
            required_inputs=["operation"],
            optional_inputs=["content", "query", "category", "memory_id"],
            outputs=["items", "affected"],
            risk_level=RiskLevel.LOW.value,
            requires_confirmation=False,
            is_native=True,
            category="memory",
        )
    )
    registry.register(
        SkillDefinition(
            skill_id="launch_intent",
            name="Supported System Intent",
            description="Open URLs, dialer, email compose, or camera safely via explicit Android intents.",
            action="LAUNCH_INTENT",
            required_inputs=["intent_type", "target"],
            outputs=["launched"],
            risk_level=RiskLevel.HIGH.value,
            requires_confirmation=True,
            is_native=True,
            category="automation",
        )
    )
