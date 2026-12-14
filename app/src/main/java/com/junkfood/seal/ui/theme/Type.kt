@file:OptIn(ExperimentalTextApi::class, ExperimentalTextApi::class, ExperimentalTextApi::class)

package com.junkfood.seal.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection

val Typography =
    Typography().run {
        copy(
            bodyLarge = bodyLarge.applyLinebreak().applyTextDirection(),
            bodyMedium = bodyMedium.applyLinebreak().applyTextDirection(),
            bodySmall = bodySmall.applyLinebreak().applyTextDirection(),
            titleLarge = titleLarge.applyTextDirection(),
            titleMedium = titleMedium.applyTextDirection(),
            titleSmall = titleSmall.applyTextDirection(),
            headlineSmall = headlineSmall.applyTextDirection(),
            headlineMedium = headlineMedium.applyTextDirection(),
            headlineLarge = headlineLarge.applyTextDirection(),
            displaySmall = displaySmall.applyTextDirection(),
            displayMedium = displayMedium.applyTextDirection(),
            displayLarge = displayLarge.applyTextDirection(),
            labelLarge = labelLarge.applyTextDirection(),
            labelMedium = labelMedium.applyTextDirection(),
            labelSmall = labelSmall.applyTextDirection(),
            displayLargeEmphasized = displayLargeEmphasized.applyTextDirection(),
            displayMediumEmphasized = displayMediumEmphasized.applyTextDirection(),
            displaySmallEmphasized = displaySmallEmphasized.applyTextDirection(),
            headlineLargeEmphasized = headlineLargeEmphasized.applyTextDirection(),
            headlineMediumEmphasized = headlineMediumEmphasized.applyTextDirection(),
            headlineSmallEmphasized = headlineSmallEmphasized.applyTextDirection(),
            titleLargeEmphasized = titleLargeEmphasized.applyTextDirection(),
            titleMediumEmphasized = titleMediumEmphasized.applyTextDirection(),
            titleSmallEmphasized = titleSmallEmphasized.applyTextDirection(),
            bodyLargeEmphasized = bodyLargeEmphasized.applyTextDirection(),
            bodyMediumEmphasized = bodyMediumEmphasized.applyTextDirection(),
            bodySmallEmphasized = bodySmallEmphasized.applyTextDirection(),
            labelLargeEmphasized = labelLargeEmphasized.applyTextDirection(),
            labelMediumEmphasized = labelMediumEmphasized.applyTextDirection(),
            labelSmallEmphasized = labelSmallEmphasized.applyTextDirection(),
        )
    }

private fun TextStyle.applyLinebreak(): TextStyle = this.copy(lineBreak = LineBreak.Paragraph)

private fun TextStyle.applyTextDirection(): TextStyle =
    this.copy(textDirection = TextDirection.Content)
