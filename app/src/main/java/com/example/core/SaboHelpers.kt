package com.example.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.data.BillModel
import java.net.URLEncoder
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val EXPIRY_CHANNEL_ID = "sabo_expiry_alerts"

fun formatMoney(amount: Double, currency: String = "Rs"): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        minimumFractionDigits = 0
    }
    return "$currency ${nf.format(amount)}"
}

fun formatDate(epochMs: Long): String {
    if (epochMs <= 0L) return "No date"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMs))
}

fun formatDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(epochMs))
}

fun buildBillShareText(bill: BillModel, currency: String): String = buildString {
    appendLine("🧾 *${bill.shopName.ifBlank { "Sabo Helper Shop" }}*")
    if (bill.shopWhatsapp.isNotBlank()) appendLine("📱 WhatsApp: ${bill.shopWhatsapp}")
    appendLine("Bill #: ${bill.billNumber}")
    appendLine("Date: ${formatDateTime(bill.createdEpochMs)}")
    appendLine("Customer: ${bill.customerName.ifBlank { "Walk-in" }}")
    appendLine("------------------------")
    appendLine(bill.itemsSummary)
    appendLine("------------------------")
    appendLine("Subtotal: ${formatMoney(bill.subtotal, currency)}")
    if (bill.discount > 0) appendLine("Discount: -${formatMoney(bill.discount, currency)}")
    appendLine("*Total: ${formatMoney(bill.total, currency)}*")
    appendLine("Payment: ${bill.paymentMethod.name}")
    appendLine("\nThank you for shopping with us! — Sabo Helper")
}

fun shareToWhatsApp(context: Context, phone: String, message: String) {
    val cleaned = phone.replace(Regex("[^0-9+]"), "")
    val encoded = try {
        URLEncoder.encode(message, "UTF-8")
    } catch (_: Exception) {
        message
    }
    val intent = if (cleaned.length >= 7) {
        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleaned?text=$encoded"))
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(Intent.createChooser(intent, "Share via WhatsApp"))
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(fallback, "Share Bill"))
    }
}

fun openDirections(context: Context, lat: Double, lon: Double, label: String) {
    val encodedLabel = try {
        URLEncoder.encode(label, "UTF-8")
    } catch (_: Exception) {
        label
    }
    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon"))
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(web)
    }
}

fun openExternalUrl(context: Context, url: String) {
    val trimmed = url.trim()
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) { }
}

fun printBillHtml(context: Context, bill: BillModel, currency: String) {
    val activity = context.findActivity() ?: return
    val webView = WebView(activity)
    val safeItems = bill.itemsSummary
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", "<br/>")
    val html = """
        <html>
        <head><style>
          body { font-family: monospace; padding: 16px; color: #111; }
          h2 { margin: 0 0 4px 0; }
          hr { border: none; border-top: 1px dashed #444; margin: 10px 0; }
          .row { display: flex; justify-content: space-between; margin: 4px 0; }
          .total { font-size: 18px; font-weight: bold; }
        </style></head>
        <body>
          <h2>${escapeHtml(bill.shopName.ifBlank { "Sabo Helper Shop" })}</h2>
          <div>${if (bill.shopWhatsapp.isNotBlank()) "WhatsApp: ${escapeHtml(bill.shopWhatsapp)}" else ""}</div>
          <div>Bill #: ${escapeHtml(bill.billNumber)} | ${formatDateTime(bill.createdEpochMs)}</div>
          <div>Customer: ${escapeHtml(bill.customerName)}</div>
          <hr/>
          <div>$safeItems</div>
          <hr/>
          <div class="row"><span>Subtotal</span><span>${formatMoney(bill.subtotal, currency)}</span></div>
          ${if (bill.discount > 0) "<div class=\"row\"><span>Discount</span><span>-${formatMoney(bill.discount, currency)}</span></div>" else ""}
          <div class="row total"><span>TOTAL</span><span>${formatMoney(bill.total, currency)}</span></div>
          <div>Payment: ${bill.paymentMethod.name}</div>
          <hr/>
          <div style="text-align:center;">Thank you! Generated by Sabo Helper</div>
        </body>
        </html>
    """.trimIndent()

    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            val adapter = view.createPrintDocumentAdapter("Bill_${bill.billNumber}")
            printManager?.print(
                "SaboBill_${bill.billNumber}",
                adapter,
                PrintAttributes.Builder().build()
            )
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun escapeHtml(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

fun sendExpiryNotification(context: Context, title: String, message: String) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            EXPIRY_CHANNEL_ID,
            "Expiry Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for shop products nearing expiration"
        }
        manager.createNotificationChannel(channel)
    }
    val notification = NotificationCompat.Builder(context, EXPIRY_CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .build()
    manager.notify(title.hashCode(), notification)
}

fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
} catch (_: Exception) {
    null
}
