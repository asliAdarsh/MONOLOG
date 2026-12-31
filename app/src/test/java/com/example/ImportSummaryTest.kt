package com.example

import com.example.data.model.ByokProvider
import com.example.data.model.ImportPreview
import com.example.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportSummaryTest {

    @Test
    fun `import preview summary separates total already in library and unmatched`() {
        val preview = ImportPreview(
            sourceName = "Letterboxd",
            candidates = emptyList(),
            matchedCount = 7,
            unmatchedCount = 3,
            conflictCount = 2,
        )
        assertEquals(10, preview.totalFound)
        assertEquals(2, preview.alreadyInLibraryCount)
    }

    @Test
    fun `built-in provider is no longer the default or parsed option`() {
        assertEquals(ByokProvider.OPENAI, UserPreferences().byokProvider)
        assertEquals(ByokProvider.OPENAI, ByokProvider.fromName("BUILT_IN"))
        assertEquals(ByokProvider.ANTHROPIC, ByokProvider.fromName("ANTHROPIC"))
    }
}
