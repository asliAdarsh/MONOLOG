package com.example

import com.example.ui.components.SHARE_BASE_URL
import com.example.ui.components.collectionShareUrl
import com.example.ui.components.extractCollectionIdFromDeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CollectionShareLinkTest {

    @Test
    fun `share url uses configured base and round trips collection id`() {
        val url = collectionShareUrl("pl_noir")
        assertEquals("$SHARE_BASE_URL/collections/pl_noir", url)
        assertEquals("pl_noir", extractCollectionIdFromDeepLink(url))
    }

    @Test
    fun `invalid and foreign links are rejected`() {
        assertNull(extractCollectionIdFromDeepLink(null))
        assertNull(extractCollectionIdFromDeepLink(""))
        assertNull(extractCollectionIdFromDeepLink("https://example.com/collections/pl_noir"))
        assertNull(extractCollectionIdFromDeepLink("$SHARE_BASE_URL/somewhere/else"))
    }
}
