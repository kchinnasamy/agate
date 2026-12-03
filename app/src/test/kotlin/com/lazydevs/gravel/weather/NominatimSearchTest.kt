package com.lazydevs.gravel.weather

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NominatimSearchTest {
    @Test
    fun `search hits become places with a short readable name`() {
        val json = """[{"lat":"48.8588897","lon":"2.3200410","name":"Paris","display_name":"Paris, Île-de-France, Metropolitan France, France"},
            {"lat":"x","lon":"1"}]"""
        val places = Nominatim.parseSearch(json)
        assertEquals(1, places.size)
        assertEquals("Paris, France", places[0].name)
        assertEquals(48.8588897, places[0].latitude, 1e-9)
    }

    @Test
    fun `typed coordinates parse within range and share an id for the same spot`() {
        val a = Nominatim.parseCoordinates("48.85, 2.35")
        val b = Nominatim.parseCoordinates(" 48.85 2.35 ")
        assertEquals(a, b)
        assertEquals("48.850, 2.350", a?.name)
        assertNull(Nominatim.parseCoordinates("91, 0"))
        assertNull(Nominatim.parseCoordinates("Paris"))
    }
}
