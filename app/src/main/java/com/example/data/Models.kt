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
    INDIVIDUAL("individual", "Acheteur / Particulier", "Particulier", 3),
    MERCHANT("merchant", "Commerçant / Revendeur", "Commerçant", 10),
    WHOLESALER("wholesaler", "Grossiste / Fournisseur", "Grossiste", 5),
    SUPER_ADMIN("super_admin", "Super-Admin", "Admin", Int.MAX_VALUE);

    companion object {
        fun fromKey(key: String?): UserRole = entries.firstOrNull { it.key == key } ?: INDIVIDUAL
        val registerChoices = listOf(INDIVIDUAL, MERCHANT, WHOLESALER)
    }
}

object FasoConstants {
    val CITIES = listOf(
        "Ouagadougou",
        "Bobo-Dioulasso",
        "Koudougou",
        "Banfora",
        "Ouahigouya",
        "Autre"
    )

    val CATEGORIES = listOf(
        "Tout",
        "Agroalimentaire",
        "Énergie Solaire",
        "Textile & Mode",
        "Électronique",
        "Quincaillerie",
        "Cosmétiques",
        "Autre"
    )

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
    const val BOOST_PRICE_FCFA = 1500
    const val PRO_PLAN_PRICE_FCFA = 10000
    const val RFQ_PACK_PRICE_FCFA = 2500
    const val COMMISSION_RATE = 0.03

    const val PRIVACY_POLICY_TEXT =
        "Politique de Confidentialité — BABAKO\n\n" +
            "1. Données collectées : nom complet, numéro de téléphone, ville, rôle commercial, annonces, commandes Escrow et historique de portefeuille.\n\n" +
            "2. Finalité : mise en relation directe acheteurs/vendeurs, sécurisation des paiements Mobile Money (CinetPay : Orange Money & Moov Money) en Escrow, et suivi des livraisons au Burkina Faso.\n\n" +
            "3. Sécurité : mots de passe chiffrés (bcrypt), communications HTTPS chiffrées, accès aux images via le sélecteur Android sans permission de stockage étendue.\n\n" +
            "4. Vos droits : vous pouvez supprimer définitivement votre compte et vos données personnelles à tout moment depuis l'onglet Compte (« Supprimer définitivement mon compte »), sous réserve qu'aucune commande Escrow active ne soit en cours."
}

fun formatFcfa(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale.FRANCE)
    return "${formatter.format(amount)} FCFA"
}

fun formatFcfaLong(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.FRANCE)
    return "${formatter.format(amount)} FCFA"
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
