package com.ascend.core.designsystem.textanim

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.ascend.R

/**
 * Display titles only. The bundled [R.font.requiem] file is the unmodified Requiem TTF
 * (SHA-256 e03063b9a860e6df1500bb0961034bfe4201e0114b02ced8f545497703ab257d).
 * Body text, numbers, chips, and buttons stay on the system font.
 */
val RequiemFontFamily: FontFamily = FontFamily(Font(R.font.requiem, FontWeight.Normal))

/** Default scratch intensity from the approved grunge preview. */
const val DEFAULT_GRUNGE_INTENSITY: Float = 0.60f

/** Background character opacity from the approved preview (Matt: low-opacity figures). */
const val DEFAULT_BACKGROUND_CHARACTER_ALPHA: Float = 0.22f
