package com.wanderwildwood.sokudokei.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.sokudokei.R

/**
 * Shown at the first start until it is answered: only the button closes it, not Back and not a
 * press outside. The same words stay readable in About.
 */
@Composable
fun DrivingWarning(onAnswer: () -> Unit) {
    EInkDialog(onDismiss = {}) {
        TextMMD(
            text = stringResource(R.string.about_safety_head),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        PagedColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
            item {
                TextMMD(text = stringResource(R.string.about_safety), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(14.dp))
        HouseButton(
            label = stringResource(R.string.warning_understood),
            onClick = onAnswer,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
