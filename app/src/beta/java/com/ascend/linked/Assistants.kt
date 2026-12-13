@file:Suppress("FunctionNaming")

package com.ascend.linked

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ascend.core.model.Workout
import java.time.Duration
import java.time.Instant

private val prompts =
    listOf(
        "Review my last four weeks. What changed in my training consistency?",
        "Compare my bench press sessions, accounting for reps. Tell me if there is too little data.",
        "Help me plan four training days. Ask about goals, equipment and limitations first.",
        "How could my training mix explain my Stoneborne class? Ask me for any missing details.",
    )

private const val WEEKS = 4
private const val DAYS = 7L
private const val MAX_SETS = 6

private fun summary(
    logs: List<Workout>,
    identity: String?,
): String {
    val now = Instant.now()
    val weeks =
        (0 until WEEKS).map { index ->
            val start = now.minus(Duration.ofDays((index + 1) * DAYS))
            val end = start.plus(Duration.ofDays(DAYS))
            val sessions = logs.filter { it.performedAt in start.toEpochMilli() until end.toEpochMilli() }
            val bench =
                sessions.flatMap { it.sets }
                    .filter { it.exerciseId == "ex-benchpress" && it.weight != null && it.reps != null }
                    .take(MAX_SETS).joinToString { "${it.weight} kg × ${it.reps}" }
            val sets = if (bench.isBlank()) "" else ". Bench sample: $bench"
            "Week ${WEEKS - index}: ${sessions.size} sessions$sets"
        }
    return "Class: ${identity ?: "Unbound"}. Oldest to newest:\n" + weeks.reversed().joinToString("\n")
}

private fun Context.copyPrompt(prompt: String) {
    val clip = ClipData.newPlainText("Stoneborne", prompt)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
}

@Composable
internal fun Assistants(
    model: TrainingModel,
    back: () -> Unit,
) {
    val context = LocalContext.current
    var prompt by remember { androidx.compose.runtime.mutableStateOf(prompts.first()) }
    var include by remember { androidx.compose.runtime.mutableStateOf(false) }
    var status by remember { androidx.compose.runtime.mutableStateOf("") }
    val report by produceState<String?>(null, include) {
        value = if (include) summary(model.logs(), model.identity) else null
    }
    val preview = if (include && report != null) "$prompt\n\n$report" else prompt
    Column(
        Modifier.fillMaxSize().background(ground).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp).padding(bottom = 56.dp),
    ) {
        TextButton(onClick = back) { Text("‹  Settings", color = blue) }
        Text("AI assistants", fontSize = 26.sp, color = ink)
        Text("Choose a question, copy the preview, then paste it in your preferred assistant.", color = muted)
        Group("TRY ASKING") {
            prompts.forEach { question ->
                TextButton(onClick = {
                    prompt = question
                    status = ""
                }) { Text(question, color = if (prompt == question) blue else ink) }
            }
        }
        Group("PREVIEW") {
            Toggle("Include 28-day summary", include) {
                include = it
                status = ""
            }
            Text(preview, color = ink)
            Text("Only this preview goes to the clipboard. Pasting it shares it with the destination.", color = muted)
            Button(
                enabled = !include || report != null,
                onClick = {
                    context.copyPrompt(preview)
                    status = "Copied. Open an assistant and paste when ready."
                },
            ) { Text("Copy preview") }
            Text(status, color = blue)
        }
        Group("OPEN AN ASSISTANT") {
            val services = mapOf("ChatGPT" to "https://chatgpt.com/", "Claude" to "https://claude.ai/")
            services.forEach { (name, url) ->
                Setting(name, "Open") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        .onFailure { status = "Visit $url in your browser." }
                }
            }
            Text("No account link or automatic sharing. Plans stay in your chat.", color = muted)
        }
    }
}
