package com.example

import com.example.core.PhoneCommandFastParser
import com.example.data.local.MemoryEdgeEntity
import com.example.data.local.MemoryNodeEntity
import com.example.domain.CerebroVectorEngine
import com.example.domain.PhoneActionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun cerebroVectorEngine_semanticSynonymAndEdgeTraversalWorks() {
        val nodes = listOf(
            MemoryNodeEntity(
                id = 1L,
                title = "Mumbai Flight Details",
                content = "IndiGo 6E-204 departing terminal 2 at 08:30",
                category = "FACT",
                importance = 4
            ),
            MemoryNodeEntity(
                id = 2L,
                title = "Airport Cab Booking",
                content = "Pickup scheduled at 06:00 AM",
                category = "TASK",
                importance = 3
            ),
            MemoryNodeEntity(
                id = 3L,
                title = "Kotlin Coroutines Rule",
                content = "Always preserve CancellationException in viewModelScope",
                category = "CODE_SNIPPET",
                importance = 5
            )
        )
        val edges = listOf(
            MemoryEdgeEntity(id = 1L, sourceNodeId = 1L, targetNodeId = 2L, relation = "RELATED_TO")
        )

        val results = CerebroVectorEngine.search("plane tickets", nodes, edges, topK = 3)
        assertTrue(results.isNotEmpty())
        assertEquals(1L, results.first().node.id)
        assertEquals(1, results.first().connectedNeighbors.size)
        assertEquals(2L, results.first().connectedNeighbors.first().second.id)
    }

    @Test
    fun phoneCommandFastParser_handlesHinglishAndAppLaunch() {
        val openApp = PhoneCommandFastParser.tryFastParse("WhatsApp kholo")
        assertNotNull(openApp)
        assertEquals(PhoneActionType.LAUNCH_APP, openApp!!.actions.first().type)
        assertEquals("whatsapp", openApp.actions.first().target)

        val scrollDown = PhoneCommandFastParser.tryFastParse("niche scroll karo")
        assertNotNull(scrollDown)
        assertEquals(PhoneActionType.SCROLL_DOWN, scrollDown!!.actions.first().type)

        val volUp = PhoneCommandFastParser.tryFastParse("volume badhao")
        assertNotNull(volUp)
        assertEquals(PhoneActionType.VOLUME_UP, volUp!!.actions.first().type)

        val compound = PhoneCommandFastParser.tryFastParse("YouTube kholo aur lofi bajao")
        assertNull(compound)
    }
}
