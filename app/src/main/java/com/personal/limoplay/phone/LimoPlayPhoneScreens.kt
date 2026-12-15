package com.personal.limoplay.phone

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.limoplay.banking.BankingModeController
import com.personal.limoplay.diagnostics.CrashLogger
import com.personal.limoplay.diagnostics.DiagnosticBundleExporter
import com.personal.limoplay.diagnostics.EnvironmentInspector
import com.personal.limoplay.map.SpeedAlertParser
import com.personal.limoplay.map.SpeedAlertStore
import com.personal.limoplay.settings.DayNightPolicy
import com.personal.limoplay.settings.DockPosition
import com.personal.limoplay.settings.LimoPlaySettings
import com.personal.limoplay.settings.PlateType
import com.personal.limoplay.settings.SplitLayoutKind
import com.personal.limoplay.settings.VideoQualityPreset
import com.personal.limoplay.spike.AudioRoute
import com.personal.limoplay.ui.plugin.DashboardRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrashAlertBanner() {
    val ctx = LocalContext.current
    val settings = remember(ctx) { LimoPlaySettings(ctx) }
    val ioScope = rememberCoroutineScope()
    var dismissed by remember { mutableStateOf(false) }
    val latestCrash = remember(dismissed) { CrashLogger.latestCrashFile(ctx) }
    if (dismissed || latestCrash == null || latestCrash.name == settings.lastViewedCrashFile) return

    val saveZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            ioScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            DiagnosticBundleExporter.exportToStream(ctx, out)
                        }
                    }
                    Toast.makeText(ctx, "Đã lưu file log .zip", Toast.LENGTH_SHORT).show()
                }.onFailure { ex ->
                    CrashLogger.recordError("LogExport", "Save crash zip failed", ex)
                    Toast.makeText(ctx, "Lỗi lưu log: ${ex.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Text(
                text = "Phát hiện lỗi từ phiên trước (${latestCrash.name})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                ioScope.launch {
                    runCatching {
                        val zip = withContext(Dispatchers.IO) { DiagnosticBundleExporter.createShareableZip(ctx) }
                        DiagnosticBundleExporter.shareZip(ctx, zip)
                        settings.lastViewedCrashFile = latestCrash.name
                        dismissed = true
                    }.onFailure {
                        Toast.makeText(ctx, "Không tạo được file zip: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Chia sẻ log (.zip)")
            }
            OutlinedButton(onClick = {
                val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                saveZipLauncher.launch("limoplay-logs-$stamp.zip")
                settings.lastViewedCrashFile = latestCrash.name
                dismissed = true
            }) {
                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Lưu file log")
            }
            OutlinedButton(onClick = {
                settings.lastViewedCrashFile = latestCrash.name
                dismissed = true
            }) {
                Text("Ẩn")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimoPlayPreDriveCard(
    connected: Boolean,
    externalRefreshTick: Int = 0,
    onOpenSettings: () -> Unit,
    onOpenCameras: () -> Unit
) {
    val ctx = LocalContext.current
    val settings = remember(ctx) { LimoPlaySettings(ctx) }
    val ioScope = rememberCoroutineScope()
    var refreshTick by remember { mutableIntStateOf(0) }
    val env = remember(refreshTick, externalRefreshTick) { EnvironmentInspector.inspect(ctx) }

    val saveZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            ioScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            DiagnosticBundleExporter.exportToStream(ctx, out)
                        }
                    }
                    Toast.makeText(ctx, "Đã xuất gói log chẩn đoán", Toast.LENGTH_SHORT).show()
                }.onFailure { ex ->
                    CrashLogger.recordError("LogExport", "SAF export failed", ex)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Kiểm tra trước khi ra xe (LimoPlay)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        ChecklistRow(
            label = "1. Chứng chỉ Android Auto",
            ok = env.aaGoogleCertInstalled,
            detail = if (env.aaGoogleCertInstalled) "Đã nạp chứng chỉ Google AA" else "Chưa nạp (dùng Advanced → Phone certificates)"
        )
        val isFull = env.shizukuRunning && env.shizukuPermissionGranted
        ChecklistRow(
            label = "2. Chế độ hiện tại",
            ok = !env.developerOptionsEnabled || isFull,
            detail = when {
                isFull -> "FULL_MODE (Shizuku sẵn sàng · Bật Chế độ NH trước khi chuyển tiền)"
                !env.developerOptionsEnabled -> "SAFE_MODE (Sạch 100% — An toàn Ngân hàng & VNeID)"
                else -> "Dev Options đang BẬT (Chưa chạy Shizuku)"
            }
        )
        ChecklistRow(
            label = "3. Pin & nền HyperOS 4 (Android ${Build.VERSION.SDK_INT})",
            ok = env.batteryUnrestricted,
            detail = if (env.batteryUnrestricted) "Pin Không hạn chế" else "Nên đặt Pin = Không hạn chế + bật Autostart"
        )
        ChecklistRow(
            label = "4. Tuyến âm thanh",
            ok = true,
            detail = if (settings.audioRoute == AudioRoute.CAR_BLUETOOTH) "Bluetooth xe (khuyên dùng)" else "AAP Media Audio qua USB"
        )
        ChecklistRow(
            label = "5. Kết nối VinFast Limo Green",
            ok = connected,
            detail = if (connected) "Đã kết nối qua USB" else "Chờ cắm cáp USB dữ liệu vào xe"
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (env.developerOptionsEnabled || env.adbEnabled) {
                    BankingModeController.enterBankingSafeMode(ctx)
                } else {
                    BankingModeController.openFullModeSetup(ctx)
                }
                refreshTick++
            }) {
                Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (env.developerOptionsEnabled || env.adbEnabled) "Chế độ Ngân hàng (Tắt Dev)" else "Bật FULL_MODE (Shizuku)")
            }

            OutlinedButton(onClick = {
                ioScope.launch {
                    runCatching {
                        val zip = withContext(Dispatchers.IO) { DiagnosticBundleExporter.createShareableZip(ctx) }
                        DiagnosticBundleExporter.shareZip(ctx, zip)
                    }.onFailure {
                        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                        saveZipLauncher.launch("limoplay-logs-$stamp.zip")
                    }
                }
            }) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Xuất log lỗi (.zip)")
            }

            OutlinedButton(onClick = {
                ctx.startActivity(Intent(ctx, OledDimmerActivity::class.java))
            }) {
                Text("Phủ đen OLED")
            }

            OutlinedButton(onClick = onOpenSettings) {
                Text("Cấu hình LimoPlay")
            }

            OutlinedButton(onClick = onOpenCameras) {
                Text("Camera & Tốc độ")
            }
        }
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (ok) Color(0xFF16A34A) else Color(0xFFD97706))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimoPlaySettingsPage() {
    val ctx = LocalContext.current
    val settings = remember(ctx) { LimoPlaySettings(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    @Suppress("UNUSED_EXPRESSION") tick

    var enabled by remember { mutableStateOf(settings.enabled) }
    var plateText by remember { mutableStateOf(settings.licensePlateText) }
    var carName by remember { mutableStateOf(settings.carDisplayName) }
    var ytQuickQuery by remember { mutableStateOf("") }

    val pickCarImg = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            settings.carImageUri = uri.toString()
            tick++
        }
    }
    val pickWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            settings.wallpaperUri = uri.toString()
            tick++
        }
    }
    val ioScope = rememberCoroutineScope()
    val saveLogZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            ioScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { DiagnosticBundleExporter.exportToStream(ctx, it) }
                    }
                    Toast.makeText(ctx, "Đã lưu file log chẩn đoán", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Bật giao diện LimoPlay", style = MaterialTheme.typography.titleMedium)
                Text("Tắt để dùng tạm giao diện AARE gốc", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                settings.enabled = it
            })
        }

        // Personalization: Car name, plate, images
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Cá nhân hóa VinFast Limo Green", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = carName,
                onValueChange = { carName = it; settings.carDisplayName = it },
                label = { Text("Tên xe hiển thị") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = plateText,
                onValueChange = { plateText = it; settings.licensePlateText = it },
                label = { Text("Biển số xe (VD: 30K-888.88)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlateType.entries.forEach { pt ->
                    val sel = settings.licensePlateType == pt
                    ChipButton(
                        text = if (pt == PlateType.WHITE_PERSONAL) "Biển trắng" else "Biển vàng",
                        selected = sel
                    ) {
                        settings.licensePlateType = pt
                        tick++
                    }
                }
                OutlinedButton(onClick = { pickCarImg.launch(arrayOf("image/*")) }) { Text("Chọn ảnh xe PNG") }
                OutlinedButton(onClick = { pickWallpaper.launch(arrayOf("image/*")) }) { Text("Chọn ảnh nền") }
            }
        }

        // Dashboard, Dock, Theme, Video & Audio
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bảng lái, Dock & Giao diện", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DashboardRegistry.all().forEach { plugin ->
                    ChipButton(plugin.name, settings.activeDashboardId == plugin.id) {
                        settings.activeDashboardId = plugin.id
                        tick++
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DockPosition.entries.forEach { pos ->
                    ChipButton(if (pos == DockPosition.BOTTOM) "Dock đáy" else "Dock trái", settings.dockPosition == pos) {
                        settings.dockPosition = pos
                        tick++
                    }
                }
                DayNightPolicy.entries.forEach { policy ->
                    val label = when (policy) {
                        DayNightPolicy.AUTO_CAR_OR_CLOCK -> "Sáng/Tối tự động"
                        DayNightPolicy.FORCE_DAY -> "Luôn Sáng"
                        DayNightPolicy.FORCE_NIGHT -> "Luôn Tối"
                    }
                    ChipButton(label, settings.dayNightPolicy == policy) {
                        settings.dayNightPolicy = policy
                        tick++
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VideoQualityPreset.entries.forEach { preset ->
                    ChipButton(preset.label, settings.videoQualityPreset == preset) {
                        settings.videoQualityPreset = preset
                        tick++
                    }
                }
                AudioRoute.entries.forEach { route ->
                    ChipButton(
                        if (route == AudioRoute.CAR_BLUETOOTH) "Âm thanh Bluetooth xe" else "Âm thanh AAP USB",
                        settings.audioRoute == route
                    ) {
                        settings.audioRoute = route
                        tick++
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Tự phủ đen OLED khi cắm cáp xe")
                Switch(checked = settings.oledDimmerEnabled, onCheckedChange = {
                    settings.oledDimmerEnabled = it
                    tick++
                })
            }
        }

        // Send YouTube search / URL to car screen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Gửi video / từ khóa YouTube lên xe", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = ytQuickQuery,
                onValueChange = { ytQuickQuery = it },
                label = { Text("Từ khóa hoặc link YouTube") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                if (ytQuickQuery.isNotBlank()) {
                    settings.pendingYouTubeQuery = ytQuickQuery.trim()
                    Toast.makeText(ctx, "Đã gửi lên màn hình xe", Toast.LENGTH_SHORT).show()
                }
            }) {
                Text("Phát trên xe")
            }
        }

        // Diagnostics & Log Bundle Export
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Chẩn đoán & Xuất file Log lỗi", style = MaterialTheme.typography.titleMedium)
            Text(
                text = EnvironmentInspector.formatEnvironmentSummary(ctx),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    ioScope.launch {
                        runCatching {
                            val zip = withContext(Dispatchers.IO) { DiagnosticBundleExporter.createShareableZip(ctx) }
                            DiagnosticBundleExporter.shareZip(ctx, zip)
                        }.onFailure {
                            Toast.makeText(ctx, "Lỗi chia sẻ log: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Chia sẻ log (.zip)")
                }
                OutlinedButton(onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                    saveLogZip.launch("limoplay-logs-$stamp.zip")
                }) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Lưu file .zip")
                }
                OutlinedButton(onClick = {
                    CrashLogger.clearAll(ctx)
                    Toast.makeText(ctx, "Đã xóa log crash cũ", Toast.LENGTH_SHORT).show()
                    tick++
                }) {
                    Text("Xóa log cũ")
                }
                OutlinedButton(onClick = {
                    runCatching {
                        ctx.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }) {
                    Text("Pin HyperOS")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimoPlayCamerasPage() {
    val ctx = LocalContext.current
    val settings = remember(ctx) { LimoPlaySettings(ctx) }
    val store = remember(ctx) { SpeedAlertStore(ctx) }
    val ioScope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val points = remember(tick) { store.listAll(200) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            ioScope.launch {
                runCatching {
                    val count = withContext(Dispatchers.IO) {
                        val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                        val parsed = if (text.trimStart().startsWith("{")) SpeedAlertParser.parseGeoJson(text) else SpeedAlertParser.parseCsv(text)
                        store.importPoints(parsed)
                    }
                    Toast.makeText(ctx, "Đã nhập $count điểm cảnh báo", Toast.LENGTH_SHORT).show()
                    tick++
                }.onFailure { ex ->
                    CrashLogger.recordError("CameraImport", "Import failed", ex)
                    Toast.makeText(ctx, "Lỗi nhập file: ${ex.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/geo+json")) { uri ->
        if (uri != null) {
            ioScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        val json = SpeedAlertParser.exportGeoJson(store.listAll(5000))
                        ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }
                    Toast.makeText(ctx, "Đã xuất file GeoJSON", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Ngưỡng cảnh báo & Giọng nói", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10).forEach { offset ->
                    ChipButton("Vượt +$offset km/h", settings.speedWarningOffsetKmh == offset) {
                        settings.speedWarningOffsetKmh = offset
                        tick++
                    }
                }
                listOf(300, 500, 800).forEach { dist ->
                    ChipButton("Báo trước ${dist}m", settings.cameraAlertDistanceM == dist) {
                        settings.cameraAlertDistanceM = dist
                        tick++
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Đọc cảnh báo tiếng Việt")
                Switch(checked = settings.voiceAlertsEnabled, onCheckedChange = {
                    settings.voiceAlertsEnabled = it
                    tick++
                })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { importLauncher.launch(arrayOf("application/json", "application/geo+json", "text/csv", "text/plain", "*/*")) }) {
                    Text("Import GeoJSON / CSV")
                }
                OutlinedButton(onClick = { exportLauncher.launch("limoplay-cameras.geojson") }) {
                    Text("Export GeoJSON")
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Danh sách điểm cảnh báo (${points.size})", style = MaterialTheme.typography.titleMedium)
            points.forEach { pt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pt.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "${pt.type.displayLabel}${pt.speedLimitKmh?.let { " · $it km/h" }.orEmpty()} · %.4f, %.4f".format(pt.lat, pt.lon),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        store.deleteById(pt.id)
                        tick++
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Xóa điểm")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = fg)
    }
}
