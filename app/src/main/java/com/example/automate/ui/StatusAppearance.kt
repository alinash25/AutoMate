package com.example.automate.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.automate.feature.diagnostics.domain.model.Severity
import com.example.automate.feature.maintenance.domain.usecase.ReminderStatus
import com.example.automate.ui.theme.LocalStatusColors

/**
 * Відповідність стану і його візуального позначення.
 *
 * Зібрано в одному місці, щоб рівень серйозності несправності та стан
 * нагадування позначались однаково: якщо червоний означає «не їдь» на екрані
 * діагностики, він має означати те саме на екрані обслуговування.
 */
data class StatusAppearance(
    val container: Color,
    val content: Color,
    val accent: Color,
    val icon: ImageVector,
)

@Composable
fun severityAppearance(severity: Severity): StatusAppearance {
    val colors = LocalStatusColors.current
    return when (severity) {
        Severity.LOW -> StatusAppearance(
            container = colors.lowContainer,
            content = colors.onLowContainer,
            accent = colors.low,
            icon = Icons.Filled.CheckCircle,
        )

        Severity.MEDIUM -> StatusAppearance(
            container = colors.mediumContainer,
            content = colors.onMediumContainer,
            accent = colors.medium,
            icon = Icons.Filled.Warning,
        )

        Severity.HIGH -> StatusAppearance(
            container = colors.highContainer,
            content = colors.onHighContainer,
            accent = colors.high,
            icon = Icons.Filled.Error,
        )

        Severity.UNKNOWN -> StatusAppearance(
            container = colors.unknownContainer,
            content = colors.onUnknownContainer,
            accent = colors.unknown,
            icon = Icons.AutoMirrored.Filled.HelpOutline,
        )
    }
}

@Composable
fun reminderAppearance(status: ReminderStatus): StatusAppearance {
    val colors = LocalStatusColors.current
    return when (status) {
        ReminderStatus.OK -> StatusAppearance(
            container = colors.lowContainer,
            content = colors.onLowContainer,
            accent = colors.low,
            icon = Icons.Filled.CheckCircle,
        )

        ReminderStatus.DUE_SOON -> StatusAppearance(
            container = colors.mediumContainer,
            content = colors.onMediumContainer,
            accent = colors.medium,
            icon = Icons.Filled.Warning,
        )

        ReminderStatus.OVERDUE -> StatusAppearance(
            container = colors.highContainer,
            content = colors.onHighContainer,
            accent = colors.high,
            icon = Icons.Filled.Error,
        )

        ReminderStatus.UNKNOWN -> StatusAppearance(
            container = MaterialTheme.colorScheme.surfaceVariant,
            content = MaterialTheme.colorScheme.onSurfaceVariant,
            accent = colors.unknown,
            icon = Icons.Filled.Build,
        )
    }
}

/** Текст стану нагадування для помітки. */
fun reminderStatusLabel(status: ReminderStatus): String = when (status) {
    ReminderStatus.OK -> "За регламентом"
    ReminderStatus.DUE_SOON -> "Скоро"
    ReminderStatus.OVERDUE -> "Прострочено"
    ReminderStatus.UNKNOWN -> "Немає даних"
}
