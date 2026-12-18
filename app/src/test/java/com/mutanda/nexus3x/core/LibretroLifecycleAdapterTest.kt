package com.mutanda.nexus3x.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class LibretroLifecycleAdapterTest {
    private class Fixture {
        val root = Files.createTempDirectory("nexus-lifecycle").toFile()
        val cores = File(root, "cores").apply { mkdirs() }
        val games = File(root, "games").apply { mkdirs() }
        val core = File(cores, "test-core.so").apply { writeBytes(byteArrayOf(1)) }
        val game = File(games, "test-game.3ds").apply { writeBytes(byteArrayOf(2)) }
        val policy = LibretroPathPolicy(cores, games)
        fun cleanup() { root.deleteRecursively() }
    }

    private class FakeApi : LibretroCoreApi {
        override fun loadCore(path: String) = 1
        override fun initialize() = true
        override fun loadGame(path: String) = true
        override fun runFrame() = true
        override fun getVideoFrame() = intArrayOf(1, 1, -1)
        override fun unloadGame() = true
        override fun closeCore() = true
    }

    @Test
    fun backgroundEventPausesRunningSession() {
        val fixture = Fixture()
        val manager = LibretroSessionManager(FakeApi(), fixture.policy)
        val adapter = LibretroLifecycleAdapter(manager)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))

        val firstFrame = CountDownLatch(1)
        assertTrue(manager.start(60) { firstFrame.countDown() })
        assertTrue(firstFrame.await(3, TimeUnit.SECONDS))
        assertTrue(adapter.onAppBackgrounded())
        assertEquals(LibretroManagedSessionState.PAUSED, manager.state)
        assertFalse(adapter.onAppBackgrounded())

        manager.close()
        fixture.cleanup()
    }

    @Test
    fun foregroundEventResumesPausedSession() {
        val fixture = Fixture()
        val manager = LibretroSessionManager(FakeApi(), fixture.policy)
        val adapter = LibretroLifecycleAdapter(manager)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))

        val firstFrame = CountDownLatch(1)
        assertTrue(manager.start(60) { firstFrame.countDown() })
        assertTrue(firstFrame.await(3, TimeUnit.SECONDS))
        assertTrue(adapter.onAppBackgrounded())

        val resumedFrame = CountDownLatch(1)
        assertTrue(adapter.onAppForegrounded(60) { resumedFrame.countDown() })
        assertTrue(resumedFrame.await(3, TimeUnit.SECONDS))
        assertEquals(LibretroManagedSessionState.RUNNING, manager.state)

        assertTrue(adapter.onAppBackgrounded())
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun foregroundEventDoesNotStartAnIdleSession() {
        val fixture = Fixture()
        val manager = LibretroSessionManager(FakeApi(), fixture.policy)
        val adapter = LibretroLifecycleAdapter(manager)
        assertFalse(adapter.onAppForegrounded { })
        manager.close()
        fixture.cleanup()
    }

    @Test
    fun ownerDestroyedRequestsOrderedSessionClose() {
        val fixture = Fixture()
        val worker = Executors.newSingleThreadExecutor()
        val manager = LibretroSessionManager(FakeApi(), fixture.policy, worker)
        val adapter = LibretroLifecycleAdapter(manager)
        val opened = CountDownLatch(1)
        manager.open(fixture.core.path, fixture.game.path) { opened.countDown() }
        assertTrue(opened.await(3, TimeUnit.SECONDS))

        adapter.onOwnerDestroyed()
        assertTrue(worker.awaitTermination(3, TimeUnit.SECONDS))
        assertEquals(LibretroManagedSessionState.CLOSED, manager.state)
        fixture.cleanup()
    }
}
