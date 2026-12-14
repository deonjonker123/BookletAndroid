package com.deonj.booklet.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.deonj.booklet.R

val EbGaramond = FontFamily(
    Font(R.font.eb_garamond_regular, FontWeight.Normal),
    Font(R.font.eb_garamond_medium, FontWeight.Medium),
    Font(R.font.eb_garamond_semibold, FontWeight.SemiBold),
)

val Inter = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

val FontAwesome = FontFamily(Font(R.font.fontawesome))

private const val TABULAR = "tnum"

object BookletType {
    val PageTitle = TextStyle(
        fontFamily = EbGaramond,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        color = BookletColors.TextPrimary,
    )
    val DisplayTitle = TextStyle(
        fontFamily = EbGaramond,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        color = BookletColors.TextPrimary,
    )
    val CardTitle = TextStyle(
        fontFamily = EbGaramond,
        fontWeight = FontWeight.Medium,
        fontSize = 19.sp,
        lineHeight = 23.sp,
        color = BookletColors.TextPrimary,
    )
    val BookTitle = TextStyle(
        fontFamily = EbGaramond,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 21.sp,
        color = BookletColors.TextPrimary,
    )
    val Heading = TextStyle(
        fontFamily = EbGaramond,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        color = BookletColors.TextPrimary,
    )
    val NavLabel = TextStyle(
        fontFamily = EbGaramond,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.06.em,
    )
    val SectionLabel = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.16.em,
        color = BookletColors.Accent,
    )
    val FieldLabel = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.16.em,
        color = BookletColors.TextMuted,
    )
    val Button = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.16.em,
    )
    val Badge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.5.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.16.em,
    )
    val Series = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.1.em,
        color = BookletColors.AccentDim,
        fontFeatureSettings = TABULAR,
    )
    val Body = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = BookletColors.TextPrimary,
        fontFeatureSettings = TABULAR,
    )
    val Input = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = BookletColors.TextPrimary,
        fontFeatureSettings = TABULAR,
    )
    val Secondary = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = BookletColors.TextSecondary,
        fontFeatureSettings = TABULAR,
    )
    val Small = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = BookletColors.TextMuted,
        fontFeatureSettings = TABULAR,
    )
    val StatNumber = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = BookletColors.TextPrimary,
        fontFeatureSettings = TABULAR,
    )
}

val BookletTypography = Typography(
    displaySmall = BookletType.DisplayTitle.copy(color = Color.Unspecified),
    headlineSmall = BookletType.PageTitle.copy(color = Color.Unspecified),
    titleLarge = BookletType.CardTitle.copy(color = Color.Unspecified),
    titleMedium = BookletType.BookTitle.copy(color = Color.Unspecified),
    titleSmall = BookletType.Heading.copy(color = Color.Unspecified),
    bodyLarge = BookletType.Body.copy(color = Color.Unspecified),
    bodyMedium = BookletType.Secondary.copy(color = Color.Unspecified),
    bodySmall = BookletType.Small.copy(color = Color.Unspecified),
    labelLarge = BookletType.Input.copy(color = Color.Unspecified),
    labelMedium = BookletType.Button.copy(color = Color.Unspecified),
    labelSmall = BookletType.FieldLabel.copy(color = Color.Unspecified),
)