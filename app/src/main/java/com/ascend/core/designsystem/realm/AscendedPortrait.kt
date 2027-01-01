@file:Suppress("FunctionNaming", "MagicNumber", "CyclomaticComplexMethod")

package com.ascend.core.designsystem.realm

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.ascend.R
import com.ascend.core.model.onboarding.OptionalSex

@Composable
fun AscendedPortrait(
    classId: String?,
    sex: OptionalSex,
    modifier: Modifier = Modifier,
) {
    val drawable = ascendedDrawable(classId, sex)
    Box(modifier.fillMaxSize().clearAndSetSemantics { }, contentAlignment = Alignment.BottomCenter) {
        Image(
            painter = painterResource(drawable),
            contentDescription = null,
            contentScale = ContentScale.FillHeight,
            modifier = Modifier.fillMaxHeight(0.78f),
        )
    }
}

fun ascendedDrawable(
    classId: String?,
    sex: OptionalSex,
): Int {
    val female = sex == OptionalSex.FEMALE
    return when (classId?.lowercase()) {
        "berserker" -> if (female) R.drawable.ascended_berserker_female else R.drawable.ascended_berserker_male
        "fighter" -> if (female) R.drawable.ascended_fighter_female else R.drawable.ascended_fighter_male
        "monk" -> if (female) R.drawable.ascended_monk_female else R.drawable.ascended_monk_male
        "assassin" -> if (female) R.drawable.ascended_assassin_female else R.drawable.ascended_assassin_male
        "ranger" -> if (female) R.drawable.ascended_ranger_female else R.drawable.ascended_ranger_male
        "guardian" -> if (female) R.drawable.ascended_guardian_female else R.drawable.ascended_guardian_male
        "mage", "magician" -> if (female) R.drawable.ascended_mage_female else R.drawable.ascended_mage_male
        else -> if (female) R.drawable.ascended_base_female else R.drawable.ascended_base_male
    }
}
