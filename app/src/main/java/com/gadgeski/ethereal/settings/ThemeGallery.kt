package com.gadgeski.ethereal.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gadgeski.ethereal.R.drawable.*
import com.gadgeski.ethereal.settings.WallpaperTheme.*

private val Ink = Color(0xFF1B101B)
private val Cream = Color(0xFFFFF2DF)
private val Peach = Color(0xFFFFAE80)
private val Panel = Color(0xFF291D28)

internal class Shelf(val title: String, val icon: Int, vararg entries: WallpaperTheme) {
    val themes = entries.toList()
}

internal val shelves = buildList<Shelf> {
    add(Shelf("Golden Hour", eth_sunset, COASTAL_DUSK, SIGNAL_DUSK, PORCH_SUNSET,
        GOLDEN_FIELD, HARBOR_WINDOW, WET_LANE, LIGHT_LEAK))
    add(Shelf("Blue Hour", eth_cloudrain, INDIGO_GRAIN, RAINY_WINDOW, SEASIDE_SHELTER,
        CHILL_AQUARIUM, AZURE_SKY, CONDENSATION, AFTER_RAIN))
    add(Shelf("After Dark", eth_moon, LONE_LAMP, LAST_TRAIN, DISTANT_LIGHTS,
        FOG_VALLEY, WINDOW_VIGIL, BALCONY_NIGHT, HILLSIDE_VIEW, QUIET_STREET))
    add(Shelf("City Scenes", eth_building2, CROSSROAD_DUSK, STATION_BELOW,
        CANYON_SKY, TATAMI_ROOM, BLURRED_CANYON, DECAY_ALLEY))
    add(Shelf("Abstract", eth_waves, MINT_WAVE, HALFTONE_CURVE,
        COBALT_PAINT, MONO_FRACTURE, AZURE_FRACTURE))
    val remaining = WallpaperTheme.entries - flatMap { it.themes }.toSet()
    if (remaining.isNotEmpty()) add(Shelf("More", eth_waves, *remaining.toTypedArray()))
}

@Composable
private fun Glyph(id: Int, label: String? = null, tint: Color = Peach, size: Int = 22) {
    Icon(painterResource(id), label, Modifier.size(size.dp), tint)
}

@Composable
private fun Tile(theme: WallpaperTheme, selected: Boolean, onPick: (WallpaperTheme) -> Unit,
                 modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(modifier.clip(shape).background(Panel)
        .then(if (selected) Modifier.border(2.dp, Peach, shape) else Modifier)
        .selectable(selected, role = Role.RadioButton, onClick = { onPick(theme) })) {
        Image(painterResource(theme.thumbnailDrawableRes), theme.displayName,
            Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        if (selected) Box(Modifier.align(Alignment.TopEnd).padding(8.dp)
            .background(Peach, CircleShape).padding(3.dp)) {
            Glyph(eth_check, tint = Ink, size = 16)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeGallery(selected: WallpaperTheme, shuffle: Boolean,
                          onPick: (WallpaperTheme) -> Unit, onShuffle: (Boolean) -> Unit,
                          onClose: () -> Unit) {
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var help by rememberSaveable { mutableStateOf(false) }
    val home = category == null && !search
    val shelfState = rememberLazyListState()
    val rowStates = shelves.map { rememberLazyListState() }
    fun back() { category = null; search = false; query = "" }
    BackHandler(!home) { back() }
    Surface(color = Ink, contentColor = Cream) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).heightIn(min = 60.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (home) {
                    Text("Ethereal", Modifier.weight(1f).padding(start = 10.dp),
                        fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                        fontSize = 34.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { help = true }) { Glyph(eth_circlehelp, "Help", Cream) }
                    IconButton(onClick = { search = true }) { Glyph(eth_search, "Search", Cream) }
                } else {
                    IconButton(onClick = { back() }) { Glyph(eth_arrowleft, "Back", Cream) }
                    if (search) {
                        TextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                            placeholder = { Text("Search themes") },
                            colors = TextFieldDefaults.colors(focusedContainerColor = Panel,
                                unfocusedContainerColor = Panel, cursorColor = Peach,
                                focusedIndicatorColor = Peach),
                            trailingIcon = {
                                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                                    Glyph(eth_x, "Clear")
                                }
                            })
                    } else Text(category.orEmpty(), Modifier.weight(1f), fontSize = 20.sp)
                }
                TextButton(onClick = onClose) { Text("Done", color = Peach, fontSize = 17.sp) }
            }
            if (home) {
                Row(Modifier.fillMaxWidth().toggleable(shuffle, role = Role.Switch,
                    onValueChange = onShuffle).padding(horizontal = 18.dp).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Glyph(eth_shuffle)
                    Text("Daily shuffle", Modifier.weight(1f).padding(start = 12.dp), fontSize = 17.sp)
                    Switch(shuffle, null, colors = SwitchDefaults.colors(
                        checkedTrackColor = Peach, checkedThumbColor = Ink,
                        uncheckedThumbColor = Cream, uncheckedTrackColor = Color(0xFF554954),
                        uncheckedBorderColor = Color.Transparent))
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val tileWidth = (maxWidth * 0.275f).coerceIn(85.dp, 156.dp)
                val tileHeight = (maxHeight / 3 - 52.dp).coerceIn(tileWidth * 1.48f, tileWidth * 2.22f)
                if (home) {
                    LazyColumn(state = shelfState, modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(shelves, key = { _, shelf -> shelf.title }) { i, shelf ->
                            Row(Modifier.padding(start = 18.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Glyph(shelf.icon)
                                Text(shelf.title, Modifier.weight(1f).padding(start = 12.dp),
                                    fontSize = 20.sp)
                                TextButton(onClick = { category = shelf.title }) {
                                    Text("See all", color = Cream, fontFamily = FontFamily.Monospace)
                                    Glyph(eth_chevronright, size = 18)
                                }
                            }
                            LazyRow(state = rowStates[i], contentPadding = PaddingValues(
                                start = 13.dp, end = 13.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(shelf.themes, key = { it.name }) { theme ->
                                    Tile(theme, theme == selected, onPick, Modifier.size(tileWidth, tileHeight))
                                }
                            }
                        }
                    }
                } else {
                    val results = if (search) {
                        WallpaperTheme.search(query)
                    } else {
                        shelves.first { it.title == category }.themes
                    }
                    if (results.isEmpty()) Text("No matching themes", Modifier.align(Alignment.Center))
                    key(query, category) {
                        LazyVerticalGrid(GridCells.Adaptive(98.dp), contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(results, key = { it.name }) { theme ->
                                Column {
                                    Tile(theme, theme == selected, onPick, Modifier.fillMaxWidth()
                                        .aspectRatio(298f / 660f))
                                    Text(theme.displayName, Modifier.padding(top = 6.dp), fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = Peach.copy(alpha = .36f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).heightIn(min = 56.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically) {
                Glyph(eth_audiolines)
                Text(selected.displayName, Modifier.weight(1f).padding(horizontal = 10.dp), fontSize = 16.sp)
                Glyph(if (shuffle) eth_shuffle else eth_check, size = 17)
                Text(if (shuffle) "Shuffle on" else "Applied", Modifier.padding(start = 5.dp),
                    color = Peach, fontSize = 14.sp)
            }
        }
    }
    if (help) Guide { help = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Guide(close: () -> Unit) {
    val japanese = LocalConfiguration.current.locales[0].language == "ja"
    var ja by rememberSaveable { mutableStateOf(japanese) }
    ModalBottomSheet(onDismissRequest = close, containerColor = Panel, contentColor = Cream,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (ja) "壁紙の選び方" else "Choosing a wallpaper",
                    Modifier.weight(1f), fontSize = 21.sp)
                TextButton(onClick = { ja = !ja }) { Text(if (ja) "English" else "日本語", color = Peach) }
            }
            Tip(eth_arrowleftright, if (ja) "左右にスワイプして壁紙を見比べます。上下にスクロールすると別のカテゴリに移れます。"
                else "Swipe across a row to browse. Scroll down for more categories.")
            Tip(eth_search, if (ja) "「See all」でカテゴリの全画像を表示します。虫眼鏡から壁紙名や説明文を英語で検索できます。"
                else "Tap See all for the full category, or search by wallpaper name or description.")
            Tip(eth_hand, if (ja) "タップすると選択され、チェックが付きます。「Done」で設定を閉じます。初回は「Set Wallpaper」からライブ壁紙を設定してください。"
                else "Tap to select a theme. Done closes settings. Use Set Wallpaper to activate the live wallpaper the first time.")
            Tip(eth_shuffle, if (ja) "毎日壁紙を変えるには「Daily shuffle」をオンにします。別の壁紙を選ぶとオフになります。"
                else "Turn on Daily shuffle for a new wallpaper each day. Choosing a different theme turns it off.")
            Button(onClick = close, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Peach, contentColor = Ink)) {
                Text(if (ja) "閉じる" else "Got it")
            }
        }
    }
}

@Composable
private fun Tip(icon: Int, message: String) {
    Row(Modifier.padding(vertical = 10.dp)) {
        Glyph(icon)
        Text(message, Modifier.padding(start = 14.dp), color = Cream, fontSize = 15.sp, lineHeight = 22.sp)
    }
}
