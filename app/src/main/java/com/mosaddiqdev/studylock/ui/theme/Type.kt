package com.mosaddiqdev.studylock.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mosaddiqdev.studylock.R

val Figtree = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

/** One family. Headings wrap into even lines, body text avoids a lone last word. */
object StudioType {
    private fun style(size: Float, weight: FontWeight, line: Float, tracking: Float = 0f, breaks: LineBreak = LineBreak.Paragraph) =
        TextStyle(
            fontFamily = Figtree,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = (size * line).sp,
            letterSpacing = tracking.em,
            lineBreak = breaks,
        )

    private val Balanced = LineBreak.Heading.copy(strategy = LineBreak.Strategy.Balanced)

    val hero = style(44f, FontWeight.Bold, 1.08f, -0.03f, Balanced)
    val title = style(28f, FontWeight.Bold, 1.18f, -0.02f, Balanced)
    val bar = style(22f, FontWeight.Bold, 1.2f, -0.015f, Balanced)
    val sheetTitle = style(22f, FontWeight.Bold, 1.2f, -0.015f, Balanced)
    val row = style(16f, FontWeight.SemiBold, 1.25f)
    val body = style(16f, FontWeight.Normal, 1.5f)
    val detail = style(13.5f, FontWeight.Normal, 1.35f)
    val label = style(14f, FontWeight.Normal, 1.3f)
    val button = style(17f, FontWeight.SemiBold, 1.2f)
    val chip = style(15f, FontWeight.SemiBold, 1.2f)

    /** Countdowns and codes: tabular figures so digits don't jump as they change. */
    fun figures(size: Float, weight: FontWeight = FontWeight.Medium): TextStyle =
        style(size, weight, 1.04f, -0.045f).copy(fontFeatureSettings = "tnum")

    fun sp(value: Float): TextUnit = value.sp
}
