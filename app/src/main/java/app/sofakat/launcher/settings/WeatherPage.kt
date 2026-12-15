package app.sofakat.launcher.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.home.tryFocus
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color
import app.sofakat.launcher.theme.textStyle
import app.sofakat.launcher.weather.Place
import app.sofakat.launcher.weather.Towns
import app.sofakat.launcher.weather.WeatherReports
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Where the weather is for: the box's own location, or a town searched by name with
 * Open-Meteo. And whether the card shows the town's name.
 */
@Composable
fun WeatherPage(choices: Choices) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val chosen by WeatherReports.place(context).collectAsState()
    val reading by WeatherReports.weather.collectAsState()
    val scope = rememberCoroutineScope()

    val query = rememberTextFieldState()
    var results by remember { mutableStateOf(emptyList<Place>()) }
    var note by remember { mutableStateOf<String?>(null) }
    val first = remember { FocusRequester() }
    val searchBox = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryFocus() }

    fun search() {
        val text = query.text.toString().trim()
        if (text.isEmpty()) return
        note = "Searching…"
        scope.launch {
            val found = runCatching { withContext(Dispatchers.IO) { Towns.search(text) } }
            results = found.getOrDefault(emptyList())
            note = when {
                found.isFailure -> "Couldn't reach the internet"
                results.isEmpty() -> "No town called \"$text\""
                else -> null
            }
        }
    }

    Column {
        Row {
            val auto = chosen == null
            Toggle("Box's location", if (auto) "On" else "Off, using a town", auto, Modifier.weight(1f).focusRequester(first)) {
                when {
                    !auto && WeatherReports.hasLocationPermission(context) -> {
                        WeatherReports.choosePlace(context, null)
                        note = null
                    }
                    !auto -> note = "Location access is off, so it needs a town"
                    else -> {
                        note = "Search for a town to use it instead"
                        searchBox.tryFocus()
                    }
                }
            }
            val town = chosen?.name ?: reading?.place.orEmpty().ifEmpty { "Unknown" }
            Toggle("Show town", if (choices.weatherTown) town else "Off", choices.weatherTown, Modifier.weight(1f)) {
                LauncherSettings.update(context) { it.copy(weatherTown = !it.weatherTown) }
            }
        }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchBox(query, ::search, Modifier.weight(1f).focusRequester(searchBox))
            PillButton("Search", Modifier.padding(start = 8.dp, end = RING_GAP), onClick = ::search)
        }
        // Up to three show at a time; more scroll.
        Column(Modifier.heightIn(max = 186.dp).verticalScroll(rememberScrollState())) {
            results.forEach { place ->
                MenuRow(place.name, place.detail) {
                    WeatherReports.choosePlace(context, place)
                    results = emptyList()
                    query.clearText()
                    note = "The weather is now for ${place.name}"
                    first.tryFocus()
                }
            }
        }
        note?.let { Label(it, 13.sp, palette.onSurfaceVariant.color, Modifier.padding(start = RING_GAP, top = 6.dp)) }
    }
}

/**
 * A one-line text box. Moving onto it doesn't bring up the keyboard; OK does, as with any
 * TV text field, and the keyboard's search key searches.
 */
@Composable
private fun SearchBox(state: TextFieldState, onSearch: () -> Unit, modifier: Modifier) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = textStyle(15.sp, 600).copy(color = palette.onSurface.color),
        cursorBrush = SolidColor(palette.primary.color),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, showKeyboardOnFocus = false),
        onKeyboardAction = { onSearch() },
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        decorator = { field ->
            // The same ring as every other control, so focus is always visible.
            Box(
                Modifier
                    .border(3.dp, if (focused) palette.onSurface.color else Color.Transparent, RoundedCornerShape(22.dp + RING_GAP))
                    .padding(RING_GAP)
                    .clip(RoundedCornerShape(22.dp))
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(palette.surfaceContainerHighest.color)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) Label("Search for a town", 15.sp, palette.onSurfaceVariant.color)
                field()
            }
        },
    )
}
