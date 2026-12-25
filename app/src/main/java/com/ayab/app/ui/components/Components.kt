package com.ayab.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ayab.app.R
import com.ayab.app.domain.CatalogItem
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.RequisitionStatus
import com.ayab.app.ui.theme.ayab

/** Codes, level names and numbers: always laid out left to right. */
@Composable
fun CodeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(text, modifier, color, style = style.copy(textDirection = TextDirection.Ltr), maxLines = 1)
}

@Composable
fun AyabIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, description: String? = null) {
    Icon(painterResource(id), description, modifier, tint)
}

@Composable
fun DemoTag(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val description = stringResource(R.string.demo_description)
    Text(
        stringResource(R.string.demo_label),
        modifier
            .semantics { contentDescription = description }
            .border(1.dp, color.copy(alpha = .55f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        color = color,
        style = MaterialTheme.typography.labelSmall,
    )
}

/** Top of every screen except Home. Keeps the Demo label visible everywhere. */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = if (onBack == null) 20.dp else 8.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onBack, Modifier.size(48.dp)) { AyabIcon(R.drawable.ic_back, description = stringResource(R.string.back)) }
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title, Modifier.weight(1f, fill = false).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(10.dp))
            DemoTag()
        }
        actions()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
fun AyabCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val body: @Composable () -> Unit = { Column(Modifier.padding(padding), content = content) }
    val shape = MaterialTheme.shapes.large
    if (onClick == null) Surface(modifier, shape, content = body) else Surface(onClick, modifier, shape = shape, content = body)
}

@Composable
fun PrimaryButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, busy: Boolean = false, @DrawableRes icon: Int? = null,
) {
    Button(
        onClick = { if (!busy) onClick() },
        modifier = modifier.heightIn(min = 56.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick, modifier.heightIn(min = 56.dp), enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

/** Status is always words; the colour only supports them. */
@Composable
fun StatusChip(status: RequisitionStatus, modifier: Modifier = Modifier) {
    val extra = MaterialTheme.ayab
    val neutral = MaterialTheme.colorScheme.onSurface to MaterialTheme.colorScheme.surfaceVariant
    val (ink, fill) = when (status) {
        RequisitionStatus.WAITING -> extra.waiting to extra.waitingContainer
        RequisitionStatus.SENT, RequisitionStatus.CONFIRMED -> neutral
        RequisitionStatus.DELIVERED -> extra.done to extra.doneContainer
    }
    Text(
        stringResource(status.label), modifier.background(fill, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
        color = ink, style = MaterialTheme.typography.labelMedium, maxLines = 1,
    )
}

val RequisitionStatus.label: Int
    get() = when (this) {
        RequisitionStatus.WAITING -> R.string.status_waiting
        RequisitionStatus.SENT -> R.string.status_sent
        RequisitionStatus.CONFIRMED -> R.string.status_confirmed
        RequisitionStatus.DELIVERED -> R.string.status_delivered
    }

@Composable
fun CatalogItem.amount(quantity: Int) = stringResource(R.string.quantity_with_unit, quantity.toString(), unit)

/** What was ordered, how much, where and when. Used wherever a requisition is listed. */
@Composable
fun RequisitionSummary(requisition: Requisition, showStatus: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { CodeText(requisition.number) }
        if (showStatus) StatusChip(requisition.status)
        else Text(requisition.item.amount(requisition.total), style = MaterialTheme.typography.titleSmall)
    }
    Text(requisition.item.name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
    Text(
        (if (showStatus) requisition.item.amount(requisition.total) + " · " else "") + placesText(requisition.quantities.keys),
        Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        stringResource(R.string.needed_on, requisition.neededOn.arabic()),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** For bars that sit on the navigation bar: rounded at the top only. */
val barShape: Shape
    @Composable get() = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), MaterialTheme.shapes.medium, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            AyabIcon(R.drawable.ic_search, Modifier.size(22.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.weight(1f).padding(horizontal = 12.dp), Alignment.CenterStart) {
                if (value.isEmpty()) Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                BasicTextField(
                    value, onChange, Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = hint },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.ayab.selection),
                    decorationBox = { Box(Modifier.heightIn(min = 48.dp), Alignment.CenterStart) { it() } },
                )
            }
            if (value.isNotEmpty()) IconButton({ onChange("") }, Modifier.size(48.dp)) {
                AyabIcon(R.drawable.ic_close, Modifier.size(20.dp), description = stringResource(R.string.clear_search))
            }
        }
    }
}

@Composable
fun EmptyMessage(title: String, body: String?, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
