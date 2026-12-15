package com.youssef.kora.data

/**
 * The feed names competitions with its own short labels ("EPL", "LaLiga", "UECL") and carries no
 * country. This table is the app's own reading of those labels: the country a competition belongs
 * to, its Arabic name, and how high it sits when the list is ordered.
 *
 * A competition the table does not know is not dropped: it keeps the feed's label, lands under
 * "بطولات أخرى", and sorts last.
 */
data class LeagueInfo(
    val country: String,
    val name: String,
    val key: String,
    val priority: Int,
)

object LeagueCatalog {

    private val table: Map<String, LeagueInfo> = buildMap {
        fun add(label: String, country: String, name: String, key: String, priority: Int) {
            put(label.lowercase(), LeagueInfo(country, name, key, priority))
        }
        add("EPL", "إنجلترا", "الدوري الإنجليزي الممتاز", "epl", 1)
        add("LaLiga", "إسبانيا", "الدوري الإسباني", "laliga", 2)
        add("Botola", "المغرب", "البطولة المغربية", "botola", 3)
        add("Botola Pro", "المغرب", "البطولة المغربية", "botola", 3)
        add("Bundesliga", "ألمانيا", "الدوري الألماني", "bundesliga", 4)
        add("Serie A", "إيطاليا", "الدوري الإيطالي", "serie-a", 5)
        add("Ligue 1", "فرنسا", "الدوري الفرنسي", "ligue-1", 6)
        add("UCL", "أوروبا", "دوري أبطال أوروبا", "ucl", 7)
        add("UEFA Champions League", "أوروبا", "دوري أبطال أوروبا", "ucl", 7)
        add("UEL", "أوروبا", "الدوري الأوروبي", "uel", 8)
        add("Europa League", "أوروبا", "الدوري الأوروبي", "uel", 8)
        add("UECL", "أوروبا", "دوري المؤتمر الأوروبي", "uecl", 9)
        add("Saudi Pro League", "السعودية", "الدوري السعودي", "saudi", 10)
        add("FIFA World Cup", "العالم", "كأس العالم", "world-cup", 11)
        add("Eredivisie", "هولندا", "الدوري الهولندي", "eredivisie", 20)
        add("Eerste Divisie", "هولندا", "دوري الدرجة الأولى الهولندي", "eerste-divisie", 62)
        add("Primeira Liga", "البرتغال", "الدوري البرتغالي", "primeira-liga", 21)
        add("Süper Lig", "تركيا", "الدوري التركي", "super-lig", 22)
        add("MLS", "الولايات المتحدة", "الدوري الأمريكي", "mls", 23)
        add("A-League", "أستراليا", "الدوري الأسترالي", "a-league", 24)
        add("Scottish Prem", "اسكتلندا", "الدوري الاسكتلندي", "scottish-prem", 25)
        add("Liga MX", "المكسيك", "الدوري المكسيكي", "liga-mx", 26)
        add("South African Premiership", "جنوب إفريقيا", "الدوري الجنوب إفريقي", "sa-prem", 30)
        add("Egyptian Premier League", "مصر", "الدوري المصري", "eg-prem", 31)
        add("Algerian Ligue 1", "الجزائر", "الدوري الجزائري", "dz-ligue-1", 32)
        add("Cypriot First Division", "قبرص", "الدوري القبرصي", "cy-first", 33)
        add("Liga BetPlay Colombia", "كولومبيا", "الدوري الكولومبي", "co-betplay", 34)
        add("Championship", "إنجلترا", "دوري البطولة الإنجليزية", "eng-championship", 40)
        add("League One", "إنجلترا", "الدوري الإنجليزي — الدرجة الأولى", "eng-league-one", 41)
        add("League Two", "إنجلترا", "الدوري الإنجليزي — الدرجة الثانية", "eng-league-two", 42)
        add("FA Cup", "إنجلترا", "كأس إنجلترا", "eng-fa-cup", 43)
        add("Carabao Cup", "إنجلترا", "كأس الرابطة الإنجليزية", "eng-league-cup", 44)
        add("Copa del Rey", "إسبانيا", "كأس الملك", "copa-del-rey", 45)
        add("Coppa Italia", "إيطاليا", "كأس إيطاليا", "coppa-italia", 46)
        add("UWCL", "أوروبا", "دوري أبطال أوروبا للسيدات", "uwcl", 50)
        add("Liga II", "رومانيا", "دوري الدرجة الثانية الروماني", "ro-liga-2", 63)
        add("Bulgarian Cup", "بلغاريا", "كأس بلغاريا", "bg-cup", 64)
    }

    const val UNKNOWN_COUNTRY = "بطولات أخرى"

    fun of(league: String): LeagueInfo {
        val label = league.trim()
        return table[label.lowercase()] ?: LeagueInfo(
            country = UNKNOWN_COUNTRY,
            name = label.ifBlank { "مباريات" },
            key = "other:" + label.lowercase(),
            priority = 90,
        )
    }
}

/** One tap in the chip row: which competitions it keeps. */
data class LeagueFilter(
    val id: String,
    val label: String,
    val keys: Set<String>?,
) {
    fun keeps(leagueKey: String): Boolean = keys == null || leagueKey in keys

    companion object {
        val all = LeagueFilter("all", "الكل", null)

        /** The row he expects, then the rest of the competitions the feed carries. */
        val chips: List<LeagueFilter> = listOf(
            all,
            LeagueFilter("epl", "الإنجليزية", setOf("epl", "eng-championship", "eng-league-one", "eng-league-two", "eng-league-cup", "eng-fa-cup")),
            LeagueFilter("spain", "الإسبانية", setOf("laliga", "copa-del-rey")),
            LeagueFilter("botola", "البطولة المغربية", setOf("botola")),
            LeagueFilter("ucl", "دوري الأبطال", setOf("ucl")),
            LeagueFilter("europe", "الأوروبية", setOf("ucl", "uel", "uecl", "uwcl")),
            LeagueFilter("italy", "الإيطالية", setOf("serie-a", "coppa-italia")),
            LeagueFilter("germany", "الألمانية", setOf("bundesliga")),
            LeagueFilter("france", "الفرنسية", setOf("ligue-1")),
            LeagueFilter("saudi", "السعودية", setOf("saudi")),
        )

        fun byId(id: String): LeagueFilter = chips.firstOrNull { it.id == id } ?: all
    }
}
