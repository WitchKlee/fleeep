package app.fleeep.android.ui.screens

import java.net.URI

private val explicitScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")

/** Resolve explicit HTTP(S) or a normal bare host; never reinterpret another URI scheme. */
internal fun editorBrowserUrl(raw: String): String? {
    val input = raw.trim()
    if (input.isEmpty() || input.startsWith('/') || input.any { it.isISOControl() || it == '\\' }) return null
    val parsed = try {
        if (explicitScheme.containsMatchIn(input)) URI(input) else URI("https://$input")
    } catch (_: IllegalArgumentException) {
        return null
    } catch (_: java.net.URISyntaxException) {
        return null
    }
    if (!parsed.scheme.equals("https", ignoreCase = true) && !parsed.scheme.equals("http", ignoreCase = true)) return null
    if (parsed.isOpaque || parsed.host.isNullOrBlank() || parsed.rawUserInfo != null ||
        parsed.port !in -1..65535
    ) return null
    return parsed.toASCIIString()
}
