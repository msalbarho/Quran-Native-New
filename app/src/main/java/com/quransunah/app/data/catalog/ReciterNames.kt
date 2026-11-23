package com.quransunah.app.data.catalog

/**
 * Display names for the bundled reciters.
 * Arabic-script locales keep the catalog Arabic name.
 * Every other supported locale uses the explicit Latin name.
 * Names are not translated and are not produced by transliteration.
 */
object ReciterNames {
    private val arabicScriptLocales = setOf("ar", "ur", "fa", "fa-af", "ps", "ku")

    private val latinById = mapOf(
        "92" to "Yasser Al-Dosari",
        "5" to "Ahmed bin Ali Al-Ajmi",
        "123" to "Mishary Alafasy",
        "102" to "Maher Al-Muaiqly",
        "104" to "Mahmoud Khalil Al-Hussary",
        "husary" to "Mahmoud Khalil Al-Hussary",
        "62" to "Abdullah Awad Al-Juhani",
        "54" to "Abdul Rahman Al-Sudais",
        "31" to "Saud Al-Shuraim",
        "51" to "Abdul Basit Abdus Samad",
        "112" to "Muhammad Siddiq Al-Minshawi",
        "121" to "Mahmoud Ali Al-Banna",
        "106" to "Muhammad Al-Tablawi",
        "89" to "Hani Al-Rifai",
        "74" to "Ali Al-Hudhaify",
        "76" to "Ali Jaber",
        "109" to "Muhammad Ayyub",
        "111" to "Muhammad Jibreel",
        "30" to "Saad Al-Ghamdi",
        "4" to "Abu Bakr Al-Shatri",
        "43" to "Salah Al-Budair",
        "86" to "Nasser Al-Qatami",
        "81" to "Fares Abbad",
        "217" to "Bandar Baleelah",
        "67" to "Abdulmohsen Al-Qasim",
    )

    fun usesArabicScript(languageTag: String?): Boolean {
        val tag = languageTag?.lowercase() ?: return true
        if (tag in arabicScriptLocales) return true
        val language = tag.substringBefore('-')
        return language in arabicScriptLocales && language != "fa"
    }

    fun display(languageTag: String?, reciterId: String, arabicName: String): String {
        if (usesArabicScript(languageTag)) return arabicName
        return latinById[reciterId] ?: arabicName
    }

    fun display(languageTag: String?, reciterId: Int, arabicName: String): String =
        display(languageTag, reciterId.toString(), arabicName)
}
