package com.chorly.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chorly.app.R

/** Фирменная звёздочка Chorely! вместо системного эмодзи. */
@Composable
fun StarIcon(size: Dp = 20.dp) {
    Image(
        painter = painterResource(id = R.drawable.zvezda),
        contentDescription = "Звёздочка",
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

@Composable
fun StarAmount(
    amount: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    size: Dp = 18.dp
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text = amount, color = color)
        StarIcon(size)
    }
}
