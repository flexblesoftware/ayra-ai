package com.ayrashahid.android

import com.ayrashahid.android.domain.model.ModelVerificationStatus
import com.ayrashahid.android.gemini.ModelRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelRegistryTest {

    @Test
    fun requestedIdentifiersStartUnverified() {
        val registry = ModelRegistry()
        val ids = registry.models.value.map { it.id }
        assertTrue(ids.contains("gemini-3.8-live"))
        assertTrue(ids.contains("gemini-4-live"))
        assertTrue(ids.contains("gemini-live-1"))
        assertTrue(ids.contains("gemini-live-duplex-1"))
        assertTrue(registry.models.value.all { it.status == ModelVerificationStatus.UNVERIFIED.name })
    }

    @Test
    fun voiceOptionsDoNotAssumeGenderFromName() {
        val registry = ModelRegistry()
        assertTrue(registry.voiceOptions.isNotEmpty())
        assertTrue(registry.voiceOptions.all { !it.genderVerified })
    }
}
