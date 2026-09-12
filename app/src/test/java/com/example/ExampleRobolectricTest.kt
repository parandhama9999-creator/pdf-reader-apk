package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.OcrEngine
import com.example.engine.TextExporter
import com.example.model.ConversionFormat
import com.example.theme.ThemeType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context verifies app name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PDF Studio 3D", appName)
    }

    @Test
    fun `verify six tactile 3d themes are available`() {
        val themes = ThemeType.values()
        assertEquals(6, themes.size)
        assertTrue(themes.contains(ThemeType.CYBER_NEON))
        assertTrue(themes.contains(ThemeType.NEUMORPHIC_CLAY))
        assertTrue(themes.contains(ThemeType.EXECUTIVE_EMERALD))
        assertTrue(themes.contains(ThemeType.CRIMSON_RUBY))
        assertTrue(themes.contains(ThemeType.COBALT_GLACIER))
        assertTrue(themes.contains(ThemeType.SUNSET_AMBER))
    }

    @Test
    fun `verify text exporter creates valid txt file`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val sampleText = "Invoice #INV-2026-8891\nTotal Amount: $4,500.00\nStatus: Paid"
            val exportedFile = TextExporter.exportToTxt(sampleText, "test_invoice", context)
            
            assertTrue(exportedFile.exists())
            assertTrue(exportedFile.name.startsWith("test_invoice"))
            assertTrue(exportedFile.name.endsWith(".txt"))
            val readBack = exportedFile.readText()
            assertTrue(readBack.contains("Invoice #INV-2026-8891"))
            assertTrue(readBack.contains("$4,500.00"))
            
            exportedFile.delete()
        }
    }

    @Test
    fun `verify text exporter creates valid markdown file`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val sampleText = "# Executive Summary\n- Item 1\n- Item 2\n"
            val exportedFile = TextExporter.exportToMarkdown(sampleText, "test_summary", context)
            
            assertTrue(exportedFile.exists())
            assertTrue(exportedFile.name.startsWith("test_summary"))
            assertTrue(exportedFile.name.endsWith(".md"))
            val readBack = exportedFile.readText()
            assertTrue(readBack.contains("# Executive Summary"))
            
            exportedFile.delete()
        }
    }

    @Test
    fun `verify conversion formats include Word Excel Text and PDF`() {
        val formats = ConversionFormat.values()
        assertTrue(formats.contains(ConversionFormat.WORD))
        assertTrue(formats.contains(ConversionFormat.EXCEL))
        assertTrue(formats.contains(ConversionFormat.TEXT))
        assertTrue(formats.contains(ConversionFormat.MARKDOWN))
        assertTrue(formats.contains(ConversionFormat.PDF_EXPORT))
        assertEquals(".docx", ConversionFormat.WORD.extension)
        assertEquals(".xlsx", ConversionFormat.EXCEL.extension)
        assertEquals(".txt", ConversionFormat.TEXT.extension)
        assertEquals(".md", ConversionFormat.MARKDOWN.extension)
        assertEquals(".pdf", ConversionFormat.PDF_EXPORT.extension)
    }

    @Test
    fun `verify sample photos exist generator`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val samplePhotos = OcrEngine.ensureSamplePhotos(context)
            assertNotNull(samplePhotos)
            assertTrue(samplePhotos.isNotEmpty())
            for (photo in samplePhotos) {
                assertTrue(photo.title.isNotEmpty())
                assertTrue(File(photo.filePath).exists())
            }
        }
    }
}
