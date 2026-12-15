package com.example.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R

/**
 * Display-layer localization for values that are stored in the database or
 * cache in English (default profile name, default tab title, default
 * bookmark folders, weather condition names, ...).
 *
 * The stored value is never rewritten, so existing data, folder matching
 * and imports keep working; only what the user sees is translated.
 * Anything the user typed themselves passes through unchanged.
 */

@Composable
fun localizedProfileName(raw: String): String = when (raw) {
    "Personal" -> stringResource(R.string.personal)
    else -> raw
}

/** Non-Compose variant of [localizedProfileName] for dialogs and toasts. */
fun Context.localizedProfileName(raw: String): String = when (raw) {
    "Personal" -> localizedString(R.string.personal)
    else -> raw
}

@Composable
fun localizedTabTitle(raw: String): String = when (raw) {
    // Stored titles are canonical English; older zh builds stored the
    // Chinese title, so map both ways through the resource.
    "New Tab", "新标签页" -> stringResource(R.string.new_tab)
    else -> raw
}

@Composable
fun localizedFolderName(raw: String): String = when (raw) {
    "All" -> stringResource(R.string.all)
    "Mobile Bookmarks" -> stringResource(R.string.mobile_bookmarks)
    "Reading List" -> stringResource(R.string.reading_list)
    "Work" -> stringResource(R.string.work)
    "Dev & Docs" -> stringResource(R.string.dev_docs)
    else -> raw
}

@Composable
fun localizedShortcutTitle(raw: String): String = when (raw) {
    "Wikipedia" -> stringResource(R.string.wikipedia)
    "Brave Search" -> stringResource(R.string.brave_search)
    "Google Maps" -> stringResource(R.string.google_maps)
    "MDN Docs" -> stringResource(R.string.mdn_docs)
    else -> raw
}

/** Accessibility label for a stored profile-icon key. */
@Composable
fun localizedIconName(key: String): String = when (key) {
    "person" -> stringResource(R.string.person)
    "work" -> stringResource(R.string.work_67e92c)
    "school" -> stringResource(R.string.school)
    "science" -> stringResource(R.string.science)
    "shopping" -> stringResource(R.string.shopping)
    "globe" -> stringResource(R.string.globe)
    "star" -> stringResource(R.string.star)
    "code" -> stringResource(R.string.code)
    else -> key
}

/** Weather condition names are cached in English; translate for display. */
@Composable
fun localizedWeatherCondition(condition: String): String = when (condition) {
    "Clear" -> stringResource(R.string.weather_clear)
    "Clear Sky" -> stringResource(R.string.clear_sky)
    "Mainly Clear" -> stringResource(R.string.mainly_clear)
    "Partly Cloudy" -> stringResource(R.string.partly_cloudy)
    "Overcast" -> stringResource(R.string.overcast)
    "Foggy" -> stringResource(R.string.foggy)
    "Drizzle" -> stringResource(R.string.drizzle)
    "Freezing Drizzle" -> stringResource(R.string.freezing_drizzle)
    "Rain" -> stringResource(R.string.rain)
    "Heavy Rain" -> stringResource(R.string.heavy_rain)
    "Freezing Rain" -> stringResource(R.string.freezing_rain)
    "Snow Fall" -> stringResource(R.string.snow_fall)
    "Snow Grains" -> stringResource(R.string.snow_grains)
    "Rain Showers" -> stringResource(R.string.rain_showers)
    "Snow Showers" -> stringResource(R.string.snow_showers)
    "Thunderstorm" -> stringResource(R.string.thunderstorm)
    "Thunderstorm & Hail" -> stringResource(R.string.thunderstorm_hail)
    "Fair" -> stringResource(R.string.fair)
    else -> condition
}

@Composable
fun localizedLocationName(name: String): String = when (name) {
    "Local Area" -> stringResource(R.string.local_area)
    else -> name
}

@Composable
fun localizedWeatherError(message: String): String = when (message) {
    "Unable to locate approximate area via IP" ->
        stringResource(R.string.unable_to_locate_approximate_area_via_ip)
    "Weather forecast currently unavailable" ->
        stringResource(R.string.weather_forecast_currently_unavailable)
    "Failed to fetch weather" -> stringResource(R.string.failed_to_fetch_weather)
    else -> message
}
