package com.zpi.slowomir.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class MediaPlaybackMonitorTest {
    private val audio = mock<AudioManager>()
    private val sessions = mock<MediaSessionManager>()
    private val context = mock<Context> {
        on { getSystemService(Context.AUDIO_SERVICE) }.thenReturn(audio)
        on { getSystemService(Context.MEDIA_SESSION_SERVICE) }.thenReturn(sessions)
    }
    private val monitor = MediaPlaybackMonitor(context)

    @Test
    fun `a short playback burst is ignored and stable changes are emitted once`() = runTest {
        val notification = playback(AudioAttributes.USAGE_NOTIFICATION)
        val music = playback(AudioAttributes.USAGE_MEDIA)
        val game = playback(AudioAttributes.USAGE_GAME)
        whenever(audio.activePlaybackConfigurations).thenReturn(listOf(notification))

        val values = mutableListOf<Boolean>()
        val observer = backgroundScope.launch { monitor.isPlaying.collect { values += it } }
        runCurrent()
        val callback = argumentCaptor<AudioManager.AudioPlaybackCallback>()
        verify(audio).registerAudioPlaybackCallback(callback.capture(), any())
        val listener = callback.singleValue

        advanceTimeBy(1_000.milliseconds)
        runCurrent()
        assertEquals(listOf(false), values)

        listener.onPlaybackConfigChanged(listOf(music))
        advanceTimeBy(200.milliseconds)
        listener.onPlaybackConfigChanged(listOf(notification))
        advanceTimeBy(1_000.milliseconds)
        runCurrent()
        assertEquals(listOf(false), values)

        listener.onPlaybackConfigChanged(listOf(game))
        advanceTimeBy(1_000.milliseconds)
        runCurrent()
        assertEquals(listOf(false, true), values)

        listener.onPlaybackConfigChanged(listOf(music, notification))
        advanceTimeBy(1_000.milliseconds)
        runCurrent()
        assertEquals(listOf(false, true), values)

        listener.onPlaybackConfigChanged(emptyList())
        advanceTimeBy(1_000.milliseconds)
        runCurrent()
        assertEquals(listOf(false, true, false), values)
        observer.cancelAndJoin()
        verify(audio).unregisterAudioPlaybackCallback(listener)
    }

    @Test
    fun `instant playback check excludes notification sounds but includes game audio`() {
        val notification = playback(AudioAttributes.USAGE_NOTIFICATION)
        whenever(audio.activePlaybackConfigurations).thenReturn(listOf(notification))
        assertFalse(monitor.isPlayingNow())

        val game = playback(AudioAttributes.USAGE_GAME)
        whenever(audio.activePlaybackConfigurations).thenReturn(listOf(notification, game))
        assertTrue(monitor.isPlayingNow())
    }

    @Test
    fun `a paused player provides media context but a stopped player or denied access does not`() {
        val player = mock<MediaController>()
        val state = mock<PlaybackState>()
        whenever(player.playbackState).thenReturn(state)
        whenever(sessions.getActiveSessions(any())).thenReturn(listOf(player))

        whenever(state.state).thenReturn(PlaybackState.STATE_PAUSED)
        assertTrue(monitor.hasMediaSession())
        whenever(state.state).thenReturn(PlaybackState.STATE_STOPPED)
        assertFalse(monitor.hasMediaSession())
        whenever(sessions.getActiveSessions(any())).thenThrow(SecurityException("Notification access denied"))
        assertFalse(monitor.hasMediaSession())
    }

    private fun playback(usage: Int): AudioPlaybackConfiguration {
        val attributes = mock<AudioAttributes> {
            on { this.usage }.thenReturn(usage)
        }
        return mock { on { audioAttributes }.thenReturn(attributes) }
    }
}
