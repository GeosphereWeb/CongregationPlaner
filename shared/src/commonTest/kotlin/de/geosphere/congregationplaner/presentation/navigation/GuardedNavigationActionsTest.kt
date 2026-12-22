package de.geosphere.congregationplaner.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class GuardedNavigationActionsTest {
    private val done = mutableListOf<String>()
    private val actions = AppNavigationActions(
        onSelect = { done += "select" },
        onOpenCongregationSection = { done += "section" },
        onOpenGlobalSection = { done += "global" },
        onOpenTalkHistory = { done += "history" },
        onOpenExternalSpeaker = { done += "speaker" },
        onOpenRequest = { done += "request" },
        onSignOut = { done += "signOut" },
        onBack = { done += "back" },
    )

    @Test
    fun everyWayOutAsksFirst() {
        var asked = 0
        val guarded = actions.guardedBy { asked++ }

        guarded.onSelect(TopLevelDestination.SETTINGS)
        guarded.onOpenCongregationSection(null)
        guarded.onOpenGlobalSection(null)
        guarded.onOpenTalkHistory(1)
        guarded.onOpenExternalSpeaker("s1")
        guarded.onOpenRequest("r1")
        guarded.onSignOut()
        guarded.onBack()

        assertEquals(8, asked)
        assertEquals(emptyList(), done)
    }

    @Test
    fun theWayOutRunsOnceAllowed() {
        val guarded = actions.guardedBy { leave -> leave() }

        guarded.onSelect(TopLevelDestination.SETTINGS)
        guarded.onBack()

        assertEquals(listOf("select", "back"), done)
    }
}
