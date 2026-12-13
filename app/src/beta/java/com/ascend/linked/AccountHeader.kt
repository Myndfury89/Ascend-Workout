package com.ascend.linked

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Suppress("FunctionNaming")
@Composable
internal fun AccountHeader() {
    val model = active.current ?: return
    val profile by model.profile.collectAsStateWithLifecycle(initialValue = null)
    var editing by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    val directory = LocalContext.current.filesDir
    val photo by produceState<Bitmap?>(null, editing, settings) {
        if (!editing && !settings) {
            value =
                withContext(Dispatchers.IO) {
                    val file = File(directory, "portrait.jpg")
                    if (file.exists()) BitmapFactory.decodeFile(file.path) else null
                }
        }
    }
    Row(
        Modifier.fillMaxWidth().background(ground).statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clickable(enabled = profile != null, onClickLabel = "Edit profile") {
                editing = true
            }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val avatar = Modifier.size(44.dp).clip(CircleShape).background(blue.copy(alpha = 0.16f))
            val image = photo
            if (image == null) {
                Icon(Icons.Filled.Person, contentDescription = null, modifier = avatar.padding(8.dp), tint = blue)
            } else {
                Image(image.asImageBitmap(), null, avatar, contentScale = ContentScale.Crop)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    profile?.displayName ?: "…",
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("Edit profile", color = blue, fontSize = 12.sp)
            }
        }
        IconButton(onClick = { settings = true }, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Filled.Settings, contentDescription = "Settings", modifier = Modifier.size(28.dp), tint = ink)
        }
    }
    if (editing && profile != null) Profile(model, profile?.displayName.orEmpty()) { editing = false }
    if (settings) Settings(model) { settings = false }
}
