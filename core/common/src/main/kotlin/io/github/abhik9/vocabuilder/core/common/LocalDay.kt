package io.github.abhik9.vocabuilder.core.common

import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/** Emit at local midnight, even on short or long days. Recheck for manual clock and zone changes while visible. */
fun Clock.localDay(): Flow<ZonedDateTime> = flow {
    while (true) {
        val now = ZonedDateTime.now(this@localDay)
        val today = now.toLocalDate()
        emit(today.atStartOfDay(now.zone))
        val next = today.plusDays(1).atStartOfDay(now.zone)
        delay(Duration.between(now, next).toMillis().coerceIn(1L, 60_000L))
    }
}.distinctUntilChanged()
