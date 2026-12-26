package kz.trendradar.app.domain

/** [lat], [lon] - ғаламшар осы құрлыққа бұрылғанда экран ортасында тұратын нүкте. [mapCode] - WorldMap таңбасы. */
enum class Region(val mapCode: Char, val lat: Double, val lon: Double) {
    EUROPE('E', 48.0, 15.0),
    ASIA('A', 38.0, 95.0),
    MIDDLE_EAST_AFRICA('M', 10.0, 25.0),
    NORTH_AMERICA('N', 45.0, -100.0),
    LATIN_AMERICA('L', -8.0, -65.0),
    OCEANIA('O', -22.0, 138.0);

    companion object {
        fun fromMap(code: Char): Region? = entries.firstOrNull { it.mapCode == code }
    }
}

/**
 * HackerNews жазбаның елін бермейді, сондықтан құрлық тақырыптағы ел, қала немесе халық атауынан анықталады.
 * Бір тақырыпта бірнеше ел аталса, жазба бірнеше құрлыққа жатады.
 */
object RegionClassifier {

    private val rules: Map<Region, Regex> = mapOf(
        Region.EUROPE to words(
            "europe|european|britain|british|england|scotland|ireland|irish|london|germany|german|berlin|munich|" +
                "france|french|paris|spain|spanish|madrid|barcelona|portugal|italy|italian|rome|netherlands|dutch|" +
                "amsterdam|belgium|brussels|switzerland|swiss|austria|vienna|poland|czech|prague|sweden|swedish|" +
                "stockholm|norway|norwegian|denmark|danish|finland|finnish|helsinki|estonia|latvia|lithuania|ukraine|" +
                "ukrainian|kyiv|russia|russian|moscow|greece|greek|romania|hungary|bulgaria|serbia|iceland|croatia",
            exact = "EU|UK|Polish",
        ),
        Region.ASIA to words(
            "asia|asian|china|chinese|beijing|shanghai|shenzhen|hong kong|taiwan|taiwanese|japan|japanese|tokyo|" +
                "korea|korean|seoul|india|indian|bangalore|mumbai|delhi|singapore|vietnam|thailand|indonesia|malaysia|" +
                "philippines|pakistan|bangladesh|nepal|kazakhstan|uzbekistan|mongolia",
        ),
        Region.MIDDLE_EAST_AFRICA to words(
            "africa|african|egypt|nigeria|kenya|ethiopia|ghana|morocco|israel|israeli|gaza|iran|iranian|iraq|saudi|" +
                "dubai|qatar|syria|lebanon|yemen|turkish|istanbul|middle east",
            exact = "UAE",
        ),
        Region.NORTH_AMERICA to words(
            "north america|american|americans|united states|california|new york|texas|florida|washington|seattle|" +
                "san francisco|silicon valley|boston|chicago|los angeles|congress|pentagon|white house|canada|" +
                "canadian|toronto|vancouver|ontario|quebec|u\\.s\\.",
            exact = "US|USA|FDA|FBI|NYC",
        ),
        Region.LATIN_AMERICA to words(
            "latin america|south america|mexico|mexican|brazil|brazilian|argentina|chile|chilean|colombia|peru|" +
                "venezuela|cuba|ecuador|bolivia|uruguay|costa rica|panama",
        ),
        Region.OCEANIA to words(
            "australia|australian|sydney|melbourne|new zealand|tonga|fiji|papua|samoa",
        ),
    )

    fun classify(title: String): Set<Region> = rules.filterValues { it.containsMatchIn(title) }.keys

    /** [exact] бас әріппен ғана ізделеді: "US" - ел, ал "us" - "біз"; "Polish" - поляк, ал "polish" - жылтырату. */
    private fun words(any: String, exact: String? = null): Regex {
        val body = if (exact == null) "(?i:$any)" else "(?i:$any)|$exact"
        return Regex("(?<![\\p{L}\\p{N}])(?:$body)(?![\\p{L}\\p{N}])")
    }
}

data class RegionBrief(
    val region: Region,
    val count: Int,
    val mainCategory: Category?,
    val topStories: List<Story>,
)

object WorldBrief {
    const val TOP_SIZE = 2

    /** Әр құрлыққа бір қорытынды. Жазбасы жоқ құрлық та қайтарылады, оның саны 0. */
    fun build(stories: List<Story>): List<RegionBrief> {
        val byRegion = stories
            .flatMap { story -> RegionClassifier.classify(story.title).map { it to story } }
            .groupBy({ it.first }, { it.second })
        return Region.entries.map { region ->
            val items = byRegion[region].orEmpty()
            RegionBrief(
                region = region,
                count = items.size,
                mainCategory = items.map { it.category }.filter { it != Category.OTHER }
                    .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key,
                topStories = items.sortedByDescending { it.points }.take(TOP_SIZE),
            )
        }
    }
}
