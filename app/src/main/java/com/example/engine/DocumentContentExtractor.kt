package com.example.engine

import com.example.model.DocSection
import com.example.model.ExcelTable
import com.example.model.PdfDocumentItem
import com.example.model.WordDocumentModel
import java.io.File

object DocumentContentExtractor {

    private fun sampleWordModel(doc: PdfDocumentItem): WordDocumentModel? {
        return when (doc.id) {
            "sample_financial" -> WordDocumentModel(
                title = "AURORA HOLDINGS CORP. - FINANCIAL REPORT",
                subtitle = "Consolidated Statement of Earnings & Balance Sheet | Q3 Fiscal 2026",
                sections = listOf(
                    DocSection.Header(1, "1. Executive Financial Summary"),
                    DocSection.Paragraph(
                        "Aurora Holdings Corp. achieved record quarterly consolidated performance with revenues of $255.8 million, representing a 26.2% increase compared to Q3 2025. Growth was spearheaded by sustained enterprise cloud expansions and AI workload deployments.",
                        isBold = false
                    ),
                    DocSection.Callout("Executive Note", "Operating margin expanded to 29.6%, up 420 basis points YoY, demonstrating high operating leverage."),
                    DocSection.Header(2, "2. Consolidated Income Statement (USD in Thousands)"),
                    DocSection.Table(
                        headers = listOf("Revenue / Expense Line Item", "Q3 2026", "Q2 2026", "Q3 2025", "YoY %"),
                        rows = listOf(
                            listOf("Cloud SaaS Subscriptions", "$ 124,580", "$ 110,240", "$ 92,400", "+ 34.8%"),
                            listOf("Professional Services & Consulting", "$ 42,310", "$ 38,150", "$ 36,200", "+ 16.9%"),
                            listOf("Enterprise Platform Licensing", "$ 88,940", "$ 82,600", "$ 74,100", "+ 20.0%"),
                            listOf("Gross Total Revenues", "$ 255,830", "$ 230,990", "$ 202,700", "+ 26.2%"),
                            listOf("Cost of Operations & Infra", "$ 58,400", "$ 53,200", "$ 47,800", "+ 22.2%"),
                            listOf("Gross Profit", "$ 197,430", "$ 177,790", "$ 154,900", "+ 27.5%"),
                            listOf("Research & Engineering (R&D)", "$ 48,250", "$ 44,100", "$ 39,500", "+ 22.1%"),
                            listOf("Sales & Global Marketing", "$ 52,180", "$ 49,600", "$ 45,200", "+ 15.4%"),
                            listOf("Operating Income (EBIT)", "$ 75,700", "$ 63,690", "$ 51,100", "+ 48.1%"),
                            listOf("Net Comprehensive Income", "$ 59,810", "$ 50,320", "$ 40,370", "+ 48.2%")
                        )
                    ),
                    DocSection.Header(2, "3. Key Operational Highlights"),
                    DocSection.BulletList(
                        listOf(
                            "Net cash flow generated from core operations rose to $64.2 million.",
                            "Annualized Recurring Revenue (ARR) surpassed $510M benchmark.",
                            "Enterprise net dollar retention rate remained robust at 124% across top 500 accounts.",
                            "Full fiscal year revenue guidance raised to $1.02B - $1.05B."
                        )
                    )
                )
            )

            "sample_contract" -> WordDocumentModel(
                title = "MASTER PROFESSIONAL SERVICES AGREEMENT",
                subtitle = "Document Reference: MSA-2026-OCT-994 | Effective: October 1, 2026",
                sections = listOf(
                    DocSection.Header(1, "PARTIES AND PREAMBLE"),
                    DocSection.Paragraph(
                        "This Master Professional Services Agreement (\"Agreement\") is entered into as of October 1, 2026, by and between NEXUS DIGITAL SYSTEMS LLC (\"Provider\"), a Delaware limited liability company, and PACIFIC HORIZONS INC (\"Client\"), a California corporation.",
                        isBold = false
                    ),
                    DocSection.Header(2, "ARTICLE 1: SCOPE OF SERVICES"),
                    DocSection.Paragraph(
                        "1.1 Services. Provider shall render software engineering, cloud infrastructure architecture, and technical consulting services pursuant to mutually executed Statements of Work (SOW)."
                    ),
                    DocSection.Paragraph(
                        "1.2 Performance Standards. Provider warrants that all services will be performed in a timely, professional, and workmanlike manner consistent with recognized industry standards."
                    ),
                    DocSection.Header(2, "ARTICLE 2: COMPENSATION AND INVOICING"),
                    DocSection.Table(
                        headers = listOf("Resource Role", "Billing Rate (USD)", "Overtime Rate", "Commitment"),
                        rows = listOf(
                            listOf("Lead Systems Architect", "$ 240.00 / hr", "$ 300.00 / hr", "Full-time (40h/wk)"),
                            listOf("Senior Full-Stack Engineer", "$ 195.00 / hr", "$ 245.00 / hr", "Full-time (40h/wk)"),
                            listOf("DevOps & SRE Specialist", "$ 210.00 / hr", "$ 265.00 / hr", "Half-time (20h/wk)"),
                            listOf("QA Automation Engineer", "$ 140.00 / hr", "$ 175.00 / hr", "Full-time (40h/wk)")
                        )
                    ),
                    DocSection.BulletList(
                        listOf(
                            "Invoices delivered on the 1st and 15th of each calendar month.",
                            "Payment terms: Net 30 days from electronic receipt of invoice.",
                            "Late payments shall incur 1.5% interest per month."
                        )
                    ),
                    DocSection.Header(2, "ARTICLE 3: INTELLECTUAL PROPERTY & CONFIDENTIALITY"),
                    DocSection.Paragraph(
                        "3.1 Work for Hire. All custom source code, documentation, and specific deliverables generated exclusively for Client shall be deemed \"works made for hire\" and shall belong exclusively to Client upon full payment."
                    ),
                    DocSection.Paragraph(
                        "3.2 Non-Disclosure. Both parties agree to protect and maintain confidential all proprietary trade secrets, architecture schemas, and confidential information for a period of 5 years following termination."
                    )
                )
            )

            "sample_invoice" -> WordDocumentModel(
                title = "COMMERCIAL INVOICE #INV-802",
                subtitle = "CloudMatrix Global Solutions | Issued: October 12, 2026 | Due: Net 30",
                sections = listOf(
                    DocSection.Header(1, "INVOICE DETAILS & RECIPIENT"),
                    DocSection.Paragraph("Billed To: Quantum Dynamics Laboratories, 100 Innovation Parkway, Cambridge MA"),
                    DocSection.Paragraph("Billed From: CloudMatrix Solutions Global, 400 Sample Avenue, Suite 12, Seattle WA"),
                    DocSection.Header(2, "Itemized Bill of Services"),
                    DocSection.Table(
                        headers = listOf("Line Item Description", "Hours / Qty", "Unit Rate", "Total Amount"),
                        rows = listOf(
                            listOf("Cloud Architecture Strategy & Migration", "40 hrs", "$ 220.00", "$ 8,800.00"),
                            listOf("Kubernetes Cluster Hardening & Security", "32 hrs", "$ 195.00", "$ 6,240.00"),
                            listOf("Microservices API Gateway Deployment", "28 hrs", "$ 190.00", "$ 5,320.00"),
                            listOf("Automated CI/CD Pipeline Integration", "20 hrs", "$ 180.00", "$ 3,600.00"),
                            listOf("Enterprise High-Availability SLA Support", "1 month", "$ 1,500.00", "$ 1,500.00")
                        )
                    ),
                    DocSection.Callout("Payment Summary", "Subtotal: $25,460.00 | Tax (6.5%): $1,654.90 | Balance Due: $27,114.90"),
                    DocSection.Paragraph("Bank Wire ABA: 000000000 (sample) | Beneficiary Account: 000-00000-00 (sample)")
                )
            )

            else -> null
        }
    }

    private fun sampleExcelTable(doc: PdfDocumentItem): ExcelTable? {
        return when (doc.id) {
            "sample_financial" -> ExcelTable(
                title = "Consolidated Earnings & Financials",
                headers = listOf("Line Item Category", "Q3 2026 (\$K)", "Q2 2026 (\$K)", "Q3 2025 (\$K)", "Growth YoY %"),
                rows = listOf(
                    listOf("Cloud SaaS Subscriptions", "124580", "110240", "92400", "34.8%"),
                    listOf("Professional Services & Consulting", "42310", "38150", "36200", "16.9%"),
                    listOf("Enterprise Platform Licensing", "88940", "82600", "74100", "20.0%"),
                    listOf("Gross Total Revenues", "255830", "230990", "202700", "26.2%"),
                    listOf("Cost of Operations & Infrastructure", "58400", "53200", "47800", "22.2%"),
                    listOf("Gross Profit Margin", "197430", "177790", "154900", "27.5%"),
                    listOf("Research & Engineering (R&D)", "48250", "44100", "39500", "22.1%"),
                    listOf("Sales, Marketing & Expansion", "52180", "49600", "45200", "15.4%"),
                    listOf("General & Administrative (G&A)", "21300", "20400", "19100", "11.5%"),
                    listOf("Total Operating Expenses", "121730", "114100", "103800", "17.3%"),
                    listOf("Operating Income (EBIT)", "75700", "63690", "51100", "48.1%"),
                    listOf("Provision for Income Taxes", "15890", "13370", "10730", "48.1%"),
                    listOf("Net Comprehensive Income", "59810", "50320", "40370", "48.2%")
                ),
                summaryLabel = "TOTAL CONSOLIDATED NET INCOME",
                summaryValues = listOf("Consolidated Total", "255830", "230990", "202700", "26.2%")
            )

            "sample_invoice" -> ExcelTable(
                title = "Invoice Line Items INV-802",
                headers = listOf("Item Description", "Hours / Units", "Hourly Rate ($)", "Total Amount ($)"),
                rows = listOf(
                    listOf("Cloud Architecture Strategy & Migration", "40", "220.00", "8800.00"),
                    listOf("Kubernetes Cluster Hardening & Security", "32", "195.00", "6240.00"),
                    listOf("Microservices API Gateway Deployment", "28", "190.00", "5320.00"),
                    listOf("Automated CI/CD Pipeline Integration", "20", "180.00", "3600.00"),
                    listOf("Enterprise High-Availability SLA Support", "1", "1500.00", "1500.00")
                ),
                summaryLabel = "Invoice Total",
                summaryValues = listOf("TOTAL DUE (Inc Tax)", "121", "--", "27114.90")
            )

            "sample_contract" -> ExcelTable(
                title = "Contract Billing Rates Schedule",
                headers = listOf("Role Description", "Standard Hourly ($)", "Overtime Hourly ($)", "Weekly Hours"),
                rows = listOf(
                    listOf("Lead Systems Architect", "240.00", "300.00", "40"),
                    listOf("Senior Full-Stack Engineer", "195.00", "245.00", "40"),
                    listOf("DevOps & SRE Specialist", "210.00", "265.00", "20"),
                    listOf("QA Automation Engineer", "140.00", "175.00", "40")
                ),
                summaryLabel = "Weekly Team Budget",
                summaryValues = listOf("Total Estimated Weekly", "--", "--", "$ 27,200.00")
            )

            else -> null
        }
    }

    // ---- Real conversion of user PDFs: text is recognised on the device (ML Kit) ----

    private val pageCache = mutableMapOf<String, List<List<OcrLine>>>()

    private fun cacheKey(doc: PdfDocumentItem): String {
        val f = File(doc.filePath)
        return "${f.absolutePath}:${f.length()}:${f.lastModified()}"
    }

    private suspend fun pages(doc: PdfDocumentItem, onProgress: (Float, String) -> Unit): List<List<OcrLine>> {
        val key = cacheKey(doc)
        synchronized(pageCache) { pageCache[key] }?.let { return it }
        val result = OcrEngine.extractLinesFromPdf(doc.filePath, onProgress)
        synchronized(pageCache) { pageCache[key] = result }
        return result
    }

    /** Placeholder shown by the viewers while the text of a user PDF is still being read. */
    fun loadingWordModel(doc: PdfDocumentItem) = sampleWordModel(doc) ?: wordFromPages(doc, cachedPages(doc))
        ?: WordDocumentModel(doc.title, "Reading text from ${doc.pageCount} page(s)...", emptyList())

    fun loadingExcelTable(doc: PdfDocumentItem) = sampleExcelTable(doc) ?: cachedPages(doc)?.let { tableFromPages(doc, it) }
        ?: ExcelTable("${doc.title} (reading text...)", listOf("Page", "Column 1"), emptyList())

    private fun cachedPages(doc: PdfDocumentItem) = synchronized(pageCache) { pageCache[cacheKey(doc)] }

    suspend fun extractWordModel(
        doc: PdfDocumentItem,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): WordDocumentModel = sampleWordModel(doc) ?: wordFromPages(doc, pages(doc, onProgress))!!

    suspend fun extractExcelTable(
        doc: PdfDocumentItem,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): ExcelTable = sampleExcelTable(doc) ?: tableFromPages(doc, pages(doc, onProgress))

    private fun wordFromPages(doc: PdfDocumentItem, pages: List<List<OcrLine>>?): WordDocumentModel? {
        if (pages == null) return null
        val sections = mutableListOf<DocSection>()
        pages.forEachIndexed { idx, lines ->
            if (pages.size > 1) sections += DocSection.Header(2, "Page ${idx + 1}")
            val paragraphs = paragraphs(lines)
            if (paragraphs.isEmpty()) {
                sections += DocSection.Paragraph("[No text found on this page]")
            } else {
                paragraphs.forEach { sections += DocSection.Paragraph(it) }
            }
        }
        return WordDocumentModel(
            title = doc.title,
            subtitle = "Converted from PDF | ${pages.size} page(s) | text recognised on this device",
            sections = sections
        )
    }

    /** Consecutive lines belong to one paragraph unless the vertical gap is large. */
    private fun paragraphs(lines: List<OcrLine>): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var prev: OcrLine? = null
        for (line in lines) {
            val p = prev
            if (p != null && line.top - p.bottom > 0.9f * p.height) {
                out += cur.toString(); cur.clear()
            }
            if (cur.isNotEmpty()) cur.append(' ')
            cur.append(line.text)
            prev = line
        }
        if (cur.isNotEmpty()) out += cur.toString()
        return out
    }

    /** Lines whose vertical centres line up form one table row; cells are ordered left to right. */
    private fun tableFromPages(doc: PdfDocumentItem, pages: List<List<OcrLine>>): ExcelTable {
        val rows = mutableListOf<List<String>>()
        pages.forEachIndexed { idx, lines ->
            val pageRows = mutableListOf<MutableList<OcrLine>>()
            for (line in lines.sortedBy { it.centerY }) {
                val row = pageRows.lastOrNull()
                val ref = row?.first()
                if (row != null && ref != null && kotlin.math.abs(line.centerY - ref.centerY) < 0.5f * ref.height) {
                    row += line
                } else {
                    pageRows += mutableListOf(line)
                }
            }
            pageRows.forEach { r -> rows += listOf("${idx + 1}") + r.sortedBy { it.left }.map { it.text } }
        }
        val cols = (rows.maxOfOrNull { it.size } ?: 2).coerceAtLeast(2)
        return ExcelTable(
            title = doc.title,
            headers = listOf("Page") + (1 until cols).map { "Column $it" },
            rows = rows.map { r -> r + List(cols - r.size) { "" } }
        )
    }
}
