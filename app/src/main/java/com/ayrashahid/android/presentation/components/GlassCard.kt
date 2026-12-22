package com.ayrashahid.android.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraBgCardAlt
import com.ayrashahid.android.presentation.theme.AyraBorder

@Composable
fun AyraCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AyraBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(AyraBgCard.copy(alpha = 0.94f), AyraBgCardAlt.copy(alpha = 0.88f))
                )
            )
            .border(1.dp, borderColor.copy(alpha = 0.8f), shape)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun AyraStatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    content: (@Composable BoxScope.() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(dotColor.copy(alpha = 0.14f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), shape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (content != null) {
            content()
        } else {
            androidx.compose.material3.Text(
                text = text,
                color = dotColor,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium
            )
        }
    }
}
