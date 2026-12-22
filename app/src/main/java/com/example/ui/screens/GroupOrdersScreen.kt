package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.formatFcfa
import com.example.data.local.GroupOrderEntity
import com.example.data.shareTextMessage
import com.example.ui.FasoUiState
import com.example.ui.components.CompactOutlinedButton
import com.example.ui.components.CompactPrimaryButton
import com.example.ui.components.ProductNetworkImage
import com.example.ui.theme.FasoGreen
import com.example.ui.theme.FasoGreenDark
import com.example.ui.theme.FasoGreenSoft
import com.example.ui.theme.FasoNavy
import com.example.ui.theme.FasoOffWhite
import com.example.ui.theme.FasoOrange
import com.example.ui.theme.FasoOrangeDark
import com.example.ui.theme.FasoSlate
import com.example.ui.theme.FasoSlateBorder
import com.example.ui.theme.FasoSurfaceAlt
import com.example.ui.theme.FasoWhite
import kotlin.math.roundToInt

@Composable
fun GroupOrdersScreen(
    uiState: FasoUiState,
    onJoinClick: (GroupOrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize().background(FasoOffWhite), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().background(FasoNavy).statusBarsPadding().padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(26.dp))
                        Text("Achats Groupés", style = MaterialTheme.typography.headlineMedium, color = FasoWhite)
                    }
                    Text(
                        "Rejoignez d'autres acheteurs pour atteindre la quantité MOQ et partager l'offre sur WhatsApp.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FasoWhite.copy(alpha = 0.8f)
                    )
                }
            }

            if (uiState.groupOrders.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = FasoWhite,
                        border = BorderStroke(1.dp, FasoSlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = FasoOrange, modifier = Modifier.size(36.dp))
                            Text("Aucun achat groupé actif", style = MaterialTheme.typography.titleMedium, color = FasoNavy)
                            Text("Ouvrez un lot groupé depuis n'importe quel produit grossiste dans le Catalogue.", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                        }
                    }
                }
            } else {
                items(uiState.groupOrders, key = { it.id }) { group ->
                    val isOpen = group.status == "open"
                    val targetProgress = (group.currentQty.toFloat() / group.targetQty.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val anim by animateFloatAsState(targetProgress, tween(400), label = "grp")

                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = FasoWhite),
                        border = BorderStroke(1.dp, if (isOpen) FasoSlateBorder else FasoGreen.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                ProductNetworkImage(
                                    imageUrl = group.productImage,
                                    contentDescription = group.productTitle,
                                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(group.productTitle, style = MaterialTheme.typography.titleMedium, color = FasoNavy, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text("${group.sellerName} • ${group.sellerCity}", style = MaterialTheme.typography.bodySmall, color = FasoSlate)
                                    Text(formatFcfa(group.wholesalePrice), style = MaterialTheme.typography.titleSmall, color = FasoOrangeDark)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${group.currentQty} / ${group.targetQty} u.", style = MaterialTheme.typography.labelLarge, color = FasoNavy)
                                Text("${(targetProgress * 100f).roundToInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (isOpen) FasoOrangeDark else FasoGreenDark)
                            }
                            LinearProgressIndicator(
                                progress = { anim },
                                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(999.dp)),
                                color = if (isOpen) FasoOrange else FasoGreen,
                                trackColor = FasoSurfaceAlt
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isOpen) {
                                    CompactPrimaryButton("Rejoindre", { onJoinClick(group) }, modifier = Modifier.weight(1.1f))
                                } else {
                                    Surface(color = FasoGreenSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1.1f).height(48.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FasoGreenDark, modifier = Modifier.size(18.dp))
                                            Text(" Atteint", color = FasoGreenDark, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                                CompactOutlinedButton(
                                    text = "WhatsApp",
                                    onClick = {
                                        shareTextMessage(
                                            context,
                                            "🔥 Achat Groupé FasoGros (${group.sellerCity}) : ${group.productTitle} à ${formatFcfa(group.wholesalePrice)} ! (${group.currentQty}/${group.targetQty} unités réservées)"
                                        )
                                    },
                                    borderColor = FasoGreen,
                                    contentColor = FasoGreenDark,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Surface(
                                    onClick = {
                                        shareTextMessage(
                                            context,
                                            "🔥 Achat Groupé FasoGros (${group.sellerCity}) : ${group.productTitle} à ${formatFcfa(group.wholesalePrice)} !"
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = FasoGreenSoft,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Partager", tint = FasoGreenDark, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
