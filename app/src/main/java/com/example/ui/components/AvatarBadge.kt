package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sms.SmsUtils
import com.example.ui.theme.AvatarPalette
import kotlin.math.absoluteValue

@Composable
fun AvatarBadge(
  displayName: String,
  address: String,
  photoUri: String?,
  size: Dp = 48.dp,
  modifier: Modifier = Modifier,
) {
  val bgColor = remember(address, displayName) {
    val key = SmsUtils.normalizeAddressKey(address).ifEmpty { displayName }
    AvatarPalette[key.hashCode().absoluteValue % AvatarPalette.size]
  }
  val initials = remember(displayName) { SmsUtils.initialsFor(displayName) }

  Box(
    modifier = modifier.size(size).clip(CircleShape).background(bgColor),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      style =
        if (size >= 48.dp) MaterialTheme.typography.titleMedium
        else MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = Color.White,
    )
    if (!photoUri.isNullOrBlank()) {
      AsyncImage(
        model = photoUri,
        contentDescription = displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    }
  }
}
