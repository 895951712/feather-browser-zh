package com.example.browser

import androidx.annotation.StringRes
import com.example.R

/**
 * Built-in fingerprint presets that profile identities can impersonate.
 * All presets use authentic Chromium/Chrome device identities to ensure 100%
 * consistency between the browser engine (Blink/V8) and the User-Agent / Client Hints,
 * preventing bot-detection and security checks on modern web platforms (like Reddit, Cloudflare).
 */
enum class FingerprintPreset(
    @StringRes val displayNameRes: Int,
    @StringRes val descriptionRes: Int,
    val userAgent: String,
    val platform: String,
    val vendor: String,
    val hardwareConcurrency: Int,
    val deviceMemory: Int,
    val isMobile: Boolean = false
) {
    DEFAULT(
        displayNameRes = R.string.native_mobile_android,
        descriptionRes = R.string.standard_android_chromium_mobile_browser_identity,
        userAgent = "", // Handled by default WebView UA
        platform = "Linux armv8l",
        vendor = "Google Inc.",
        hardwareConcurrency = 8,
        deviceMemory = 8,
        isMobile = true
    ),
    WINDOWS_DESKTOP(
        displayNameRes = R.string.windows_11_workstation_chrome,
        descriptionRes = R.string.high_spec_windows_11_desktop_running_google,
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        platform = "Win32",
        vendor = "Google Inc.",
        hardwareConcurrency = 16,
        deviceMemory = 16,
        isMobile = false
    ),
    MAC_DESKTOP(
        displayNameRes = R.string.macos_sequoia_chrome,
        descriptionRes = R.string.apple_silicon_mac_running_google_chrome_desktop,
        userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        platform = "MacIntel",
        vendor = "Google Inc.",
        hardwareConcurrency = 12,
        deviceMemory = 16,
        isMobile = false
    ),
    IPHONE_SAFARI(
        displayNameRes = R.string.samsung_galaxy_s24_ultra,
        descriptionRes = R.string.modern_flagship_samsung_mobile_chrome_identity,
        userAgent = "Mozilla/5.0 (Linux; Android 14; SM-S928B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        platform = "Linux armv8l",
        vendor = "Google Inc.",
        hardwareConcurrency = 8,
        deviceMemory = 12,
        isMobile = true
    ),
    LINUX_WORKSTATION(
        displayNameRes = R.string.linux_workstation_chrome,
        descriptionRes = R.string.clean_linux_x86_64_desktop_running_google,
        userAgent = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        platform = "Linux x86_64",
        vendor = "Google Inc.",
        hardwareConcurrency = 8,
        deviceMemory = 8,
        isMobile = false
    ),
    ANONYMOUS_STEALTH(
        displayNameRes = R.string.google_pixel_9_pro,
        descriptionRes = R.string.pure_google_pixel_android_15_mobile_chrome,
        userAgent = "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        platform = "Linux aarch64",
        vendor = "Google Inc.",
        hardwareConcurrency = 8,
        deviceMemory = 16,
        isMobile = true
    );

    companion object {
        fun fromString(name: String?): FingerprintPreset {
            if (name.isNullOrBlank()) return DEFAULT
            return try {
                valueOf(name)
            } catch (e: Exception) {
                DEFAULT
            }
        }
    }
}

