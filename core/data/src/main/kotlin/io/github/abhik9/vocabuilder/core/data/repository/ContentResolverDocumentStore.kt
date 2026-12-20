package io.github.abhik9.vocabuilder.core.data.repository

import android.content.ContentResolver
import android.content.Context
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.abhik9.vocabuilder.core.common.di.AppDispatcher
import io.github.abhik9.vocabuilder.core.common.di.Dispatcher
import io.github.abhik9.vocabuilder.core.domain.repository.DocumentStore
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Writes documents chosen through the Storage Access Framework. */
internal class ContentResolverDocumentStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(AppDispatcher.IO) private val ioDispatcher: CoroutineDispatcher,
) : DocumentStore {
    override suspend fun writeText(uri: String, text: String) = withContext(ioDispatcher) {
        val document = uri.toUri()
        if (document.scheme != ContentResolver.SCHEME_CONTENT || document.authority.isNullOrBlank()) {
            throw IOException("Expected a document provider URI")
        }
        try {
            // "wt" truncates, so overwriting an existing, longer file leaves no stale tail.
            val stream = context.contentResolver.openOutputStream(document, "wt")
                ?: throw IOException("Can't open document for writing")
            stream.bufferedWriter().use { it.write(text) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            // Document providers report failures in different ways, for example a revoked
            // permission as a SecurityException: all of them become the IOException callers expect.
            throw IOException("Can't write document", e)
        }
    }
}
