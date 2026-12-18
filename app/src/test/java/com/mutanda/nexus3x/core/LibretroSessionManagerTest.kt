package com.mutanda.nexus3x.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.Executors

class LibretroSessionManagerTest {
    private class Fixture {
        val root = Files.createTempDirectory("nexus-session").toFile()
        val cores = File(root, "cores").apply { mkdirs() }
        val games = File(root, "games").apply { mkdirs() }
        val core = File(cores, "test-core.so").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val game = File(games, "test-game.3ds").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val policy = LibretroPathPolicy(cores, games)
        fun cleanup() { root.deleteRecursively() }
    }

    private class FakeApi : LibretroCoreApi {
        val calls = mutableListOf<String>()
        var allowGame = true
        var allowInitialize = true
        var allowFrame = true
        override fun loadCore(path: String): Int { calls += "loadCore"; return 1 }
        override fun initialize(): Boolean { calls += "initialize"; return allowInitialize }
        override fun loadGame(path: String): Boolean { calls += "loadGame"; return allowGame }
        override fun runFrame(): Boolean { calls += "runFrame"; return allowFrame }
        override fun getVideoFrame(): IntArray = intArrayOf(1, 1, -1)
        override fun unloadGame(): Boolean { calls += "unloadGame"; return true }
        override fun closeCore(): Boolean { calls += "closeCore"; return true }
    }

    @Test
    fun opensCoreAndGameInOrder() {
        val fixture = Fixture()
        val api = FakeApi()
        val manager = LibretroSessionManager(api, fixture.policy)
        val done = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { result ->
            assertTrue(result.isSuccess)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertEquals(LibretroManagedSessionState.GAME_READY, manager.state)
        assertEquals(listOf("loadCore", "initialize", "loadGame"), api.calls)
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun rejectsStartBeforeGameReady() {
        val fixture = Fixture()
        val manager = LibretroSessionManager(FakeApi(), fixture.policy)
        assertFalse(manager.start { })
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun failedGameLoadReleasesLoadedCore() {
        val fixture = Fixture()
        val api = FakeApi().apply { allowGame = false }
        val manager = LibretroSessionManager(api, fixture.policy)
        val done = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) {
            assertTrue(it.isFailure)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertTrue(api.calls.contains("closeCore"))
        assertEquals(LibretroManagedSessionState.ERROR, manager.state)
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun startProducesFramesAndPauseStopsSession() {
        val fixture = Fixture()
        val api = FakeApi()
        val manager = LibretroSessionManager(api, fixture.policy)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))
        val frame = CountDownLatch(1)
        assertTrue(manager.start(60) { frame.countDown() })
        assertTrue(frame.await(3, TimeUnit.SECONDS))
        assertTrue(manager.pause())
        assertEquals(LibretroManagedSessionState.PAUSED, manager.state)
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun rejectsCoreOutsidePrivateCoreDirectory() {
        val fixture = Fixture()
        val outside = File(fixture.root, "outside.so").apply { writeBytes(byteArrayOf(1)) }
        val api = FakeApi()
        val manager = LibretroSessionManager(api, fixture.policy)
        val done = CountDownLatch(1)
        manager.open(outside.path, fixture.game.path) {
            assertTrue(it.isFailure)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertTrue(api.calls.isEmpty())
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun rejectsGameOutsidePrivateGamesDirectory() {
        val fixture = Fixture()
        val outside = File(fixture.root, "outside.3ds").apply { writeBytes(byteArrayOf(1)) }
        val api = FakeApi()
        val manager = LibretroSessionManager(api, fixture.policy)
        val done = CountDownLatch(1)
        manager.open(fixture.core.path, outside.path) {
            assertTrue(it.isFailure)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertTrue(api.calls.isEmpty())
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun failedInitializationReleasesLoadedCoreWithoutLoadingGame() {
        val fixture = Fixture()
        val api = FakeApi().apply { allowInitialize = false }
        val manager = LibretroSessionManager(api, fixture.policy)
        val done = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) {
            assertTrue(it.isFailure)
            done.countDown()
        }
        assertTrue(done.await(3, TimeUnit.SECONDS))
        assertEquals(listOf("loadCore", "initialize", "closeCore"), api.calls)
        assertEquals(LibretroManagedSessionState.ERROR, manager.state)
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun closeUnloadsGameBeforeClosingCore() {
        val fixture = Fixture()
        val api = FakeApi()
        val worker = Executors.newSingleThreadExecutor()
        val manager = LibretroSessionManager(api, fixture.policy, worker)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))
        manager.close()
        assertTrue(worker.awaitTermination(3, TimeUnit.SECONDS))
        assertEquals(
            listOf("loadCore", "initialize", "loadGame", "unloadGame", "closeCore"),
            api.calls
        )
        assertEquals(LibretroManagedSessionState.CLOSED, manager.state)
        fixture.cleanup()
    }


    @Test
    fun failedFrameMovesSessionToErrorAndStopsLoop() {
        val fixture = Fixture()
        val api = FakeApi().apply { allowFrame = false }
        val manager = LibretroSessionManager(api, fixture.policy)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))
        assertTrue(manager.start(60) { })
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3)
        while (manager.state != LibretroManagedSessionState.ERROR && System.nanoTime() < deadline) {
            Thread.sleep(5)
        }
        assertEquals(LibretroManagedSessionState.ERROR, manager.state)
        assertEquals(1, api.calls.count { it == "runFrame" })
        manager.close()
        fixture.cleanup()
    }


    @Test
    fun throwingFrameCallbackDoesNotStopTheSession() {
        val fixture = Fixture()
        val api = FakeApi()
        val manager = LibretroSessionManager(api, fixture.policy)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))

        val frames = java.util.concurrent.atomic.AtomicInteger()
        val secondFrame = CountDownLatch(1)
        assertTrue(manager.start(60) {
            if (frames.incrementAndGet() == 1) {
                throw IllegalStateException("UI rendering failed")
            }
            secondFrame.countDown()
        })
        assertTrue(secondFrame.await(3, TimeUnit.SECONDS))
        assertEquals(LibretroManagedSessionState.RUNNING, manager.state)
        assertTrue(manager.pause())
        assertEquals(LibretroManagedSessionState.PAUSED, manager.state)
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun throwingOpenCallbackDoesNotConvertReadySessionIntoError() {
        val fixture = Fixture()
        val api = FakeApi()
        val manager = LibretroSessionManager(api, fixture.policy)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) {
            opened.countDown()
            throw IllegalStateException("UI callback failed")
        }
        assertTrue(opened.await(3, TimeUnit.SECONDS))
        assertEquals(LibretroManagedSessionState.GAME_READY, manager.state)
        assertFalse(api.calls.contains("unloadGame"))
        assertFalse(api.calls.contains("closeCore"))
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun closedManagerRejectsASecondOpenAttempt() {
        val fixture = Fixture()
        val api = FakeApi()
        val worker = Executors.newSingleThreadExecutor()
        val manager = LibretroSessionManager(api, fixture.policy, worker)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))
        manager.close()
        assertTrue(worker.awaitTermination(3, TimeUnit.SECONDS))

        val rejected = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) {
            assertTrue(it.isFailure)
            rejected.countDown()
        }
        assertTrue(rejected.await(1, TimeUnit.SECONDS))
        assertEquals(LibretroManagedSessionState.CLOSED, manager.state)
        assertEquals(1, api.calls.count { it == "loadCore" })
        fixture.cleanup()
    }

}
