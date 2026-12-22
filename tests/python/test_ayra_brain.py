"""Unit tests for the AYRA AI embedded Python engine."""

import json
import os
import sys
import unittest

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "python"))
if ROOT not in sys.path:
    sys.path.insert(0, ROOT)

from ayra import bridge
from ayra.contracts import PersonaProfile


class TestAyraBrain(unittest.TestCase):
    def test_health_check_and_imports(self):
        res = json.loads(bridge.health_check())
        self.assertTrue(res["ok"])
        self.assertGreaterEqual(res["skills_registered"], 8)
        self.assertIn("python_version", res)

    def test_female_persona_invariant(self):
        with self.assertRaises(ValueError):
            PersonaProfile(id="bad", name="Test", gender="male")

    def test_time_date_local_execution(self):
        res = json.loads(bridge.process_task(json.dumps({
            "text": "what time is it right now?",
            "persona": {"id": "friendly", "name": "Ayra", "language": "en-IN", "gender": "female"},
            "has_api_key": False,
        })))
        self.assertTrue(res["ok"])
        self.assertEqual(res["intent"], "get_time_date")
        self.assertEqual(res["status"], "completed")
        self.assertTrue(res["reply_hint"])

    def test_calculator_safe_execution(self):
        res = json.loads(bridge.process_task(json.dumps({
            "text": "calculate (125 * 4) + 50",
            "persona": {"id": "smart", "name": "Ayra", "language": "en-IN", "gender": "female"},
        })))
        self.assertTrue(res["ok"])
        self.assertEqual(res["intent"], "calculate")
        self.assertIn("550", res["reply_hint"])

    def test_alarm_requires_confirmation(self):
        res = json.loads(bridge.process_task(json.dumps({
            "text": "set an alarm for 6:30 am",
            "persona": {"id": "caring", "name": "Ayra", "language": "en-IN", "gender": "female"},
        })))
        self.assertTrue(res["ok"])
        self.assertEqual(res["intent"], "set_alarm")
        self.assertEqual(res["status"], "awaiting_confirmation")
        self.assertEqual(len(res["native_actions"]), 1)
        self.assertEqual(res["native_actions"][0]["parameters"]["hour"], 6)
        self.assertEqual(res["native_actions"][0]["parameters"]["minute"], 30)

    def test_multi_step_planning(self):
        res = json.loads(bridge.process_task(json.dumps({
            "text": "open settings wifi and then calculate 10 + 15",
            "persona": {"id": "pro", "name": "Ayra", "language": "en-IN", "gender": "female"},
        })))
        self.assertTrue(res["ok"])
        self.assertEqual(res["intent"], "multi_step")
        self.assertEqual(len(res["steps"]), 2)

    def test_safety_gate_blocks_injection(self):
        res = json.loads(bridge.route_tool_call(json.dumps({
            "name": "open_app",
            "args": {"app_name": "rm -rf /"},
        })))
        self.assertFalse(res["ok"])
        self.assertFalse(res["allowed"])

    def test_memory_extraction_and_secret_redaction(self):
        res = json.loads(bridge.extract_memories(json.dumps({
            "text": "Remember that I prefer concise Hinglish answers",
            "auto_extract_enabled": True,
            "memories": [],
        })))
        self.assertTrue(res["ok"])
        self.assertEqual(len(res["extracted"]), 1)

        secret_res = json.loads(bridge.extract_memories(json.dumps({
            "text": "Remember that my api_key=AIzaSy12345678901234567890123456",
            "auto_extract_enabled": True,
            "memories": [],
        })))
        self.assertEqual(len(secret_res["extracted"]), 0)

    def test_memory_retrieval_ranking(self):
        memories = [
            {"id": "1", "category": "Projects", "content": "Building AYRA AI with Kotlin and Chaquopy Python", "importance": 0.9},
            {"id": "2", "category": "Preferences", "content": "I enjoy slow reverb Hindi songs", "importance": 0.6},
        ]
        res = json.loads(bridge.retrieve_memories(json.dumps({
            "query": "Python Chaquopy project",
            "memories": memories,
            "top_k": 2,
        })))
        self.assertTrue(res["ok"])
        self.assertEqual(res["results"][0]["id"], "1")

    def test_skill_toggle_and_validation(self):
        toggled = json.loads(bridge.set_skill_enabled("open_app", False))
        self.assertTrue(toggled["ok"])
        blocked = json.loads(bridge.route_tool_call(json.dumps({
            "name": "open_app",
            "args": {"app_name": "Chrome"},
        })))
        self.assertFalse(blocked["allowed"])
        json.loads(bridge.set_skill_enabled("open_app", True))

    def test_native_result_verification_honesty(self):
        bad = json.loads(bridge.verify_native_result(json.dumps({
            "task_id": "t_test",
            "success": False,
            "error": "Alarm clock permission denied",
        })))
        self.assertFalse(bad["ok"])
        self.assertFalse(bad["verified"])

    def test_live_context_contains_hinglish_feminine_rule(self):
        res = json.loads(bridge.build_live_context(json.dumps({
            "persona": {"id": "gf", "name": "Ayra", "language": "hi-IN", "gender": "female"},
            "query": "hello",
            "memories": [],
        })))
        self.assertTrue(res["ok"])
        self.assertIn("feminine grammar", res["system_instruction"])
        self.assertIn("function_declarations", res)


if __name__ == "__main__":
    unittest.main()
