package de.geosphere.congregationplaner.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReleaseVersionTest {
    @Test
    fun exactTagIsTheReleaseVersion() {
        val version = ReleaseVersion.fromDescribe("v1.4.0-0-gabc1234")
        assertEquals("1.4.0", version.name)
        assertEquals("1.4.0", version.number)
        assertFalse(version.isDev)
        assertEquals(10400, version.versionCode)
    }

    @Test
    fun commitsAfterTheTagGiveTheNextPatchAsDev() {
        val version = ReleaseVersion.fromDescribe("v1.4.0-3-gabc1234")
        assertEquals("1.4.1-dev", version.name)
        assertEquals("1.4.1", version.number)
        assertTrue(version.isDev)
        assertEquals(10401, version.versionCode)
    }

    @Test
    fun localChangesOnTheTagGiveADevVersion() {
        val version = ReleaseVersion.fromDescribe("v1.4.0-0-gabc1234-dirty")
        assertEquals("1.4.1-dev", version.name)
        assertTrue(version.isDev)
    }

    @Test
    fun noTagGivesTheFirstDevVersion() {
        for (describe in listOf(null, "", "  ")) {
            val version = ReleaseVersion.fromDescribe(describe)
            assertEquals("0.0.1-dev", version.name)
            assertEquals(1, version.versionCode)
            assertTrue(version.isDev)
        }
    }

    @Test
    fun partsOutOfRangeFailWithTheTag() {
        for (tag in listOf("v1.100.0", "v1.4.100", "v2100.0.0")) {
            val error = assertFailsWith<IllegalArgumentException> { ReleaseVersion.fromDescribe("$tag-0-gabc1234") }
            assertTrue(tag in error.message.orEmpty(), error.message)
        }
    }

    @Test
    fun patch99WithCommitsCannotRollOver() {
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.fromDescribe("v1.4.99-2-gabc1234") }
    }

    @Test
    fun parseTagAcceptsOnlyThreeNumbers() {
        assertEquals(Triple(1, 4, 0), parseTag("v1.4.0"))
        assertNull(parseTag("v1.4"))
        assertNull(parseTag("1.4.0"))
        assertNull(parseTag("v1.4.0-rc1"))
    }

    @Test
    fun untrackedFilesMakeTheTagBuildDirty() {
        assertEquals("v1.4.0-0-gabc1234-dirty", withWorkingTree("v1.4.0-0-gabc1234", "?? shared/src/New.kt\n"))
        assertEquals("v1.4.0-0-gabc1234-dirty", withWorkingTree("v1.4.0-0-gabc1234-dirty", " M README.md\n"))
        assertEquals("v1.4.0-0-gabc1234", withWorkingTree("v1.4.0-0-gabc1234", ""))
        assertEquals("v1.4.0-0-gabc1234", withWorkingTree("v1.4.0-0-gabc1234", null))
        assertNull(withWorkingTree(null, "?? x\n"))
        assertEquals("1.4.1-dev", ReleaseVersion.fromDescribe(withWorkingTree("v1.4.0-0-gabc1234", "?? x\n")).name)
    }

    @Test
    fun anUnexpectedTagNamesItself() {
        val error = assertFailsWith<IllegalArgumentException> { ReleaseVersion.fromDescribe("v1.5.0-rc1-0-gabc1234") }
        assertTrue("v1.5.0-rc1-0-gabc1234" in error.message.orEmpty() && "tag" in error.message.orEmpty(), error.message)
    }
}
