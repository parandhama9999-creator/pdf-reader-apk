package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.model.PdfDocumentItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfSampleGenerator {

    private const val PAGE_WIDTH = 595 // Standard A4 width at 72dpi
    private const val PAGE_HEIGHT = 842 // Standard A4 height at 72dpi

    fun ensureSampleDocuments(context: Context): List<PdfDocumentItem> {
        val sampleDir = File(context.filesDir, "samples").apply { mkdirs() }
        val sample1File = File(sampleDir, "Financial_Report_2026.pdf")
        val sample2File = File(sampleDir, "Master_Services_Contract.pdf")
        val sample3File = File(sampleDir, "Commercial_Invoice_INV-802.pdf")

        // v2 replaced the invoice's bank details with neutral sample values: rebuild old copies
        val marker = File(sampleDir, ".samples_v2")
        if (!marker.exists()) {
            sample3File.delete()
            marker.createNewFile()
        }

        if (!sample1File.exists()) {
            createFinancialReportPdf(sample1File)
        }
        if (!sample2File.exists()) {
            createContractPdf(sample2File)
        }
        if (!sample3File.exists()) {
            createInvoicePdf(sample3File)
        }

        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())

        return listOf(
            PdfDocumentItem(
                id = "sample_financial",
                title = "Financial Report Q3 2026",
                filePath = sample1File.absolutePath,
                pageCount = 2,
                fileSizeFormatted = "${sample1File.length() / 1024} KB",
                lastModifiedDate = dateStr,
                isSample = true,
                summary = "Quarterly financial summary with balance sheet, P&L, revenue breakdown and cash flows (Best for PDF to Excel)"
            ),
            PdfDocumentItem(
                id = "sample_contract",
                title = "Master Services Agreement",
                filePath = sample2File.absolutePath,
                pageCount = 2,
                fileSizeFormatted = "${sample2File.length() / 1024} KB",
                lastModifiedDate = dateStr,
                isSample = true,
                summary = "Legal enterprise agreement with articles, IP rights, confidentiality terms and signature section (Best for PDF to Word)"
            ),
            PdfDocumentItem(
                id = "sample_invoice",
                title = "Commercial Invoice #INV-802",
                filePath = sample3File.absolutePath,
                pageCount = 1,
                fileSizeFormatted = "${sample3File.length() / 1024} KB",
                lastModifiedDate = dateStr,
                isSample = true,
                summary = "Billing invoice with line items, quantities, hourly consulting rates, tax calculations and bank wire instructions"
            )
        )
    }

    private fun createFinancialReportPdf(outputFile: File) {
        val document = PdfDocument()

        // Page 1: Executive Overview & Income Statement
        val pageInfo1 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page1 = document.startPage(pageInfo1)
        drawFinancialPage1(page1.canvas)
        document.finishPage(page1)

        // Page 2: Balance Sheet & Capital Expenditures
        val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page2 = document.startPage(pageInfo2)
        drawFinancialPage2(page2.canvas)
        document.finishPage(page2)

        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
    }

    private fun drawFinancialPage1(canvas: Canvas) {
        // Background
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint().apply {
            color = Color.rgb(15, 23, 42) // Dark Slate
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 22f
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 11f
            isAntiAlias = true
        }
        val accentBar = Paint().apply {
            color = Color.rgb(2, 132, 199) // Sky Blue
        }
        val textPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // Top Header Accent
        canvas.drawRect(RectF(40f, 40f, 555f, 44f), accentBar)
        canvas.drawText("AURORA HOLDINGS CORP.", 40f, 70f, headerPaint)
        canvas.drawText("Quarterly Consolidated Statement of Earnings | Q3 Fiscal Year 2026", 40f, 88f, subPaint)
        canvas.drawText("Currency: USD (in thousands) | Reported under GAAP Standards", 40f, 102f, subPaint)

        // Divider
        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(40f, 115f, 555f, 115f, linePaint)

        // Section Title
        headerPaint.textSize = 14f
        headerPaint.color = Color.rgb(3, 105, 161)
        canvas.drawText("1. Income Statement Summary", 40f, 140f, headerPaint)

        // Draw Table
        var startY = 160f
        val tableHeaderPaint = Paint().apply {
            color = Color.rgb(241, 245, 249)
        }
        canvas.drawRoundRect(RectF(40f, startY, 555f, startY + 24f), 4f, 4f, tableHeaderPaint)

        boldPaint.textSize = 10f
        canvas.drawText("Revenue & Expense Category", 50f, startY + 16f, boldPaint)
        canvas.drawText("Q3 2026", 280f, startY + 16f, boldPaint)
        canvas.drawText("Q2 2026", 360f, startY + 16f, boldPaint)
        canvas.drawText("Q3 2025", 440f, startY + 16f, boldPaint)
        canvas.drawText("YoY %", 510f, startY + 16f, boldPaint)

        val tableRows = listOf(
            listOf("Cloud SaaS Subscriptions", "$ 124,580", "$ 110,240", "$ 92,400", "+ 34.8%"),
            listOf("Professional Services & Consulting", "$ 42,310", "$ 38,150", "$ 36,200", "+ 16.9%"),
            listOf("Enterprise Platform Licensing", "$ 88,940", "$ 82,600", "$ 74,100", "+ 20.0%"),
            listOf("Gross Total Revenues", "$ 255,830", "$ 230,990", "$ 202,700", "+ 26.2%"),
            listOf("Cost of Operations & Infrastructure", "$ 58,400", "$ 53,200", "$ 47,800", "+ 22.2%"),
            listOf("Gross Profit Margin (77.2%)", "$ 197,430", "$ 177,790", "$ 154,900", "+ 27.5%"),
            listOf("Research & Engineering (R&D)", "$ 48,250", "$ 44,100", "$ 39,500", "+ 22.1%"),
            listOf("Sales, Marketing & Expansion", "$ 52,180", "$ 49,600", "$ 45,200", "+ 15.4%"),
            listOf("General & Administrative (G&A)", "$ 21,300", "$ 20,400", "$ 19,100", "+ 11.5%"),
            listOf("Total Operating Expenses", "$ 121,730", "$ 114,100", "$ 103,800", "+ 17.3%"),
            listOf("Operating Income (EBIT)", "$ 75,700", "$ 63,690", "$ 51,100", "+ 48.1%"),
            listOf("Provision for Income Taxes", "$ 15,890", "$ 13,370", "$ 10,730", "+ 48.1%"),
            listOf("Net Comprehensive Income", "$ 59,810", "$ 50,320", "$ 40,370", "+ 48.2%")
        )

        startY += 26f
        val altRowPaint = Paint().apply { color = Color.rgb(248, 250, 252) }

        tableRows.forEachIndexed { idx, row ->
            val rowY = startY + (idx * 22f)
            val isTotal = idx == 3 || idx == 5 || idx == 9 || idx == 12
            if (isTotal) {
                canvas.drawRect(RectF(40f, rowY, 555f, rowY + 20f), Paint().apply {
                    color = Color.rgb(224, 242, 254) // Light Blue highlight
                })
            } else if (idx % 2 == 1) {
                canvas.drawRect(RectF(40f, rowY, 555f, rowY + 20f), altRowPaint)
            }

            val p = if (isTotal) boldPaint else textPaint
            canvas.drawText(row[0], 50f, rowY + 14f, p)
            canvas.drawText(row[1], 280f, rowY + 14f, p)
            canvas.drawText(row[2], 360f, rowY + 14f, p)
            canvas.drawText(row[3], 440f, rowY + 14f, p)
            canvas.drawText(row[4], 510f, rowY + 14f, p)
            canvas.drawLine(40f, rowY + 21f, 555f, rowY + 21f, linePaint)
        }

        // Summary Note
        val noteY = startY + (tableRows.size * 22f) + 30f
        headerPaint.textSize = 12f
        headerPaint.color = Color.rgb(15, 23, 42)
        canvas.drawText("Key Observations for Analysts:", 40f, noteY, headerPaint)

        textPaint.textSize = 9.5f
        canvas.drawText("• Operating margin expanded by 420 basis points YoY driven by AI automation efficiencies.", 40f, noteY + 18f, textPaint)
        canvas.drawText("• Free cash flow generation totaled $64.2 million during the third quarter.", 40f, noteY + 34f, textPaint)
        canvas.drawText("• Full year forward revenue outlook increased to $1.02B - $1.05B.", 40f, noteY + 50f, textPaint)

        // Footer
        canvas.drawText("Page 1 of 2 | Aurora Holdings Confidential Internal", 40f, 800f, subPaint)
        canvas.drawText("Generated via PDF Studio 3D", 430f, 800f, subPaint)
    }

    private fun drawFinancialPage2(canvas: Canvas) {
        canvas.drawColor(Color.WHITE)
        val headerPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 18f
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        canvas.drawText("2. Consolidated Balance Sheet & Asset Valuation", 40f, 60f, headerPaint)

        var startY = 90f
        val tableHeaderPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        canvas.drawRoundRect(RectF(40f, startY, 555f, startY + 24f), 4f, 4f, tableHeaderPaint)

        canvas.drawText("Assets & Capital Structure", 50f, startY + 16f, boldPaint)
        canvas.drawText("Sept 30, 2026", 320f, startY + 16f, boldPaint)
        canvas.drawText("Dec 31, 2025", 440f, startY + 16f, boldPaint)

        val balanceSheet = listOf(
            listOf("Cash & Cash Equivalents", "$ 312,450", "$ 245,800"),
            listOf("Short-term Marketable Securities", "$ 185,200", "$ 160,000"),
            listOf("Accounts Receivable (Net of Allowance)", "$ 98,400", "$ 84,300"),
            listOf("Prepaid Expenses & Other Current Assets", "$ 24,150", "$ 18,900"),
            listOf("Total Current Assets", "$ 620,200", "$ 509,000"),
            listOf("Property, Equipment & Datacenter Tech", "$ 248,600", "$ 215,400"),
            listOf("Goodwill & Intangibles", "$ 142,300", "$ 142,300"),
            listOf("Long-term Strategic Investments", "$ 84,500", "$ 78,000"),
            listOf("Total Assets", "$ 1,095,600", "$ 944,700"),
            listOf("Current Liabilities & Accounts Payable", "$ 114,800", "$ 98,200"),
            listOf("Deferred Cloud Revenue Obligations", "$ 88,300", "$ 72,500"),
            listOf("Long-term Debt Financing", "$ 220,000", "$ 250,000"),
            listOf("Total Stockholders' Equity", "$ 672,500", "$ 524,000"),
            listOf("Total Liabilities & Equity", "$ 1,095,600", "$ 944,700")
        )

        startY += 26f
        balanceSheet.forEachIndexed { idx, row ->
            val rowY = startY + (idx * 24f)
            val isTotal = idx == 4 || idx == 8 || idx == 13
            if (isTotal) {
                canvas.drawRect(RectF(40f, rowY, 555f, rowY + 22f), Paint().apply {
                    color = Color.rgb(238, 242, 255)
                })
            }
            val p = if (isTotal) boldPaint else textPaint
            canvas.drawText(row[0], 50f, rowY + 15f, p)
            canvas.drawText(row[1], 320f, rowY + 15f, p)
            canvas.drawText(row[2], 440f, rowY + 15f, p)
            canvas.drawLine(40f, rowY + 23f, 555f, rowY + 23f, linePaint)
        }

        // Certification stamp box at bottom
        val stampBox = RectF(40f, 600f, 555f, 740f)
        canvas.drawRoundRect(stampBox, 8f, 8f, Paint().apply {
            color = Color.rgb(248, 250, 252)
        })
        canvas.drawRoundRect(stampBox, 8f, 8f, Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        })

        headerPaint.textSize = 12f
        canvas.drawText("CERTIFICATE OF AUDIT VERIFICATION", 60f, 630f, headerPaint)
        textPaint.textSize = 9.5f
        canvas.drawText("We hereby attest that the consolidated financial reports fairly represent the financial", 60f, 650f, textPaint)
        canvas.drawText("position of the company in accordance with accepted international accounting standards.", 60f, 665f, textPaint)
        canvas.drawText("Chief Financial Officer: Marcus Vance, CPA | Date: October 08, 2026", 60f, 700f, boldPaint)

        // Footer
        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
            isAntiAlias = true
        }
        canvas.drawText("Page 2 of 2 | Aurora Holdings Confidential Internal", 40f, 800f, subPaint)
    }

    private fun createContractPdf(outputFile: File) {
        val document = PdfDocument()

        // Page 1
        val pageInfo1 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page1 = document.startPage(pageInfo1)
        drawContractPage1(page1.canvas)
        document.finishPage(page1)

        // Page 2
        val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page2 = document.startPage(pageInfo2)
        drawContractPage2(page2.canvas)
        document.finishPage(page2)

        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
    }

    private fun drawContractPage1(canvas: Canvas) {
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 20f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10.5f
            isAntiAlias = true
        }

        canvas.drawText("MASTER PROFESSIONAL SERVICES AGREEMENT", 60f, 70f, titlePaint)
        canvas.drawText("Document Reference: MSA-2026-OCT-994", 60f, 90f, bodyPaint)

        canvas.drawLine(60f, 105f, 535f, 105f, Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        })

        var y = 130f
        canvas.drawText("This Master Professional Services Agreement (\"Agreement\") is entered into as of October 1, 2026", 60f, y, bodyPaint); y += 18f
        canvas.drawText("by and between NEXUS DIGITAL SYSTEMS LLC (\"Provider\"), and PACIFIC HORIZONS INC (\"Client\").", 60f, y, bodyPaint); y += 28f

        canvas.drawText("ARTICLE 1: SCOPE OF SERVICES", 60f, y, sectionPaint); y += 18f
        canvas.drawText("1.1 Scope. Provider shall provide software architecture, cloud deployment, and system maintenance", 60f, y, bodyPaint); y += 16f
        canvas.drawText("services in accordance with statements of work executed under this Agreement.", 60f, y, bodyPaint); y += 16f
        canvas.drawText("1.2 Standard of Performance. Provider warrants that all services shall be executed with professional", 60f, y, bodyPaint); y += 16f
        canvas.drawText("diligence and conformity with prevailing industry software engineering standards.", 60f, y, bodyPaint); y += 28f

        canvas.drawText("ARTICLE 2: FEES AND PAYMENT TERMS", 60f, y, sectionPaint); y += 18f
        canvas.drawText("2.1 Compensation. Client shall pay Provider fees at the agreed rate of $225.00 per engineer hour.", 60f, y, bodyPaint); y += 16f
        canvas.drawText("2.2 Invoicing. Invoices shall be delivered bi-weekly and payable Net 30 days from invoice delivery.", 60f, y, bodyPaint); y += 16f
        canvas.drawText("2.3 Late Penalties. Overdue amounts will accrue interest at 1.5% per month or maximum legal rate.", 60f, y, bodyPaint); y += 28f

        canvas.drawText("ARTICLE 3: INTELLECTUAL PROPERTY RIGHTS", 60f, y, sectionPaint); y += 18f
        canvas.drawText("3.1 Work for Hire. All custom deliverables developed exclusively for Client shall constitute work", 60f, y, bodyPaint); y += 16f
        canvas.drawText("made for hire, and ownership shall vest fully in Client upon receipt of payment in full.", 60f, y, bodyPaint); y += 16f
        canvas.drawText("3.2 Pre-Existing IP. Provider retains exclusive ownership of pre-existing toolkits and libraries.", 60f, y, bodyPaint); y += 28f

        canvas.drawText("ARTICLE 4: CONFIDENTIALITY AND NON-DISCLOSURE", 60f, y, sectionPaint); y += 18f
        canvas.drawText("4.1 Confidential Information. Each party agrees to safeguard proprietary technical and business data", 60f, y, bodyPaint); y += 16f
        canvas.drawText("using the same degree of care it exercises for its own confidential assets (at least reasonable care).", 60f, y, bodyPaint); y += 16f
        canvas.drawText("4.2 Term of Obligation. Confidentiality obligations shall persist for 5 years post termination.", 60f, y, bodyPaint)

        // Footer
        canvas.drawText("Page 1 of 2 | Nexus Digital Systems Agreement", 60f, 800f, bodyPaint)
    }

    private fun drawContractPage2(canvas: Canvas) {
        canvas.drawColor(Color.WHITE)
        val sectionPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 12f
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10.5f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        var y = 70f
        canvas.drawText("ARTICLE 5: TERM AND TERMINATION", 60f, y, sectionPaint); y += 18f
        canvas.drawText("5.1 Term. This Agreement shall commence on October 1, 2026 and continue for 24 months.", 60f, y, bodyPaint); y += 16f
        canvas.drawText("5.2 Termination for Convenience. Either party may terminate with 30 days prior written notice.", 60f, y, bodyPaint); y += 16f
        canvas.drawText("5.3 Termination for Cause. Immediate termination upon uncured material breach within 15 days.", 60f, y, bodyPaint); y += 35f

        canvas.drawText("ARTICLE 6: LIMITATION OF LIABILITY", 60f, y, sectionPaint); y += 18f
        canvas.drawText("EXCEPT FOR BREACHES OF SECTION 4 (CONFIDENTIALITY), NEITHER PARTY SHALL BE LIABLE", 60f, y, bodyPaint); y += 16f
        canvas.drawText("FOR INDIRECT, INCIDENTAL, CONSEQUENTIAL OR PUNITIVE DAMAGES ARISING FROM THIS AGREEMENT.", 60f, y, bodyPaint); y += 45f

        // Signature blocks
        canvas.drawText("IN WITNESS WHEREOF, the parties hereto have executed this Agreement by their authorized officers.", 60f, y, boldPaint); y += 40f

        // Box 1: Provider
        canvas.drawRect(RectF(60f, y, 270f, y + 140f), Paint().apply {
            color = Color.rgb(248, 250, 252)
        })
        canvas.drawRect(RectF(60f, y, 270f, y + 140f), Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
        })
        canvas.drawText("PROVIDER:", 75f, y + 25f, boldPaint)
        canvas.drawText("Nexus Digital Systems LLC", 75f, y + 42f, bodyPaint)
        canvas.drawLine(75f, y + 90f, 255f, y + 90f, Paint().apply { color = Color.GRAY })
        canvas.drawText("Authorized Signature", 75f, y + 106f, bodyPaint)
        canvas.drawText("Name: Dr. Elena Vance, CTO", 75f, y + 124f, bodyPaint)

        // Box 2: Client
        canvas.drawRect(RectF(310f, y, 520f, y + 140f), Paint().apply {
            color = Color.rgb(248, 250, 252)
        })
        canvas.drawRect(RectF(310f, y, 520f, y + 140f), Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
        })
        canvas.drawText("CLIENT:", 325f, y + 25f, boldPaint)
        canvas.drawText("Pacific Horizons Inc.", 325f, y + 42f, bodyPaint)
        canvas.drawLine(325f, y + 90f, 505f, y + 90f, Paint().apply { color = Color.GRAY })
        canvas.drawText("Authorized Signature", 325f, y + 106f, bodyPaint)
        canvas.drawText("Name: Arthur Sterling, CEO", 325f, y + 124f, bodyPaint)

        // Footer
        canvas.drawText("Page 2 of 2 | Nexus Digital Systems Agreement", 60f, 800f, bodyPaint)
    }

    private fun createInvoicePdf(outputFile: File) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)

        val brandPaint = Paint().apply {
            color = Color.rgb(220, 38, 38) // Crimson
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 24f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            isAntiAlias = true
        }

        // Brand Banner
        canvas.drawText("INVOICE", 40f, 65f, brandPaint)
        canvas.drawText("Invoice Number: INV-802-2026", 40f, 85f, boldPaint)
        canvas.drawText("Issue Date: October 12, 2026 | Due Date: November 11, 2026", 40f, 100f, subPaint)

        // Bill From / Bill To Cards
        val cardPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val strokePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
        }

        canvas.drawRoundRect(RectF(40f, 120f, 280f, 200f), 6f, 6f, cardPaint)
        canvas.drawRoundRect(RectF(40f, 120f, 280f, 200f), 6f, 6f, strokePaint)
        canvas.drawText("BILLED FROM:", 55f, 140f, boldPaint)
        canvas.drawText("CloudMatrix Solutions Global", 55f, 156f, textPaint)
        canvas.drawText("400 Sample Avenue, Suite 12, Seattle WA", 55f, 172f, subPaint)
        canvas.drawText("Tax ID / EIN: 82-4910283", 55f, 188f, subPaint)

        canvas.drawRoundRect(RectF(300f, 120f, 555f, 200f), 6f, 6f, cardPaint)
        canvas.drawRoundRect(RectF(300f, 120f, 555f, 200f), 6f, 6f, strokePaint)
        canvas.drawText("BILLED TO (CLIENT):", 315f, 140f, boldPaint)
        canvas.drawText("Quantum Dynamics Laboratories", 315f, 156f, textPaint)
        canvas.drawText("100 Innovation Parkway, Cambridge MA", 315f, 172f, subPaint)
        canvas.drawText("Attn: Accounts Payable Department", 315f, 188f, subPaint)

        // Line Items Table
        var startY = 225f
        canvas.drawRoundRect(RectF(40f, startY, 555f, startY + 24f), 4f, 4f, Paint().apply {
            color = Color.rgb(241, 245, 249)
        })
        canvas.drawText("Item Description", 50f, startY + 16f, boldPaint)
        canvas.drawText("Hours/Qty", 320f, startY + 16f, boldPaint)
        canvas.drawText("Unit Rate", 400f, startY + 16f, boldPaint)
        canvas.drawText("Total (USD)", 480f, startY + 16f, boldPaint)

        val items = listOf(
            listOf("Cloud Architecture Strategy & Migration", "40 hrs", "$ 220.00", "$ 8,800.00"),
            listOf("Kubernetes Cluster Hardening & Security", "32 hrs", "$ 195.00", "$ 6,240.00"),
            listOf("Microservices API Gateway Deployment", "28 hrs", "$ 190.00", "$ 5,320.00"),
            listOf("Automated CI/CD Pipeline Integration", "20 hrs", "$ 180.00", "$ 3,600.00"),
            listOf("Enterprise High-Availability SLA Support", "1 month", "$ 1,500.00", "$ 1,500.00")
        )

        startY += 26f
        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        items.forEachIndexed { idx, itm ->
            val rowY = startY + (idx * 26f)
            if (idx % 2 == 1) {
                canvas.drawRect(RectF(40f, rowY, 555f, rowY + 24f), cardPaint)
            }
            canvas.drawText(itm[0], 50f, rowY + 16f, textPaint)
            canvas.drawText(itm[1], 320f, rowY + 16f, textPaint)
            canvas.drawText(itm[2], 400f, rowY + 16f, textPaint)
            canvas.drawText(itm[3], 480f, rowY + 16f, boldPaint)
            canvas.drawLine(40f, rowY + 25f, 555f, rowY + 25f, linePaint)
        }

        // Totals Calculation Box
        val totalY = startY + (items.size * 26f) + 15f
        canvas.drawText("Subtotal Amount:", 350f, totalY + 16f, textPaint)
        canvas.drawText("$ 25,460.00", 480f, totalY + 16f, boldPaint)

        canvas.drawText("State Sales Tax (6.5%):", 350f, totalY + 36f, textPaint)
        canvas.drawText("$ 1,654.90", 480f, totalY + 36f, textPaint)

        canvas.drawRect(RectF(340f, totalY + 48f, 555f, totalY + 80f), Paint().apply {
            color = Color.rgb(254, 242, 242)
        })
        val bigTotalPaint = Paint().apply {
            color = Color.rgb(185, 28, 28)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("TOTAL BALANCE DUE:", 350f, totalY + 68f, bigTotalPaint)
        canvas.drawText("$ 27,114.90", 475f, totalY + 68f, bigTotalPaint)

        // Payment Info
        canvas.drawText("Payment Instructions (Direct Wire / ACH):", 40f, totalY + 120f, boldPaint)
        canvas.drawText("Bank: Pacific Commercial Reserve Bank | Routing / ABA: 000000000 (sample)", 40f, totalY + 138f, subPaint)
        canvas.drawText("Beneficiary: CloudMatrix Global Inc. | Account #: 000-00000-00 (sample)", 40f, totalY + 154f, subPaint)
        canvas.drawText("Thank you for choosing CloudMatrix Solutions!", 40f, totalY + 190f, boldPaint)

        document.finishPage(page)
        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
    }
}
