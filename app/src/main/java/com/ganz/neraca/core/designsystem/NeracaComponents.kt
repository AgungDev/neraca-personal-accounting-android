package com.ganz.neraca.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ganz.neraca.core.common.CurrencyFormatter

/**
 * Minimalist geometric Balance Scale emblem representing NERACA equilibrium.
 * [tiltDegrees] allows smooth balancing animations (e.g., on the daily splash screen).
 */
@Composable
fun BalanceScaleLogo(
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
    tiltDegrees: Float = 0f,
    strokeWidthDp: Dp = 3.dp
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = strokeWidthDp.toPx()
        val cx = w / 2f

        // Base pedestal
        drawLine(
            color = primaryColor,
            start = Offset(cx - w * 0.22f, h * 0.86f),
            end = Offset(cx + w * 0.22f, h * 0.86f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
        drawLine(
            color = primaryColor,
            start = Offset(cx - w * 0.12f, h * 0.80f),
            end = Offset(cx + w * 0.12f, h * 0.80f),
            strokeWidth = strokePx * 0.8f,
            cap = StrokeCap.Round
        )

        // Vertical pillar
        drawLine(
            color = primaryColor,
            start = Offset(cx, h * 0.20f),
            end = Offset(cx, h * 0.84f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        // Fulcrum pivot dot
        drawCircle(
            color = accentColor,
            radius = strokePx * 1.4f,
            center = Offset(cx, h * 0.28f)
        )

        // Rotating balance beam & hanging pans
        val pivot = Offset(cx, h * 0.28f)
        val beamHalf = w * 0.32f
        val leftX = cx - beamHalf
        val rightX = cx + beamHalf
        val beamY = h * 0.28f

        rotate(degrees = tiltDegrees, pivot = pivot) {
            // Horizontal beam
            drawLine(
                color = primaryColor,
                start = Offset(leftX, beamY),
                end = Offset(rightX, beamY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )

            // Left pan strings & bowl (counter-rotated slightly by keeping simple triangle)
            val panDrop = h * 0.24f
            val panRadius = w * 0.12f

            // Left strings
            drawLine(
                color = primaryColor.copy(alpha = 0.75f),
                start = Offset(leftX, beamY),
                end = Offset(leftX - panRadius, beamY + panDrop),
                strokeWidth = strokePx * 0.65f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.75f),
                start = Offset(leftX, beamY),
                end = Offset(leftX + panRadius, beamY + panDrop),
                strokeWidth = strokePx * 0.65f,
                cap = StrokeCap.Round
            )
            val leftPan = Path().apply {
                moveTo(leftX - panRadius * 1.05f, beamY + panDrop)
                quadraticTo(leftX, beamY + panDrop + h * 0.09f, leftX + panRadius * 1.05f, beamY + panDrop)
            }
            drawPath(
                path = leftPan,
                color = accentColor,
                style = Stroke(width = strokePx * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Right strings
            drawLine(
                color = primaryColor.copy(alpha = 0.75f),
                start = Offset(rightX, beamY),
                end = Offset(rightX - panRadius, beamY + panDrop),
                strokeWidth = strokePx * 0.65f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.75f),
                start = Offset(rightX, beamY),
                end = Offset(rightX + panRadius, beamY + panDrop),
                strokeWidth = strokePx * 0.65f,
                cap = StrokeCap.Round
            )
            val rightPan = Path().apply {
                moveTo(rightX - panRadius * 1.05f, beamY + panDrop)
                quadraticTo(rightX, beamY + panDrop + h * 0.09f, rightX + panRadius * 1.05f, beamY + panDrop)
            }
            drawPath(
                path = rightPan,
                color = accentColor,
                style = Stroke(width = strokePx * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun NeracaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun AmountText(
    amount: Long,
    currencyCode: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    showSign: Boolean = false,
    compact: Boolean = false
) {
    val formatted = if (compact) {
        CurrencyFormatter.formatCompact(amount, currencyCode)
    } else {
        CurrencyFormatter.format(amount, currencyCode, showSign)
    }
    Text(
        text = formatted,
        modifier = modifier,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun LoadingView(
    message: String = "Memuat data...",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            strokeWidth = 3.dp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    NeracaCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.errorContainer,
        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.3f),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (onDismiss != null) {
                TextButton(onClick = onDismiss) {
                    Text("Tutup", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
