package com.mutanda.nexus3x.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibretroSessionControllerTest {
    private class FakeBackend(
        var coreResult: Int = 1,
        var initializeResult: Boolean = true,
        var gameResult: Boolean = true
    ) : LibretroBackend {
        val calls = mutableListOf<String>()
        override fun loadCore(absolutePath: String): Int {
            calls += "loadCore:$absolutePath"
            return coreResult
        }
        override fun initialize(): Boolean { calls += "initialize"; return initializeResult }
        override fun loadGame(absolutePath: String): Boolean {
            calls += "loadGame:$absolutePath"
            return gameResult
        }
        override fun runFrame(): Boolean { calls += "runFrame"; return true }
        override fun unloadGame(): Boolean { calls += "unloadGame"; return true }
        override fun close(): Boolean { calls += "close"; return true }
    }

    @Test
    fun startsInCorrectOrderAndStopsInReverseLifecycleOrder() {
        val backend = FakeBackend()
        val session = LibretroSessionController(backend)
        assertTrue(session.start("/cores/test.so", "/games/test.nds"))
        assertEquals(LibretroSessionState.GAME_LOADED, session.state)
        assertTrue(session.runFrame())
        assertTrue(session.stop())
        assertEquals(LibretroSessionState.CLOSED, session.state)
        assertEquals(
            listOf("loadCore:/cores/test.so", "initialize", "loadGame:/games/test.nds",
                "runFrame", "unloadGame", "close"),
            backend.calls
        )
    }

    @Test
    fun failedInitializationClosesCoreAndResetsState() {
        val backend = FakeBackend(initializeResult = false)
        val session = LibretroSessionController(backend)
        assertFalse(session.start("/cores/test.so", "/games/test.nds"))
        assertEquals(LibretroSessionState.CLOSED, session.state)
        assertEquals(listOf("loadCore:/cores/test.so", "initialize", "close"), backend.calls)
    }

    @Test
    fun failedGameLoadClosesInitializedCore() {
        val backend = FakeBackend(gameResult = false)
        val session = LibretroSessionController(backend)
        assertFalse(session.start("/cores/test.so", "/games/test.nds"))
        assertEquals(LibretroSessionState.CLOSED, session.state)
        assertEquals(
            listOf("loadCore:/cores/test.so", "initialize", "loadGame:/games/test.nds", "close"),
            backend.calls
        )
    }

    @Test
    fun refusesFramesBeforeGameAndDuplicateStart() {
        val backend = FakeBackend()
        val session = LibretroSessionController(backend)
        assertFalse(session.runFrame())
        assertTrue(session.start("/cores/test.so", "/games/test.nds"))
        assertFalse(session.start("/cores/other.so", "/games/other.nds"))
    }

    @Test
    fun stopBeforeStartIsSafe() {
        val backend = FakeBackend()
        val session = LibretroSessionController(backend)
        assertTrue(session.stop())
        assertTrue(backend.calls.isEmpty())
    }
}
