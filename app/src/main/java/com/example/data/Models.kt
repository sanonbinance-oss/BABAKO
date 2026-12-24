package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

enum class UserRole(val key: String, val label: String, val shortBadge: String, val freeQuota: Int) {
    INDIVIDUAL("individual", "Particulier / Acheteur", "Particulier", 3),
    MERCHANT("merchant", "Commerçant / Revendeur", "Commerçant", 10),
    WHOLESALER("wholesaler", "Grossiste / Fournisseur", "Grossiste", 5),
    SUPER_ADMIN("super_admin", "Super-Admin", "Admin", Int.MAX_VALUE);

    companion object {
        fun fromKey(key: String?): UserRole = entries.firstOrNull { it.key == key } ?: INDIVIDUAL
        val registerChoices = listOf(INDIVIDUAL, MERCHANT, WHOLESALER)
    }
}

object FasoConstants {
    const val ALL_BURKINA = "Tout le Burkina"

    val CITIES = listOf(
        "Ouagadougou",
        "Bobo-Dioulasso",
        "Koudougou",
        "Banfora",
        "Ouahigouya",
        "Tenkodogo",
        "Fada N'Gourma",
        "Kaya"
    )

    val CITY_FILTERS = listOf(ALL_BURKINA) + CITIES

    val CATEGORIES = listOf(
        "Tout",
        "Alimentation & Vivres",
        "Habillement & Bazin",
        "Téléphones & Électronique",
        "Cosmétiques & Beauté",
        "Quincaillerie & Construction",
        "Moto & Pièces",
        "Maison & Meubles"
    )

    val PRODUCT_CATEGORIES = CATEGORIES.filter { it != "Tout" }

    val ROLE_FILTERS = listOf(
        "all" to "Tous",
        "wholesaler" to "Grossistes",
        "merchant" to "Commerçants",
        "individual" to "Particuliers"
    )

    val SHIPPING_COMPANIES = listOf(
        "TSR",
        "STAF",
        "Rakieta",
        "Retrait sur place"
    )

    val DEFAULT_API_URL: String = BuildConfig.BASE_URL
    const val SUPPORT_WHATSAPP_PHONE = "+22607452674"
    const val BOOST_PRICE_FCFA = 1500
    const val PRO_PLAN_PRICE_FCFA = 1500
    const val RFQ_PACK_PRICE_FCFA = 2500
    const val COMMISSION_RATE = 0.03

    val PREMIUM_PLANS = listOf(
        PremiumPlan("1_month", "1 Mois", "Découverte", 30, 1500, 2000, null),
        PremiumPlan("3_months", "3 Mois", "Populaire", 90, 4000, 5500, null),
        PremiumPlan("6_months", "6 Mois", "Grossiste", 180, 7500, 10000, null),
        PremiumPlan("1_year", "1 An", "VIP / Pro", 365, 12000, 18000, "Soit 1 000 FCFA / mois")
    )

    val SUBSCRIPTION_PAYMENT_METHODS = listOf("Orange Money", "Wave")

    const val PRIVACY_POLICY_TEXT =
        "Politique de Confidentialité — BABAKO\n\n" +
            "1. Données collectées : nom complet, numéro de téléphone, ville ou quartier, profil commercial, annonces et historique de commandes.\n\n" +
            "2. Finalité : mise en relation directe entre acheteurs, commerçants et grossistes au Burkina Faso, gestion des abonnements vendeurs et contact direct par appel ou WhatsApp.\n\n" +
            "3. Sécurité : vos mots de passe et codes PIN sont chiffrés, toutes les communications sont protégées et l'accès aux photos utilise le sélecteur sécurisé d'Android.\n\n" +
            "4. Vos droits : vous pouvez supprimer définitivement votre compte et vos données à tout moment depuis l'onglet Compte."
}

data class PremiumPlan(
    val code: String,
    val name: String,
    val badge: String,
    val durationDays: Int,
    val priceFcfa: Int,
    val oldPriceFcfa: Int,
    val monthlyNote: String? = null
) {
    val savingsFcfa: Int get() = (oldPriceFcfa - priceFcfa).coerceAtLeast(0)
}

fun discountPercent(currentPrice: Int, originalPrice: Int?): Int? {
    if (originalPrice == null || originalPrice <= currentPrice || originalPrice <= 0) return null
    val pct = kotlin.math.round(((originalPrice - currentPrice).toDouble() / originalPrice.toDouble()) * 100.0).toInt()
    return pct.takeIf { it >= 1 }
}

fun formatFcfa(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale.FRANCE)
    return "${formatter.format(amount)} FCFA"
}

fun formatFcfaLong(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.FRANCE)
    return "${formatter.format(amount)} FCFA"
}

fun formatShortDate(isoDate: String?): String {
    if (isoDate.isNullOrBlank()) return ""
    val datePart = isoDate.take(10)
    val parts = datePart.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else datePart
}

fun daysRemainingFromIso(isoDate: String?): Int {
    if (isoDate.isNullOrBlank()) return 0
    return try {
        val cleaned = isoDate.replace("Z", "+0000")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd"
        )
        var parsedTime: Long? = null
        for (p in patterns) {
            try {
                val sdf = java.text.SimpleDateFormat(p, Locale.US)
                sdf.isLenient = true
                parsedTime = sdf.parse(cleaned)?.time
                if (parsedTime != null) break
            } catch (_: Exception) { }
        }
        val target = parsedTime ?: return 0
        val diff = target - System.currentTimeMillis()
        if (diff <= 0L) 0 else kotlin.math.ceil(diff / 86_400_000.0).toInt()
    } catch (_: Exception) {
        0
    }
}

fun isValidHttpUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    return try {
        val uri = Uri.parse(url)
        uri.scheme == "https" || uri.scheme == "http"
    } catch (_: Exception) {
        false
    }
}

fun openWhatsAppChat(context: Context, phone: String, message: String) {
    val digits = phone.replace(Regex("[^0-9]"), "")
    val encodedMsg = URLEncoder.encode(message, "UTF-8")
    val uri = Uri.parse("https://wa.me/$digits?text=$encodedMsg")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "WhatsApp indisponible ($phone)",
            Toast.LENGTH_SHORT
        ).show()
    }
}

fun openPhoneDialer(context: Context, phone: String) {
    val cleaned = phone.replace(Regex("[^+0-9]"), "")
    if (cleaned.isBlank()) {
        Toast.makeText(context, "Numéro indisponible", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
    } catch (_: Exception) {
        Toast.makeText(context, "Impossible d'ouvrir l'appel ($cleaned)", Toast.LENGTH_SHORT).show()
    }
}

fun openExternalUrl(context: Context, url: String) {
    if (!isValidHttpUrl(url)) {
        Toast.makeText(context, "Lien invalide", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(context, "Impossible d'ouvrir le lien", Toast.LENGTH_SHORT).show()
    }
}

fun shareTextMessage(context: Context, message: String, chooserTitle: String = "Partager sur WhatsApp") {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    } catch (_: Exception) {
        Toast.makeText(context, "Partage indisponible", Toast.LENGTH_SHORT).show()
    }
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T, val message: String? = null) : AppResult<T>
    data class Error(val message: String) : AppResult<Nothing>
}
