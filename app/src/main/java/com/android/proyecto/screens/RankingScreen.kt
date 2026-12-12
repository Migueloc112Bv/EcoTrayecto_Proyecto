package com.android.proyecto.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.proyecto.repository.RankingUsuarioItem
import com.android.proyecto.viewmodels.RankingViewModel
import java.util.Locale

@Composable
fun RankingScreen(
    viewModel: RankingViewModel
) {
    val rankingList by viewModel.rankingList.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val currentUserId = viewModel.currentUserId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Cabecera con Título y Botón de Recargar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Ranking en Línea",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Líderes en reducción de huella y movilidad verde",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            IconButton(
                onClick = { viewModel.cargarRanking() },
                enabled = !cargando
            ) {
                if (cargando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar ranking", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (rankingList.isEmpty() && cargando) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            // Podio Top 3 (🥇 1º, 🥈 2º, 🥉 3º)
            val top1 = rankingList.firstOrNull()
            val top2 = rankingList.getOrNull(1)
            val top3 = rankingList.getOrNull(2)

            if (top1 != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // 2do Lugar 🥈
                    if (top2 != null) {
                        top2.let { TarjetaPodio(item = it, corona = "🥈", colorContenedor = Color(0xFFE0E0E0), alturaBox = 110.dp) }
                    }
                    // 1er Lugar 🥇
                    top1.let { TarjetaPodio(item = it, corona = "🥇", colorContenedor = Color(0xFFFFD54F), alturaBox = 135.dp) }
                    // 3er Lugar 🥉
                    if (top3 != null) {
                        top3.let { TarjetaPodio(item = it, corona = "🥉", colorContenedor = Color(0xFFFFB74D), alturaBox = 95.dp) }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Clasificación General", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            // Lista restante (#4 en adelante)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(rankingList, key = { "${it.posicion}_${it.userId}" }) { item ->
                    val esUsuarioActual = item.userId == currentUserId
                    TarjetaFilaRanking(
                        item = item,
                        esUsuarioActual = esUsuarioActual
                    )
                }
            }
        }
    }
}

@Composable
fun TarjetaPodio(
    item: RankingUsuarioItem,
    corona: String,
    colorContenedor: Color,
    alturaBox: androidx.compose.ui.unit.Dp
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(100.dp)
    ) {
        Text(corona, fontSize = 24.sp)
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(colorContenedor),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Person, contentDescription = item.nombreUsuario, tint = Color.DarkGray)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = item.nombreUsuario, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(text = "${item.puntosXP} XP", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)

        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(alturaBox)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(colorContenedor.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "#${item.posicion}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TarjetaFilaRanking(
    item: RankingUsuarioItem,
    esUsuarioActual: Boolean
) {
    val colorBorde = if (esUsuarioActual) MaterialTheme.colorScheme.primary else Color.Transparent
    val colorFondo = if (esUsuarioActual) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = if (esUsuarioActual) 2.dp else 0.dp, color = colorBorde, shape = RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Número de Posición
            Text(
                text = "#${item.posicion}",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.width(36.dp),
                color = if (item.posicion <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )

            // Avatar
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Nombre de Usuario y Mascota
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.nombreUsuario,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (esUsuarioActual) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("(Tú)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${item.nombreMascota} (Niv. ${item.nivelMascota})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // Puntos XP y CO2 evitado
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${item.puntosXP} XP",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )
                Text(
                    text = String.format(Locale.getDefault(), "%.1f kg CO2", item.co2EvitadoKg),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
