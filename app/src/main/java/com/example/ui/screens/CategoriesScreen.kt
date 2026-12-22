package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FasoConstants
import com.example.ui.FasoUiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.BgClean
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenSoft

private data class CategoryTileData(
    val name: String,
    val icon: ImageVector,
    val iconColor: Color,
    val bgColor: Color
)

@Composable
fun CategoriesScreen(
    uiState: FasoUiState,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = remember {
        listOf(
            CategoryTileData("Tout", Icons.Rounded.GridView, EmeraldPrimary, EmeraldSoft),
            CategoryTileData("Alimentation & Vivres", Icons.Rounded.LocalGroceryStore, VerifiedGreen, VerifiedGreenSoft),
            CategoryTileData("Habillement & Bazin", Icons.Rounded.Checkroom, AmberAccent, AmberSoft),
            CategoryTileData("Téléphones & Électronique", Icons.Rounded.Smartphone, Color(0xFF0369A1), Color(0xFFE0F2FE)),
            CategoryTileData("Cosmétiques & Beauté", Icons.Rounded.AutoAwesome, Color(0xFFBE185D), Color(0xFFFCE7F3)),
            CategoryTileData("Quincaillerie & Construction", Icons.Rounded.Construction, Color(0xFF4338CA), Color(0xFFE0E7FF)),
            CategoryTileData("Moto & Pièces", Icons.Rounded.TwoWheeler, Color(0xFFB45309), Color(0xFFFEF3C7)),
            CategoryTileData("Maison & Meubles", Icons.Rounded.Chair, EmeraldDark, EmeraldSoft)
        )
    }
    val counts = remember(uiState.products) {
        val map = mutableMapOf<String, Int>()
        map["Tout"] = uiState.products.size
        uiState.products.forEach { p ->
            map[p.category] = (map[p.category] ?: 0) + 1
        }
        map
    }
    val rows = remember(tiles) { tiles.chunked(2) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgClean),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldDeep)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Catégories",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SurfaceWhite
                    )
                    Text(
                        text = "Explorez les rayons locaux du Burkina Faso",
                        style = MaterialTheme.typography.bodySmall,
                        color = SurfaceWhite.copy(alpha = 0.84f)
                    )
                }
            }

            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tile ->
                        val count = counts[tile.name] ?: 0
                        val isSelected = uiState.selectedCategory == tile.name
                        Card(
                            onClick = { onSelectCategory(tile.name) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) EmeraldPrimary else BorderLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("category_tile_${tile.name.take(8).lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = tile.bgColor,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.name,
                                            tint = tile.iconColor,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tile.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkDark,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$count article(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
