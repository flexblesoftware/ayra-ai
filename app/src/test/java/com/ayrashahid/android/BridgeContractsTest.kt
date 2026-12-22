package com.ayrashahid.android

import com.ayrashahid.android.domain.model.PythonHealthResponse
import com.ayrashahid.android.domain.model.PythonTaskResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BridgeContractsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesPythonHealthPayload() {
        val raw = """{"ok":true,"engine":"AYRA Python Brain","version":"1.0.0","python_version":"3.11.9","skills_registered":10,"skills_enabled":10}"""
        val res = json.decodeFromString<PythonHealthResponse>(raw)
        assertTrue(res.ok)
        assertEquals(10, res.skillsRegistered)
        assertEquals("3.11.9", res.pythonVersion)
    }

    @Test
    fun parsesPythonTaskWithConfirmationAction() {
        val raw = """{"ok":true,"task_id":"task_1","status":"awaiting_confirmation","intent":"set_alarm","confidence":0.92,"native_actions":[{"skill_id":"set_alarm","action":"SET_ALARM","requires_confirmation":true,"confirmation_prompt":"Set alarm?"}]}"""
        val res = json.decodeFromString<PythonTaskResponse>(raw)
        assertEquals("awaiting_confirmation", res.status)
        assertTrue(res.nativeActions.first().requiresConfirmation)
    }
}
