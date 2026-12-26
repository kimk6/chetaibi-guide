package dz.chetaibi.guide.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Safe wrappers for external Android intents (dialer, maps, email, share).
 * Sanitizes inputs and catches ActivityNotFoundException / SecurityException
 * so the app never crashes on tablets, emulators, or devices without handlers.
 */
object SafeIntents {
    fun openDialer(context: Context, rawNumber: String, isArabic: Boolean) {
        val cleaned = rawNumber.trim().filter { it.isDigit() || it in setOf('+', '*', '#') }
        if (cleaned.isEmpty()) {
            showFallback(context, if (isArabic) "رقم الهاتف غير متوفر" else "Numéro invalide")
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}"))
        runCatching { context.startActivity(intent) }
            .onFailure {
                showFallback(context, if (isArabic) "تعذر فتح تطبيق الهاتف" else "Impossible d'ouvrir le téléphone")
            }
    }

    fun openGeo(context: Context, lat: Double?, lng: Double?, label: String, isArabic: Boolean) {
        if (lat == null || lng == null || !lat.isFinite() || !lng.isFinite() || lat !in -85.0..85.0 || lng !in -180.0..180.0) {
            showFallback(context, if (isArabic) "الإحداثيات غير متوفرة" else "Coordonnées indisponibles")
            return
        }
        val encodedLabel = Uri.encode(label.take(120))
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(intent) }
            .onFailure {
                showFallback(context, if (isArabic) "لا يوجد تطبيق خرائط متاح" else "Aucune application de cartes disponible")
            }
    }

    fun openEmail(context: Context, rawEmail: String, isArabic: Boolean) {
        val email = rawEmail.trim()
        if (email.isEmpty() || !email.contains('@')) {
            showFallback(context, if (isArabic) "البريد الإلكتروني غير صالح" else "Adresse e-mail invalide")
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(email)}"))
        runCatching { context.startActivity(intent) }
            .onFailure {
                showFallback(context, if (isArabic) "لا يوجد تطبيق بريد متاح" else "Aucune application mail disponible")
            }
    }

    fun shareText(context: Context, text: String, chooserTitle: String, isArabic: Boolean) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, chooserTitle)) }
            .onFailure {
                showFallback(context, if (isArabic) "تعذرت المشاركة حالياً" else "Partage indisponible")
            }
    }

    private fun showFallback(context: Context, message: String) {
        runCatching { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
    }
}
