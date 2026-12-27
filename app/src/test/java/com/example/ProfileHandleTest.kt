package com.example

import com.example.data.remote.isValidHandleKey
import com.example.data.remote.normalizeHandleKey
import com.example.data.remote.profileHandleUpdateKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileHandleTest {

    @Test
    fun `profile handle change detects a new normalized handle`() {
        assertEquals("new_handle", profileHandleUpdateKey(" @New_Handle ", "@old_handle"))
        assertEquals("new_handle", profileHandleUpdateKey("new_handle", "@old_handle"))
    }

    @Test
    fun `profile handle change ignores equivalent or blank input`() {
        assertNull(profileHandleUpdateKey("@OLD", "@old"))
        assertNull(profileHandleUpdateKey("old", "@old"))
        assertNull(profileHandleUpdateKey(" @ ", "@old"))
        assertNull(profileHandleUpdateKey("", "@old"))
    }

    @Test
    fun `normalized handle validation enforces documented characters and length`() {
        assertEquals("a.b-c_d", normalizeHandleKey("@A.B-C_D"))
        assertTrue(isValidHandleKey("ab"))
        assertTrue(isValidHandleKey("a".repeat(32)))
        assertFalse(isValidHandleKey("a"))
        assertFalse(isValidHandleKey("a".repeat(33)))
        assertFalse(isValidHandleKey("has space"))
    }
}
