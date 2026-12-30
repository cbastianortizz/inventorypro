package com.cbastianortizz.iventorybox.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cbastianortizz.iventorybox.data.BoxSize
import com.cbastianortizz.iventorybox.ui.theme.Slate100
import com.cbastianortizz.iventorybox.ui.theme.Slate400
import com.cbastianortizz.iventorybox.ui.theme.Teal600
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ItemPhotoThumbnail(
    photoUri: String?,
    contentDescription: String,
    size: Dp = 56.dp,
    cornerRadius: Dp = 14.dp,
    showCameraHint: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = photoUri) {
        value = if (photoUri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val file = File(photoUri)
                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Slate100),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    cornerRadius = CornerRadius((cornerRadius - 2.dp).toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }
            Icon(
                imageVector = if (showCameraHint) Icons.Rounded.PhotoCamera else Icons.Rounded.Inventory2,
                contentDescription = null,
                tint = Slate400,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

@Composable
fun BoxSizeVisualPlaceholder(
    boxSize: BoxSize,
    accentColor: Color = Teal600,
    containerSize: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val targetDp = when (boxSize) {
        BoxSize.PEQUENA -> 18f
        BoxSize.MEDIANA -> 24f
        BoxSize.GRANDE -> 30f
        BoxSize.EXTRA_GRANDE -> 36f
        BoxSize.PERSONALIZADA -> 26f
    }
    val scaledIconSize = (targetDp * (containerSize.value / 44f))
        .coerceAtMost(containerSize.value * 0.86f)
        .dp

    Box(
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (boxSize == BoxSize.PERSONALIZADA) {
            Canvas(modifier = Modifier.fillMaxSize().padding(1.5.dp)) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.7f),
                    cornerRadius = CornerRadius(10.5.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.Inventory2,
            contentDescription = boxSize.label,
            tint = accentColor,
            modifier = Modifier.size(scaledIconSize)
        )
    }
}

fun parseBoxColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Teal600)
}
