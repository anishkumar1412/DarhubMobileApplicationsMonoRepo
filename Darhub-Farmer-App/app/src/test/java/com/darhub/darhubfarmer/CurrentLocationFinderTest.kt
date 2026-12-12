package com.darhub.darhubfarmer

import com.darhub.darhubfarmer.ui.common.CurrentLocationFinder
import com.darhub.darhubfarmer.ui.common.CurrentLocationFinder.RawAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrentLocationFinderTest {

    private fun addr(state: String? = "Gujarat", district: String? = null, locality: String? = null, sub: String? = null, postal: String? = null) =
        RawAddress(state, district, locality, sub, postal)

    @Test
    fun `state, district and the places come from all the addresses, most specific first`() {
        val place = CurrentLocationFinder.placeFromRaw(listOf(
            addr(locality = "Gondal", sub = "Station Road"),
            addr(district = "Rajkot", locality = "Gondal", postal = "360311"),
        ))!!
        assertEquals("Gujarat", place.state)
        assertEquals("Rajkot", place.district)
        assertEquals(listOf("Gondal", "Station Road"), place.places)   // the district is not a "place"
        assertEquals("360311", place.postalCode)
        assertEquals("Gondal, Rajkot, Gujarat", place.label)
    }

    @Test
    fun `the state name is not offered as a place, blanks are dropped, duplicates are merged`() {
        val place = CurrentLocationFinder.placeFromRaw(listOf(addr(locality = " Gujarat ", sub = "", district = "  ")))!!
        assertEquals(emptyList<String>(), place.places)
        assertNull(place.district)
    }

    @Test
    fun `only a state reported gives only the state, nothing else is made up`() {
        val place = CurrentLocationFinder.placeFromRaw(listOf(addr(state = "Gujarat")))!!
        assertEquals("Gujarat", place.state)
        assertNull(place.district)
        assertEquals(emptyList<String>(), place.places)
        assertEquals("Gujarat", place.label)
    }

    @Test
    fun `an address without a state gives nothing to match`() {
        assertNull(CurrentLocationFinder.placeFromRaw(listOf(addr(state = null, locality = "Somewhere"))))
        assertNull(CurrentLocationFinder.placeFromRaw(emptyList()))
    }

    @Test
    fun `a postal code that is not 6 digits is ignored`() {
        assertNull(CurrentLocationFinder.placeFromRaw(listOf(addr(postal = "3603")))!!.postalCode)
    }
}
