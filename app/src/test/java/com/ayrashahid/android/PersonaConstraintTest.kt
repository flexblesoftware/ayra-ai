package com.ayrashahid.android

import com.ayrashahid.android.domain.model.BuiltInPersonas
import com.ayrashahid.android.domain.model.PersonaConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonaConstraintTest {

    @Test
    fun allBuiltInPersonasAreFemaleOnly() {
        assertTrue(BuiltInPersonas.all.size >= 8)
        assertTrue(BuiltInPersonas.all.all { it.gender == "female" })
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonFemalePersonaRejected() {
        PersonaConfig(
            id = "invalid",
            name = "Invalid",
            description = "Should fail invariant",
            traits = listOf("test"),
            behaviorInstructions = "test",
            speakingStyle = "test",
            gender = "male"
        )
    }

    @Test
    fun girlfriendPersonaDefaultsToHinglishFriendlyLocale() {
        val gf = BuiltInPersonas.all.first { it.id == "girlfriend" }
        assertEquals("hi-IN", gf.language)
    }
}
