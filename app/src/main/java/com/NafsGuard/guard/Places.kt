package com.NafsGuard.guard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * দেশ ও এলাকার তালিকা (অ্যাপের ভেতরে assets এ আছে, ইন্টারনেট লাগে না)।
 * বাংলাদেশের জন্য ৬৪ জেলা (বাংলা নামসহ), অন্য দেশের জন্য বড় শহর/এলাকাগুলো।
 */
object Places {
    class Country(val code: String, val en: String, val bn: String)
    class Area(val en: String, val bn: String?, val lat: Double, val lng: Double, val tz: String)

    private var tzList: List<String> = emptyList()
    private var countryList: List<Country> = emptyList()
    private val areaCache = HashMap<String, List<Area>>()

    private fun read(c: Context, path: String): String =
        c.applicationContext.assets.open(path).bufferedReader().use { it.readText() }

    @Synchronized
    fun countries(c: Context): List<Country> {
        if (countryList.isNotEmpty()) return countryList
        val o = JSONObject(read(c, "countries.json"))
        val tz = o.getJSONArray("tz")
        tzList = List(tz.length()) { tz.getString(it) }
        val arr = o.getJSONArray("c")
        countryList = List(arr.length()) {
            val a = arr.getJSONArray(it)
            Country(a.getString(0), a.getString(1), a.getString(2))
        }
        return countryList
    }

    fun country(c: Context, code: String): Country? = countries(c).firstOrNull { it.code == code }

    @Synchronized
    fun areas(c: Context, code: String): List<Area> {
        areaCache[code]?.let { return it }
        countries(c)
        val list: List<Area> = if (code == "BD") BD_DISTRICTS.map { Area(it[0] as String, it[1] as String, it[2] as Double, it[3] as Double, "Asia/Dhaka") }
        else try {
            val arr = JSONArray(read(c, "places/$code.json"))
            List(arr.length()) {
                val a = arr.getJSONArray(it)
                Area(a.getString(0), null, a.getDouble(1), a.getDouble(2), tzList.getOrElse(a.getInt(3)) { "UTC" })
            }.sortedBy { it.en }
        } catch (e: Exception) { emptyList() }
        areaCache[code] = list
        return list
    }

    /** জনসংখ্যায় সবচেয়ে বড় শহর (ডেটা ফাইলে জনসংখ্যা অনুযায়ী সাজানো, তাই প্রথমটি)। বাংলাদেশে ঢাকা। */
    fun defaultArea(c: Context, code: String): Area? {
        if (code == "BD") return areas(c, code).first { it.en == "Dhaka" }
        return try {
            val arr = JSONArray(read(c, "places/$code.json"))
            val a = arr.getJSONArray(0)
            Area(a.getString(0), null, a.getDouble(1), a.getDouble(2), tzList.getOrElse(a.getInt(3)) { "UTC" })
        } catch (e: Exception) { null }
    }

    // [ইংরেজি নাম, বাংলা নাম, অক্ষাংশ, দ্রাঘিমাংশ]
    private val BD_DISTRICTS: List<Array<Any>> = listOf(
        arrayOf("Dhaka", "ঢাকা", 23.8103, 90.4125), arrayOf("Faridpur", "ফরিদপুর", 23.6070, 89.8429),
        arrayOf("Gazipur", "গাজীপুর", 24.0023, 90.4264), arrayOf("Gopalganj", "গোপালগঞ্জ", 23.0050, 89.8266),
        arrayOf("Kishoreganj", "কিশোরগঞ্জ", 24.4260, 90.7821), arrayOf("Madaripur", "মাদারীপুর", 23.1641, 90.1896),
        arrayOf("Manikganj", "মানিকগঞ্জ", 23.8617, 90.0003), arrayOf("Munshiganj", "মুন্সিগঞ্জ", 23.5422, 90.5305),
        arrayOf("Narayanganj", "নারায়ণগঞ্জ", 23.6238, 90.5000), arrayOf("Narsingdi", "নরসিংদী", 23.9322, 90.7151),
        arrayOf("Rajbari", "রাজবাড়ী", 23.7574, 89.6445), arrayOf("Shariatpur", "শরীয়তপুর", 23.2423, 90.4348),
        arrayOf("Tangail", "টাঙ্গাইল", 24.2513, 89.9167),
        arrayOf("Bagerhat", "বাগেরহাট", 22.6602, 89.7850), arrayOf("Chuadanga", "চুয়াডাঙ্গা", 23.6402, 88.8418),
        arrayOf("Jashore", "যশোর", 23.1634, 89.2182), arrayOf("Jhenaidah", "ঝিনাইদহ", 23.5448, 89.1539),
        arrayOf("Khulna", "খুলনা", 22.8456, 89.5403), arrayOf("Kushtia", "কুষ্টিয়া", 23.9013, 89.1205),
        arrayOf("Magura", "মাগুরা", 23.4873, 89.4199), arrayOf("Meherpur", "মেহেরপুর", 23.7622, 88.6318),
        arrayOf("Narail", "নড়াইল", 23.1725, 89.5126), arrayOf("Satkhira", "সাতক্ষীরা", 22.7185, 89.0705),
        arrayOf("Barguna", "বরগুনা", 22.1591, 90.1127), arrayOf("Barishal", "বরিশাল", 22.7010, 90.3535),
        arrayOf("Bhola", "ভোলা", 22.6859, 90.6482), arrayOf("Jhalokati", "ঝালকাঠি", 22.6406, 90.1987),
        arrayOf("Patuakhali", "পটুয়াখালী", 22.3596, 90.3299), arrayOf("Pirojpur", "পিরোজপুর", 22.5791, 89.9759),
        arrayOf("Bandarban", "বান্দরবান", 22.1953, 92.2184), arrayOf("Brahmanbaria", "ব্রাহ্মণবাড়িয়া", 23.9571, 91.1119),
        arrayOf("Chandpur", "চাঁদপুর", 23.2332, 90.6713), arrayOf("Chattogram", "চট্টগ্রাম", 22.3569, 91.7832),
        arrayOf("Cumilla", "কুমিল্লা", 23.4607, 91.1809), arrayOf("Cox's Bazar", "কক্সবাজার", 21.4272, 92.0058),
        arrayOf("Feni", "ফেনী", 23.0159, 91.3976), arrayOf("Khagrachhari", "খাগড়াছড়ি", 23.1193, 91.9847),
        arrayOf("Lakshmipur", "লক্ষ্মীপুর", 22.9425, 90.8412), arrayOf("Noakhali", "নোয়াখালী", 22.8696, 91.0995),
        arrayOf("Rangamati", "রাঙ্গামাটি", 22.7324, 92.2985),
        arrayOf("Habiganj", "হবিগঞ্জ", 24.3745, 91.4155), arrayOf("Moulvibazar", "মৌলভীবাজার", 24.4829, 91.7774),
        arrayOf("Sunamganj", "সুনামগঞ্জ", 25.0658, 91.3950), arrayOf("Sylhet", "সিলেট", 24.8949, 91.8687),
        arrayOf("Bogura", "বগুড়া", 24.8465, 89.3773), arrayOf("Joypurhat", "জয়পুরহাট", 25.0968, 89.0227),
        arrayOf("Naogaon", "নওগাঁ", 24.7936, 88.9318), arrayOf("Natore", "নাটোর", 24.4206, 89.0000),
        arrayOf("Chapainawabganj", "চাঁপাইনবাবগঞ্জ", 24.5965, 88.2775), arrayOf("Pabna", "পাবনা", 24.0064, 89.2372),
        arrayOf("Rajshahi", "রাজশাহী", 24.3745, 88.6042), arrayOf("Sirajganj", "সিরাজগঞ্জ", 24.4534, 89.7006),
        arrayOf("Dinajpur", "দিনাজপুর", 25.6217, 88.6354), arrayOf("Gaibandha", "গাইবান্ধা", 25.3297, 89.5430),
        arrayOf("Kurigram", "কুড়িগ্রাম", 25.8054, 89.6361), arrayOf("Lalmonirhat", "লালমনিরহাট", 25.9923, 89.2847),
        arrayOf("Nilphamari", "নীলফামারী", 25.9318, 88.8560), arrayOf("Panchagarh", "পঞ্চগড়", 26.3411, 88.5541),
        arrayOf("Rangpur", "রংপুর", 25.7439, 89.2752), arrayOf("Thakurgaon", "ঠাকুরগাঁও", 26.0337, 88.4616),
        arrayOf("Jamalpur", "জামালপুর", 24.9375, 89.9378), arrayOf("Mymensingh", "ময়মনসিংহ", 24.7471, 90.4203),
        arrayOf("Netrokona", "নেত্রকোনা", 24.8703, 90.7279), arrayOf("Sherpur", "শেরপুর", 25.0204, 90.0152)
    )
}
