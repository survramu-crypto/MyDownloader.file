package com.mydownloader.app.core

import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import java.io.File

object CookieHelper {

    private const val COOKIE_FILE_NAME = "cookies.txt"

    fun getCookieFile(context: Context): File = File(context.filesDir, COOKIE_FILE_NAME)

    fun hasActiveCookies(context: Context): Boolean {
        val file = getCookieFile(context)
        if (!file.exists()) return false
        return file.readLines().any { it.isNotBlank() && !it.startsWith("#") }
    }

    fun clearCookies(context: Context) {
        val file = getCookieFile(context)
        if (file.exists()) file.delete()
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
    }

    /**
     * Captures local WebView CookieManager session cookies for the given URL and
     * merges them into a local Netscape HTTP Cookie File on-device.
     */
    fun captureCookiesForUrl(context: Context, url: String): Int {
        val parsedUri = runCatching { Uri.parse(url) }.getOrNull() ?: return 0
        val host = parsedUri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return 0

        val cm = CookieManager.getInstance()
        cm.flush()

        val candidateDomains = buildCandidateHosts(host)
        val existingEntries = readExistingNetscapeEntries(context).toMutableMap()
        val expiryEpoch = (System.currentTimeMillis() / 1000L) + (365L * 24L * 3600L)
        var capturedCount = 0

        for (candidateHost in candidateDomains) {
            val rawCookie = cm.getCookie("https://$candidateHost") ?: continue
            if (rawCookie.isBlank()) continue

            val domainField = if (candidateHost.startsWith(".")) candidateHost else ".$candidateHost"
            rawCookie.split(";").forEach { pair ->
                val trimmed = pair.trim()
                val eqIndex = trimmed.indexOf('=')
                if (eqIndex > 0) {
                    val name = trimmed.substring(0, eqIndex).trim()
                    val value = trimmed.substring(eqIndex + 1).trim()
                    if (name.isNotEmpty()) {
                        val key = "$domainField\t$name"
                        // Netscape format: domain, includeSubdomains, path, secure, expiry, name, value
                        existingEntries[key] = "$domainField\tTRUE\t/\tTRUE\t$expiryEpoch\t$name\t$value"
                        capturedCount++
                    }
                }
            }
        }

        if (existingEntries.isNotEmpty()) {
            val sb = StringBuilder()
            sb.appendLine("# Netscape HTTP Cookie File")
            sb.appendLine("# Generated locally on-device by MyDownloader")
            sb.appendLine()
            existingEntries.values.forEach { line -> sb.appendLine(line) }
            getCookieFile(context).writeText(sb.toString())
        }

        return capturedCount
    }

    private fun readExistingNetscapeEntries(context: Context): Map<String, String> {
        val file = getCookieFile(context)
        if (!file.exists()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        file.readLines().forEach { line ->
            if (line.isNotBlank() && !line.startsWith("#")) {
                val parts = line.split("\t")
                if (parts.size >= 7) {
                    result["${parts[0]}\t${parts[5]}"] = line
                }
            }
        }
        return result
    }

    private fun buildCandidateHosts(host: String): List<String> {
        val hosts = linkedSetOf(host)
        val parts = host.split(".")
        if (parts.size >= 2) {
            val rootDomain = parts.takeLast(2).joinToString(".")
            hosts.add(rootDomain)
            hosts.add("www.$rootDomain")
            hosts.add("m.$rootDomain")
        }
        return hosts.toList()
    }
}
