package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.PaymentTermOptions
import com.example.data.local.PurchaseOrderEntity
import com.example.data.local.PurchaseOrderItemEntity
import com.example.data.local.SupplierEntity
import com.example.ui.viewmodel.DraftPurchaseOrderState
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

object PdfGenerator {

    private const val PAGE_WIDTH = 595  // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points

    private val PAD_DEEP_NAVY = Color.parseColor("#00216B")
    private val PAD_ROYAL_BLUE = Color.parseColor("#0848B5")
    private val PAD_ELECTRIC_BLUE = Color.parseColor("#0D7BFF")
    private val PAD_CYAN_RIM = Color.parseColor("#66C8FF")
    private val PAD_ICE_BG = Color.parseColor("#F3F9FF")
    private val PAD_ICE_BORDER = Color.parseColor("#88C8FA")
    private val PAD_FIELD_BORDER = Color.parseColor("#8DBBE8")
    private val PAD_LABEL_NAVY = Color.parseColor("#00246E")
    private val PAD_CRIMSON = Color.parseColor("#C40018")
    private val PAD_BRIGHT_RED = Color.parseColor("#FF1A2A")
    private val PAD_GREEN_CHECK = Color.parseColor("#1DB935")

    fun exportDraftPurchaseOrderPdf(
        context: Context,
        company: CompanyProfileEntity,
        draftOrder: DraftPurchaseOrderState,
        suppliers: List<SupplierEntity>,
        exactLocation: String = "",
        paymentTerm: String = ""
    ): File {
        val orderEntity = PurchaseOrderEntity(
            id = draftOrder.editingPoId,
            poNumber = draftOrder.poNumber,
            orderDateMillis = draftOrder.orderDateMillis,
            deliveryDateText = draftOrder.deliveryDateText,
            notes = draftOrder.notes,
            discountAmount = draftOrder.discountAmount,
            vatPercent = draftOrder.vatPercent,
            paymentTerm = PaymentTermOptions.normalize(
                paymentTerm.ifBlank { draftOrder.paymentTerm }
            ).ifBlank { "Bank" }
        )
        val itemEntities = draftOrder.items.map {
            PurchaseOrderItemEntity(
                poId = draftOrder.editingPoId,
                productName = it.productName,
                supplierId = it.supplierId,
                supplierName = it.supplierName,
                colour = it.colour,
                size = it.size,
                quantity = it.quantity,
                unit = it.unit,
                unitPrice = it.unitPrice
            )
        }
        val stackedDates = CalendarFormatter.formatStackedDates(draftOrder.orderDateMillis)
        return createOfficialPadPdf(
            context = context,
            company = company,
            order = orderEntity,
            items = itemEntities,
            suppliers = suppliers,
            stackedDates = stackedDates,
            exactLocation = exactLocation,
            paymentTerm = paymentTerm
        )
    }

    fun writePdfToUri(context: Context, pdfFile: File, destinationUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                FileInputStream(pdfFile).use { input ->
                    input.copyTo(output)
                }
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun createOfficialPadPdf(
        context: Context,
        company: CompanyProfileEntity,
        order: PurchaseOrderEntity,
        items: List<PurchaseOrderItemEntity>,
        suppliers: List<SupplierEntity>,
        stackedDates: StackedDateInfo,
        exactLocation: String = "",
        paymentTerm: String = ""
    ): File {
        val pdfDocument = PdfDocument()
        val customLogoBitmap = loadCustomLogoBitmap(company.logoPath)
        val bannerBitmap = loadDrawableBitmap(context, R.drawable.official_pad_banner)
        val waveBitmap = loadDrawableBitmap(context, R.drawable.official_pad_footer_wave)
        val calcBitmap = loadDrawableBitmap(context, R.drawable.official_pad_calc)
        val togetherBitmap = loadDrawableBitmap(context, R.drawable.official_pad_together)
        val bengaliTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
        }.getOrNull() ?: Typeface.DEFAULT

        val rowsPerFirstPage = 8
        val rowsPerNextPage = 18
        val chunks = mutableListOf<List<PurchaseOrderItemEntity>>()
        if (items.isEmpty()) {
            chunks.add(emptyList())
        } else {
            chunks.add(items.take(rowsPerFirstPage))
            var remaining = items.drop(rowsPerFirstPage)
            while (remaining.isNotEmpty()) {
                chunks.add(remaining.take(rowsPerNextPage))
                remaining = remaining.drop(rowsPerNextPage)
            }
        }

        val distinctSuppliers = items.map { it.supplierName }.filter { it.isNotBlank() }.distinct()
        val firstSupplierId = items.firstOrNull { it.supplierId != null }?.supplierId
        val primarySupplier = firstSupplierId?.let { id ->
            suppliers.find { it.id == id }
        } ?: distinctSuppliers.firstOrNull()?.let { name ->
            suppliers.find { it.name.equals(name, ignoreCase = true) }
        }
        val resolvedPaymentTerm = PaymentTermOptions.normalize(
            paymentTerm.ifBlank { order.paymentTerm }
        ).ifBlank { "Bank" }
        // Strictly use address from Company Settings (no live GPS location on Official Pad / PDF)
        val configuredCompanyAddress = company.address.trim()
        val totalPages = chunks.size

        chunks.forEachIndexed { pageIndex, pageItems ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            // Page ice-blue glossy base + royal-blue rounded outer frame
            canvas.drawColor(Color.WHITE)
            val pageBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, PAGE_HEIGHT.toFloat(),
                    intArrayOf(Color.parseColor("#E9F4FF"), Color.parseColor("#FAFDFF"), Color.parseColor("#E9F4FF")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            val outerRect = RectF(14f, 14f, PAGE_WIDTH - 14f, PAGE_HEIGHT - 14f)
            canvas.drawRoundRect(outerRect, 12f, 12f, pageBgPaint)
            canvas.drawRoundRect(
                outerRect,
                12f,
                12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = PAD_ROYAL_BLUE
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                }
            )

            var y = 16f
            if (pageIndex == 0) {
                y = drawHeroBannerAndHeader(
                    canvas = canvas,
                    bannerBitmap = bannerBitmap,
                    customLogoBitmap = customLogoBitmap,
                    company = company,
                    order = order,
                    stackedDates = stackedDates,
                    bengaliTypeface = bengaliTypeface,
                    resolvedBranch = configuredCompanyAddress,
                    startY = y
                )
                y = drawSupplierAndDeliveryCards(
                    canvas = canvas,
                    primarySupplier = primarySupplier,
                    supplierNames = distinctSuppliers,
                    deliveryLocation = configuredCompanyAddress,
                    expectedDelivery = order.deliveryDateText,
                    paymentTerm = resolvedPaymentTerm,
                    startY = y + 6f
                )
            } else {
                val contPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = PAD_LABEL_NAVY
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val contPrefix = company.companyName.trim().ifBlank { "Purchase Order" }
                canvas.drawText(
                    "$contPrefix — PO #${order.poNumber} (Page ${pageIndex + 1} of $totalPages)",
                    22f,
                    y + 14f,
                    contPaint
                )
                y += 24f
            }

            val startSerial = if (pageIndex == 0) 1 else rowsPerFirstPage + (pageIndex - 1) * rowsPerNextPage + 1
            val isLastPage = pageIndex == chunks.lastIndex
            val minRows = if (pageIndex == 0) 8 else pageItems.size.coerceAtLeast(1)

            y = drawOfficialPadTable(
                canvas = canvas,
                items = pageItems,
                startSerial = startSerial,
                minRows = minRows,
                customLogoBitmap = customLogoBitmap,
                companyName = company.companyName,
                tagline = company.tagline,
                startY = y + 6f
            )

            if (isLastPage) {
                drawLowerSectionsAndFooter(
                    canvas = canvas,
                    company = company,
                    order = order,
                    allItems = items,
                    calcBitmap = calcBitmap,
                    togetherBitmap = togetherBitmap,
                    waveBitmap = waveBitmap,
                    paymentTerm = resolvedPaymentTerm,
                    startY = y + 8f
                )
            }

            val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_LABEL_NAVY
                textSize = 6.5f
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Page ${pageIndex + 1} of $totalPages", PAGE_WIDTH - 22f, PAGE_HEIGHT - 19f, pageNumPaint)

            pdfDocument.finishPage(page)
        }

        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safePo = order.poNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(pdfDir, "PO_${safePo}.pdf")
        FileOutputStream(outFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()
        return outFile
    }

    private fun drawHeroBannerAndHeader(
        canvas: Canvas,
        bannerBitmap: Bitmap?,
        customLogoBitmap: Bitmap?,
        company: CompanyProfileEntity,
        order: PurchaseOrderEntity,
        stackedDates: StackedDateInfo,
        bengaliTypeface: Typeface,
        resolvedBranch: String,
        startY: Float
    ): Float {
        val leftX = 16f
        val rightX = PAGE_WIDTH - 16f
        val bannerW = rightX - leftX
        val bannerH = bannerW * (326f / 1024f) // balanced fit for clean 1024x370 hero banner on A4

        val activeLogoBmp = customLogoBitmap?.takeIf { it.width > 1 && it.height > 1 }
        val compName = company.companyName.trim()
        val cleanTagline = company.tagline.trim()

        if (bannerBitmap != null && bannerBitmap.width > 1 && bannerBitmap.height > 1) {
            canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(
                    RectF(leftX, startY, rightX, startY + bannerH),
                    floatArrayOf(10f, 10f, 10f, 10f, 0f, 0f, 0f, 0f),
                    android.graphics.Path.Direction.CW
                )
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(bannerBitmap, null, RectF(leftX, startY, rightX, startY + bannerH), Paint(Paint.ANTI_ALIAS_FLAG))

            // Top-left Company Logo + LARGE & BOLD Company Name + Tagline (only when configured in Settings)
            if (activeLogoBmp != null || compName.isNotBlank() || cleanTagline.isNotBlank()) {
                val slotLeft = leftX + bannerW * 0.03f
                val slotRight = leftX + bannerW * 0.34f
                val brandCenterX = (slotLeft + slotRight) / 2f
                val logoBottomY = startY + bannerH * (if (cleanTagline.isNotBlank()) 0.50f else 0.56f)
                if (activeLogoBmp != null) {
                    drawBitmapFitCenter(
                        canvas = canvas,
                        bitmap = activeLogoBmp,
                        bounds = RectF(slotLeft + 12f, startY + bannerH * 0.06f, slotRight - 12f, logoBottomY),
                        paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    )
                }

                val nameY = if (activeLogoBmp != null) logoBottomY + 15f else startY + bannerH * 0.44f
                if (compName.isNotBlank()) {
                    val nameFontSize = when {
                        compName.length > 26 -> 10.5f
                        compName.length > 18 -> 12.2f
                        else -> 14.2f
                    }
                    val nameHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = nameFontSize
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        style = Paint.Style.STROKE
                        strokeWidth = 2.6f
                    }
                    val nameFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = PAD_DEEP_NAVY
                        textSize = nameFontSize
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    canvas.drawText(compName.take(30), brandCenterX, nameY, nameHaloPaint)
                    canvas.drawText(compName.take(30), brandCenterX, nameY, nameFillPaint)
                }

                if (cleanTagline.isNotBlank()) {
                    val tagY = if (compName.isNotBlank()) nameY + 12.5f else nameY
                    val tagHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        textSize = 8.4f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                        style = Paint.Style.STROKE
                        strokeWidth = 1.8f
                    }
                    val tagFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = PAD_CRIMSON
                        textSize = 8.4f
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
                    }
                    canvas.drawText(cleanTagline.take(38), brandCenterX, tagY, tagHaloPaint)
                    canvas.drawText(cleanTagline.take(38), brandCenterX, tagY, tagFillPaint)
                }
            }

            // All 5 Product Packaging Imprints (Logo + NORMAL-weight Company Name + Tagline)
            drawPackagingItemImprint(
                canvas, leftX, startY, bannerW, bannerH,
                x0 = 0.380f, y0 = 0.54f, x1 = 0.462f, y1 = 0.82f,
                logo = activeLogoBmp, companyName = compName, tagline = cleanTagline,
                inkColor = PAD_DEEP_NAVY, softBacking = false
            )
            drawPackagingItemImprint(
                canvas, leftX, startY, bannerW, bannerH,
                x0 = 0.468f, y0 = 0.54f, x1 = 0.556f, y1 = 0.82f,
                logo = activeLogoBmp, companyName = compName, tagline = cleanTagline,
                inkColor = Color.parseColor("#1E1106"), softBacking = false
            )
            drawPackagingItemImprint(
                canvas, leftX, startY, bannerW, bannerH,
                x0 = 0.558f, y0 = 0.58f, x1 = 0.632f, y1 = 0.88f,
                logo = activeLogoBmp, companyName = compName, tagline = cleanTagline,
                inkColor = PAD_DEEP_NAVY, softBacking = false
            )
            drawPackagingItemImprint(
                canvas, leftX, startY, bannerW, bannerH,
                x0 = 0.648f, y0 = 0.61f, x1 = 0.740f, y1 = 0.89f,
                logo = activeLogoBmp, companyName = compName, tagline = cleanTagline,
                inkColor = Color.parseColor("#0A2458"), softBacking = true
            )
            drawPackagingItemImprint(
                canvas, leftX, startY, bannerW, bannerH,
                x0 = 0.866f, y0 = 0.50f, x1 = 0.966f, y1 = 0.79f,
                logo = activeLogoBmp, companyName = compName, tagline = cleanTagline,
                inkColor = Color.parseColor("#1E1106"), softBacking = false
            )

            canvas.restore()
        } else {
            val headerFallback = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_ROYAL_BLUE
            }
            canvas.drawRoundRect(RectF(leftX, startY, rightX, startY + 70f), 10f, 10f, headerFallback)
            if (activeLogoBmp != null) {
                drawBitmapFitCenter(
                    canvas = canvas,
                    bitmap = activeLogoBmp,
                    bounds = RectF(leftX + 12f, startY + 8f, leftX + 64f, startY + 62f),
                    paint = Paint(Paint.ANTI_ALIAS_FLAG)
                )
            }
            canvas.drawText(
                compName.ifBlank { "Purchase Order" },
                leftX + if (activeLogoBmp != null) 74f else 16f,
                startY + 40f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 16f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )
        }

        // Sleek glowing blue metallic wave ribbon directly beneath banner
        val stripTop = startY + bannerH
        val stripBottom = stripTop + 54f
        canvas.drawRect(
            RectF(leftX, stripTop, rightX, stripBottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    leftX, stripTop, rightX, stripTop,
                    intArrayOf(
                        Color.parseColor("#001C5E"),
                        Color.parseColor("#0754D4"),
                        Color.parseColor("#9AD9FF"),
                        Color.parseColor("#0B5AD9"),
                        Color.parseColor("#001C5E")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Left Pill
        val pillRect = RectF(22f, stripTop + 6f, 274f, stripBottom - 6f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                pillRect.left, pillRect.top, pillRect.right, pillRect.top,
                intArrayOf(PAD_DEEP_NAVY, PAD_ROYAL_BLUE, PAD_DEEP_NAVY),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(pillRect, 22f, 22f, pillPaint)
        canvas.drawRoundRect(
            pillRect,
            22f,
            22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
            }
        )

        // Glowing cart orb inside left pill
        val orbCx = pillRect.left + 22f
        val orbCy = pillRect.centerY()
        canvas.drawCircle(orbCx, orbCy, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAD_ELECTRIC_BLUE })
        canvas.drawCircle(
            orbCx,
            orbCy,
            16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
        )
        canvas.drawText(
            "PO",
            orbCx,
            orbCy + 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        canvas.drawText(
            "PURCHASE ORDER",
            pillRect.left + 46f,
            pillRect.top + 21f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawText(
            "ক্রয় আদেশ | Purchase Order",
            pillRect.left + 46f,
            pillRect.top + 34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D6EEFF")
                textSize = 8.2f
                typeface = bengaliTypeface
            }
        )

        // Right Meta Box (PO No, Order Date, Branch)
        val metaRect = RectF(362f, stripTop, PAGE_WIDTH - 22f, stripBottom)
        canvas.drawRoundRect(
            metaRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    metaRect.left, metaRect.top, metaRect.left, metaRect.bottom,
                    intArrayOf(Color.parseColor("#001C5E"), Color.parseColor("#05338F"), Color.parseColor("#001C5E")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            metaRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 1.3f
            }
        )

        val metaRows = listOf(
            "PO No" to order.poNumber,
            "Order Date" to stackedDates.englishDate,
            "Branch" to resolvedBranch
        )
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_LABEL_NAVY
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        metaRows.forEachIndexed { idx, (lbl, v) ->
            val ry = metaRect.top + 5f + idx * 16.5f
            canvas.drawText("$lbl :", metaRect.left + 7f, ry + 10f, lblPaint)
            val boxRect = RectF(metaRect.left + 58f, ry + 1f, metaRect.right - 6f, ry + 13.5f)
            canvas.drawRoundRect(boxRect, 4f, 4f, whiteFill)
            canvas.drawText(v.take(30), boxRect.left + 4f, boxRect.top + 9.5f, valPaint)
        }

        // Bangla & Hijri date ribbon right beneath
        val dateRibbonY = stripBottom + 10f
        canvas.drawText(
            "${stackedDates.banglaDate}  •  ${stackedDates.hijriDateBangla}",
            PAGE_WIDTH - 22f,
            dateRibbonY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_LABEL_NAVY
                textSize = 7.6f
                textAlign = Paint.Align.RIGHT
                typeface = bengaliTypeface
            }
        )
        return dateRibbonY + 2f
    }

    private fun drawSupplierAndDeliveryCards(
        canvas: Canvas,
        primarySupplier: SupplierEntity?,
        supplierNames: List<String>,
        deliveryLocation: String,
        expectedDelivery: String,
        paymentTerm: String,
        startY: Float
    ): Float {
        val leftCardRect = RectF(20f, startY + 5f, 293f, startY + 90f)
        val rightCardRect = RectF(302f, startY + 5f, PAGE_WIDTH - 20f, startY + 90f)

        drawSectionCardFrame(canvas, leftCardRect, startY, "SUPPLIER INFORMATION")
        drawSectionCardFrame(canvas, rightCardRect, startY, "DELIVERY & PAYMENT DETAILS")

        val supDisplay = if (supplierNames.size > 1) {
            supplierNames.joinToString(", ")
        } else {
            primarySupplier?.name ?: supplierNames.firstOrNull().orEmpty()
        }

        val leftRows = listOf(
            "Supplier Name" to supDisplay,
            "Contact Person" to primarySupplier?.contactPerson.orEmpty(),
            "Phone" to primarySupplier?.phone.orEmpty(),
            "Email" to primarySupplier?.email.orEmpty(),
            "Address" to primarySupplier?.address.orEmpty()
        )
        leftRows.forEachIndexed { idx, (label, value) ->
            drawCardKeyValueRow(
                canvas = canvas,
                x = leftCardRect.left + 7f,
                rightX = leftCardRect.right - 7f,
                y = leftCardRect.top + 12f + idx * 14f,
                label = label,
                value = value,
                labelWidth = 68f
            )
        }

        val rightRows = listOf(
            "Delivery Location" to deliveryLocation,
            "Expected Delivery" to expectedDelivery,
            "Payment Terms" to paymentTerm,
            "Currency" to "BDT (৳)"
        )
        rightRows.forEachIndexed { idx, (label, value) ->
            drawCardKeyValueRow(
                canvas = canvas,
                x = rightCardRect.left + 7f,
                rightX = rightCardRect.right - 7f,
                y = rightCardRect.top + 14f + idx * 17f,
                label = label,
                value = value,
                labelWidth = 76f
            )
        }

        return leftCardRect.bottom
    }

    private fun drawSectionCardFrame(
        canvas: Canvas,
        cardRect: RectF,
        headerTop: Float,
        title: String
    ) {
        canvas.drawRoundRect(cardRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAD_ICE_BG })
        canvas.drawRoundRect(
            cardRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_ICE_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pillWidth = (textPaint.measureText(title) + 22f).coerceAtMost(cardRect.width() - 16f)
        val pillRect = RectF(cardRect.left, headerTop, cardRect.left + pillWidth, headerTop + 15f)
        canvas.drawRoundRect(
            pillRect,
            7f,
            7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pillRect.left, pillRect.top, pillRect.right, pillRect.top,
                    intArrayOf(PAD_DEEP_NAVY, PAD_ROYAL_BLUE),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            pillRect,
            7f,
            7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
        )
        canvas.drawText(title, pillRect.left + 8f, pillRect.top + 10.5f, textPaint)
    }

    private fun drawCardKeyValueRow(
        canvas: Canvas,
        x: Float,
        rightX: Float,
        y: Float,
        label: String,
        value: String,
        labelWidth: Float
    ) {
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_LABEL_NAVY
            textSize = 7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_LABEL_NAVY
            textSize = 6.9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, x, y + 8.5f, lblPaint)
        canvas.drawText(":", x + labelWidth - 4f, y + 8.5f, lblPaint)
        val box = RectF(x + labelWidth + 2f, y, rightX, y + 12f)
        canvas.drawRoundRect(box, 3.5f, 3.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(
            box,
            3.5f,
            3.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_FIELD_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.6f
            }
        )
        canvas.drawText(value.take(36), box.left + 4f, box.top + 8.5f, valPaint)
    }

    private fun drawPackagingItemImprint(
        canvas: Canvas,
        bannerLeftX: Float,
        bannerTopY: Float,
        bannerW: Float,
        bannerH: Float,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        logo: Bitmap?,
        companyName: String,
        tagline: String,
        inkColor: Int,
        softBacking: Boolean
    ) {
        val cleanName = companyName.trim()
        val cleanTagline = tagline.trim()
        val hasLogo = logo != null && logo.width > 1 && logo.height > 1
        if (!hasLogo && cleanName.isBlank() && cleanTagline.isBlank()) return

        val rect = RectF(
            bannerLeftX + bannerW * x0,
            bannerTopY + bannerH * y0,
            bannerLeftX + bannerW * x1,
            bannerTopY + bannerH * y1
        )
        if (softBacking) {
            canvas.drawRoundRect(
                rect,
                3f,
                3f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(72, 255, 255, 255)
                }
            )
        }
        val cx = rect.centerX()
        val hasTagline = cleanTagline.isNotBlank()
        val logoBottom = rect.top + rect.height() * (if (hasTagline) 0.44f else 0.52f)
        if (hasLogo) {
            drawBitmapFitCenter(
                canvas = canvas,
                bitmap = logo!!,
                bounds = RectF(rect.left + 4f, rect.top + 2f, rect.right - 4f, logoBottom),
                paint = Paint(Paint.ANTI_ALIAS_FLAG)
            )
        }
        val normalNameSize = (rect.width() * 0.135f).coerceIn(3.8f, 6.2f)
        val nameY = if (hasLogo) logoBottom + normalNameSize + 2f else rect.centerY()
        if (cleanName.isNotBlank()) {
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = normalNameSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            canvas.drawText(cleanName.take(18), cx, nameY, namePaint)
        }

        if (hasTagline) {
            val normalTagSize = (rect.width() * 0.105f).coerceIn(3.2f, 4.9f)
            val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                alpha = 215
                textSize = normalTagSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val tagY = if (cleanName.isNotBlank()) nameY + normalTagSize + 2f else nameY
            canvas.drawText(cleanTagline.take(20), cx, tagY, tagPaint)
        }
    }

    private fun drawOfficialPadTable(
        canvas: Canvas,
        items: List<PurchaseOrderItemEntity>,
        startSerial: Int,
        minRows: Int,
        customLogoBitmap: Bitmap?,
        companyName: String,
        tagline: String,
        startY: Float
    ): Float {
        val leftX = 20f
        val rightX = PAGE_WIDTH - 20f
        // 8 columns: SL | Product / Description | Image | Size / Color | Quantity | Unit | Unit Price (BDT) | Total Price (BDT)
        val cols = floatArrayOf(
            leftX,
            leftX + 24f,
            leftX + 168f,
            leftX + 218f,
            leftX + 306f,
            leftX + 356f,
            leftX + 402f,
            leftX + 478f,
            rightX
        )

        val headerHeight = 20f
        val rowHeight = 16.5f
        var y = startY

        // Header Bar
        val headerRect = RectF(leftX, y, rightX, y + headerHeight)
        canvas.drawRoundRect(
            headerRect,
            6f,
            6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    leftX, y, rightX, y,
                    intArrayOf(PAD_DEEP_NAVY, PAD_ROYAL_BLUE, PAD_DEEP_NAVY),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        val hLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hCenter = Paint(hLeft).apply { textAlign = Paint.Align.CENTER }
        val hRight = Paint(hLeft).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("SL", (cols[0] + cols[1]) / 2f, y + 14f, hCenter)
        canvas.drawText("Product / Description", cols[1] + 5f, y + 14f, hLeft)
        canvas.drawText("Image", (cols[2] + cols[3]) / 2f, y + 14f, hCenter)
        canvas.drawText("Size / Color", (cols[3] + cols[4]) / 2f, y + 14f, hCenter)
        canvas.drawText("Quantity", (cols[4] + cols[5]) / 2f, y + 14f, hCenter)
        canvas.drawText("Unit", (cols[5] + cols[6]) / 2f, y + 14f, hCenter)
        canvas.drawText("Unit Price", cols[7] - 5f, y + 10f, hRight)
        canvas.drawText("(BDT)", cols[7] - 5f, y + 18.5f, hRight)
        canvas.drawText("Total Price", cols[8] - 5f, y + 10f, hRight)
        canvas.drawText("(BDT)", cols[8] - 5f, y + 18.5f, hRight)

        y += headerHeight
        val bodyTop = y

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_FIELD_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.65f
        }
        val slPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_LABEL_NAVY
            textSize = 7.6f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7.5f
        }
        val cellCenter = Paint(cellLeft).apply { textAlign = Paint.Align.CENTER }
        val cellRight = Paint(cellLeft).apply { textAlign = Paint.Align.RIGHT }
        val cellBoldRight = Paint(cellRight).apply {
            color = PAD_LABEL_NAVY
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val rowCount = maxOf(items.size, minRows)
        for (idx in 0 until rowCount) {
            val item = items.getOrNull(idx)
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.WHITE else Color.parseColor("#EDF6FF")
                style = Paint.Style.FILL
            }
            canvas.drawRect(leftX, y, rightX, y + rowHeight, rowBg)
            canvas.drawRect(leftX, y, rightX, y + rowHeight, gridPaint)
            for (c in 1 until cols.size - 1) {
                canvas.drawLine(cols[c], y, cols[c], y + rowHeight, gridPaint)
            }

            canvas.drawText("${startSerial + idx}", (cols[0] + cols[1]) / 2f, y + 12.2f, slPaint)

            if (item != null) {
                val qtyStr = QuantityUnitHelper.formatExact(item.quantity)
                val compoundHint = QuantityUnitHelper.compoundHintOrNull(item.quantity, item.unit)
                val displayProduct = if (compoundHint != null) {
                    "${item.productName} [$compoundHint]"
                } else {
                    item.productName
                }
                val sizeColor = listOf(item.size, item.colour).filter { it.isNotBlank() }.joinToString(" / ")

                canvas.drawText(displayProduct.take(28), cols[1] + 5f, y + 12.2f, cellLeft)
                canvas.drawText("■", (cols[2] + cols[3]) / 2f, y + 12.2f, cellCenter.apply { color = PAD_ROYAL_BLUE })
                cellCenter.color = Color.parseColor("#0F172A")
                canvas.drawText(sizeColor.take(17), (cols[3] + cols[4]) / 2f, y + 12.2f, cellCenter)
                canvas.drawText(qtyStr, (cols[4] + cols[5]) / 2f, y + 12.2f, cellCenter)
                canvas.drawText(item.unit.take(8), (cols[5] + cols[6]) / 2f, y + 12.2f, cellCenter)
                canvas.drawText(String.format(Locale.ENGLISH, "%,.2f", item.unitPrice), cols[7] - 5f, y + 12.2f, cellRight)
                canvas.drawText(String.format(Locale.ENGLISH, "%,.2f", item.lineTotal), cols[8] - 5f, y + 12.2f, cellBoldRight)
            }
            y += rowHeight
        }

        // Centered Company Logo & Brand Watermark inside the Table (only when configured in Settings)
        val tableCenterX = (leftX + rightX) / 2f
        val tableCenterY = (bodyTop + y) / 2f
        val watermarkBmp = customLogoBitmap?.takeIf { it.width > 1 && it.height > 1 }
        val cleanWatermarkName = companyName.trim()
        val cleanWatermarkTagline = tagline.trim()
        if (watermarkBmp != null) {
            drawBitmapFitCenter(
                canvas = canvas,
                bitmap = watermarkBmp,
                bounds = RectF(tableCenterX - 58f, tableCenterY - 46f, tableCenterX + 58f, tableCenterY - 2f),
                paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 46 }
            )
        }
        if (cleanWatermarkName.isNotBlank()) {
            canvas.drawText(
                cleanWatermarkName.take(26),
                tableCenterX,
                tableCenterY + 14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(52, 8, 72, 181)
                    textSize = 18f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )
        }
        if (cleanWatermarkTagline.isNotBlank()) {
            canvas.drawText(
                cleanWatermarkTagline.take(34),
                tableCenterX,
                tableCenterY + 28f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(50, 196, 0, 24)
                    textSize = 11f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )
        }

        // Table bottom blue border
        canvas.drawRect(
            leftX,
            startY,
            rightX,
            y,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_ROYAL_BLUE
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
        )
        return y
    }

    private fun drawLowerSectionsAndFooter(
        canvas: Canvas,
        company: CompanyProfileEntity,
        order: PurchaseOrderEntity,
        allItems: List<PurchaseOrderItemEntity>,
        calcBitmap: Bitmap?,
        togetherBitmap: Bitmap?,
        waveBitmap: Bitmap?,
        paymentTerm: String,
        startY: Float
    ) {
        val leftX = 20f
        val rightX = PAGE_WIDTH - 20f
        val subtotal = allItems.sumOf { it.lineTotal }
        val discount = order.discountAmount.coerceAtLeast(0.0)
        val afterDiscount = (subtotal - discount).coerceAtLeast(0.0)
        val vat = afterDiscount * (order.vatPercent.coerceAtLeast(0.0) / 100.0)
        val grandTotal = afterDiscount + vat

        var y = startY.coerceAtMost(PAGE_HEIGHT - 322f)

        // 1. PAYMENT TERMS (left) + CALCULATOR TOTALS CARD (right)
        val payRect = RectF(leftX, y + 4f, 293f, y + 76f)
        drawSectionCardFrame(canvas, payRect, y, "PAYMENT TERMS")

        val leftOpts = PaymentTermOptions.LEFT_COLUMN
        val rightOpts = PaymentTermOptions.RIGHT_COLUMN
        leftOpts.forEachIndexed { idx, label ->
            drawPaymentRadioPill(
                canvas = canvas,
                rect = RectF(payRect.left + 8f, payRect.top + 14f + idx * 21f, payRect.left + 132f, payRect.top + 31f + idx * 21f),
                label = label,
                selected = paymentTerm.equals(label, ignoreCase = true)
            )
        }
        rightOpts.forEachIndexed { idx, label ->
            drawPaymentRadioPill(
                canvas = canvas,
                rect = RectF(payRect.left + 140f, payRect.top + 14f + idx * 21f, payRect.right - 8f, payRect.top + 31f + idx * 21f),
                label = label,
                selected = paymentTerm.equals(label, ignoreCase = true)
            )
        }

        // Totals Card on Right
        val totRect = RectF(302f, y + 2f, rightX, y + 76f)
        canvas.drawRoundRect(
            totRect,
            9f,
            9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    totRect.left, totRect.top, totRect.right, totRect.bottom,
                    intArrayOf(PAD_DEEP_NAVY, PAD_ROYAL_BLUE, PAD_DEEP_NAVY),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            totRect,
            9f,
            9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
        )

        if (calcBitmap != null && calcBitmap.width > 1 && calcBitmap.height > 1) {
            drawBitmapFitCenter(
                canvas = canvas,
                bitmap = calcBitmap,
                bounds = RectF(totRect.left + 4f, totRect.top + 6f, totRect.left + 64f, totRect.bottom - 4f),
                paint = Paint(Paint.ANTI_ALIAS_FLAG)
            )
        }

        val totLeftX = totRect.left + 70f
        val totLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_LABEL_NAVY
            textSize = 7.2f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val amtRows = listOf(
            "Subtotal" to String.format(Locale.ENGLISH, "৳ %,.2f", subtotal),
            "Discount" to if (discount > 0.0) String.format(Locale.ENGLISH, "-৳ %,.2f", discount) else "",
            "VAT / Tax (${order.vatPercent.toInt()}%)" to if (vat > 0.0) String.format(Locale.ENGLISH, "৳ %,.2f", vat) else ""
        )
        amtRows.forEachIndexed { idx, (lbl, v) ->
            val ry = totRect.top + 7f + idx * 16.5f
            canvas.drawText(lbl, totLeftX, ry + 9f, totLblPaint)
            val box = RectF(totRect.right - 76f, ry, totRect.right - 7f, ry + 12.5f)
            canvas.drawRoundRect(box, 3.5f, 3.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawText(v, box.right - 4f, box.top + 9f, totValPaint)
        }

        // Crimson Grand Total Bar
        val gtRect = RectF(totLeftX - 4f, totRect.bottom - 24f, totRect.right - 5f, totRect.bottom - 4f)
        canvas.drawRoundRect(
            gtRect,
            10f,
            10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    gtRect.left, gtRect.top, gtRect.right, gtRect.top,
                    intArrayOf(PAD_CRIMSON, PAD_BRIGHT_RED, PAD_CRIMSON),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawText(
            "Grand Total",
            gtRect.left + 8f,
            gtRect.top + 13.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        val gtValBox = RectF(totRect.right - 82f, gtRect.top + 2.5f, gtRect.right - 8f, gtRect.bottom - 2.5f)
        canvas.drawRoundRect(gtValBox, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawText(
            String.format(Locale.ENGLISH, "৳ %,.2f", grandTotal),
            gtValBox.right - 4f,
            gtValBox.top + 11.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CRIMSON
                textSize = 8.4f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        y = totRect.bottom + 4f

        // 2. SPECIAL INSTRUCTIONS / NOTES (6 Lines) + 100% SECURE PURCHASE ORDER
        val notesRect = RectF(leftX, y + 4f, 376f, y + 76f)
        drawSectionCardFrame(canvas, notesRect, y, "SPECIAL INSTRUCTIONS / NOTES")
        val defaultInstructions = listOf(
            "Please confirm the order before dispatch.",
            "Maintain required quality and size specifications.",
            "Delivery should be made within the mentioned date.",
            "Any excess or shortage must be informed immediately.",
            "Keep the products in clean and food-safe condition.",
            "Use company branded packing as per standard."
        )
        val customNotes = order.notes
            .split(Regex("[\n;]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val noteItems = (customNotes + defaultInstructions).distinct().take(6)

        val checkCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAD_GREEN_CHECK }
        val checkMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 6.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val noteTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAD_LABEL_NAVY
            textSize = 6.9f
        }
        noteItems.forEachIndexed { idx, line ->
            val ny = notesRect.top + 11f + idx * 10.6f
            canvas.drawCircle(notesRect.left + 12f, ny + 4f, 4f, checkCirclePaint)
            canvas.drawText("✓", notesRect.left + 12f, ny + 6.5f, checkMarkPaint)
            canvas.drawText(line.take(66), notesRect.left + 20f, ny + 6.5f, noteTextPaint)
            canvas.drawLine(
                notesRect.left + 20f,
                ny + 9f,
                notesRect.right - 8f,
                ny + 9f,
                Paint().apply {
                    color = PAD_FIELD_BORDER
                    strokeWidth = 0.4f
                }
            )
        }

        // 100% SECURE PURCHASE ORDER Card
        val secRect = RectF(384f, y + 4f, rightX, y + 76f)
        canvas.drawRoundRect(
            secRect,
            9f,
            9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    secRect.left, secRect.top, secRect.right, secRect.bottom,
                    intArrayOf(PAD_DEEP_NAVY, PAD_ROYAL_BLUE, PAD_DEEP_NAVY),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            secRect,
            9f,
            9f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
        )
        canvas.drawCircle(secRect.left + 22f, secRect.centerY(), 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(secRect.left + 22f, secRect.centerY(), 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAD_GREEN_CHECK })
        canvas.drawText(
            "✓",
            secRect.left + 22f,
            secRect.centerY() + 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawText(
            "100% SECURE",
            secRect.left + 42f,
            secRect.centerY() - 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
        canvas.drawText(
            "PURCHASE ORDER",
            secRect.left + 42f,
            secRect.centerY() + 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8EEFF")
                textSize = 7.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        y = notesRect.bottom + 4f

        // 3. PREPARED BY + TOGETHER WE GROW (with office stamp) + AUTHORIZED SIGNATURE (with sig & person stamp)
        val prepRect = RectF(leftX, y + 4f, 224f, y + 63f)
        drawSectionCardFrame(canvas, prepRect, y, "Prepared By")
        drawCardKeyValueRow(canvas, prepRect.left + 6f, prepRect.right - 6f, prepRect.top + 12f, "Name", "", 54f)
        drawCardKeyValueRow(canvas, prepRect.left + 6f, prepRect.right - 6f, prepRect.top + 27f, "Designation", "", 54f)
        drawCardKeyValueRow(
            canvas,
            prepRect.left + 6f,
            prepRect.right - 6f,
            prepRect.top + 42f,
            "Date",
            CalendarFormatter.formatShortDate(order.orderDateMillis),
            54f
        )

        // Center Together We Grow + optional Office Stamp
        val centerBounds = RectF(232f, y + 4f, 362f, y + 63f)
        if (togetherBitmap != null && togetherBitmap.width > 1 && togetherBitmap.height > 1) {
            drawBitmapFitCenter(canvas, togetherBitmap, centerBounds, Paint(Paint.ANTI_ALIAS_FLAG))
        } else {
            canvas.drawText(
                "Together We Grow",
                centerBounds.centerX(),
                centerBounds.centerY(),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = PAD_ROYAL_BLUE
                    textSize = 11f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                }
            )
        }
        loadFileBitmap(company.officeStampPath)?.let { officeBmp ->
            drawBitmapFitCenter(
                canvas,
                officeBmp,
                RectF(centerBounds.centerX() - 24f, centerBounds.top + 2f, centerBounds.centerX() + 24f, centerBounds.bottom - 2f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 215 }
            )
        }

        // Right Authorized Signature Card
        val authRect = RectF(370f, y + 4f, rightX, y + 63f)
        drawSectionCardFrame(canvas, authRect, y, "Authorized Signature")
        val hasSig = loadFileBitmap(company.signaturePath)
        val hasPersonStamp = loadFileBitmap(company.personStampPath)
        if (hasSig != null) {
            drawBitmapFitCenter(
                canvas,
                hasSig,
                RectF(authRect.left + 64f, authRect.top + 4f, authRect.right - 46f, authRect.top + 20f),
                Paint(Paint.ANTI_ALIAS_FLAG)
            )
        }
        if (hasPersonStamp != null) {
            drawBitmapFitCenter(
                canvas,
                hasPersonStamp,
                RectF(authRect.right - 42f, authRect.top + 3f, authRect.right - 8f, authRect.top + 34f),
                Paint(Paint.ANTI_ALIAS_FLAG)
            )
        }
        val sigRowOffset = if (hasSig != null) 19f else 13f
        drawCardKeyValueRow(
            canvas,
            authRect.left + 6f,
            authRect.right - 6f,
            authRect.top + sigRowOffset,
            "Name",
            company.signatoryName,
            54f
        )
        drawCardKeyValueRow(
            canvas,
            authRect.left + 6f,
            authRect.right - 6f,
            authRect.top + sigRowOffset + 14f,
            "Designation",
            company.signatoryTitle,
            54f
        )
        drawCardKeyValueRow(
            canvas,
            authRect.left + 6f,
            authRect.right - 6f,
            authRect.top + sigRowOffset + 28f,
            "Date",
            CalendarFormatter.formatShortDate(order.orderDateMillis),
            54f
        )

        // 4. DEEP ROYAL-BLUE TRUST FOOTER BAR + QR CODE + BOTTOM CYAN WAVE WITH LEAVES
        val footerRect = RectF(leftX, PAGE_HEIGHT - 92f, rightX, PAGE_HEIGHT - 50f)
        canvas.drawRoundRect(
            footerRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    footerRect.left, footerRect.top, footerRect.right, footerRect.top,
                    intArrayOf(PAD_DEEP_NAVY, PAD_ROYAL_BLUE, PAD_DEEP_NAVY),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            footerRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = PAD_CYAN_RIM
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
        )

        val trustLabels = listOf("Premium Products", "Best Quality", "Trusted Partner", "On-Time Delivery")
        val trustTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        trustLabels.forEachIndexed { idx, txt ->
            val cx = footerRect.left + 44f + idx * 78f
            canvas.drawText(txt, cx, footerRect.centerY() + 3f, trustTitlePaint)
            if (idx < trustLabels.lastIndex) {
                canvas.drawLine(
                    cx + 39f,
                    footerRect.top + 8f,
                    cx + 39f,
                    footerRect.bottom - 8f,
                    Paint().apply {
                        color = Color.argb(90, 255, 255, 255)
                        strokeWidth = 0.7f
                    }
                )
            }
        }

        // Company Name & Website on right side of Trust Bar (only when configured in Settings) + QR Code
        val compFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 7.4f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val webFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8EEFF")
            textSize = 7f
            textAlign = Paint.Align.RIGHT
        }
        val footerCompanyName = company.companyName.trim()
        val footerWebsite = company.website.trim()
        if (footerCompanyName.isNotBlank()) {
            canvas.drawText(
                footerCompanyName.take(34),
                footerRect.right - 46f,
                footerRect.top + 17f,
                compFooterPaint
            )
        }
        if (footerWebsite.isNotBlank()) {
            canvas.drawText(
                footerWebsite.take(34),
                footerRect.right - 46f,
                footerRect.top + 29f,
                webFooterPaint
            )
        }

        val qrPayload = QrCodeUtils.encodeFromOrder(company, order, allItems)
        QrCodeUtils.generateQrBitmap(qrPayload, sizePx = 160)?.let { qrBmp ->
            val qrBox = RectF(footerRect.right - 40f, footerRect.top + 4f, footerRect.right - 6f, footerRect.bottom - 4f)
            canvas.drawRoundRect(qrBox, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawBitmap(qrBmp, null, RectF(qrBox.left + 2f, qrBox.top + 2f, qrBox.right - 2f, qrBox.bottom - 2f), Paint(Paint.ANTI_ALIAS_FLAG))
        }

        // Bottom Glossy Cyan Wave Ribbon with Leaves (from new Official Pad template)
        val waveRect = RectF(16f, PAGE_HEIGHT - 48f, PAGE_WIDTH - 16f, PAGE_HEIGHT - 16f)
        if (waveBitmap != null && waveBitmap.width > 1 && waveBitmap.height > 1) {
            canvas.save()
            val waveClip = android.graphics.Path().apply {
                addRoundRect(
                    waveRect,
                    floatArrayOf(0f, 0f, 0f, 0f, 10f, 10f, 10f, 10f),
                    android.graphics.Path.Direction.CW
                )
            }
            canvas.clipPath(waveClip)
            canvas.drawBitmap(waveBitmap, null, waveRect, Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
        } else {
            canvas.drawRoundRect(
                waveRect,
                8f,
                8f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        waveRect.left, waveRect.top, waveRect.right, waveRect.bottom,
                        intArrayOf(PAD_ELECTRIC_BLUE, PAD_CYAN_RIM, PAD_ROYAL_BLUE),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
            )
        }
    }

    private fun drawPaymentRadioPill(
        canvas: Canvas,
        rect: RectF,
        label: String,
        selected: Boolean
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (selected) PAD_ROYAL_BLUE else Color.WHITE
        }
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        canvas.drawRoundRect(
            rect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (selected) PAD_CYAN_RIM else PAD_FIELD_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 0.7f
            }
        )
        val dotCx = rect.left + 9f
        val dotCy = rect.centerY()
        canvas.drawCircle(
            dotCx,
            dotCy,
            4.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (selected) Color.WHITE else Color.parseColor("#E2E8F0")
            }
        )
        if (selected) {
            canvas.drawText(
                "✓",
                dotCx,
                dotCy + 2.5f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = PAD_ROYAL_BLUE
                    textSize = 6.5f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            )
        }
        canvas.drawText(
            label,
            rect.left + 17f,
            rect.centerY() + 2.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (selected) Color.WHITE else PAD_LABEL_NAVY
                textSize = 7f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )
    }

    private fun drawBitmapFitCenter(
        canvas: Canvas,
        bitmap: Bitmap,
        bounds: RectF,
        paint: Paint
    ) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val scale = minOf(bounds.width() / bw, bounds.height() / bh)
        val drawW = bw * scale
        val drawH = bh * scale
        val left = bounds.left + (bounds.width() - drawW) / 2f
        val top = bounds.top + (bounds.height() - drawH) / 2f
        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), paint)
    }

    private fun loadFileBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }

    private fun loadDrawableBitmap(context: Context, resId: Int): Bitmap? {
        return runCatching {
            BitmapFactory.decodeResource(context.resources, resId)
        }.getOrNull()
    }

    private fun loadCustomLogoBitmap(logoPath: String): Bitmap? {
        if (logoPath.isNotBlank() && File(logoPath).exists()) {
            return runCatching { BitmapFactory.decodeFile(logoPath) }.getOrNull()
        }
        return null
    }

    fun sharePdf(context: Context, pdfFile: File, poNumber: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Purchase Order $poNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Official Purchase Order PDF"))
    }

    fun sendPdfViaEmail(
        context: Context,
        pdfFile: File,
        poNumber: String,
        companyName: String,
        recipientEmail: String?,
        grandTotalText: String,
        onStatusMessage: (String) -> Unit = {}
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val senderLabel = companyName.ifBlank { "Purchase Order" }
        val subject = "Purchase Order #$poNumber — $senderLabel"
        val body = buildString {
            appendLine("Dear Supplier,")
            appendLine()
            appendLine("Please find attached our official Purchase Order #$poNumber ($grandTotalText) in PDF format.")
            appendLine()
            appendLine("Best regards,")
            append(senderLabel)
        }

        val emailSelector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        val emailIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            selector = emailSelector
            if (!recipientEmail.isNullOrBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail.trim()))
            }
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val resolved = context.packageManager.queryIntentActivities(emailIntent, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolved.isNotEmpty()) {
            context.startActivity(Intent.createChooser(emailIntent, "Send PO PDF via Email"))
        } else {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                if (!recipientEmail.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail.trim()))
                }
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onStatusMessage("Opening share options to send PDF via Email")
            context.startActivity(Intent.createChooser(fallbackIntent, "Send PO PDF via Email"))
        }
    }

    fun sendPdfViaWhatsApp(
        context: Context,
        pdfFile: File,
        poNumber: String,
        companyName: String,
        supplierPhone: String?,
        grandTotalText: String,
        onStatusMessage: (String) -> Unit = {}
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val senderLabel = companyName.ifBlank { "Purchase Order" }
        val caption = "Official Purchase Order #$poNumber from $senderLabel (Total: $grandTotalText). Please see the attached PDF."

        val pm = context.packageManager
        val whatsAppPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching {
                pm.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }

        if (whatsAppPkg != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage(whatsAppPkg)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                val cleanDigits = supplierPhone?.filter { it.isDigit() }.orEmpty()
                if (cleanDigits.length >= 10) {
                    putExtra("jid", "$cleanDigits@s.whatsapp.net")
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(intent)
            }.onFailure {
                onStatusMessage("Could not open WhatsApp directly; opening share menu")
                sharePdf(context, pdfFile, poNumber)
            }
        } else {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onStatusMessage("WhatsApp not installed — choose an app to send PDF")
            context.startActivity(Intent.createChooser(fallbackIntent, "Send PO PDF via WhatsApp / Share"))
        }
    }

    fun printPdf(context: Context, pdfFile: File, poNumber: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "TB_PO_$poNumber"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("PO_$poNumber.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
