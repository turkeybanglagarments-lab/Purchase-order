package com.example.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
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
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.zip.CRC32

/**
 * Print-ready Landscape Two-Part Corporate Money Receipt renderer matching the exact
 * EURO BANGLA CONSUMER AND PACKAGING cheque-book receipt specification:
 * - Logical canvas space: 860 x 440 pt (bank-cheque landscape proportions)
 * - 300 DPI PNG export: 3508 x 1795 px with embedded 300 DPI pHYs metadata
 * - Pure vector Landscape PDF export + Android PrintManager landscape support
 */
object MoneyReceiptRenderer {

    const val LOGICAL_WIDTH = 860f
    const val LOGICAL_HEIGHT = 440f

    // 11.693" wide (3508 px @ 300 DPI) preserving exact 860:440 landscape cheque proportion
    const val PRINT_300_DPI_WIDTH_PX = 3508
    const val PRINT_300_DPI_HEIGHT_PX = 1795

    private const val COMPANY_MAIN_TITLE = "EURO BANGLA"
    private const val COMPANY_SUBTITLE = "CONSUMER AND PACKAGING"
    private const val TAGLINE_LINE_1 = "Innovating a New Era"
    private const val TAGLINE_LINE_2 = "in Packaging & Food Plating"
    private const val FOOTER_MESSAGE = "Thank You for Your Payment"

    // Corporate Royal Blue, Navy Blue, Sky Blue, Ice Blue, Gold & Brand Red Palette
    private val NAVY_DEEP = Color.parseColor("#001A52")
    private val NAVY_ROYAL = Color.parseColor("#08338C")
    private val ROYAL_BLUE = Color.parseColor("#0B4DB8")
    private val SKY_BLUE = Color.parseColor("#248AF7")
    private val CYAN_HIGHLIGHT = Color.parseColor("#82D2FF")
    private val FIELD_BORDER_BLUE = Color.parseColor("#1D6FD1")
    private val LABEL_NAVY = Color.parseColor("#002B7A")
    private val AMOUNT_ICE_TOP = Color.parseColor("#D6E8FF")
    private val AMOUNT_ICE_BOTTOM = Color.parseColor("#F4F9FF")
    private val GOLD_DARK = Color.parseColor("#C78A1C")
    private val GOLD_PRIMARY = Color.parseColor("#E3AC34")
    private val GOLD_HIGHLIGHT = Color.parseColor("#FFE484")
    private val BRAND_RED_TOP = Color.parseColor("#F4201E")
    private val BRAND_RED_BOTTOM = Color.parseColor("#AA0608")
    private val BRAND_RED_SHADOW = Color.parseColor("#730203")
    private val DIVIDER_BLUE = Color.parseColor("#134FA8")

    fun renderPreviewBitmap(
        context: Context,
        customLogoPath: String,
        data: MoneyReceiptData? = null,
        signaturePath: String = "",
        officeStampPath: String = "",
        targetWidthPx: Int = 2150,
        targetHeightPx: Int = 1100
    ): Bitmap {
        return renderBitmap(
            context = context,
            customLogoPath = customLogoPath,
            data = data,
            signaturePath = signaturePath,
            officeStampPath = officeStampPath,
            widthPx = targetWidthPx,
            heightPx = targetHeightPx
        )
    }

    fun renderBitmap(
        context: Context,
        customLogoPath: String,
        data: MoneyReceiptData? = null,
        signaturePath: String = "",
        officeStampPath: String = "",
        widthPx: Int = PRINT_300_DPI_WIDTH_PX,
        heightPx: Int = PRINT_300_DPI_HEIGHT_PX
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scaleX = widthPx.toFloat() / LOGICAL_WIDTH
        val scaleY = heightPx.toFloat() / LOGICAL_HEIGHT
        canvas.save()
        canvas.scale(scaleX, scaleY)
        val logoBitmap = loadOriginalLogoBitmap(context, customLogoPath, highResPx = 1024)
        val sigBmp = if (data?.includeSignatureAndSeal == true) decodeOptionalBitmap(signaturePath) else null
        val stampBmp = if (data?.includeSignatureAndSeal == true) decodeOptionalBitmap(officeStampPath) else null
        val handwritingTypeface = loadHandwritingTypeface(context)
        drawMoneyReceipt(canvas, logoBitmap, data, sigBmp, stampBmp, handwritingTypeface)
        canvas.restore()
        return bitmap
    }

    fun exportPdf(
        context: Context,
        customLogoPath: String,
        data: MoneyReceiptData? = null,
        signaturePath: String = "",
        officeStampPath: String = ""
    ): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(
            LOGICAL_WIDTH.toInt(),
            LOGICAL_HEIGHT.toInt(),
            1
        ).create()
        val page = pdfDocument.startPage(pageInfo)
        val logoBitmap = loadOriginalLogoBitmap(context, customLogoPath, highResPx = 1024)
        val sigBmp = if (data?.includeSignatureAndSeal == true) decodeOptionalBitmap(signaturePath) else null
        val stampBmp = if (data?.includeSignatureAndSeal == true) decodeOptionalBitmap(officeStampPath) else null
        val handwritingTypeface = loadHandwritingTypeface(context)
        drawMoneyReceipt(page.canvas, logoBitmap, data, sigBmp, stampBmp, handwritingTypeface)
        pdfDocument.finishPage(page)

        val outDir = File(context.cacheDir, "money_receipts").apply { mkdirs() }
        val suffix = if (data?.hasAnyContent() == true && data.receiptNo.isNotBlank()) {
            "_" + data.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        } else ""
        val file = File(outDir, "Euro_Bangla_Money_Receipt_Landscape$suffix.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return file
    }

    fun exportPng300Dpi(
        context: Context,
        customLogoPath: String,
        data: MoneyReceiptData? = null,
        signaturePath: String = "",
        officeStampPath: String = ""
    ): File {
        val bmp = renderBitmap(
            context = context,
            customLogoPath = customLogoPath,
            data = data,
            signaturePath = signaturePath,
            officeStampPath = officeStampPath,
            widthPx = PRINT_300_DPI_WIDTH_PX,
            heightPx = PRINT_300_DPI_HEIGHT_PX
        )
        val rawPngStream = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, rawPngStream)
        bmp.recycle()

        val pngWith300Dpi = injectPng300DpiPhysChunk(rawPngStream.toByteArray())
        val outDir = File(context.cacheDir, "money_receipts").apply { mkdirs() }
        val suffix = if (data?.hasAnyContent() == true && data.receiptNo.isNotBlank()) {
            "_" + data.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        } else ""
        val file = File(outDir, "Euro_Bangla_Money_Receipt_300DPI$suffix.png")
        FileOutputStream(file).use { out ->
            out.write(pngWith300Dpi)
        }
        return file
    }

    fun writeFileToUri(context: Context, sourceFile: File, destinationUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output)
                }
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun printReceiptPdf(context: Context, pdfFile: File) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Euro_Bangla_Money_Receipt"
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
                val info = PrintDocumentInfo.Builder("Euro_Bangla_Money_Receipt.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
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
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
            .setResolution(PrintAttributes.Resolution("300dpi", "300 DPI", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    fun shareReceiptFile(context: Context, file: File, mimeType: String): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "EURO BANGLA CONSUMER AND PACKAGING — Money Receipt")
            clipData = ClipData.newRawUri("Money Receipt", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Euro Bangla Money Receipt").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    private fun loadHandwritingTypeface(context: Context): Typeface? = runCatching {
        ResourcesCompat.getFont(context, R.font.satisfy)
    }.getOrNull()

    /**
     * Loads the exact logo configured in App Settings (preserving original colours and ensuring
     * software ARGB_8888 rendering for PDF/Canvas compatibility), or falls back cleanly to the
     * faithful Red/Orange/Yellow/White handshake vector drawable when no custom logo is set.
     */
    private fun loadOriginalLogoBitmap(
        context: Context,
        customLogoPath: String,
        highResPx: Int
    ): Bitmap? {
        if (customLogoPath.isNotBlank()) {
            val normalizedPath = if (customLogoPath.startsWith("file://")) {
                Uri.parse(customLogoPath).path.orEmpty()
            } else {
                customLogoPath
            }
            val file = File(normalizedPath)
            if (file.exists()) {
                val decoded = decodeFileToSoftwareBitmap(file, highResPx)
                if (decoded != null && decoded.width > 1 && decoded.height > 1) {
                    return decoded
                }
            }
        }
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_euro_bangla_logo) ?: return null
        val bmp = Bitmap.createBitmap(highResPx, highResPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, highResPx, highResPx)
        drawable.draw(canvas)
        return bmp
    }

    private fun decodeFileToSoftwareBitmap(file: File, maxEdgePx: Int): Bitmap? = runCatching {
        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, optsBounds)
        var sample = 1
        val rawMax = maxOf(optsBounds.outWidth, optsBounds.outHeight)
        while (rawMax > maxEdgePx * sample * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    private fun decodeOptionalBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return decodeFileToSoftwareBitmap(file, maxEdgePx = 1024)
    }

    fun drawMoneyReceipt(
        canvas: Canvas,
        logoBitmap: Bitmap?,
        data: MoneyReceiptData? = null,
        signatureBitmap: Bitmap? = null,
        officeStampBitmap: Bitmap? = null,
        handwritingTypeface: Typeface? = null
    ) {
        // Pure crisp white sheet background
        canvas.drawColor(Color.WHITE)

        val w = LOGICAL_WIDTH
        val h = LOGICAL_HEIGHT
        val dividerX = w * 0.258f // Widened ~25.8% Customer Copy | ~74.2% Main Money Receipt

        // 1. Top Curved Glossy Corporate Blue Waves (left & right corners)
        drawTopCurvedWaves(canvas, w, dividerX)

        // 2. Left Section: Customer Copy (~25.8% width)
        drawCustomerCopyPanel(
            canvas = canvas,
            left = 0f,
            right = dividerX,
            logoBitmap = logoBitmap,
            data = data
        )

        // 3. Right Section: Main Money Receipt (~74.2% width)
        drawMainReceiptPanel(
            canvas = canvas,
            left = dividerX,
            right = w,
            logoBitmap = logoBitmap,
            data = data,
            signatureBitmap = signatureBitmap,
            officeStampBitmap = officeStampBitmap,
            handwritingTypeface = handwritingTypeface
        )

        // 4. Sweeping Bottom Glossy Corporate Blue Gradient Wave Footer (full width)
        drawBottomCurvedFooter(
            canvas = canvas,
            width = w,
            height = h,
            dividerX = dividerX
        )

        // 5. Vertical Bank-Cheque Perforated Dotted Cutting Line
        drawPerforatedDivider(
            canvas = canvas,
            dividerX = dividerX,
            top = 0f,
            bottom = h
        )
    }

    private fun drawTopCurvedWaves(canvas: Canvas, width: Float, dividerX: Float) {
        // Top-left sweeping wave behind Customer Copy corner
        val leftWaveBack = Path().apply {
            moveTo(0f, 0f)
            lineTo(dividerX * 0.72f, 0f)
            cubicTo(
                dividerX * 0.42f, 16f,
                22f, 52f,
                0f, 118f
            )
            close()
        }
        canvas.drawPath(
            leftWaveBack,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, dividerX * 0.7f, 100f,
                    intArrayOf(NAVY_DEEP, SKY_BLUE, Color.argb(60, 130, 210, 255)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        val leftWaveRibbon = Path().apply {
            moveTo(0f, 0f)
            lineTo(dividerX * 0.56f, 0f)
            cubicTo(
                dividerX * 0.30f, 12f,
                16f, 44f,
                0f, 96f
            )
            close()
        }
        canvas.drawPath(
            leftWaveRibbon,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, dividerX * 0.5f, 80f,
                    intArrayOf(NAVY_DEEP, ROYAL_BLUE, SKY_BLUE),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Top-right sweeping wave curving cleanly above/right of the tagline
        val rightWaveBack = Path().apply {
            moveTo(width * 0.62f, 0f)
            lineTo(width, 0f)
            lineTo(width, 94f)
            cubicTo(
                width - 28f, 46f,
                width * 0.80f, 16f,
                width * 0.62f, 0f
            )
            close()
        }
        canvas.drawPath(
            rightWaveBack,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    width * 0.62f, 0f, width, 90f,
                    intArrayOf(Color.argb(75, 130, 210, 255), SKY_BLUE, ROYAL_BLUE),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        val rightWaveMain = Path().apply {
            moveTo(width * 0.69f, 0f)
            lineTo(width, 0f)
            lineTo(width, 64f)
            cubicTo(
                width - 36f, 26f,
                width * 0.84f, 10f,
                width * 0.69f, 0f
            )
            close()
        }
        canvas.drawPath(
            rightWaveMain,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    width * 0.69f, 0f, width, 64f,
                    intArrayOf(SKY_BLUE, ROYAL_BLUE, NAVY_DEEP),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Subtle luminous cyan edge highlight along top-right curve
        val rightCurveHighlight = Path().apply {
            moveTo(width * 0.69f, 0.8f)
            cubicTo(
                width * 0.84f, 10f,
                width - 36f, 26f,
                width, 64f
            )
        }
        canvas.drawPath(
            rightCurveHighlight,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
                color = CYAN_HIGHLIGHT
            }
        )
    }

    private fun drawCustomerCopyPanel(
        canvas: Canvas,
        left: Float,
        right: Float,
        logoBitmap: Bitmap?,
        data: MoneyReceiptData?
    ) {
        val pad = 11f
        val innerLeft = left + pad
        val innerRight = right - pad
        val centerX = (innerLeft + innerRight) / 2f

        // 1. Settings Company Logo (or default Euro Bangla Handshake Logo)
        if (logoBitmap != null) {
            val logoRect = RectF(centerX - 42f, 11f, centerX + 42f, 67f)
            drawBitmapFitCenter(
                canvas,
                logoBitmap,
                logoRect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        }

        // 2. Bold Red "EURO BANGLA" & Dark Navy "CONSUMER AND PACKAGING"
        val brandRedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 19.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            shader = LinearGradient(
                0f, 70f, 0f, 88f,
                intArrayOf(BRAND_RED_TOP, BRAND_RED_BOTTOM),
                null,
                Shader.TileMode.CLAMP
            )
            setShadowLayer(0.6f, 0.5f, 0.7f, BRAND_RED_SHADOW)
        }
        canvas.drawText(COMPANY_MAIN_TITLE, centerX, 84f, brandRedPaint)

        val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 8.4f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.02f
        }
        canvas.drawText(COMPANY_SUBTITLE, centerX, 96f, subTitlePaint)

        // 3. Dark Blue Pill Banner: "Office Copy"
        val pillRect = RectF(innerLeft + 16f, 102f, innerRight - 16f, 121f)
        canvas.drawRoundRect(
            pillRect,
            9.5f,
            9.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
                    intArrayOf(NAVY_DEEP, ROYAL_BLUE, NAVY_DEEP),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawText(
            "Office Copy",
            centerX,
            pillRect.centerY() + 3.8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11.0f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )

        // 4. Stacked Rounded Blue-Outlined Fields (including Purpose & Reference)
        var y = 125f
        y = drawStackedBlankField(canvas, "Customer Name :", innerLeft, y, innerRight, 16.0f, data?.receivedFrom.orEmpty())
        y = drawStackedBlankField(canvas, "Address :", innerLeft, y + 4.0f, innerRight, 20.5f, data?.address.orEmpty(), maxLines = 2)
        y = drawStackedBlankField(canvas, "Receipt No. :", innerLeft, y + 4.0f, innerRight, 15.5f, data?.receiptNo.orEmpty())
        y = drawStackedBlankField(canvas, "Date :", innerLeft, y + 4.0f, innerRight, 15.5f, data?.date.orEmpty())
        y = drawStackedBlankField(canvas, "Purpose / Particulars :", innerLeft, y + 4.0f, innerRight, 16.5f, data?.purpose.orEmpty())
        y = drawStackedBlankField(canvas, "Reference / Invoice No. :", innerLeft, y + 4.0f, innerRight, 15.5f, data?.referenceNo.orEmpty())

        // 5. Split Received Amount Box (Top solid blue "Received Amount :" + bottom light blue with "৳")
        val amtBoxTop = y + 5.5f
        val amtBoxH = 35.5f
        val amtHeaderH = 14.0f
        val amtRect = RectF(innerLeft, amtBoxTop, innerRight, amtBoxTop + amtBoxH)
        val amtRadius = 5.5f

        val amtClip = Path().apply {
            addRoundRect(amtRect, amtRadius, amtRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(amtClip)

        // Top solid navy/royal blue header strip
        canvas.drawRect(
            amtRect.left,
            amtRect.top,
            amtRect.right,
            amtRect.top + amtHeaderH,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    amtRect.left, amtRect.top, amtRect.right, amtRect.top + amtHeaderH,
                    intArrayOf(NAVY_DEEP, ROYAL_BLUE, NAVY_DEEP),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawText(
            "Received Amount :",
            centerX,
            amtRect.top + amtHeaderH / 2f + 3.0f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.7f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )

        // Bottom soft light-blue writing area with crisp Taka symbol "৳"
        canvas.drawRect(
            amtRect.left,
            amtRect.top + amtHeaderH,
            amtRect.right,
            amtRect.bottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    amtRect.left, amtRect.top + amtHeaderH, amtRect.right, amtRect.bottom,
                    intArrayOf(AMOUNT_ICE_TOP, AMOUNT_ICE_BOTTOM),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawText(
            "৳",
            amtRect.left + 8f,
            amtRect.top + amtHeaderH + (amtBoxH - amtHeaderH) / 2f + 5.2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LABEL_NAVY
                textSize = 15.0f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )

        val rawAmt = data?.amountText?.trim().orEmpty()
        if (rawAmt.isNotBlank()) {
            val displayAmt = TakaWordsConverter.formatAmountDisplay(rawAmt)
            drawFittedSingleLineText(
                canvas = canvas,
                text = displayAmt,
                left = amtRect.left + 24f,
                right = amtRect.right - 6f,
                centerY = amtRect.top + amtHeaderH + (amtBoxH - amtHeaderH) / 2f,
                preferredSize = 11.8f,
                minSize = 8.0f,
                bold = true
            )
        }

        canvas.restore()

        canvas.drawRoundRect(
            amtRect,
            amtRadius,
            amtRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
                color = FIELD_BORDER_BLUE
            }
        )

        // 6. Signature Line: Received By
        val sigLineY = 385.5f
        val receivedByName = data?.receivedBy?.trim().orEmpty()
        if (receivedByName.isNotBlank()) {
            drawFittedSingleLineText(
                canvas = canvas,
                text = receivedByName,
                left = innerLeft + 8f,
                right = innerRight - 8f,
                centerY = sigLineY - 7f,
                preferredSize = 9.5f,
                minSize = 7.0f,
                bold = false,
                italic = true,
                centered = true
            )
        }
        canvas.drawLine(
            innerLeft + 8f,
            sigLineY,
            innerRight - 8f,
            sigLineY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LABEL_NAVY
                strokeWidth = 1.0f
            }
        )
        canvas.drawText(
            "Received By",
            centerX,
            sigLineY + 12.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LABEL_NAVY
                textSize = 9.8f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )
    }

    private fun drawMainReceiptPanel(
        canvas: Canvas,
        left: Float,
        right: Float,
        logoBitmap: Bitmap?,
        data: MoneyReceiptData?,
        signatureBitmap: Bitmap?,
        officeStampBitmap: Bitmap?,
        handwritingTypeface: Typeface?
    ) {
        val innerLeft = left + 14f
        val innerRight = right - 12f
        val contentCenterX = (innerLeft + innerRight) / 2f

        // 1. Large Soft Transparent Original Logo Watermark Behind Main Fields
        if (logoBitmap != null) {
            val wmW = 240f
            val wmH = 205f
            val wmCenterY = 236f
            val wmRect = RectF(
                contentCenterX - wmW / 2f,
                wmCenterY - wmH / 2f,
                contentCenterX + wmW / 2f,
                wmCenterY + wmH / 2f
            )
            drawBitmapFitCenter(
                canvas,
                logoBitmap,
                wmRect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 26 // Faint ~10% watermark so text & boxes remain 100% readable
                }
            )
        }

        // 2. Main Header: Logo + Vertical Blue Bar + EURO BANGLA + CONSUMER AND PACKAGING
        if (logoBitmap != null) {
            val headerLogoRect = RectF(innerLeft + 2f, 14f, innerLeft + 92f, 92f)
            drawBitmapFitCenter(
                canvas,
                logoBitmap,
                headerLogoRect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        }

        // Vertical Sky-to-Royal Blue Divider Bar next to Logo
        val barX = innerLeft + 101f
        canvas.drawRect(
            barX,
            17f,
            barX + 3.2f,
            85f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    barX, 17f, barX, 85f,
                    intArrayOf(SKY_BLUE, ROYAL_BLUE, SKY_BLUE),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Large Bold Red "EURO BANGLA" & Dark Navy "CONSUMER AND PACKAGING"
        val titleStartX = barX + 11f
        val euroBanglaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 35.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.02f
            shader = LinearGradient(
                titleStartX, 22f, titleStartX, 55f,
                intArrayOf(BRAND_RED_TOP, BRAND_RED_BOTTOM),
                null,
                Shader.TileMode.CLAMP
            )
            setShadowLayer(1.0f, 0.8f, 1.0f, BRAND_RED_SHADOW)
        }
        canvas.drawText(COMPANY_MAIN_TITLE, titleStartX, 53f, euroBanglaPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 15.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.015f
        }
        canvas.drawText(COMPANY_SUBTITLE, titleStartX + 1f, 75f, subtitlePaint)

        // 3. Upper-Right 2-Line Tagline + Stylish Red Curved Swoosh Underline
        val taglineCenterX = innerRight - 74f
        val taglinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 11.0f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        }
        canvas.drawText(TAGLINE_LINE_1, taglineCenterX, 37f, taglinePaint)
        canvas.drawText(TAGLINE_LINE_2, taglineCenterX, 51.5f, taglinePaint)

        // Tapered red curved swoosh underline below tagline
        val swooshStart = taglineCenterX - 60f
        val swooshEnd = taglineCenterX + 62f
        val redSwoosh = Path().apply {
            moveTo(swooshStart, 69f)
            quadTo(taglineCenterX - 4f, 55f, swooshEnd, 59.5f)
            quadTo(taglineCenterX - 2f, 58.8f, swooshStart + 4f, 71.5f)
            close()
        }
        canvas.drawPath(
            redSwoosh,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    swooshStart, 70f, swooshEnd, 58f,
                    intArrayOf(BRAND_RED_TOP, BRAND_RED_BOTTOM),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // 4. Full-Width Horizontal Blue Gradient Stripe + Hexagonal Gold-Bordered "MONEY RECEIPT" Banner
        val stripeTop = 96f
        val stripeBottom = 103.5f
        canvas.drawRect(
            innerLeft - 6f,
            stripeTop,
            innerRight + 6f,
            stripeBottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    innerLeft - 6f, stripeTop, innerRight + 6f, stripeTop,
                    intArrayOf(
                        Color.argb(40, 36, 138, 247),
                        SKY_BLUE,
                        ROYAL_BLUE,
                        SKY_BLUE,
                        Color.argb(40, 36, 138, 247)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        val bannerHalfW = 190f
        val bannerTop = 83f
        val bannerBottom = 115f
        val bannerMidY = (bannerTop + bannerBottom) / 2f
        val pointInset = 15f
        val bannerLeft = contentCenterX - bannerHalfW
        val bannerRight = contentCenterX + bannerHalfW

        val hexBanner = Path().apply {
            moveTo(bannerLeft, bannerMidY)
            lineTo(bannerLeft + pointInset, bannerTop)
            lineTo(bannerRight - pointInset, bannerTop)
            lineTo(bannerRight, bannerMidY)
            lineTo(bannerRight - pointInset, bannerBottom)
            lineTo(bannerLeft + pointInset, bannerBottom)
            close()
        }
        canvas.drawPath(
            hexBanner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bannerLeft, bannerTop, bannerRight, bannerBottom,
                    intArrayOf(NAVY_DEEP, ROYAL_BLUE, NAVY_ROYAL, NAVY_DEEP),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawPath(
            hexBanner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
                shader = LinearGradient(
                    bannerLeft, bannerTop, bannerRight, bannerBottom,
                    intArrayOf(GOLD_PRIMARY, GOLD_HIGHLIGHT, GOLD_DARK, GOLD_HIGHLIGHT, GOLD_PRIMARY),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawText(
            "MONEY RECEIPT",
            contentCenterX,
            bannerMidY + 7.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 21.5f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                letterSpacing = 0.08f
            }
        )

        // 5. Inline Labeled Data-Entry Fields (100% Empty when data is null/blank)
        // Row 1: Receipt No. (Left) | Date (Right)
        val r1Top = 127.5f
        val r1Bottom = 148f
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "Receipt No. :",
            startX = innerLeft,
            boxEndX = innerLeft + 236f,
            top = r1Top,
            bottom = r1Bottom,
            value = data?.receiptNo.orEmpty()
        )
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "Date :",
            startX = innerRight - 182f,
            boxEndX = innerRight,
            top = r1Top,
            bottom = r1Bottom,
            value = data?.date.orEmpty()
        )

        // Row 2: Received From :
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "Received From :",
            startX = innerLeft,
            boxEndX = innerRight,
            top = 154f,
            bottom = 174.5f,
            value = data?.receivedFrom.orEmpty()
        )

        // Row 3: Address :
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "Address :",
            startX = innerLeft,
            boxEndX = innerRight,
            top = 180.5f,
            bottom = 201f,
            value = data?.address.orEmpty()
        )

        // Row 4: The Sum of Taka (In Words) : — rendered in italic cursive handwriting ("tana hater lekha")
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "The Sum of Taka (In Words) :",
            startX = innerLeft,
            boxEndX = innerRight,
            top = 207f,
            bottom = 227.5f,
            value = data?.amountInWords.orEmpty(),
            customTypeface = handwritingTypeface,
            italic = true,
            preferredValueSize = 13.5f,
            minValueSize = 8.2f
        )

        // Row 5: Split "Amount Received (BDT)" + "৳" Box (Left) | "Payment Method :" + 6 Checkboxes (Right)
        val amtLeft = innerLeft
        val amtRight = innerLeft + 302f
        val amtTop = 235f
        val amtBottom = 283f
        val splitX = amtLeft + 120f
        val amtRadius = 9f
        val amtBoxRect = RectF(amtLeft, amtTop, amtRight, amtBottom)
        val amtClipPath = Path().apply {
            addRoundRect(amtBoxRect, amtRadius, amtRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(amtClipPath)

        // Left glossy dark navy-to-royal blue label panel
        canvas.drawRect(
            amtLeft,
            amtTop,
            splitX,
            amtBottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    amtLeft, amtTop, splitX, amtBottom,
                    intArrayOf(NAVY_DEEP, ROYAL_BLUE, NAVY_ROYAL),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        val amtLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.0f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val amtLabelCenterX = (amtLeft + splitX) / 2f
        canvas.drawText("Amount", amtLabelCenterX, amtTop + 20f, amtLabelPaint)
        canvas.drawText("Received (BDT)", amtLabelCenterX, amtTop + 34.5f, amtLabelPaint)

        // Right light ice-blue input area with Taka symbol "৳"
        canvas.drawRect(
            splitX,
            amtTop,
            amtRight,
            amtBottom,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    splitX, amtTop, amtRight, amtBottom,
                    intArrayOf(AMOUNT_ICE_TOP, AMOUNT_ICE_BOTTOM),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawText(
            "৳",
            splitX + 12f,
            (amtTop + amtBottom) / 2f + 9.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = LABEL_NAVY
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        )
        val rawAmtMain = data?.amountText?.trim().orEmpty()
        if (rawAmtMain.isNotBlank()) {
            val formattedAmt = TakaWordsConverter.formatAmountDisplay(rawAmtMain)
            drawFittedSingleLineText(
                canvas = canvas,
                text = formattedAmt,
                left = splitX + 36f,
                right = amtRight - 10f,
                centerY = (amtTop + amtBottom) / 2f,
                preferredSize = 18.0f,
                minSize = 10.5f,
                bold = true
            )
        }
        canvas.restore()

        canvas.drawRoundRect(
            amtBoxRect,
            amtRadius,
            amtRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.15f
                color = FIELD_BORDER_BLUE
            }
        )

        // Right Side: Payment Method + 2x3 Checkboxes
        drawPaymentMethodGrid(
            canvas = canvas,
            startX = amtRight + 14f,
            endX = innerRight,
            top = amtTop,
            bottom = amtBottom,
            selectedMethod = data?.paymentMethod.orEmpty()
        )

        // Row 6: Purpose / Particulars :
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "Purpose / Particulars :",
            startX = innerLeft,
            boxEndX = innerRight,
            top = 291f,
            bottom = 311.5f,
            value = data?.purpose.orEmpty()
        )

        // Row 7: Reference / Invoice No. :
        drawInlineLabeledBlankField(
            canvas = canvas,
            label = "Reference / Invoice No. :",
            startX = innerLeft,
            boxEndX = innerRight,
            top = 317.5f,
            bottom = 338f,
            value = data?.referenceNo.orEmpty()
        )

        // 6. Bottom Signatures: Received By (Left) & Authorized Signature & Seal (Right)
        val sigLineY = 365f
        val sigLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            strokeWidth = 1.05f
        }
        val sigTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 10.6f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val leftSigStart = innerLeft + 14f
        val leftSigEnd = innerLeft + 186f
        val leftReceivedBy = data?.receivedBy?.trim().orEmpty()
        if (leftReceivedBy.isNotBlank()) {
            drawFittedSingleLineText(
                canvas = canvas,
                text = leftReceivedBy,
                left = leftSigStart + 6f,
                right = leftSigEnd - 6f,
                centerY = sigLineY - 7.5f,
                preferredSize = 10.2f,
                minSize = 7.5f,
                bold = false,
                italic = true,
                centered = true
            )
        }
        canvas.drawLine(leftSigStart, sigLineY, leftSigEnd, sigLineY, sigLinePaint)
        canvas.drawText("Received By", (leftSigStart + leftSigEnd) / 2f, sigLineY + 13.5f, sigTextPaint)

        val rightSigStart = innerRight - 188f
        val rightSigEnd = innerRight - 12f
        if (signatureBitmap != null) {
            val sigRect = RectF(rightSigStart + 18f, sigLineY - 30f, rightSigEnd - 48f, sigLineY - 2f)
            drawBitmapFitCenter(canvas, signatureBitmap, sigRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        if (officeStampBitmap != null) {
            val stampRect = RectF(rightSigEnd - 56f, sigLineY - 38f, rightSigEnd - 6f, sigLineY - 1f)
            drawBitmapFitCenter(
                canvas,
                officeStampBitmap,
                stampRect,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 225 }
            )
        }
        canvas.drawLine(rightSigStart, sigLineY, rightSigEnd, sigLineY, sigLinePaint)
        canvas.drawText("Authorized Signature & Seal", (rightSigStart + rightSigEnd) / 2f, sigLineY + 13.5f, sigTextPaint)
    }

    /**
     * Draws label above a rounded blue-outlined box (for Customer Copy).
     */
    private fun drawStackedBlankField(
        canvas: Canvas,
        label: String,
        left: Float,
        top: Float,
        right: Float,
        boxHeight: Float,
        value: String = "",
        maxLines: Int = 1
    ): Float {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelBaseline = top + 8.0f
        canvas.drawText(label, left + 1f, labelBaseline, labelPaint)

        val boxTop = labelBaseline + 2.8f
        val boxBottom = boxTop + boxHeight
        val boxRect = RectF(left, boxTop, right, boxBottom)

        canvas.drawRoundRect(
            boxRect,
            4.8f,
            4.8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
        )
        canvas.drawRoundRect(
            boxRect,
            4.8f,
            4.8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.0f
                color = FIELD_BORDER_BLUE
            }
        )
        if (value.isNotBlank()) {
            if (maxLines > 1) {
                drawWrappedBoxText(
                    canvas = canvas,
                    text = value,
                    left = boxRect.left + 6f,
                    top = boxRect.top + 1.5f,
                    right = boxRect.right - 6f,
                    bottom = boxRect.bottom - 1.5f,
                    preferredSize = 8.1f,
                    minSize = 6.2f
                )
            } else {
                drawFittedSingleLineText(
                    canvas = canvas,
                    text = value,
                    left = boxRect.left + 6f,
                    right = boxRect.right - 6f,
                    centerY = boxRect.centerY(),
                    preferredSize = 8.4f,
                    minSize = 6.4f
                )
            }
        }
        return boxBottom
    }

    /**
     * Draws label inline on the left + rounded blue-outlined box to the right.
     */
    private fun drawInlineLabeledBlankField(
        canvas: Canvas,
        label: String,
        startX: Float,
        boxEndX: Float,
        top: Float,
        bottom: Float,
        value: String = "",
        customTypeface: Typeface? = null,
        italic: Boolean = false,
        preferredValueSize: Float = 10.6f,
        minValueSize: Float = 7.4f
    ) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 11.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val midY = (top + bottom) / 2f
        canvas.drawText(label, startX, midY + 4.0f, labelPaint)

        val labelWidth = labelPaint.measureText(label)
        val boxLeft = startX + labelWidth + 8f
        val boxRect = RectF(boxLeft, top, boxEndX, bottom)

        // Soft semi-translucent white background lets faint watermark show gently while keeping boxes 100% clean
        canvas.drawRoundRect(
            boxRect,
            5.5f,
            5.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(212, 255, 255, 255)
            }
        )
        canvas.drawRoundRect(
            boxRect,
            5.5f,
            5.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.05f
                color = FIELD_BORDER_BLUE
            }
        )
        if (value.isNotBlank()) {
            drawFittedSingleLineText(
                canvas = canvas,
                text = value,
                left = boxRect.left + 8f,
                right = boxRect.right - 8f,
                centerY = boxRect.centerY(),
                preferredSize = preferredValueSize,
                minSize = minValueSize,
                italic = italic,
                customTypeface = customTypeface
            )
        }
    }

    private fun drawPaymentMethodGrid(
        canvas: Canvas,
        startX: Float,
        endX: Float,
        top: Float,
        bottom: Float,
        selectedMethod: String = ""
    ) {
        val midY = (top + bottom) / 2f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 11.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Payment Method :", startX, midY + 4.0f, titlePaint)

        val titleW = titlePaint.measureText("Payment Method :")
        val gridLeft = startX + titleW + 14f
        val col1X = gridLeft
        val col2X = gridLeft + ((endX - gridLeft) * 0.52f).coerceAtLeast(86f)

        val col1Options = listOf("Cash", "bKash", "Card")
        val col2Options = listOf("Bank", "Nagad", "Other")
        val rowOffsets = listOf(-16.5f, 0f, 16.5f)

        val cbSize = 12.5f
        val cbFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
        }
        val cbSelectedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCEBFF")
        }
        val cbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
            color = FIELD_BORDER_BLUE
        }
        val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = LABEL_NAVY
        }
        val optTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_NAVY
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        for (r in 0 until 3) {
            val rowCy = midY + rowOffsets[r]
            val cbTop = rowCy - cbSize / 2f

            // Column 1 checkbox + label
            val r1 = RectF(col1X, cbTop, col1X + cbSize, cbTop + cbSize)
            val checked1 = selectedMethod.equals(col1Options[r], ignoreCase = true)
            canvas.drawRoundRect(r1, 2.6f, 2.6f, if (checked1) cbSelectedFillPaint else cbFillPaint)
            canvas.drawRoundRect(r1, 2.6f, 2.6f, cbBorderPaint)
            if (checked1) {
                drawCheckboxTick(canvas, r1, checkPaint)
            }
            canvas.drawText(col1Options[r], r1.right + 7f, rowCy + 3.8f, optTextPaint)

            // Column 2 checkbox + label
            val r2 = RectF(col2X, cbTop, col2X + cbSize, cbTop + cbSize)
            val checked2 = selectedMethod.equals(col2Options[r], ignoreCase = true)
            canvas.drawRoundRect(r2, 2.6f, 2.6f, if (checked2) cbSelectedFillPaint else cbFillPaint)
            canvas.drawRoundRect(r2, 2.6f, 2.6f, cbBorderPaint)
            if (checked2) {
                drawCheckboxTick(canvas, r2, checkPaint)
            }
            canvas.drawText(col2Options[r], r2.right + 7f, rowCy + 3.8f, optTextPaint)
        }
    }

    private fun drawCheckboxTick(canvas: Canvas, box: RectF, paint: Paint) {
        val p = Path().apply {
            moveTo(box.left + box.width() * 0.20f, box.top + box.height() * 0.54f)
            lineTo(box.left + box.width() * 0.43f, box.top + box.height() * 0.78f)
            lineTo(box.left + box.width() * 0.82f, box.top + box.height() * 0.24f)
        }
        canvas.drawPath(p, paint)
    }

    private fun drawFittedSingleLineText(
        canvas: Canvas,
        text: String,
        left: Float,
        right: Float,
        centerY: Float,
        preferredSize: Float,
        minSize: Float,
        bold: Boolean = false,
        italic: Boolean = false,
        centered: Boolean = false,
        customTypeface: Typeface? = null
    ) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val maxW = (right - left).coerceAtLeast(10f)
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY_DEEP
            if (customTypeface != null) {
                typeface = customTypeface
                if (italic) textSkewX = -0.10f
                if (bold) isFakeBoldText = true
            } else {
                typeface = Typeface.create(Typeface.SANS_SERIF, style)
            }
            textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        }
        var sz = preferredSize
        paint.textSize = sz
        while (paint.measureText(clean) > maxW && sz > minSize) {
            sz -= 0.4f
            paint.textSize = sz
        }
        val drawn = if (paint.measureText(clean) <= maxW) {
            clean
        } else {
            var truncated = clean
            while (truncated.length > 3 && paint.measureText("$truncated…") > maxW) {
                truncated = truncated.dropLast(1)
            }
            "$truncated…"
        }
        val fm = paint.fontMetrics
        val baseline = centerY - (fm.ascent + fm.descent) / 2f
        val x = if (centered) (left + right) / 2f else left
        canvas.drawText(drawn, x, baseline, paint)
    }

    private fun drawWrappedBoxText(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        preferredSize: Float,
        minSize: Float
    ) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val maxW = (right - left).coerceAtLeast(10f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = NAVY_DEEP
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = preferredSize
        }
        val words = clean.split(Regex("\\s+"))
        var lines: List<String> = emptyList()
        var sz = preferredSize
        while (sz >= minSize) {
            paint.textSize = sz
            val built = mutableListOf<String>()
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxW) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) built += current
                    current = word
                }
            }
            if (current.isNotEmpty()) built += current
            val lineH = sz * 1.2f
            if (built.size <= 2 && built.size * lineH <= (bottom - top)) {
                lines = built
                break
            }
            lines = built
            sz -= 0.4f
        }
        val lineH = paint.textSize * 1.18f
        val startY = top + (bottom - top - lines.take(2).size * lineH) / 2f - paint.fontMetrics.ascent
        lines.take(2).forEachIndexed { idx, line ->
            val fitted = if (paint.measureText(line) <= maxW) line else {
                var t = line
                while (t.length > 3 && paint.measureText("$t…") > maxW) t = t.dropLast(1)
                "$t…"
            }
            canvas.drawText(fitted, left, startY + idx * lineH, paint)
        }
    }

    private fun drawBottomCurvedFooter(
        canvas: Canvas,
        width: Float,
        height: Float,
        dividerX: Float
    ) {
        // Layer 1: Upper light-to-sky blue sweeping wave ribbon
        val skyRibbon = Path().apply {
            moveTo(0f, height - 24f)
            cubicTo(
                width * 0.14f, height - 10f,
                width * 0.28f, height - 34f,
                width * 0.56f, height - 58f
            )
            cubicTo(
                width * 0.72f, height - 70f,
                width * 0.90f, height - 18f,
                width, height - 48f
            )
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        canvas.drawPath(
            skyRibbon,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, height - 60f, width, height,
                    intArrayOf(SKY_BLUE, CYAN_HIGHLIGHT, SKY_BLUE, ROYAL_BLUE),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Layer 2: Luminous bright blue-to-royal wave mid-crest
        val royalWave = Path().apply {
            moveTo(0f, height - 20f)
            cubicTo(
                width * 0.16f, height - 4f,
                width * 0.30f, height - 30f,
                width * 0.55f, height - 48f
            )
            cubicTo(
                width * 0.74f, height - 58f,
                width * 0.89f, height - 12f,
                width, height - 40f
            )
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        canvas.drawPath(
            royalWave,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, height - 52f, width, height,
                    intArrayOf(ROYAL_BLUE, SKY_BLUE, ROYAL_BLUE, NAVY_ROYAL),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Layer 3: Deep Navy Footer Body
        val deepFooter = Path().apply {
            moveTo(0f, height - 14f)
            cubicTo(
                width * 0.18f, height - 2f,
                width * 0.34f, height - 24f,
                width * 0.56f, height - 36f
            )
            cubicTo(
                width * 0.76f, height - 44f,
                width * 0.91f, height - 6f,
                width, height - 30f
            )
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        canvas.drawPath(
            deepFooter,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, height - 38f, width, height,
                    intArrayOf(NAVY_DEEP, NAVY_ROYAL, NAVY_DEEP),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Crisp glowing cyan ribbon edge trace
        val crestGlow = Path().apply {
            moveTo(0f, height - 14f)
            cubicTo(
                width * 0.18f, height - 2f,
                width * 0.34f, height - 24f,
                width * 0.56f, height - 36f
            )
            cubicTo(
                width * 0.76f, height - 44f,
                width * 0.91f, height - 6f,
                width, height - 30f
            )
        }
        canvas.drawPath(
            crestGlow,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                color = Color.argb(170, 130, 210, 255)
            }
        )

        // Centered white italic message with horizontal flanking lines: ——— Thank You for Your Payment ———
        val mainCenterX = (dividerX + width) / 2f
        val textY = height - 12.5f
        val msgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        canvas.drawText(FOOTER_MESSAGE, mainCenterX, textY, msgPaint)

        val textHalfW = msgPaint.measureText(FOOTER_MESSAGE) / 2f
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            strokeWidth = 1.0f
        }
        val dashY = textY - 4.5f
        val dashLen = 54f
        canvas.drawLine(mainCenterX - textHalfW - 14f - dashLen, dashY, mainCenterX - textHalfW - 14f, dashY, dashPaint)
        canvas.drawLine(mainCenterX + textHalfW + 14f, dashY, mainCenterX + textHalfW + 14f + dashLen, dashY, dashPaint)
    }

    private fun drawPerforatedDivider(
        canvas: Canvas,
        dividerX: Float,
        top: Float,
        bottom: Float
    ) {
        val perfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DIVIDER_BLUE
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            pathEffect = DashPathEffect(floatArrayOf(4.2f, 3.8f), 0f)
        }
        canvas.drawLine(dividerX, top + 2f, dividerX, bottom - 2f, perfPaint)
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

    /**
     * Inserts a PNG pHYs chunk encoding 300 DPI (11811 pixels per meter) so commercial
     * printing software detects 300 DPI metadata directly from the exported PNG.
     */
    private fun injectPng300DpiPhysChunk(pngBytes: ByteArray): ByteArray {
        val ihdrEnd = 33
        if (pngBytes.size <= ihdrEnd) return pngBytes

        val pixelsPerMeter = 11811 // 300 DPI / 0.0254 m/in = 11811.0236
        val chunkData = ByteBuffer.allocate(9)
            .putInt(pixelsPerMeter)
            .putInt(pixelsPerMeter)
            .put(1.toByte())
            .array()

        val typeAndData = ByteArray(4 + chunkData.size)
        System.arraycopy("pHYs".toByteArray(Charsets.US_ASCII), 0, typeAndData, 0, 4)
        System.arraycopy(chunkData, 0, typeAndData, 4, chunkData.size)

        val crc = CRC32().apply { update(typeAndData) }.value.toInt()
        val out = ByteArrayOutputStream(pngBytes.size + 21)
        out.write(pngBytes, 0, ihdrEnd)
        out.write(ByteBuffer.allocate(4).putInt(chunkData.size).array())
        out.write(typeAndData)
        out.write(ByteBuffer.allocate(4).putInt(crc).array())
        out.write(pngBytes, ihdrEnd, pngBytes.size - ihdrEnd)
        return out.toByteArray()
    }
}
