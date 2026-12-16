package app.fleeep.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fleeep.android.ui.components.softClickable
import app.fleeep.android.ui.theme.SoftTheme

@Composable
internal fun CollectionPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = SoftTheme.colors
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = if (selected) c.ink else c.bgSurface,
        border = if (selected) null else BorderStroke(1.dp, c.borderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) c.onInk else c.textPrimary
            )
        }
    }
}

@Composable
internal fun LibraryAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    enabled: Boolean = true
) {
    val c = SoftTheme.colors
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .softClickable(enabled = enabled, pressedScale = 0.98f, shape = shape, role = Role.Button, onClick = onClick),
        shape = shape,
        color = if (!enabled) c.bgSecondary else if (prominent) c.ink else c.bgSurface,
        border = if (enabled && prominent) null else BorderStroke(1.dp, c.borderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (!enabled) c.textSecondary else if (prominent) c.onInk else c.textPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun LibraryStatus(
    title: String,
    message: String? = null,
    loading: Boolean = false,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = SoftTheme.colors
    Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // A static label is sufficient for users who disable motion.
        if (loading && !SoftTheme.reducedMotion) {
            CircularProgressIndicator(color = c.accentText, modifier = Modifier.defaultMinSize(24.dp, 24.dp))
        }
        Text(title, color = c.textPrimary, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (message != null) {
            Text(message, color = c.textSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        if (action != null && onAction != null) LibraryAction(action, onAction)
    }
}
