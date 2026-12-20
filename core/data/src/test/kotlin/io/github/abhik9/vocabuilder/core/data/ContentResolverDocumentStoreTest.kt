package io.github.abhik9.vocabuilder.core.data

import android.content.Context
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import io.github.abhik9.vocabuilder.core.data.repository.ContentResolverDocumentStore
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class ContentResolverDocumentStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun writesUtf8ToTheSelectedDocument() = runTest {
        val target = "content://documents/report"
        val output = ByteArrayOutputStream()
        shadowOf(context.contentResolver).registerOutputStreamSupplier(target.toUri()) { output }
        val store = ContentResolverDocumentStore(context, StandardTestDispatcher(testScheduler))

        store.writeText(target, "Vocabuilder — résumé")
        assertEquals("Vocabuilder — résumé", output.toByteArray().decodeToString())
    }

    @Test
    fun rejectsDestinationsWithoutADocumentProvider() = runTest {
        val store = ContentResolverDocumentStore(context, StandardTestDispatcher(testScheduler))

        for (target in listOf("file:///report", "content:///report", "report")) {
            assertFailsWith<IOException> { store.writeText(target, "data") }
        }
    }
}
