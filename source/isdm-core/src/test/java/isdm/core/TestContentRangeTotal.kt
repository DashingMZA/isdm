// Copyright 2026 Subhra Das Gupta

package isdm.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import isdm.core.util.getContentRangeTotal

/** [getContentRangeTotal]: the total a lone Content-Range value names, if any. */
class TestContentRangeTotal {
    @Test
    fun totalFromRange() {
        assertEquals(600L, getContentRangeTotal("bytes 0-99/600"), "plain range")
        assertEquals(1234L, getContentRangeTotal("bytes */1234"), "unsatisfiable-range form")
        assertEquals(600L, getContentRangeTotal("bytes 0-99/600 "), "trailing space")
    }

    @Test
    fun unknownOrGarbageIsNull() {
        assertNull(getContentRangeTotal("bytes 0-99/*"), "unknown total")
        assertNull(getContentRangeTotal(null), "no header")
        assertNull(getContentRangeTotal("bytes 0-99/abc"), "malformed total")
        assertNull(getContentRangeTotal("garbage"), "no slash")
        assertNull(getContentRangeTotal("bytes 0-99/-5"), "negative total")
    }
}
