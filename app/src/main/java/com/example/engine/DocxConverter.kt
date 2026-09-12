package com.example.engine

import com.example.model.DocSection
import com.example.model.WordDocumentModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object DocxConverter {

    suspend fun convertToDocx(
        model: WordDocumentModel,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            FileOutputStream(outputFile).use { fos ->
                ZipOutputStream(fos).use { zos ->
                    // 1. [Content_Types].xml
                    addZipEntry(zos, "[Content_Types].xml", buildContentTypesXml())

                    // 2. _rels/.rels
                    addZipEntry(zos, "_rels/.rels", buildRootRelsXml())

                    // 3. word/_rels/document.xml.rels
                    addZipEntry(zos, "word/_rels/document.xml.rels", buildWordRelsXml())

                    // 4. word/styles.xml
                    addZipEntry(zos, "word/styles.xml", buildStylesXml())

                    // 5. word/document.xml
                    val documentXml = buildDocumentXml(model)
                    addZipEntry(zos, "word/document.xml", documentXml)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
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
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>""".trimIndent()
    }

    private fun buildRootRelsXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>""".trimIndent()
    }

    private fun buildWordRelsXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""".trimIndent()
    }

    private fun buildStylesXml(): String {
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:rPr>
      <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/>
      <w:sz w:val="22"/>
      <w:color w:val="1E293B"/>
    </w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/>
    <w:rPr>
      <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/>
      <w:b/>
      <w:sz w:val="36"/>
      <w:color w:val="0F172A"/>
    </w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading2">
    <w:name w:val="heading 2"/>
    <w:rPr>
      <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/>
      <w:b/>
      <w:sz w:val="28"/>
      <w:color w:val="0369A1"/>
    </w:rPr>
  </w:style>
</w:styles>""".trimIndent()
    }

    private fun buildDocumentXml(model: WordDocumentModel): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
""")

        // Title Paragraph
        sb.append("""    <w:p>
      <w:pPr><w:pStyle w:val="Heading1"/><w:jc w:val="left"/><w:spacing w:after="120"/></w:pPr>
      <w:r><w:t>${escapeXml(model.title)}</w:t></w:r>
    </w:p>
""")

        // Subtitle Paragraph
        if (model.subtitle.isNotBlank()) {
            sb.append("""    <w:p>
      <w:pPr><w:spacing w:after="240"/></w:pPr>
      <w:r><w:rPr><w:i/><w:color w:val="64748B"/><w:sz w:val="22"/></w:rPr><w:t>${escapeXml(model.subtitle)}</w:t></w:r>
    </w:p>
""")
        }

        // Render Sections
        for (section in model.sections) {
            when (section) {
                is DocSection.Header -> {
                    val style = if (section.level == 1) "Heading1" else "Heading2"
                    sb.append("""    <w:p>
      <w:pPr><w:pStyle w:val="$style"/><w:spacing w:before="240" w:after="120"/></w:pPr>
      <w:r><w:t>${escapeXml(section.text)}</w:t></w:r>
    </w:p>
""")
                }
                is DocSection.Paragraph -> {
                    sb.append("""    <w:p>
      <w:pPr><w:spacing w:after="160"/></w:pPr>
      <w:r>
        ${if (section.isBold) "<w:rPr><w:b/></w:rPr>" else ""}
        <w:t>${escapeXml(section.text)}</w:t>
      </w:r>
    </w:p>
""")
                }
                is DocSection.BulletList -> {
                    for (item in section.items) {
                        sb.append("""    <w:p>
      <w:pPr><w:ind w:left="400"/><w:spacing w:after="80"/></w:pPr>
      <w:r><w:t>• ${escapeXml(item)}</w:t></w:r>
    </w:p>
""")
                    }
                }
                is DocSection.Table -> {
                    sb.append("""    <w:tbl>
      <w:tblPr>
        <w:tblBorders>
          <w:top w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
          <w:left w:val="none"/>
          <w:bottom w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>
          <w:right w:val="none"/>
          <w:insideH w:val="single" w:sz="4" w:space="0" w:color="E2E8F0"/>
          <w:insideV w:val="none"/>
        </w:tblBorders>
        <w:tblCellMar>
          <w:top w:w="120" w:type="dxa"/>
          <w:bottom w:w="120" w:type="dxa"/>
          <w:left w:w="160" w:type="dxa"/>
          <w:right w:w="160" w:type="dxa"/>
        </w:tblCellMar>
      </w:tblPr>
""")
                    // Header row
                    sb.append("      <w:tr>\n")
                    for (header in section.headers) {
                        sb.append("""        <w:tc>
          <w:tcPr><w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/></w:tcPr>
          <w:p><w:r><w:rPr><w:b/><w:sz w:val="20"/></w:rPr><w:t>${escapeXml(header)}</w:t></w:r></w:p>
        </w:tc>
""")
                    }
                    sb.append("      </w:tr>\n")

                    // Data rows
                    for (row in section.rows) {
                        sb.append("      <w:tr>\n")
                        for (cell in row) {
                            sb.append("""        <w:tc>
          <w:p><w:r><w:rPr><w:sz w:val="20"/></w:rPr><w:t>${escapeXml(cell)}</w:t></w:r></w:p>
        </w:tc>
""")
                        }
                        sb.append("      </w:tr>\n")
                    }
                    sb.append("    </w:tbl>\n")
                }
                is DocSection.Callout -> {
                    sb.append("""    <w:p>
      <w:pPr>
        <w:pBdr><w:left w:val="single" w:sz="24" w:space="15" w:color="38BDF8"/></w:pBdr>
        <w:shd w:val="clear" w:color="auto" w:fill="F0F9FF"/>
        <w:spacing w:before="160" w:after="160"/>
        <w:ind w:left="240" w:right="240"/>
      </w:pPr>
      <w:r><w:rPr><w:b/><w:color w:val="0369A1"/></w:rPr><w:t>${escapeXml(section.title)}: </w:t></w:r>
      <w:r><w:t>${escapeXml(section.message)}</w:t></w:r>
    </w:p>
""")
                }
            }
        }

        sb.append("""    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/>
    </w:sectPr>
  </w:body>
</w:document>""")

        return sb.toString()
    }
}
