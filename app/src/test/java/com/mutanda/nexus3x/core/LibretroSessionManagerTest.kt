package com.mutanda.nexus3x.core

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class LibretroSessionManagerTest {
    private class FakeApi : LibretroCoreApi {
        val calls = mutableListOf<String>()
        var allowGame = true
        override fun loadCore(path: String): Int { calls += "loadCore"; return 1 }
        override fun initialize(): Boolean { calls += "initialize"; return true }
        override fun loadGame(path: String): Boolean { calls += "loadGame"; return allowGame }
        override fun runFrame(): Boolean { calls += "runFrame"; return true }
        override fun getVideoFrame(): IntArray = intArrayOf(1, 1, -1)
        override fun unloadGame(): Boolean { calls += "unloadGame"; return true }
        override fun closeCore(): Boolean { calls += "closeCore"; return true }
    }

    @Test
    fun opensCoreAndGameInOrder() {
        val api = FakeApi()
        val executor = Executors.newSingleThreadExecutor()
        val manager = LibretroSessionManager(api, executor)
        val done = CountDownLatch(1)
        manager.open("/core.so", "/game.3ds") { result ->
            assertTrue(result.isSuccess)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertEquals(LibretroSessionState.GAME_READY, manager.state)
        assertEquals(listOf("loadCore", "initialize", "loadGame"), api.calls)
        manager.close()
        Thread.sleep(50)
    }

    @Test
    fun rejectsStartBeforeGameReady() {
        val manager = LibretroSessionManager(FakeApi())
        assertFalse(manager.start { })
        manager.close()
    }

    @Test
    fun failedGameLoadReleasesLoadedCore() {
        val api = FakeApi().apply { allowGame = false }
        val manager = LibretroSessionManager(api)
        val done = CountDownLatch(1)
        manager.open("/core.so", "/bad.3ds") {
            assertTrue(it.isFailure)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertTrue(api.calls.contains("closeCore"))
        assertEquals(LibretroSessionState.ERROR, manager.state)
        manager.close()
    }

    @Test
    fun startProducesFramesAndPauseStopsSession() {
        val api = FakeApi()
        val manager = LibretroSessionManager(api)
        val opened = CountDownLatch(1)
        manager.open("/core.so", "/game.nds") { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))
        val frame = CountDownLatch(1)
        assertTrue(manager.start(60) { frame.countDown() })
        assertTrue(frame.await(3, TimeUnit.SECONDS))
        assertTrue(manager.pause())
        assertEquals(LibretroSessionState.PAUSED, manager.state)
        manager.close()
        Thread.sleep(100)
    }
}
