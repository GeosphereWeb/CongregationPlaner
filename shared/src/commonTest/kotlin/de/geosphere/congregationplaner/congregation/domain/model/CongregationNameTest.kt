package de.geosphere.congregationplaner.congregation.domain.model

import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNull

class CongregationNameTest {
    @Test
    fun `validate accepts umlauts hyphen and parentheses`() {
        assertNull(CongregationName.validate("Grafing-Süd (Nord)"))
        assertNull(CongregationName.validate("St. Peter & Paul's 2"))
    }

    @Test
    fun `validate ignores surrounding blanks`() {
        assertNull(CongregationName.validate("  Grafing Süd  "))
    }

    @Test
    fun `validate rejects zero width space`() {
        assertIs<CongregationException.InvalidName>(CongregationName.validate("Muster\u200Bstadt"))
    }

    @Test
    fun `validate rejects non breaking space`() {
        assertIs<CongregationException.InvalidName>(CongregationName.validate("Muster\u00A0stadt"))
    }

    @Test
    fun `validate rejects double blank`() {
        assertIs<CongregationException.InvalidName>(CongregationName.validate("Grafing  Süd"))
    }

    @Test
    fun `validate needs a letter or digit first`() {
        assertIs<CongregationException.InvalidName>(CongregationName.validate("."))
        assertIs<CongregationException.InvalidName>(CongregationName.validate("-Grafing"))
        assertNull(CongregationName.validate("2. Versammlung"))
    }

    @Test
    fun `validate rejects slash and other symbols`() {
        assertIs<CongregationException.InvalidName>(CongregationName.validate("Nord/Süd"))
        assertIs<CongregationException.InvalidName>(CongregationName.validate("Grafing\tSüd"))
        assertIs<CongregationException.InvalidName>(CongregationName.validate("Grafing <Süd>"))
    }

    @Test
    fun `validate keeps missing and too long names`() {
        assertIs<CongregationException.MissingName>(CongregationName.validate("   "))
        val tooLong = "a".repeat(CongregationName.MAX_LENGTH + 1)
        assertIs<CongregationException.NameTooLong>(CongregationName.validate(tooLong))
    }
}
