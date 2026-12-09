package io.github.abhik9.vocabuilder.core.common

import kotlinx.coroutines.flow.SharingStarted

/**
 * Keep collecting upstream for five seconds after the last UI subscriber leaves. A screen recreated
 * during rotation can reconnect within that window. In view model tests, collect the state to
 * start upstream work before asserting on its value.
 */
val WhileUiSubscribed: SharingStarted = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000)
