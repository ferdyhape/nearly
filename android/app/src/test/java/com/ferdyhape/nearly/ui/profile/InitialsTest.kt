package com.ferdyhape.nearly.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsTest {
    @Test
    fun oneWord() = assertEquals("S", initialsOf("sari"))

    @Test
    fun twoWordsGiveTwoInitials() = assertEquals("SW", initialsOf("  Sari   Wulan "))

    @Test
    fun onlyTheFirstTwoWordsCount() = assertEquals("AB", initialsOf("Ani Budi Cahya"))

    @Test
    fun blankNameGivesNoInitials() = assertEquals("", initialsOf("   "))
}
