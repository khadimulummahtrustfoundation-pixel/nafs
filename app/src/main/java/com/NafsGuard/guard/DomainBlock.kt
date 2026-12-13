package com.NafsGuard.guard

/**
 * DNS ফিল্টারের দুটো অংশ (DnsVpnService ব্যবহার করে):
 *  ১) ইউজারের নিজের ব্লক করা ডোমেইন (সাবডোমেইনসহ)
 *  ২) জোর করে SafeSearch: সার্চ সাইটের DNS উত্তরে তাদের SafeSearch সার্ভারের IP দেওয়া
 */
object DomainBlock {
    // অ্যাপের নিজের সার্ভার: এগুলো ব্লক করলে লক/অ্যাডমিন কাজ করবে না
    private val protectedHosts = listOf(
        "nafsguard-api-new.khadimulummahtrustfoundation.workers.dev", "nafsguard.netlify.app",
        "firebaseremoteconfig.googleapis.com", "fcm.googleapis.com", "mtalk.google.com", "high.kahfguard.com"
    )
    private val valid = Regex("^([a-z0-9_]([a-z0-9_-]{0,61}[a-z0-9_])?\\.)+([a-z]{2,24}|xn--[a-z0-9-]{2,59})$")
    private val secondLevel = setOf("com", "co", "net", "org", "gov", "edu", "ac", "mil")

    /** "https://www.Example.com/abc" → "example.com"; ঠিকঠাক ডোমেইন না হলে বা ব্লক করা অনুচিত হলে null */
    fun normalize(input: String): String? {
        var s = input.trim().lowercase()
        s = s.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringAfterLast('@').substringBefore(':').trim('.').removePrefix("www.")
        s = try { java.net.IDN.toASCII(s) } catch (e: Exception) { return null }
        if (s.length > 253 || !valid.matches(s)) return null
        val p = s.split('.')
        if (p.size == 2 && p[1].length == 2 && p[0] in secondLevel) return null   // "com.bd" দিলে সব সাইট বন্ধ হতো
        if (protectedHosts.any { it == s || it.endsWith(".$s") }) return null
        return s
    }

    fun matches(host0: String, domains: Set<String>): Boolean {
        val h = host0.lowercase().trimEnd('.')
        return domains.any { h == it || h.endsWith(".$it") }
    }

    class Safe(val host: String, val fallback: String?)

    private val google = Regex("^(www\\.)?google\\.(com|[a-z]{2}|com\\.[a-z]{2}|co\\.[a-z]{2})$")
    private val youtube = setOf("youtube.com", "www.youtube.com", "m.youtube.com",
        "youtubei.googleapis.com", "youtube.googleapis.com", "www.youtube-nocookie.com")

    /** এই হোস্টের বদলে কোন SafeSearch সার্ভারে পাঠাতে হবে (প্রযোজ্য না হলে null) */
    fun safeTarget(host0: String): Safe? {
        val h = host0.lowercase().trimEnd('.')
        return when {
            google.matches(h) -> Safe("forcesafesearch.google.com", "216.239.38.120")
            h in youtube -> Safe("restrict.youtube.com", "216.239.38.120")
            h == "bing.com" || h == "www.bing.com" -> Safe("strict.bing.com", "204.79.197.220")
            h == "duckduckgo.com" || h == "www.duckduckgo.com" || h == "start.duckduckgo.com" ->
                Safe("safe.duckduckgo.com", null)
            else -> null
        }
    }

    /** প্রশ্নের ধরন: 1 = A, 28 = AAAA, 65 = HTTPS */
    fun qtype(q: ByteArray): Int {
        val end = questionEnd(q)
        return if (end < 0) 0 else ((q[end - 4].toInt() and 0xFF) shl 8) or (q[end - 3].toInt() and 0xFF)
    }

    private fun questionEnd(q: ByteArray): Int {
        var i = 12
        while (i < q.size && q[i].toInt() != 0) i += (q[i].toInt() and 0xFF) + 1
        val end = i + 1 + 4
        return if (end <= q.size) end else -1
    }

    /** প্রশ্নের জবাবে দেওয়া IPv4 ঠিকানাগুলো (তালিকা খালি হলে "কোনো রেকর্ড নেই" উত্তর) */
    fun answer(q: ByteArray, ips: List<ByteArray>): ByteArray? {
        val end = questionEnd(q)
        if (end < 0) return null
        val o = java.io.ByteArrayOutputStream()
        val head = q.copyOfRange(0, end)
        head[2] = (0x80 or (q[2].toInt() and 0x01)).toByte()
        head[3] = 0x80.toByte()
        head[4] = 0; head[5] = 1
        head[6] = 0; head[7] = ips.size.toByte()
        for (k in 8..11) head[k] = 0
        o.write(head)
        for (ip in ips) {
            // নাম = প্রশ্নের নামের পয়েন্টার, A, IN, TTL 60, দৈর্ঘ্য 4
            o.write(byteArrayOf(0xC0.toByte(), 0x0C, 0, 1, 0, 1, 0, 0, 0, 60, 0, 4))
            o.write(ip)
        }
        return o.toByteArray()
    }
}
