package com.ishtahsoft.groovelab.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ishtahsoft.groovelab.dance.DanceStyle
import com.ishtahsoft.groovelab.data.Coach
import com.ishtahsoft.groovelab.data.TeacherPhotos

/** Round photo of this style's teacher, or the country emoji when there is no photo. */
@Composable
fun TeacherAvatar(style: DanceStyle?, size: Dp = 48.dp) {
    val context = LocalContext.current
    val bmp = remember(style, Coach.persona.region) { TeacherPhotos.photo(context, style) }
    if (bmp != null) {
        Image(
            bmp.asImageBitmap(), contentDescription = "${Coach.name}, your teacher (AI-made picture)",
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
            modifier = Modifier.size(size).clip(CircleShape).border(2.dp, Cyan, CircleShape),
        )
    } else {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { Text(Coach.persona.emoji, fontSize = (size.value * 0.55f).sp) }
    }
}

/** The teacher's full photo, for the Learn tab's welcome card. */
@Composable
fun TeacherPortrait(style: DanceStyle?, modifier: Modifier) {
    val context = LocalContext.current
    val bmp = remember(style, Coach.persona.region) { TeacherPhotos.photo(context, style) } ?: return
    Image(bmp.asImageBitmap(), "${Coach.name}, your teacher (AI-made picture)", modifier,
        contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
}
