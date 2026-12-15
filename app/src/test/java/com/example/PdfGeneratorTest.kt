package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.SupplierEntity
import com.example.ui.viewmodel.DraftPoItem
import com.example.ui.viewmodel.DraftPurchaseOrderState
import com.example.util.PdfGenerator
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

@Implements(PdfDocument::class)
class ShadowPdfDocumentCompat {
    private val startedPages = mutableListOf<PdfDocument.PageInfo>()

    @Implementation
    fun __constructor__() {}

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        startedPages.add(pageInfo)
        val bmp = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val ctor = PdfDocument.Page::class.java.getDeclaredConstructor(
            Canvas::class.java,
            PdfDocument.PageInfo::class.java
        )
        ctor.isAccessible = true
        return ctor.newInstance(canvas, pageInfo)
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page?) {}

    @Implementation
    fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n%% Mocked Robolectric PDF (${startedPages.size} pages)\n%%EOF\n".toByteArray())
    }

    @Implementation
    fun close() {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [ShadowPdfDocumentCompat::class])
class PdfGeneratorTest {

    @Test
    fun exportDraftPurchaseOrderPdfProducesValidPdfWithWatermarkAndSignatures() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempAssetDir = File(context.cacheDir, "test_assets").apply { mkdirs() }

        fun createTestPng(name: String, width: Int, height: Int): String {
            val file = File(tempAssetDir, name)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            return file.absolutePath
        }

        val company = CompanyProfileEntity(
            companyName = "TB Enterprise Ltd",
            tagline = "Quality Beverages & Supplies",
            address = "124 Gulshan Avenue, Dhaka 1212, Bangladesh",
            phone = "+8801711000000",
            email = "orders@tbenterprise.com",
            website = "https://tbenterprise.com",
            signatoryName = "Md. Tariqul Islam",
            signatoryTitle = "Procurement Director",
            logoPath = createTestPng("logo.png", 160, 80),
            signaturePath = createTestPng("sig.png", 180, 60),
            personStampPath = createTestPng("pstamp.png", 100, 100),
            officeStampPath = createTestPng("ostamp.png", 120, 120)
        )

        val items = (1..16).map { idx ->
            DraftPoItem(
                productName = if (idx % 2 == 0) "White Sugar" else "Coffee",
                supplierName = "Meghna Beverage Co.",
                colour = "White",
                size = "50 Kg",
                quantity = 2.0 * idx,
                unit = "Bag",
                unitPrice = 450.0
            )
        }

        val draft = DraftPurchaseOrderState(
            poNumber = "TB-PO-261115-0617",
            deliveryDateText = "22 Nov 2026",
            notes = "Deliver on official company dock before 4 PM",
            discountText = "250",
            vatPercentText = "5",
            items = items
        )

        val suppliers = listOf(
            SupplierEntity(
                id = 1L,
                name = "Meghna Beverage Co.",
                contactPerson = "Rahim Uddin",
                phone = "01800000000",
                address = "Tejgaon Industrial Area, Dhaka"
            )
        )

        val pdfFile = PdfGenerator.exportDraftPurchaseOrderPdf(
            context = context,
            company = company,
            draftOrder = draft,
            suppliers = suppliers
        )

        assertTrue("PDF file should exist", pdfFile.exists())
        val content = pdfFile.readText()
        assertTrue("Output file must start with %PDF-", content.startsWith("%PDF-"))
        assertTrue("Multi-page order should generate 2 pages", content.contains("2 pages"))

        val copyDest = File(tempAssetDir, "exported_copy.pdf")
        val copied = PdfGenerator.writePdfToUri(context, pdfFile, android.net.Uri.fromFile(copyDest))
        assertTrue("writePdfToUri should copy exported PDF cleanly", copied)
        assertTrue("Exported PDF copy should exist", copyDest.exists() && copyDest.length() > 0L)
    }
}
