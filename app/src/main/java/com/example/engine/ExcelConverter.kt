package com.example.engine

import com.example.model.ExcelTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExcelConverter {

    suspend fun convertToXlsx(
        table: ExcelTable,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            FileOutputStream(outputFile).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    // 1. [Content_Types].xml
                    addZipEntry(zos, "[Content_Types].xml", buildContentTypesXml())

                    // 2. _rels/.rels
                    addZipEntry(zos, "_rels/.rels", buildRootRelsXml())

                    // 3. xl/_rels/workbook.xml.rels
                    addZipEntry(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml())

                    // 4. xl/workbook.xml
                    addZipEntry(zos, "xl/workbook.xml", buildWorkbookXml(table.title))

                    // 5. xl/styles.xml
                    addZipEntry(zos, "xl/styles.xml", buildStylesXml())

                    // 6. xl/worksheets/sheet1.xml
                    val sheetXml = buildSheetXml(table)
                    addZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun convertToCsv(
        table: ExcelTable,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            OutputStreamWriter(FileOutputStream(outputFile), StandardCharsets.UTF_8).use { writer ->
                // Header row
                writer.write(table.headers.joinToString(",") { escapeCsvCell(it) } + "\n")

                // Data rows
                for (row in table.rows) {
                    writer.write(row.joinToString(",") { escapeCsvCell(it) } + "\n")
                }

                // Summary row
                if (table.summaryValues != null) {
                    writer.write(table.summaryValues.joinToString(",") { escapeCsvCell(it) } + "\n")
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun escapeCsvCell(cell: String): String {
        return if (cell.contains(",") || cell.contains("\"") || cell.contains("\n")) {
            "\"" + cell.replace("\"", "\"\"") + "\""
        } else {
            cell
        }
    }

    private fun addZipEntry(zos: ZipOutputStream, entryName: String, content: String) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)
        val bytes = content.toByteArray(StandardCharsets.UTF_8)
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun escapeXml(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun buildContentTypesXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>""".trimIndent()
    }

    private fun buildRootRelsXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".trimIndent()
    }

    private fun buildWorkbookRelsXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""".trimIndent()
    }

    private fun buildWorkbookXml(sheetName: String): String {
        val safeName = if (sheetName.length > 30) sheetName.substring(0, 30) else sheetName
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(safeName.ifBlank { "Extracted Data" })}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".trimIndent()
    }

    private fun buildStylesXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><name val="Calibri"/><sz val="11"/><color theme="1"/></font>
    <font><b/><name val="Calibri"/><sz val="11"/><color theme="1"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF1F5F9"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>""".trimIndent()
    }

    private fun buildSheetXml(table: ExcelTable): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
""")

        var rowIndex = 1

        // Row 1: Header Row
        sb.append("    <row r=\"$rowIndex\" spans=\"1:${table.headers.size}\">\n")
        table.headers.forEachIndexed { colIndex, headerText ->
            val colLetter = getColumnLetter(colIndex)
            val cellRef = "$colLetter$rowIndex"
            sb.append("      <c r=\"$cellRef\" s=\"1\" t=\"inlineStr\"><is><t>${escapeXml(headerText)}</t></is></c>\n")
        }
        sb.append("    </row>\n")
        rowIndex++

        // Data Rows
        for (row in table.rows) {
            sb.append("    <row r=\"$rowIndex\" spans=\"1:${table.headers.size}\">\n")
            row.forEachIndexed { colIndex, cellVal ->
                val colLetter = getColumnLetter(colIndex)
                val cellRef = "$colLetter$rowIndex"
                val isNum = isNumeric(cellVal)
                if (isNum) {
                    val cleanNum = cellVal.replace("$", "").replace(",", "").replace("%", "").trim()
                    sb.append("      <c r=\"$cellRef\" t=\"n\"><v>$cleanNum</v></c>\n")
                } else {
                    sb.append("      <c r=\"$cellRef\" t=\"inlineStr\"><is><t>${escapeXml(cellVal)}</t></is></c>\n")
                }
            }
            sb.append("    </row>\n")
            rowIndex++
        }

        // Summary row
        if (table.summaryValues != null) {
            sb.append("    <row r=\"$rowIndex\" spans=\"1:${table.headers.size}\">\n")
            table.summaryValues.forEachIndexed { colIndex, cellVal ->
                val colLetter = getColumnLetter(colIndex)
                val cellRef = "$colLetter$rowIndex"
                sb.append("      <c r=\"$cellRef\" s=\"1\" t=\"inlineStr\"><is><t>${escapeXml(cellVal)}</t></is></c>\n")
            }
            sb.append("    </row>\n")
        }

        sb.append("""  </sheetData>
</worksheet>""")
        return sb.toString()
    }

    private fun getColumnLetter(index: Int): String {
        var num = index
        var result = ""
        while (num >= 0) {
            result = ('A'.code + (num % 26)).toChar() + result
            num = (num / 26) - 1
        }
        return result
    }

    private fun isNumeric(str: String): Boolean {
        val clean = str.replace("$", "").replace(",", "").replace("%", "").trim()
        return clean.toDoubleOrNull() != null
    }
}
