package com.ascend.core.data.repository

import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.common.di.ApplicationScope
import com.ascend.core.domain.build.BuildProfileRepository
import com.ascend.core.domain.classes.EvaluateClassAwakeningUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Watches the cached Build snapshot and records permanent class awakenings. It lives outside the
 * read-only Build layer: the snapshot flow stays a watch, and the only write is an awakening row.
 *
 * [start] is idempotent. An upstream failure (database closed, missing profile) or an evaluator
 * failure is swallowed so the application scope keeps running offline.
 */
@Singleton
class ClassAwakeningObserver
    @Inject
    constructor(
        private val buildProfileRepository: BuildProfileRepository,
        private val evaluateClassAwakening: EvaluateClassAwakeningUseCase,
        @ApplicationScope private val scope: CoroutineScope,
    ) {
        private val started = AtomicBoolean(false)

        /** Idempotent: starts observing snapshots and awakening eligible classes. Safe once at app start. */
        fun start(userId: String = LOCAL_USER_ID) {
            if (!started.compareAndSet(false, true)) return
            scope.launch {
                buildProfileRepository.observe(userId)
                    .filterNotNull()
                    .distinctUntilChangedBy { it.computedAt }
                    // A background observer must never leak an exception to the global handler: an
                    // upstream error (e.g. the DB connection going away on teardown) is swallowed here
                    // rather than crashing the app scope.
                    .catch { }
                    .collectLatest { snapshot ->
                        runCatching { evaluateClassAwakening.evaluate(userId, snapshot) }
                    }
            }
        }
    }
