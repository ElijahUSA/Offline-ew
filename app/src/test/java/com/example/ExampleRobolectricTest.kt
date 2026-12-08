package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.CuratorMode
import com.example.data.ai.PlaceholderCuratorAiRepository
import com.example.data.local.AssetWorksLoader
import com.example.data.local.WorkEntryEntity
import com.example.data.repository.CatalogueRepository
import com.example.data.sync.SyncJsonCodec
import com.example.print.WorksheetSort
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Weiss Catalogue`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Weiss Catalogue", context.getString(R.string.app_name))
    }

    @Test
    fun `bundled offline works and all webp photos load cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loader = AssetWorksLoader(context)
        val works = loader.loadBaseWorks()

        assertEquals(206, works.size)
        val first = works.first()
        assertEquals("BI001", first.referenceCode)
        assertTrue(first.photoAsset.endsWith(".webp"))

        // Confirm every single referenced WebP asset exists locally in assets/
        works.forEach { work ->
            context.assets.open(work.photoAsset).use { stream ->
                assertTrue("Expected non-empty photo for ${work.referenceCode}", stream.available() > 0)
            }
        }
    }

    @Test
    fun `sync json codec preserves offline kit schema and legacy notes`() {
        val entries = listOf(
            WorkEntryEntity(
                referenceCode = "BI019",
                title = "The Big Bang, No. XI",
                year = 1998,
                catalogNumber = 1804,
                description = "Signed verso",
            ),
        )
        val encoded = SyncJsonCodec.encodeEntries(entries)
        val decoded = SyncJsonCodec.decodeIncomingEntries(encoded)

        assertEquals(1, decoded.size)
        assertEquals("BI019", decoded.first().referenceCode)
        assertEquals(1804, decoded.first().catalogNumber)
        assertEquals("Signed verso", decoded.first().description)

        val legacySingle = """{"reference_code":"RU001","notes":"Imported note"}"""
        val legacyDecoded = SyncJsonCodec.decodeIncomingEntries(legacySingle)
        assertEquals(1, legacyDecoded.size)
        assertEquals("Imported note", legacyDecoded.first().description)
    }

    @Test
    fun `worksheet sort orders numbered works before unnumbered works`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val works = AssetWorksLoader(context).loadBaseWorks().map {
            CatalogueRepository.mergeWork(it, null)
        }
        val sorted = WorksheetSort.sortForWorksheet(works)
        val firstNullIdx = sorted.indexOfFirst { it.catalogNumber == null }
        assertTrue(firstNullIdx > 0)
        assertTrue(sorted.take(firstNullIdx).zipWithNext().all { (a, b) -> (a.catalogNumber ?: 0) <= (b.catalogNumber ?: 0) })
        assertTrue(sorted.drop(firstNullIdx).all { it.catalogNumber == null })
    }

    @Test
    fun `offline placeholder curator responds with labeled local data`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val works = AssetWorksLoader(context).loadBaseWorks().map {
            CatalogueRepository.mergeWork(it, null)
        }
        val repo = PlaceholderCuratorAiRepository()
        val reply = repo.sendMessage(
            prompt = "Look up BI001",
            history = emptyList(),
            mode = CuratorMode.QUICK_LOOKUP,
            works = works,
            focusedWork = null,
        )
        assertTrue(reply.isPlaceholder)
        assertTrue(reply.text.contains("Offline Placeholder"))
        assertTrue(reply.text.contains("The Big Bang, No. X"))
        assertFalse(reply.referencedCodes.isEmpty())
    }

    @Test
    fun `field suggestions prioritize previously entered local entries and same series values`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val baseWorks = AssetWorksLoader(context).loadBaseWorks()
        val editedEntry = WorkEntryEntity(
            referenceCode = baseWorks[1].referenceCode,
            medium = "Custom Encaustic on Linen",
            dimensions = "40 × 30 in",
            catalogNumber = 9500,
            updatedAtMillis = 999_999L,
        )
        val mergedWorks = baseWorks.mapIndexed { idx, base ->
            CatalogueRepository.mergeWork(base, if (idx == 1) editedEntry else null)
        }

        val suggestions = com.example.data.model.FieldSuggestionsEngine.buildFor(mergedWorks[0], mergedWorks)
        assertEquals("Custom Encaustic on Linen", suggestions.mediums.first().value)
        assertEquals("40 × 30 in", suggestions.dimensions.first().value)
        assertTrue(suggestions.catalogNumbers.any { it.value == "9501" })
    }
}
