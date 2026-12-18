package com.github.shaeusler15.soundboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundCatalogTest {
    @Test
    fun catalogHasUniqueIds() {
        val ids = SoundCatalog.sounds.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun everyCategoryHasSounds() {
        Category.entries.forEach { category ->
            assertTrue(SoundCatalog.sounds.any { it.category == category })
        }
    }
}
