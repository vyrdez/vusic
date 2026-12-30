package com.feishin.mobile.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun isNewer_patchIncrement() {
        assertTrue(VersionComparator.isNewer("1.5.5", "1.5.4"))
    }

    @Test
    fun isNewer_minorMultiDigit() {
        assertTrue(VersionComparator.isNewer("v1.10.0", "v1.9.9"))
    }

    @Test
    fun isNewer_majorIncrement() {
        assertTrue(VersionComparator.isNewer("2.0.0", "1.99.99"))
    }

    @Test
    fun isNewer_prereleaseUsesCoreTriple() {
        assertTrue(VersionComparator.isNewer("v1.5.5-rc1", "1.5.4"))
        assertFalse(VersionComparator.isNewer("v1.5.4-rc1", "1.5.4"))
        assertTrue(VersionComparator.isNewer("1.5.5-alpha.1", "1.5.4+build.2"))
    }

    @Test
    fun isNewer_equalReturnsFalse() {
        assertFalse(VersionComparator.isNewer("1.5.4", "v1.5.4"))
        assertFalse(VersionComparator.isNewer("v1.5.4", "1.5.4"))
        assertFalse(VersionComparator.isNewer("1.5.4", "1.5.4"))
    }

    @Test
    fun isNewer_olderReturnsFalse() {
        assertFalse(VersionComparator.isNewer("1.5.3", "1.5.4"))
        assertFalse(VersionComparator.isNewer("1.4.99", "1.5.0"))
        assertFalse(VersionComparator.isNewer("0.9.9", "1.0.0"))
    }

    @Test
    fun malformedVersions_parseNullAndIsNewerFalse() {
        val malformed = listOf("", "   ", "latest", "1.2", "abc", "v1.2", "1.2.3.4", "v1.2.x")
        for (value in malformed) {
            assertNull("Expected null parse for '$value'", VersionComparator.parse(value))
            assertFalse("Expected isNewer('$value', '1.5.4') == false", VersionComparator.isNewer(value, "1.5.4"))
            assertFalse("Expected isNewer('1.5.4', '$value') == false", VersionComparator.isNewer("1.5.4", value))
        }
    }

    @Test
    fun parse_validVersions() {
        assertEquals(Triple(1, 5, 4), VersionComparator.parse("1.5.4"))
        assertEquals(Triple(1, 10, 2), VersionComparator.parse(" v1.10.2 "))
        assertEquals(Triple(2, 0, 1), VersionComparator.parse("V2.0.1-beta.1+exp"))
        assertEquals(Triple(0, 0, 0), VersionComparator.parse("0.0.0"))
    }

    @Test
    fun normalize_stripsLeadingVAndTrims() {
        assertEquals("1.5.4", VersionComparator.normalize("v1.5.4"))
        assertEquals("2.0.0", VersionComparator.normalize("V2.0.0"))
        assertEquals("1.2.3", VersionComparator.normalize("  v1.2.3  "))
        assertEquals("1.5.4", VersionComparator.normalize("1.5.4"))
        assertEquals("1.5.4", VersionComparator.normalize("  1.5.4  "))
        assertEquals("", VersionComparator.normalize(""))
    }
}
