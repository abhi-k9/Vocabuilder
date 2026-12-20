package io.github.abhik9.vocabuilder.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * Provides the system clock. Everything that needs "now" or "today" takes a [Clock], so tests can
 * pin time with [Clock.fixed].
 */
@Module
@InstallIn(SingletonComponent::class)
object ClockModule {
    @Provides
    fun providesClock(): Clock = DeviceClock
}

// Long-lived view models must follow the device zone after travel, too.
private object DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}
