package com.gadgeski.ethereal

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import com.gadgeski.ethereal.settings.SettingsActivity
import com.gadgeski.ethereal.settings.WallpaperTheme
import com.gadgeski.ethereal.settings.shelves
import com.gadgeski.ethereal.ui.theme.EtherealTheme

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences(SettingsActivity.PREFS_NAME, MODE_PRIVATE) }
    private var theme by mutableStateOf(WallpaperTheme.AZURE_SKY)
    private var active by mutableStateOf(false)
    private var foreground by mutableStateOf(false)
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == SettingsActivity.KEY_SELECTED_THEME) readTheme()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        readTheme()
        setContent {
            EtherealTheme(darkTheme = true, dynamicColor = false) {
                WallpaperHome(theme, active, foreground,
                    onPick = { next ->
                        prefs.edit {
                            putString(SettingsActivity.KEY_SELECTED_THEME, next.name)
                            putBoolean(SettingsActivity.KEY_SHUFFLE_ENABLED, false)
                        }
                    },
                    onSet = ::setWallpaper,
                    onBrowse = { startActivity(Intent(this, SettingsActivity::class.java)) })
            }
        }
    }

    private fun readTheme() {
        theme = WallpaperTheme.fromName(prefs.getString(SettingsActivity.KEY_SELECTED_THEME, null))
    }

    override fun onResume() {
        super.onResume()
        prefs.registerOnSharedPreferenceChangeListener(listener)
        readTheme()
        active = runCatching {
            WallpaperManager.getInstance(this).wallpaperInfo?.component ==
                ComponentName(this, EtherealWallpaperService::class.java)
        }.getOrDefault(false)
        foreground = true
    }

    override fun onPause() {
        foreground = false
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        super.onPause()
    }

    private fun setWallpaper() {
        try {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(this@MainActivity, EtherealWallpaperService::class.java)
                )
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(
                    this,
                    "Failed to open wallpaper picker",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

}

internal val queue = shelves.flatMap { it.themes }

internal fun adjacentTheme(theme: WallpaperTheme, step: Int): WallpaperTheme =
    queue[Math.floorMod(queue.indexOf(theme) + step, queue.size)]
private val accent = Color(0xFFFFB589)
private val ivory = Color(0xFFFFF4E6)
private val night = Color(0xFF1B101B)

@Composable
private fun WallpaperHome(
    theme: WallpaperTheme, active: Boolean, foreground: Boolean,
    onPick: (WallpaperTheme) -> Unit, onSet: () -> Unit, onBrowse: () -> Unit
) {
    var controls by rememberSaveable { mutableStateOf(true) }
    var help by rememberSaveable { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<LivePreview?>(null) }
    val index = queue.indexOf(theme)
    val shelf = shelves.first { theme in it.themes }
    BackHandler(!controls) { controls = true }

    Box(Modifier.fillMaxSize().background(night).pointerInput(Unit) {
        // Observe background gestures after child controls have handled input.
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false)
            if (first.isConsumed) return@awaitEachGesture
            val field = preview?.ripples
            val edge = minOf(size.width, size.height)
            field?.touch(first.id.value, first.position.x, first.position.y,
                first.uptimeMillis, true, edge)
            var tap = true
            do {
                val event = awaitPointerEvent()
                for (change in event.changes) {
                    if (change.isConsumed || change.id != first.id ||
                        (change.position - first.position).getDistance() > viewConfiguration.touchSlop
                    ) tap = false
                    if (!change.pressed) {
                        field?.end(change.id.value)
                    } else if (!change.previousPressed || change.position != change.previousPosition) {
                        field?.touch(change.id.value, change.position.x, change.position.y,
                            change.uptimeMillis, !change.previousPressed, edge)
                    }
                }
            } while (event.changes.any { it.pressed })
            if (tap) controls = !controls
        }
    }) {
        if (foreground) {
            AndroidView(factory = { context ->
                LivePreview(context, theme) { ready = it }.also { preview = it }
            }, modifier = Modifier.fillMaxSize(), update = { it.theme = theme })
            DisposableEffect(Unit) { onDispose { preview = null; ready = false } }
        }
        if (!foreground || !ready) {
            Image(painterResource(theme.thumbnailDrawableRes), null, Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        }
        Box(Modifier.matchParentSize().semantics {
            onClick(if (controls) "Hide controls" else "Show controls") {
                controls = !controls
                true
            }
        })
        if (controls) {
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color(0xB30F0812), .24f to Color.Transparent, .43f to Color.Transparent,
                .71f to Color(0xCF120B15), 1f to Color(0xFA160D19))))
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(horizontal = 22.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ethereal", Modifier.weight(1f), color = ivory, fontSize = 35.sp,
                            fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
                        IconButton(onClick = { help = true }) {
                            Icon(painterResource(R.drawable.eth_circlehelp), "Help", tint = ivory)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(shelf.icon), null, Modifier.size(20.dp), tint = accent)
                        Text(shelf.title, Modifier.weight(1f).padding(start = 9.dp),
                            color = accent, fontSize = 15.sp)
                        Text("%02d / %02d".format(index + 1, queue.size), fontFamily = FontFamily.Monospace,
                            color = ivory, fontSize = 13.sp)
                    }
                    Text(theme.displayName, Modifier.padding(vertical = 6.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }, color = ivory,
                        fontSize = 38.sp, lineHeight = 43.sp, fontFamily = FontFamily.Serif)
                    Row(Modifier.fillMaxWidth().padding(vertical = 15.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onPick(adjacentTheme(theme, -1)) }) {
                            Icon(painterResource(R.drawable.eth_skipback), "Previous theme", tint = ivory)
                        }
                        IconButton(onClick = { onPick(WallpaperTheme.randomExcluding(theme)) },
                            modifier = Modifier.size(58.dp).background(ivory, CircleShape)) {
                            Icon(painterResource(R.drawable.eth_shuffle), "Random theme", tint = night)
                        }
                        IconButton(onClick = { onPick(adjacentTheme(theme, 1)) }) {
                            Icon(painterResource(R.drawable.eth_skipforward), "Next theme", tint = ivory)
                        }
                    }
                    Button(onClick = if (active) onBrowse else onSet,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = night)) {
                        Text(if (active) "Browse Themes" else "Set Wallpaper", fontSize = 17.sp)
                    }
                    if (active) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.eth_check), null, Modifier.size(18.dp), tint = accent)
                            Text("Wallpaper active", Modifier.padding(start = 7.dp), color = ivory)
                        }
                    } else {
                        TextButton(onClick = onBrowse, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text("Browse Themes", color = ivory, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
    if (help) HomeHelp { help = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeHelp(close: () -> Unit) {
    val japanese = LocalConfiguration.current.locales[0].language == "ja"
    var ja by rememberSaveable { mutableStateOf(japanese) }
    ModalBottomSheet(onDismissRequest = close, containerColor = night, contentColor = ivory,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            .padding(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (ja) "壁紙を楽しむ" else "Live preview", Modifier.weight(1f), fontSize = 22.sp)
                TextButton(onClick = { ja = !ja }) { Text(if (ja) "English" else "日本語", color = accent) }
            }
            Text(if (ja) "背景をタップすると操作ボタンの表示が切り替わります。指でなぞると小さな波紋が続きます。"
                else "Tap the background to hide or show controls. Drag to leave a trail of ripples.")
            Text(if (ja) "左右のボタンで前後の壁紙に移動します。中央のボタンはランダムに1枚選びます。手動で変更すると Daily shuffle はオフになります。"
                else "Skip to the previous or next theme, or use the middle button for a random pick. Manual changes turn off Daily shuffle.")
            Text(if (ja) "Browse Themes で一覧を開きます。初回は Set Wallpaper から端末の設定を完了してください。設定後の変更はすぐに反映されます。"
                else "Browse Themes opens the gallery. Use Set Wallpaper to activate Ethereal once. After that, changes apply immediately.")
            Button(onClick = close, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = night)) {
                Text(if (ja) "閉じる" else "Got it")
            }
        }
    }
}
