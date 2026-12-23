package com.bebshaos.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * Type scale. Bangla glyphs sit taller than Latin ones, so line heights are a
 * little looser than the Material defaults. Weights stop at SemiBold for titles
 * and Bold only for money figures.
 *
 *   displaySmall   28 / 36  Bold      hero amount (POS total, today's sales)
 *   headlineSmall  22 / 30  SemiBold  screen heading inside content
 *   titleLarge     20 / 28  SemiBold  top bar title
 *   titleMedium    16 / 24  SemiBold  card + section titles
 *   titleSmall     14 / 21  SemiBold  list row title
 *   bodyLarge      16 / 24            input text
 *   bodyMedium     14 / 21            default body
 *   bodySmall      12.5 / 18          secondary lines, helper text
 *   labelLarge     14 / 20  SemiBold  buttons
 *   labelMedium    12.5 / 18 Medium   field labels, chips
 *   labelSmall     11 / 15  Medium    badges, captions
 */
private val Tabular = "tnum"

val BsTypography = Typography(
    displaySmall = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = Tabular),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
)

/** Extra styles that are not part of the Material scale. */
object BsType {
    /** Money in lists and summary rows: tabular digits so columns line up. */
    val Amount = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = Tabular)
    /** Large figure on a stat tile. */
    val AmountLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = Tabular)
}
