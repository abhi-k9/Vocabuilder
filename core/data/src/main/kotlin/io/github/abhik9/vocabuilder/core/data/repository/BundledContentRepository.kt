package io.github.abhik9.vocabuilder.core.data.repository

import io.github.abhik9.vocabuilder.core.common.di.AppDispatcher
import io.github.abhik9.vocabuilder.core.common.di.Dispatcher
import io.github.abhik9.vocabuilder.core.common.diagnostics.EventLog
import io.github.abhik9.vocabuilder.core.content.ContentException
import io.github.abhik9.vocabuilder.core.content.ContentLoader
import io.github.abhik9.vocabuilder.core.database.dao.ContentDao
import io.github.abhik9.vocabuilder.core.database.model.PackEntity
import io.github.abhik9.vocabuilder.core.database.model.asEntity
import io.github.abhik9.vocabuilder.core.database.model.senseEntities
import io.github.abhik9.vocabuilder.core.domain.repository.ContentRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Copies the word packs bundled in the app into the database, when they changed since the last
 * copy: on first launch and after an update with new or corrected words.
 */
@Singleton
internal class BundledContentRepository @Inject constructor(
    private val loader: ContentLoader,
    private val contentDao: ContentDao,
    @param:Dispatcher(AppDispatcher.IO) private val ioDispatcher: CoroutineDispatcher,
    private val log: EventLog,
) : ContentRepository {
    private val _isReady = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val mutex = Mutex()

    override suspend fun syncBundledContent() = mutex.withLock {
        withContext(ioDispatcher) {
            try {
                loader.packIds().forEachIndexed { position, packId ->
                    try {
                        syncPack(packId, position)
                    } catch (e: ContentException) {
                        // Decoding finishes before the transaction starts, so the previous copy is still usable.
                        log.record { "content: skipped $packId, ${e.message}" }
                    }
                }
            } catch (e: ContentException) {
                log.record { "content: skipped index, ${e.message}" }
            } finally {
                // Never keep the app waiting: with a broken pack, the others are still usable.
                _isReady.value = true
            }
        }
    }

    private suspend fun syncPack(packId: String, position: Int) {
        // On a fresh install load() already computes the fingerprint as it decodes the files.
        val installed = contentDao.fingerprint(packId)
        if (installed != null && installed == loader.fingerprint(packId)) {
            contentDao.updatePosition(packId, position)
            log.record { "content: $packId is up to date" }
            return
        }
        val (words, duration) = measureTimedValue { copyPack(packId, position) }
        log.record { "content: copied $packId, $words words in ${duration.inWholeMilliseconds} ms" }
    }

    private suspend fun copyPack(packId: String, position: Int): Int {
        val bundled = loader.load(packId)
        contentDao.replacePack(
            pack = PackEntity(
                id = bundled.pack.id,
                name = bundled.pack.name,
                position = position,
                fingerprint = bundled.fingerprint,
            ),
            decks = bundled.decks.map { it.asEntity() },
            words = bundled.words.map { it.asEntity(packId) },
            senses = bundled.words.flatMap { it.senseEntities() },
        )
        return bundled.words.size
    }
}
