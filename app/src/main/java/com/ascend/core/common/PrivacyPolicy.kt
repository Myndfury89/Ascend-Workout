package com.ascend.core.common

import android.content.Intent
import android.net.Uri

/**
 * In-app privacy policy link. Tapping the entry opens [PRIVACY_POLICY_URL] with a
 * browsable VIEW intent so the system browser (or a Custom Tab) can show the hosted page.
 */
object PrivacyPolicy {
    /**
     * TODO(D6): Replace with the public hosted URL once the rewritten policy in PR #56
     * is merged and published. Placeholder only — do not invent a real domain.
     */
    const val PRIVACY_POLICY_URL: String = "https://example.invalid/ascend/privacy"

    fun viewIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
}
