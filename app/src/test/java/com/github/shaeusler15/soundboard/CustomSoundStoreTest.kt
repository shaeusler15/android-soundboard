package com.github.shaeusler15.soundboard

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomSoundStoreTest {
    @Test
    fun encodeDecodeRoundTrip() {
        val sounds = listOf(
            CustomSound("id-1", "Mein Sound 🎉", "🎤", "id-1.m4a"),
            CustomSound("id-2", "Name.mit.Punkten", "⭐", "id-2.mp3")
        )
        assertEquals(sounds, CustomSoundStore.decode(CustomSoundStore.encode(sounds)))
    }

    @Test
    fun decodeIgnoresBrokenLines() {
        assertEquals(emptyList<CustomSound>(), CustomSoundStore.decode("kaputt\n\n"))
    }
}
