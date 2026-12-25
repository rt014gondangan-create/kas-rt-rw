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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.KasUiState
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters

@Composable
fun LainnyaHubScreen(
    uiState: KasUiState,
    onOpenDanaSosial: () -> Unit,
    onOpenPartisipasi: () -> Unit,
    onOpenDataWarga: () -> Unit,
    onOpenLaporan: () -> Unit,
    onOpenPengaturan: () -> Unit,
    onModeCardClick: () -> Unit,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kasColors = LocalKasColors.current
    val d = uiState.dashboard
    val isPengurus = uiState.settings.isPengurusMode

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Menu Lainnya",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = uiState.settings.rtName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Role Status Card
        item {
            Card(
                onClick = onModeCardClick,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPengurus) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("hub_role_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isPengurus) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (isPengurus) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPengurus) "Mode Pengurus / Bendahara" else "Mode Warga (Hanya Lihat)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPengurus) "Ketuk untuk keluar ke Mode Warga"
                            else "Ketuk untuk masuk dengan PIN / Email",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        item {
            Text(
                "Pos Keuangan & Data",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            MenuHubItem(
                icon = Icons.Default.VolunteerActivism,
                iconTint = kasColors.info,
                iconBg = kasColors.infoContainer,
                title = "Dana Sosial",
                subtitle = "Saldo khusus: ${Formatters.rupiah(d.socialFundBalance)}",
                onClick = onOpenDanaSosial,
                testTag = "menu_dana_sosial"
            )
        }
        item {
            MenuHubItem(
                icon = Icons.Default.Groups,
                iconTint = MaterialTheme.colorScheme.secondary,
                iconBg = MaterialTheme.colorScheme.secondaryContainer,
                title = "Uang Partisipasi",
                subtitle = "${uiState.participationRecaps.size} kegiatan • Sisa ${Formatters.rupiah(d.participationBalance)}",
                onClick = onOpenPartisipasi,
                testTag = "menu_partisipasi"
            )
        }
        item {
            MenuHubItem(
                icon = Icons.Default.People,
                iconTint = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                title = "Data Warga",
                subtitle = "${d.activeResidentCount} KK aktif terdaftar",
                onClick = onOpenDataWarga,
                testTag = "menu_data_warga"
            )
        }
        item {
            MenuHubItem(
                icon = Icons.Default.PictureAsPdf,
                iconTint = kasColors.expense,
                iconBg = kasColors.expenseContainer,
                title = "Laporan & Ekspor",
                subtitle = "Cetak PDF & ekspor CSV/Excel bulanan atau tahunan",
                onClick = onOpenLaporan,
                testTag = "menu_laporan"
            )
        }

        item {
            Text(
                "Sistem & Offline",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Card(
                onClick = onSyncClick,
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isOnline = uiState.isEffectivelyOnline
                    val icon = when {
                        !isOnline -> Icons.Default.CloudOff
                        d.pendingSyncCount > 0 -> Icons.Default.CloudSync
                        else -> Icons.Default.CloudDone
                    }
                    val tint = when {
                        !isOnline -> kasColors.warning
                        d.pendingSyncCount > 0 -> kasColors.info
                        else -> kasColors.income
                    }
                    val bg = when {
                        !isOnline -> kasColors.warningContainer
                        d.pendingSyncCount > 0 -> kasColors.infoContainer
                        else -> kasColors.incomeContainer
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = tint)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Status Koneksi & Sinkronisasi", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Terakhir sinkron: ${Formatters.dateTimeShort(uiState.settings.lastSyncMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        label = when {
                            !isOnline -> "Offline"
                            d.pendingSyncCount > 0 -> "${d.pendingSyncCount} Pending"
                            else -> "Online"
                        },
                        containerColor = bg,
                        contentColor = tint
                    )
                }
            }
        }

        item {
            MenuHubItem(
                icon = Icons.Default.Settings,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                iconBg = MaterialTheme.colorScheme.surfaceVariant,
                title = "Pengaturan",
                subtitle = "Tarif iuran, jasa pinjaman, PIN, dan uji offline",
                onClick = onOpenPengaturan,
                testTag = "menu_pengaturan"
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MenuHubItem(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
