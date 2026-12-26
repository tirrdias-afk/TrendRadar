package kz.trendradar.app

import kz.trendradar.app.domain.AsciiGlobe
import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.Region
import kz.trendradar.app.domain.RegionClassifier.classify
import kz.trendradar.app.domain.Story
import kz.trendradar.app.domain.WorldBrief
import kz.trendradar.app.domain.WorldMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobeTest {
    @Test
    fun `known cities are on the right continent`() {
        val cities = mapOf(
            (48.8 to 2.3) to 'E', (51.1 to 71.4) to 'A', (30.0 to 31.0) to 'M',
            (39.7 to -105.0) to 'N', (-15.8 to -47.9) to 'L', (-25.0 to 134.0) to 'O',
        )
        cities.forEach { (place, code) -> assertEquals("$place", code, WorldMap.at(place.first, place.second)) }
        assertEquals(WorldMap.WATER, WorldMap.at(0.0, -150.0))
    }

    @Test
    fun `map wraps around the date line`() {
        assertEquals(WorldMap.at(48.8, 2.3), WorldMap.at(48.8, 362.3))
        assertEquals(WorldMap.at(48.8, 2.3), WorldMap.at(48.8, -357.7))
    }

    @Test
    fun `tap in the center hits the region the globe is turned to`() {
        val globe = AsciiGlobe(66, 38)
        Region.entries.forEach { assertEquals(it, globe.regionAt(0.5, 0.5, it.lat, it.lon)) }
        assertNull(globe.regionAt(0.01, 0.01, 0.0, 0.0))
    }

    @Test
    fun `selected region is drawn in its own layer`() {
        val globe = AsciiGlobe(66, 38)
        globe.render(Region.ASIA.lat, Region.ASIA.lon, Region.ASIA)
        assertTrue(globe.selected.sumOf { row -> row.count { it != ' ' } } > 200)
        assertEquals(' ', globe.water[0][0])
    }

    @Test
    fun `globe turns the short way`() {
        assertEquals(20.0, AsciiGlobe.shortestTurn(170.0, -170.0), 1e-9)
        assertEquals(-20.0, AsciiGlobe.shortestTurn(-170.0, 170.0), 1e-9)
        assertEquals(10.0, AsciiGlobe.shortestTurn(725.0, 15.0), 1e-9)
        assertEquals(-10.0, AsciiGlobe.shortestTurn(-705.0, 5.0), 1e-9)
    }

    @Test
    fun `region is found by country and case matters for short names`() {
        assertEquals(setOf(Region.EUROPE), classify("Judge bans Meta glasses in the Netherlands"))
        assertEquals(setOf(Region.ASIA, Region.NORTH_AMERICA), classify("US and China sign a deal"))
        assertEquals(setOf(Region.OCEANIA), classify("Why Tonga Is Betting on Underwater Volcano Power"))
        assertTrue(classify("Let us polish the code").isEmpty())
    }

    @Test
    fun `brief has every region and picks top stories`() {
        fun story(id: Long, title: String, points: Int, category: Category) =
            Story(id, title, null, "a", points, 0, 1, null, category)
        val briefs = WorldBrief.build(
            listOf(
                story(1, "Paris", 10, Category.AI), story(2, "Berlin", 30, Category.AI),
                story(3, "London", 20, Category.OTHER),
            )
        ).associateBy { it.region }
        assertEquals(Region.entries.toSet(), briefs.keys)
        val europe = briefs.getValue(Region.EUROPE)
        assertEquals(3, europe.count)
        assertEquals(Category.AI, europe.mainCategory)
        assertEquals(listOf(2L, 3L), europe.topStories.map { it.id })
        assertEquals(0, briefs.getValue(Region.ASIA).count)
    }
}
