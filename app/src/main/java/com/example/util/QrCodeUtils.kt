package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.content.FileProvider
import com.example.data.local.CompanyProfileEntity
import com.example.data.local.PaymentTermOptions
import com.example.data.local.PurchaseOrderEntity
import com.example.data.local.PurchaseOrderItemEntity
import com.example.data.local.PurchaseOrderWithItems
import com.example.ui.viewmodel.DraftPoItem
import com.example.ui.viewmodel.DraftPurchaseOrderState
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream

@JsonClass(generateAdapter = true)
data class PoQrItemPayload(
    val p: String,
    val s: String,
    val c: String,
    val z: String,
    val q: Double,
    val u: String,
    val r: Double
) {
    val lineTotal: Double get() = q * r
}

@JsonClass(generateAdapter = true)
data class PoQrPayload(
    val app: String = "TB_PO",
    val v: Int = 1,
    val po: String,
    val co: String,
    val dt: Long,
    val dl: String,
    val pt: String = "",
    val nt: String,
    val ds: Double,
    val vp: Double,
    val sub: Double,
    val tot: Double,
    val ic: Int,
    val tr: Boolean = false,
    val it: List<PoQrItemPayload> = emptyList()
)

data class DecodedPoSummary(
    val poNumber: String,
    val companyName: String,
    val orderDateMillis: Long,
    val deliveryDateText: String,
    val paymentTerm: String = "Bank",
    val notes: String,
    val suppliers: List<String>,
    val items: List<PoQrItemPayload>,
    val totalItemCount: Int,
    val subtotal: Double,
    val discountAmount: Double,
    val vatPercent: Double,
    val grandTotal: Double,
    val isTruncated: Boolean,
    val matchedLocalOrder: PurchaseOrderWithItems? = null
) {
    val vatAmount: Double
        get() = (subtotal - discountAmount).coerceAtLeast(0.0) * (vatPercent / 100.0)

    fun toDraftState(): DraftPurchaseOrderState {
        if (matchedLocalOrder != null) {
            val order = matchedLocalOrder.order
            return DraftPurchaseOrderState(
                editingPoId = order.id,
                poNumber = order.poNumber,
                orderDateMillis = order.orderDateMillis,
                deliveryDateText = order.deliveryDateText,
                paymentTerm = PaymentTermOptions.normalize(order.paymentTerm).ifBlank { "Bank" },
                notes = order.notes,
                discountText = if (order.discountAmount > 0.0) order.discountAmount.toString() else "",
                vatPercentText = if (order.vatPercent > 0.0) order.vatPercent.toString() else "",
                items = matchedLocalOrder.items.map { item ->
                    DraftPoItem(
                        productName = item.productName,
                        supplierId = item.supplierId,
                        supplierName = item.supplierName,
                        colour = item.colour,
                        size = item.size,
                        quantity = item.quantity,
                        unit = item.unit,
                        unitPrice = item.unitPrice
                    )
                }
            )
        }
        return DraftPurchaseOrderState(
            editingPoId = 0L,
            poNumber = poNumber,
            orderDateMillis = orderDateMillis,
            deliveryDateText = deliveryDateText,
            paymentTerm = PaymentTermOptions.normalize(paymentTerm).ifBlank { "Bank" },
            notes = notes,
            discountText = if (discountAmount > 0.0) discountAmount.toString() else "",
            vatPercentText = if (vatPercent > 0.0) vatPercent.toString() else "",
            items = items.map { item ->
                DraftPoItem(
                    productName = item.p,
                    supplierName = item.s,
                    colour = item.c,
                    size = item.z,
                    quantity = item.q,
                    unit = item.u,
                    unitPrice = item.r
                )
            }
        )
    }
}

object QrCodeUtils {

    private const val MAX_QR_CHARS = 1350

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val payloadAdapter by lazy {
        moshi.adapter(PoQrPayload::class.java)
    }

    fun encodeFromDraft(
        company: CompanyProfileEntity,
        draft: DraftPurchaseOrderState
    ): String {
        val items = draft.items.map {
            PoQrItemPayload(
                p = it.productName.trim(),
                s = it.supplierName.trim(),
                c = it.colour.trim(),
                z = it.size.trim(),
                q = it.quantity,
                u = it.unit.trim(),
                r = it.unitPrice
            )
        }
        return buildCompactJson(
            poNumber = draft.poNumber.trim(),
            companyName = company.companyName.ifBlank { "Purchase Order" }.trim(),
            orderDateMillis = draft.orderDateMillis,
            deliveryDateText = draft.deliveryDateText.trim(),
            paymentTerm = draft.paymentTerm.trim(),
            notes = draft.notes.trim(),
            discountAmount = draft.discountAmount,
            vatPercent = draft.vatPercent,
            subtotal = draft.subtotal,
            grandTotal = draft.grandTotal,
            items = items
        )
    }

    fun encodeFromOrder(
        company: CompanyProfileEntity,
        order: PurchaseOrderEntity,
        items: List<PurchaseOrderItemEntity>
    ): String {
        val subtotal = items.sumOf { it.lineTotal }
        val discount = order.discountAmount.coerceAtLeast(0.0)
        val afterDisc = (subtotal - discount).coerceAtLeast(0.0)
        val vat = afterDisc * (order.vatPercent.coerceAtLeast(0.0) / 100.0)
        val grandTotal = afterDisc + vat
        val qrItems = items.map {
            PoQrItemPayload(
                p = it.productName.trim(),
                s = it.supplierName.trim(),
                c = it.colour.trim(),
                z = it.size.trim(),
                q = it.quantity,
                u = it.unit.trim(),
                r = it.unitPrice
            )
        }
        return buildCompactJson(
            poNumber = order.poNumber.trim(),
            companyName = company.companyName.ifBlank { "Purchase Order" }.trim(),
            orderDateMillis = order.orderDateMillis,
            deliveryDateText = order.deliveryDateText.trim(),
            paymentTerm = order.paymentTerm.trim(),
            notes = order.notes.trim(),
            discountAmount = discount,
            vatPercent = order.vatPercent,
            subtotal = subtotal,
            grandTotal = grandTotal,
            items = qrItems
        )
    }

    fun encodeFromOrderWithItems(
        company: CompanyProfileEntity,
        orderWithItems: PurchaseOrderWithItems
    ): String = encodeFromOrder(company, orderWithItems.order, orderWithItems.items)

    private fun buildCompactJson(
        poNumber: String,
        companyName: String,
        orderDateMillis: Long,
        deliveryDateText: String,
        paymentTerm: String,
        notes: String,
        discountAmount: Double,
        vatPercent: Double,
        subtotal: Double,
        grandTotal: Double,
        items: List<PoQrItemPayload>
    ): String {
        val fullPayload = PoQrPayload(
            po = poNumber,
            co = companyName.take(64),
            dt = orderDateMillis,
            dl = deliveryDateText.take(48),
            pt = paymentTerm.take(24),
            nt = notes.take(90),
            ds = discountAmount,
            vp = vatPercent,
            sub = subtotal,
            tot = grandTotal,
            ic = items.size,
            tr = false,
            it = items
        )
        val fullJson = payloadAdapter.toJson(fullPayload)
        if (fullJson.length <= MAX_QR_CHARS) return fullJson

        // Progressively trim item list so QR stays reliably scannable
        val trimmedNotePayload = fullPayload.copy(nt = notes.take(36))
        var count = items.size
        while (count > 0) {
            val candidate = trimmedNotePayload.copy(
                tr = count < items.size,
                it = items.take(count)
            )
            val json = payloadAdapter.toJson(candidate)
            if (json.length <= MAX_QR_CHARS) return json
            count = if (count > 8) count - 2 else count - 1
        }

        val summaryOnly = trimmedNotePayload.copy(tr = items.isNotEmpty(), it = emptyList())
        return payloadAdapter.toJson(summaryOnly)
    }

    fun decodePayload(
        rawText: String,
        savedOrders: List<PurchaseOrderWithItems> = emptyList()
    ): DecodedPoSummary? {
        val clean = rawText.trim()
        if (clean.isBlank()) return null

        // 1. Try structured TB_PO JSON payload
        if (clean.startsWith("{")) {
            val parsed = runCatching { payloadAdapter.fromJson(clean) }.getOrNull()
            if (parsed != null && parsed.app == "TB_PO" && parsed.po.isNotBlank()) {
                val localMatch = savedOrders.find {
                    it.order.poNumber.equals(parsed.po.trim(), ignoreCase = true)
                }
                val finalItems = if (parsed.tr && localMatch != null && localMatch.items.isNotEmpty()) {
                    localMatch.items.map {
                        PoQrItemPayload(
                            p = it.productName,
                            s = it.supplierName,
                            c = it.colour,
                            z = it.size,
                            q = it.quantity,
                            u = it.unit,
                            r = it.unitPrice
                        )
                    }
                } else {
                    parsed.it
                }
                val suppliers = finalItems.map { it.s }.filter { it.isNotBlank() }.distinct()
                return DecodedPoSummary(
                    poNumber = parsed.po,
                    companyName = parsed.co.ifBlank { "Purchase Order" },
                    orderDateMillis = parsed.dt,
                    deliveryDateText = parsed.dl,
                    paymentTerm = PaymentTermOptions.normalize(parsed.pt).ifBlank {
                        localMatch?.order?.paymentTerm ?: "Bank"
                    },
                    notes = parsed.nt,
                    suppliers = suppliers,
                    items = finalItems,
                    totalItemCount = maxOf(parsed.ic, finalItems.size),
                    subtotal = parsed.sub,
                    discountAmount = parsed.ds,
                    vatPercent = parsed.vp,
                    grandTotal = parsed.tot,
                    isTruncated = parsed.tr && localMatch == null,
                    matchedLocalOrder = localMatch
                )
            }
        }

        // 2. Fallback: TB_PO_REF:<poNumber> or direct PO number lookup in local saved orders
        val refPo = clean.removePrefix("TB_PO_REF:").trim()
        val localMatch = savedOrders.find {
            it.order.poNumber.equals(refPo, ignoreCase = true)
        }
        if (localMatch != null) {
            val order = localMatch.order
            val subtotal = localMatch.items.sumOf { it.lineTotal }
            val afterDisc = (subtotal - order.discountAmount).coerceAtLeast(0.0)
            val grandTotal = afterDisc + afterDisc * (order.vatPercent / 100.0)
            val qrItems = localMatch.items.map {
                PoQrItemPayload(
                    p = it.productName,
                    s = it.supplierName,
                    c = it.colour,
                    z = it.size,
                    q = it.quantity,
                    u = it.unit,
                    r = it.unitPrice
                )
            }
            return DecodedPoSummary(
                poNumber = order.poNumber,
                companyName = "Purchase Order",
                orderDateMillis = order.orderDateMillis,
                deliveryDateText = order.deliveryDateText,
                paymentTerm = PaymentTermOptions.normalize(order.paymentTerm).ifBlank { "Bank" },
                notes = order.notes,
                suppliers = qrItems.map { it.s }.filter { it.isNotBlank() }.distinct(),
                items = qrItems,
                totalItemCount = qrItems.size,
                subtotal = subtotal,
                discountAmount = order.discountAmount,
                vatPercent = order.vatPercent,
                grandTotal = grandTotal,
                isTruncated = false,
                matchedLocalOrder = localMatch
            )
        }

        return null
    }

    fun encodeMatrix(content: String, sizePx: Int = 512): BitMatrix {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        return QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        darkColor: Int = Color.BLACK,
        lightColor: Int = Color.WHITE
    ): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val matrix = encodeMatrix(content, sizePx)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val maxDim = maxOf(bitmap.width, bitmap.height)
        val scaled = if (maxDim > 1024) {
            val scale = 1024f / maxDim.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }

        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        return decodeLuminanceSource(source)
    }

    fun decodeQrFromYuv(
        data: ByteArray,
        width: Int,
        height: Int
    ): String? {
        if (data.size < width * height) return null
        val source = PlanarYUVLuminanceSource(
            data,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        return decodeLuminanceSource(source)
    }

    private fun decodeLuminanceSource(source: com.google.zxing.LuminanceSource): String? {
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        val reader = MultiFormatReader().apply { setHints(hints) }

        val candidates = listOf(
            BinaryBitmap(HybridBinarizer(source)),
            BinaryBitmap(GlobalHistogramBinarizer(source)),
            BinaryBitmap(HybridBinarizer(source.invert()))
        )

        for (candidate in candidates) {
            val result = runCatching { reader.decodeWithState(candidate).text }.getOrNull()
            reader.reset()
            if (!result.isNullOrBlank()) return result
        }
        return null
    }

    fun shareQrImage(context: Context, bitmap: Bitmap, poNumber: String) {
        val qrDir = File(context.cacheDir, "qrs").apply { mkdirs() }
        val safePo = poNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(qrDir, "QR_PO_${safePo}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "QR Code for Purchase Order #$poNumber")
            putExtra(Intent.EXTRA_TEXT, "Scan this QR code inside Purchase Order to view summary for PO #$poNumber.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Purchase Order QR Code"))
    }
}
