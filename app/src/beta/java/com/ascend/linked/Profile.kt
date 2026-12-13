@file:Suppress("FunctionNaming")

package com.ascend.linked

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

private const val MAX_SIDE = 512
private const val QUALITY = 90
private const val MAX_FIELD = 80

private fun Context.photo(uri: Uri): Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > MAX_SIDE) {
        options.inSampleSize *= 2
    }
    options.inJustDecodeBounds = false
    return contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun savePhoto(
    file: File,
    bitmap: Bitmap?,
) {
    if (bitmap == null) {
        if (file.exists()) check(file.delete())
    } else {
        val tmp = File(file.parentFile, "portrait.tmp")
        tmp.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it)) }
        check(tmp.renameTo(file))
    }
}

@Composable
internal fun Profile(
    model: TrainingModel,
    initialName: String,
    close: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("local_profile", 0) }
    val file = remember { File(context.filesDir, "portrait.jpg") }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var gender by rememberSaveable { mutableStateOf(prefs.getString("gender", "").orEmpty()) }
    var birth by rememberSaveable { mutableStateOf(prefs.getString("birth", "").orEmpty()) }
    var place by rememberSaveable { mutableStateOf(prefs.getString("place", "").orEmpty()) }
    var email by rememberSaveable { mutableStateOf(prefs.getString("email", "").orEmpty()) }
    var image by remember { mutableStateOf<Bitmap?>(null) }
    var changed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val saved by produceState<Bitmap?>(null) {
        value = withContext(Dispatchers.IO) { if (file.exists()) BitmapFactory.decodeFile(file.path) else null }
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    busy = true
                    val result = withContext(Dispatchers.IO) { runCatching { context.photo(uri) }.getOrNull() }
                    if (result == null) {
                        error = "Could not load photo. Try another image."
                    } else {
                        image = result
                        changed = true
                        error = ""
                    }
                    busy = false
                }
            }
        }
    val valid = email.isBlank() || Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier.fillMaxSize().background(ground).systemBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp).padding(bottom = 56.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = close) { Text("‹  Back", color = blue) }
                Text("Profile", Modifier.weight(1f), fontSize = 22.sp, color = ink)
                Button(
                    enabled = !busy && name.isNotBlank() && valid,
                    onClick = {
                        busy = true
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    if (changed) savePhoto(file, image)
                                    model.saveName(name.trim())
                                    val edit = prefs.edit().putString("gender", gender).putString("birth", birth)
                                    check(edit.putString("place", place).putString("email", email.trim()).commit())
                                }
                            }.onSuccess { close() }.onFailure { error = "Could not save all changes. Please retry." }
                            busy = false
                        }
                    },
                ) { Text("Save") }
            }
            val photo = if (changed) image else saved
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photo != null) {
                    Image(
                        photo.asImageBitmap(),
                        "Profile photo",
                        Modifier.size(84.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                }
                TextButton(onClick = { picker.launch("image/*") }) { Text("Change photo", color = blue) }
                if (photo != null) {
                    TextButton(onClick = {
                        image = null
                        changed = true
                    }) { Text("Remove", color = blue) }
                }
            }
            Text(model.identity ?: "Unbound", fontSize = 20.sp, color = blue)
            Field("Display name", name) { name = it }
            Text("Optional · saved on this phone only", color = muted)
            Field("Gender", gender) { gender = it }
            Birthday(birth) { birth = it }
            Field("Location", place) { place = it }
            Field("Contact email", email) { email = it }
            if (!valid) Text("Check the email address.", color = ink)
            Text("These details don’t affect your class or change your sign-in.", color = muted)
            if (error.isNotEmpty()) Text(error, color = ink)
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    update: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { update(it.take(MAX_FIELD)) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        label = { Text(label) },
        singleLine = true,
    )
}

@Composable
private fun Birthday(
    birth: String,
    update: (String) -> Unit,
) {
    val context = LocalContext.current
    val date = if (birth.isBlank()) LocalDate.now() else LocalDate.parse(birth)
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = {
            val picker =
                DatePickerDialog(
                    context,
                    { _, year, month, day -> update(LocalDate.of(year, month + 1, day).toString()) },
                    date.year,
                    date.monthValue - 1,
                    date.dayOfMonth,
                )
            picker.datePicker.maxDate = System.currentTimeMillis()
            picker.show()
        }) { Text("Date of birth  ·  ${birth.ifBlank { "Set date" }}", color = blue) }
        if (birth.isNotBlank()) TextButton(onClick = { update("") }) { Text("Clear", color = blue) }
    }
}
