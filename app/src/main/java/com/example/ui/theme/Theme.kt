package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class QuizFeedbackColors(
    val correctAccent: Color,
    val correctContainer: Color,
    val wrongAccent: Color,
    val wrongContainer: Color,
    val goldAccent: Color,
)

val LocalQuizFeedbackColors = staticCompositionLocalOf {
    QuizFeedbackColors(
        correctAccent = EmeraldSuccess,
        correctContainer = EmeraldSurfaceLight,
        wrongAccent = CoralError,
        wrongContainer = CoralSurfaceLight,
        goldAccent = AmberAccent,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoLightContainer,
    onPrimaryContainer = IndigoOnLightContainer,
    secondary = AmberAccent,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralSurfaceLight,
    onErrorContainer = CoralError,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkBackground,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = AmberAccent,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = CoralTextDark,
    onError = DarkBackground,
    errorContainer = CoralSurfaceDark,
    onErrorContainer = CoralTextDark,
)

private val QuestionTubeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun QuestionTubeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val feedbackColors = if (darkTheme) {
        QuizFeedbackColors(
            correctAccent = EmeraldTextDark,
            correctContainer = EmeraldSurfaceDark,
            wrongAccent = CoralTextDark,
            wrongContainer = CoralSurfaceDark,
            goldAccent = AmberAccent,
        )
    } else {
        QuizFeedbackColors(
            correctAccent = EmeraldSuccess,
            correctContainer = EmeraldSurfaceLight,
            wrongAccent = CoralError,
            wrongContainer = CoralSurfaceLight,
            goldAccent = AmberAccent,
        )
    }

    CompositionLocalProvider(LocalQuizFeedbackColors provides feedbackColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuestionTubeTypography,
            shapes = QuestionTubeShapes,
            content = content,
        )
    }
}
