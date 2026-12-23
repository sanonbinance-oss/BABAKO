package com.babako.admin.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.babako.admin.data.AdminLogDto
import com.babako.admin.ui.theme.AmberAccent
import com.babako.admin.ui.theme.EmeraldPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLogsScreen(
    logs: List<AdminLogDto>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }

    var filter by rememberSaveable { mutableStateOf("all") }
    val filteredLogs = remember(logs, filter) {
        when (filter) {
            "user" -> logs.filter { it.targetType.equals("user", ignoreCase = true) }
            "product" -> logs.filter { it.targetType.equals("product", ignoreCase = true) }
            "subscription" -> logs.filter {
                it.targetType.contains("subscription", ignoreCase = true) ||
                    it.action.contains("subscription", ignoreCase = true) ||
                    it.action.contains("premium", ignoreCase = true)
            }
            else -> logs
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_logs_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                title = {
                    Column {
                        Text("Historique & Journal", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${logs.size} action(s) enregistrée(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("admin_logs_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser le journal")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filters = listOf(
                    "all" to "Tout (${logs.size})",
                    "user" to "Comptes",
                    "product" to "Produits",
                    "subscription" to "Premium",
                )
                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_logs_filter_$key"),
                    )
                }
            }

            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Aucune action enregistrée",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Les suspensions, suppressions, validations Premium et modérations de produits apparaîtront ici.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredLogs, key = { it.id.ifBlank { "${it.action}_${it.createdAt}_${it.targetId}" } }) { log ->
                        AdminLogRow(log = log)
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AdminLogRow(log: AdminLogDto) {
    val meta = remember(log.action) { resolveLogVisual(log.action) }
    val targetLabel = when (log.targetType.lowercase()) {
        "user" -> "Utilisateur"
        "product" -> "Produit"
        "subscription_request" -> "Demande Premium"
        else -> log.targetType.ifBlank { "Système" }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(meta.color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = meta.icon,
                    contentDescription = null,
                    tint = meta.color,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = meta.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = meta.color.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = targetLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = meta.color,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                if (log.details.isNotBlank()) {
                    Text(
                        text = log.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val formattedDate = remember(log.createdAt) { formatLogTimestamp(log.createdAt) }
                Text(
                    text = buildString {
                        append(formattedDate)
                        if (log.targetId.isNotBlank()) {
                            append(" • ID ")
                            append(log.targetId.take(8))
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }
        }
    }
}

private data class LogVisual(
    val label: String,
    val icon: ImageVector,
    val color: Color,
)

private fun resolveLogVisual(action: String): LogVisual {
    return when (action.lowercase()) {
        "user_suspended" -> LogVisual("Compte suspendu", Icons.Rounded.Block, Color(0xFFDC2626))
        "user_reactivated" -> LogVisual("Compte réactivé", Icons.Rounded.Restore, EmeraldPrimary)
        "user_deleted" -> LogVisual("Compte supprimé", Icons.Rounded.DeleteForever, Color(0xFF991B1B))
        "subscription_updated" -> LogVisual("Abonnement modifié", Icons.Rounded.WorkspacePremium, AmberAccent)
        "subscription_request_approved" -> LogVisual("Demande Premium validée", Icons.Rounded.CheckCircle, EmeraldPrimary)
        "subscription_request_rejected" -> LogVisual("Demande Premium refusée", Icons.Rounded.Block, Color(0xFFDC2626))
        "product_moderated" -> LogVisual("Visibilité produit modifiée", Icons.Rounded.Inventory2, Color(0xFF2563EB))
        "product_deleted" -> LogVisual("Produit supprimé", Icons.Rounded.DeleteForever, Color(0xFFDC2626))
        else -> LogVisual(action.replace("_", " ").ifBlank { "Action admin" }, Icons.Rounded.History, Color(0xFF64748B))
    }
}

private fun formatLogTimestamp(raw: String?): String {
    if (raw.isNullOrBlank()) return "Date inconnue"
    val clean = raw.replace("T", " ").substringBefore(".")
    val parts = clean.split(" ")
    val dateParts = parts.getOrNull(0)?.split("-")
    val dateStr = if (dateParts != null && dateParts.size == 3) {
        "${dateParts[2]}/${dateParts[1]}/${dateParts[0]}"
    } else {
        parts.getOrNull(0) ?: raw
    }
    val timeStr = parts.getOrNull(1)?.take(5)
    return if (!timeStr.isNullOrBlank()) "$dateStr à $timeStr" else dateStr
}
