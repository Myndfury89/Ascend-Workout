package com.ascend.linked

import androidx.compose.runtime.Composable

internal val linkedTraining = false

@Suppress("FunctionNaming", "UnusedParameter")
@Composable
internal fun LinkedTraining(setup: Boolean = false) = Unit

@Suppress("FunctionNaming", "UnusedParameter")
@Composable
internal fun TrainingHost(content: @Composable () -> Unit) = content()

@Composable
internal fun trainingName(default: String): String = default

@Composable
internal fun trainingTitle(default: String): String = default

@Composable
internal fun profileName(default: String): String = default
