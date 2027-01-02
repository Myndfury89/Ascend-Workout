package com.ascend.core.common

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class PrivacyPolicyTest {
    @Test
    fun `the placeholder URL is the D6 example invalid host`() {
        assertEquals("https://example.invalid/ascend/privacy", PrivacyPolicy.PRIVACY_POLICY_URL)
    }

    @Test
    fun `view intent opens the placeholder URL as a browsable VIEW action`() {
        val intent = PrivacyPolicy.viewIntent()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(PrivacyPolicy.PRIVACY_POLICY_URL, intent.dataString)
        assertTrue(intent.hasCategory(Intent.CATEGORY_BROWSABLE))
    }
}
