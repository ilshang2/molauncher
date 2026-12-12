// molauncher contributors: added or modified for the reading dashboard, 2026-12-03. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.content.*
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone as IcuTimeZone
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.*
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DeskApp(val packageName: String, val label: String, val icon: android.graphics.Bitmap)

private object InkTheme {
    val Ink = Color.Black
    val SubInk = Color(0xFF1A1A1A)
    val CardBorder = Color.Black
    val Divider = Color(0xFF222222)
    val DashedDivider = Color(0xFF999999)
    val HeaderRule = Color.Black
    val Radius = 10.dp
}

private fun formatLunarDate(now: ZonedDateTime): String = runCatching {
    val cal = ChineseCalendar(IcuTimeZone.getTimeZone(now.zone.id)).apply {
        timeInMillis = now.toInstant().toEpochMilli()
    }
    val stems = arrayOf("甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸")
    val branches = arrayOf("子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥")
    val months = arrayOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "十二")
    val digits = arrayOf("一", "二", "三", "四", "五", "六", "七", "八", "九", "十")
    val cycleYear = cal.get(ChineseCalendar.YEAR)
    val ganZhi = "${stems[(cycleYear - 1).mod(10)]}${branches[(cycleYear - 1).mod(12)]}年"
    val leap = if (cal.get(ChineseCalendar.IS_LEAP_MONTH) == 1) "閏" else ""
    val monthName = months[cal.get(ChineseCalendar.MONTH).coerceIn(0, 11)] + "月"
    val day = cal.get(ChineseCalendar.DAY_OF_MONTH)
    val dayName = when {
        day <= 10 -> "初${digits[day - 1]}"
        day < 20 -> "十${digits[day - 11]}"
        day == 20 -> "二十"
        day < 30 -> "廿${digits[day - 21]}"
        else -> "三十"
    }
    "農曆 $leap$monthName$dayName · ${ganZhi.removeSuffix("年")}"
}.getOrDefault("")

private fun formatTimezoneChip(now: ZonedDateTime): String {
    val totalSec = now.offset.totalSeconds
    val gmt = if (totalSec == 0) "UTC" else "GMT${now.offset.id.replace(":00", "").replace("+0", "+").replace("-0", "-")}"
    val place = when (now.zone.id) {
        "Asia/Taipei" -> "台北"
        "Asia/Tokyo" -> "東京"
        "Asia/Seoul" -> "首爾"
        "Asia/Hong_Kong" -> "香港"
        "Asia/Singapore" -> "新加坡"
        "Asia/Bangkok" -> "曼谷"
        "Europe/London" -> "倫敦"
        "Europe/Paris" -> "巴黎"
        "America/New_York" -> "紐約"
        "America/Los_Angeles" -> "洛杉磯"
        else -> now.zone.id.substringAfterLast('/').replace('_', ' ')
    }
    return "$place $gmt"
}

class DashboardActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var deskWidget: DeskWidget
    private val prefs by lazy { getSharedPreferences("dashboard", MODE_PRIVATE) }
    private var now by mutableStateOf(ZonedDateTime.now())
    private var apps by mutableStateOf(emptyList<DeskApp>())
    private var widgetId by mutableIntStateOf(-1)
    private var pendingProvider by mutableStateOf<ComponentName?>(null)
    private var chooseApps by mutableStateOf(false)
    private var chooseWidget by mutableStateOf(false)
    private var favorites by mutableStateOf(emptyList<String>())
    private var weatherRefresh by mutableIntStateOf(0)
    private var widgetRefresh by mutableIntStateOf(0)
    private var batteryPct by mutableIntStateOf(-1)
    private var batteryCharging by mutableStateOf(false)
    private var wifiConnected by mutableStateOf(false)
    private var clockJob: Job? = null
    private val defaultFavorites = listOf("org.koreader.launcher", "com.bilingify.readest", "com.moan.momoeinkreader", "com.android.settings")

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> updateBattery(intent)
                else -> now = ZonedDateTime.now()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = runOnUiThread { updateWifi() }
        override fun onLost(network: Network) = runOnUiThread { updateWifi() }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = runOnUiThread { updateWifi() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deskWidget = DeskWidget(this)
        if (savedInstanceState == null) {
            deskWidget.cancel()
            deskWidget.ensureDefault()
        }
        widgetId = if (deskWidget.valid()) deskWidget.id else -1
        favorites = prefs.getString("favorites", null)?.split("|")?.filter { it.isNotBlank() } ?: defaultFavorites
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { chooseApps = false; chooseWidget = false }
        })
        setContent { NoLauncherTheme { Desk() } }
    }

    override fun onStart() {
        super.onStart()
        runCatching { deskWidget.host.startListening() }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        val sticky = ContextCompat.registerReceiver(this, systemReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        updateBattery(sticky)
        updateWifi()
        runCatching {
            getSystemService(ConnectivityManager::class.java)?.registerDefaultNetworkCallback(networkCallback)
        }
        clockJob = scope.launch {
            while (isActive) {
                now = ZonedDateTime.now()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        now = ZonedDateTime.now()
        refreshDeviceStatus()
        if (!deskWidget.valid()) deskWidget.ensureDefault()
        widgetId = if (deskWidget.valid()) deskWidget.id else -1
        scope.launch {
            apps = withContext(Dispatchers.IO) {
                packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                    .filter { it.activityInfo.packageName !in setOf(packageName, "com.saranomy.nolauncher", "com.saranomy.nolauncher.wave") }
                    .distinctBy { it.activityInfo.packageName }
                    .mapNotNull { ri -> runCatching { DeskApp(ri.activityInfo.packageName, ri.loadLabel(packageManager).toString(), ri.loadIcon(packageManager).toBitmap(160, 160)) }.getOrNull() }
                    .sortedBy { it.label }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); chooseApps = false; chooseWidget = false }
    override fun onStop() {
        clockJob?.cancel()
        runCatching { unregisterReceiver(systemReceiver) }
        runCatching { getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(networkCallback) }
        runCatching { deskWidget.host.stopListening() }
        super.onStop()
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }

    private fun refreshDeviceStatus() {
        updateBattery(registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        updateWifi()
    }

    private fun updateBattery(intent: Intent?) {
        if (intent == null) return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) batteryPct = (level * 100) / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        batteryCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun updateWifi() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    private fun message(text: String) { Toast.makeText(this, text, Toast.LENGTH_LONG).show() }
    private fun openApp(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) { message("尚未安裝這個應用程式。"); return }
        try { startActivity(intent) } catch (_: Exception) { message("暫時無法開啟應用程式。") }
    }

    private fun openDateSettings() {
        try { startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) }
        catch (_: Exception) { openApp("com.android.settings") }
    }

    private fun bindWidget(info: AppWidgetProviderInfo) {
        chooseWidget = false
        pendingProvider = info.provider
        try {
            deskWidget.allocate()
            if (deskWidget.bindAllowed(info.provider)) configureWidget(info.provider)
            else startActivityForResult(deskWidget.bindIntent(info.provider), 701)
        } catch (_: Exception) {
            deskWidget.cancel()
            pendingProvider = null
            message("無法加入桌面小工具，請稍後重試。")
        }
    }

    private fun configureWidget(expectedProvider: ComponentName?) {
        val info = deskWidget.manager.getAppWidgetInfo(deskWidget.pending)
        if (info == null || (expectedProvider != null && info.provider != expectedProvider)) {
            deskWidget.cancel()
            pendingProvider = null
            return
        }
        if (info.configure == null) finishWidget()
        else try { deskWidget.host.startAppWidgetConfigureActivityForResult(this, deskWidget.pending, 0, 702, null) }
        catch (_: Exception) {
            deskWidget.cancel()
            pendingProvider = null
            message("無法開啟這個小工具的設定頁面。")
        }
    }

    private fun finishWidget() {
        deskWidget.accept()
        pendingProvider = null
        widgetId = deskWidget.id
        widgetRefresh++
    }

    @Deprecated("Activity result bridge for provider-owned widget configuration")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode !in setOf(701, 702)) return
        if (resultCode != Activity.RESULT_OK) {
            deskWidget.cancel()
            pendingProvider = null
            return
        }
        try { if (requestCode == 701) configureWidget(pendingProvider) else finishWidget() }
        catch (_: Exception) {
            deskWidget.cancel()
            pendingProvider = null
            message("小工具尚未完成設定，可重新選擇。")
        }
    }

    @Composable private fun Desk() {
        Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                TopHeader()
                HorizontalDivider(thickness = 2.dp, color = InkTheme.HeaderRule)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Spacer(Modifier.height(0.dp))
                    Hero()
                    WidgetCard()
                    HorizontalDivider(thickness = 2.dp, color = InkTheme.HeaderRule)
                    FavoritesDock()
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (chooseApps) AppPicker()
        if (chooseWidget) WidgetPicker()
    }

    @Composable private fun TopHeader() {
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bat = if (batteryPct >= 0) "${if (batteryCharging) "充電中 " else "電量 "}$batteryPct%" else ""
            val net = if (wifiConnected) "Wi-Fi 已連線" else "無 Wi-Fi"
            val statusLine = listOf(bat, net).filter { it.isNotEmpty() }.joinToString(" · ")
            Text(
                statusLine,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkTheme.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            HeaderAction("重新整理") { now = ZonedDateTime.now(); refreshDeviceStatus(); weatherRefresh++; widgetRefresh++ }
            Box(Modifier.padding(horizontal = 2.dp).width(1.5.dp).height(14.dp).background(InkTheme.Divider))
            HeaderAction("全部 App") { startActivity(Intent(this@DashboardActivity, NoLauncher::class.java)) }
        }
    }

    @Composable private fun Hero() {
        val lunar = remember(now.toLocalDate(), now.zone) { formatLunarDate(now) }
        val tzChip = remember(now.zone, now.offset) { formatTimezoneChip(now) }
        Row(
            Modifier
                .fillMaxWidth()
                .border(1.5.dp, InkTheme.CardBorder, RoundedCornerShape(InkTheme.Radius))
                .clip(RoundedCornerShape(InkTheme.Radius))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f).clickable { openDateSettings() },
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "$tzChip ▾",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkTheme.SubInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    now.format(DateTimeFormatter.ofPattern("M月d日 E", Locale.TAIWAN)),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp,
                    color = InkTheme.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
                val clockText = now.format(DateTimeFormatter.ofPattern("HH:mm"))
                val bottomLine = if (lunar.isNotEmpty()) "$clockText · $lunar" else clockText
                Text(
                    bottomLine,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkTheme.SubInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(Modifier.padding(horizontal = 14.dp).width(1.5.dp).height(66.dp).background(InkTheme.Divider))
            WeatherPanel(now, weatherRefresh, Modifier.weight(1f))
        }
    }

    @Composable private fun WidgetCard() {
        val info = remember(widgetId, widgetRefresh) { deskWidget.info() }
        val subtitle = info?.let { "${deskWidget.appLabel(it)} · ${deskWidget.widgetLabel(it)}" } ?: "未選擇小工具"
        SectionCard("繼續閱讀", subtitle, {
            if (widgetId < 0 || info == null) {
                SectionAction("選擇小工具") { chooseWidget = true }
            } else {
                SectionAction("更換") { chooseWidget = true }
                Box(Modifier.padding(horizontal = 2.dp).width(1.5.dp).height(12.dp).background(InkTheme.Divider))
                SectionAction("移除") { deskWidget.remove(userInitiated = true); widgetId = -1 }
            }
        }) {
            if (widgetId < 0 || info == null) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    Text("可將 Readest 閱讀進度或任意系統小工具固定於此。", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = InkTheme.Ink)
                    Spacer(Modifier.height(4.dp))
                    Text("點擊右上「選擇小工具」即可綁定。", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = InkTheme.SubInk)
                }
            } else key(widgetId, widgetRefresh) {
                AndroidView(factory = {
                    deskWidget.view().apply {
                        setPadding(0, 0, 0, 0)
                        addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                                val density = resources.displayMetrics.density
                                val w = ((right - left) / density).toInt().coerceAtLeast(1)
                                val h = ((bottom - top) / density).toInt().coerceAtLeast(1)
                                updateAppWidgetSize(null, w, h, w, h)
                            }
                        }
                    }
                }, modifier = Modifier.fillMaxWidth().height(176.dp))
            }
        }
    }

    @Composable private fun SectionCard(
        title: String,
        subtitle: String,
        actions: @Composable RowScope.() -> Unit,
        modifier: Modifier = Modifier,
        content: @Composable ColumnScope.() -> Unit
    ) {
        Column(
            modifier
                .fillMaxWidth()
                .border(1.5.dp, InkTheme.CardBorder, RoundedCornerShape(InkTheme.Radius))
                .clip(RoundedCornerShape(InkTheme.Radius))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = InkTheme.Ink)
                    if (subtitle.isNotEmpty()) {
                        Text(
                            " · $subtitle",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkTheme.SubInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
                actions()
            }
            HorizontalDivider(thickness = 1.dp, color = InkTheme.Divider)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), content = content)
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable private fun FavoritesDock() {
        val chosen = favorites.mapNotNull { pkg -> apps.find { it.packageName == pkg } }.take(6)
        Column(Modifier.fillMaxWidth()) {
            if (chosen.isEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("尚未選擇常用應用", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = InkTheme.SubInk, modifier = Modifier.weight(1f))
                    SectionAction("選擇應用") { chooseApps = true }
                }
            } else {
                val rows = chosen.chunked(3)
                rows.forEachIndexed { rowIdx, row ->
                    if (rowIdx > 0) DashedHorizontalDivider(Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        for (colIdx in 0 until 3) {
                            if (colIdx > 0) DashedVerticalDivider(Modifier.fillMaxHeight())
                            val app = row.getOrNull(colIdx)
                            if (app != null) {
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .combinedClickable(
                                            onClick = { openApp(app.packageName) },
                                            onLongClick = { chooseApps = true }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        app.icon.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.size(72.dp),
                                        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(app.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = InkTheme.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    Text(
                        "編輯（長按圖示亦可）",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkTheme.SubInk,
                        modifier = Modifier.clickable { chooseApps = true }.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    @Composable private fun DashedHorizontalDivider(modifier: Modifier = Modifier) {
        Canvas(modifier.height(1.dp)) {
            val px = size.height
            drawLine(
                color = InkTheme.DashedDivider,
                start = Offset(0f, px / 2f),
                end = Offset(size.width, px / 2f),
                strokeWidth = 0.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }
    }

    @Composable private fun DashedVerticalDivider(modifier: Modifier = Modifier) {
        Canvas(modifier.width(1.dp)) {
            val px = size.width
            drawLine(
                color = InkTheme.DashedDivider,
                start = Offset(px / 2f, 0f),
                end = Offset(px / 2f, size.height),
                strokeWidth = 0.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }
    }

    @Composable private fun HeaderAction(label: String, action: () -> Unit) {
        TextButton(onClick = action, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkTheme.Ink)
        }
    }

    @Composable private fun SectionAction(label: String, action: () -> Unit) {
        TextButton(onClick = action, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkTheme.Ink)
        }
    }

    @Composable private fun AppPicker() {
        val installedPkgs = remember(apps) { apps.map { it.packageName }.toSet() }
        var chosen by remember(favorites, installedPkgs) { mutableStateOf(favorites.filter { it in installedPkgs }) }
        AlertDialog(
            onDismissRequest = { chooseApps = false },
            containerColor = Color.White,
            titleContentColor = InkTheme.Ink,
            textContentColor = InkTheme.Ink,
            title = { Text("常用應用（最多六個）", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
                    apps.forEach { app ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (app.packageName in chosen) chosen = chosen - app.packageName
                                else if (chosen.size < 6) chosen = chosen + app.packageName
                                else message("請先取消一個 App，再加入新的。")
                            }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = app.packageName in chosen,
                                onCheckedChange = { yes ->
                                    if (!yes) chosen = chosen - app.packageName
                                    else if (chosen.size < 6) chosen = chosen + app.packageName
                                    else message("請先取消一個 App，再加入新的。")
                                },
                                colors = CheckboxDefaults.colors(checkedColor = InkTheme.Ink, uncheckedColor = InkTheme.Ink, checkmarkColor = Color.White)
                            )
                            Text(app.label, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = InkTheme.Ink)
                        }
                    }
                }
            },
            confirmButton = {
                SectionAction("儲存") {
                    favorites = chosen
                    prefs.edit().putString("favorites", chosen.joinToString("|")).apply()
                    chooseApps = false
                }
            },
            dismissButton = { SectionAction("取消") { chooseApps = false } }
        )
    }

    @Composable private fun WidgetPicker() {
        val providers = remember { deskWidget.providers() }
        AlertDialog(
            onDismissRequest = { chooseWidget = false },
            containerColor = Color.White,
            titleContentColor = InkTheme.Ink,
            textContentColor = InkTheme.Ink,
            title = { Text("選擇桌面小工具", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState())) {
                    if (providers.isEmpty()) Text("目前沒有可用的桌面小工具。", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = InkTheme.SubInk)
                    providers.forEachIndexed { idx, info ->
                        if (idx > 0) HorizontalDivider(thickness = 1.dp, color = InkTheme.Divider)
                        Column(Modifier.fillMaxWidth().clickable { bindWidget(info) }.padding(vertical = 12.dp)) {
                            Text(deskWidget.appLabel(info), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = InkTheme.Ink)
                            Text(deskWidget.widgetLabel(info), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = InkTheme.SubInk)
                        }
                    }
                }
            },
            confirmButton = { SectionAction("關閉") { chooseWidget = false } }
        )
    }
}
