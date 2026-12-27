package com.example

import com.example.data.remote.requiresEmailVerification
import com.example.data.remote.validatePasswordChange
import com.google.firebase.auth.EmailAuthProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthFlowTest {

    @Test
    fun `email accounts require verification only until verified`() {
        val providers = listOf(EmailAuthProvider.PROVIDER_ID)
        assertTrue(requiresEmailVerification(providers, isEmailVerified = false))
        assertFalse(requiresEmailVerification(providers, isEmailVerified = true))
        assertFalse(requiresEmailVerification(listOf("google.com"), isEmailVerified = false))
    }

    @Test
    fun `password change validation rejects incomplete or mismatched input`() {
        assertEquals("Enter your current password.", validatePasswordChange("", "newpass1", "newpass1"))
        assertEquals("New password must be at least 6 characters.", validatePasswordChange("oldpass1", "123", "123"))
        assertEquals(
            "New password must be different from your current password.",
            validatePasswordChange("oldpass1", "oldpass1", "oldpass1"),
        )
        assertEquals("New passwords do not match.", validatePasswordChange("oldpass1", "newpass1", "newpass2"))
        assertNull(validatePasswordChange("oldpass1", "newpass1", "newpass1"))
    }
}
