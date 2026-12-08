package com.racha.ai.ui.screens.chat

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.racha.ai.services.navigation.OfflineNavigationService
import com.racha.ai.services.navigation.OfflineMapPackageManager
import com.racha.ai.services.navigation.OfflineNavigationSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun OfflineNavigationOverlay(
    context: Context,
    modifier: Modifier = Modifier
) {
    val state by OfflineNavigationSession.state.collectAsState()
    if (!state.active) return
    val scope = rememberCoroutineScope()
    val packageManager = remember(context) { OfflineMapPackageManager(context) }
    var downloadState by remember { mutableStateOf(OfflineMapPackageManager.DownloadState()) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF172033).copy(alpha = 0.97f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("الملاحة المحلية", color = Color.White, fontSize = 16.sp)
                    Text(
                        state.destination ?: "بدون وجهة",
                        color = Color(0xFF8DEBFF),
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = {
                    context.stopService(android.content.Intent(context, OfflineNavigationService::class.java))
                }) {
                    Icon(Icons.Default.Close, contentDescription = "إيقاف الملاحة", tint = Color(0xFFFF7A7A))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color(0xFF24324A), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val grid = Color.White.copy(alpha = 0.05f)
                    for (x in 0..10) {
                        drawLine(grid, Offset(size.width * x / 10f, 0f), Offset(size.width * x / 10f, size.height))
                    }
                    for (y in 0..6) {
                        drawLine(grid, Offset(0f, size.height * y / 6f), Offset(size.width, size.height * y / 6f))
                    }
                    val path = Path().apply {
                        moveTo(size.width * .12f, size.height * .78f)
                        cubicTo(size.width * .35f, size.height * .62f, size.width * .56f, size.height * .72f, size.width * .86f, size.height * .22f)
                    }
                    drawPath(path, Color(0xFF00D9FF), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
                    drawCircle(Color(0xFFFFD166), radius = 8f, center = Offset(size.width * .12f, size.height * .78f))
                }
                Text(
                    if (state.mapDataReady) "الخريطة المحلية جاهزة" else "الخريطة المحلية غير مثبتة بعد",
                    color = Color.White.copy(alpha = .9f),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                state.instruction ?: "جارٍ تجهيز الملاحة…",
                color = Color.White,
                fontSize = 14.sp
            )
            if (!state.mapDataReady) {
                Text(
                    "تحتاج الملاحة دون إنترنت إلى حزمة تونس (حوالي 170 MB).",
                    color = Color(0xFFFFD166),
                    fontSize = 11.sp
                )
                androidx.compose.material3.TextButton(
                    enabled = !downloadState.running,
                    onClick = {
                        scope.launch {
                            downloadState = OfflineMapPackageManager.DownloadState(running = true)
                            val result = packageManager.downloadTunisiaPackage { progress ->
                                scope.launch(Dispatchers.Main.immediate) {
                                    downloadState = progress
                                }
                            }
                            if (result.isSuccess && packageManager.isInstalled()) {
                                downloadState = OfflineMapPackageManager.DownloadState()
                                OfflineNavigationSession.setRouteStatus(ready = false, mapDataReady = true)
                            }
                        }
                    }
                ) {
                    Text(
                        if (downloadState.running) {
                            "جارٍ التنزيل ${"%.0f".format(downloadState.progress * 100)}%"
                        } else {
                            "تنزيل حزمة خريطة تونس"
                        },
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            state.latitude?.let { latitude ->
                state.longitude?.let { longitude ->
                    Text(
                        "GPS: %.5f, %.5f".format(latitude, longitude),
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = {
                    val intent = android.content.Intent(context, OfflineNavigationService::class.java).apply {
                        action = OfflineNavigationService.ACTION_MUTE
                    }
                    context.startService(intent)
                }) {
                    Icon(
                        if (state.muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = if (state.muted) "تشغيل الصوت" else "كتم الصوت",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
