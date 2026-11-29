package com.zpi.slowomir.overlay.executors

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class MediaExecutorTest {

    private val sessions = mock<MediaSessionManager>()
    private val audio = mock<AudioManager>()
    private val context = mock<Context> {
        on { getSystemService(Context.MEDIA_SESSION_SERVICE) }.thenReturn(sessions)
        on { getSystemService(Context.AUDIO_SERVICE) }.thenReturn(audio)
    }
    private val executor = MediaExecutor(context)

    @Test
    fun `playing session takes precedence over a paused session`() {
        val first = mock<MediaController.TransportControls>()
        val playing = mock<MediaController.TransportControls>()
        val pausedSession = controller(PlaybackState.STATE_PAUSED, first)
        val playingSession = controller(PlaybackState.STATE_PLAYING, playing)
        whenever(sessions.getActiveSessions(any<ComponentName>())).thenReturn(listOf(pausedSession, playingSession))

        assertTrue(executor.pause())
        assertTrue(executor.nextTrack())
        inOrder(playing) {
            verify(playing).pause()
            verify(playing).skipToNext()
        }
        verifyNoInteractions(first, audio)
    }

    @Test
    fun `skip uses updated playback position and clamps to media duration`() {
        val controls = mock<MediaController.TransportControls>()
        val playing = controller(PlaybackState.STATE_PLAYING, controls)
        val state = playing.playbackState!!
        whenever(state.position).thenReturn(10_000L)
        whenever(state.lastPositionUpdateTime).thenReturn(1_000L)
        whenever(state.playbackSpeed).thenReturn(1.5f)
        val metadata = mock<MediaMetadata> {
            on { getLong(MediaMetadata.METADATA_KEY_DURATION) }.thenReturn(20_000L)
        }
        whenever(playing.metadata).thenReturn(metadata)
        whenever(sessions.getActiveSessions(any<ComponentName>())).thenReturn(listOf(playing))

        mockStatic(SystemClock::class.java).use { clock ->
            clock.`when`<Long> { SystemClock.elapsedRealtime() }.thenReturn(3_000L)
            assertTrue(executor.skipForward(2))
            assertTrue(executor.skipForward(60))
            assertTrue(executor.skipBackward(60))
        }

        inOrder(controls) {
            verify(controls).seekTo(15_000L)
            verify(controls).seekTo(20_000L)
            verify(controls).seekTo(0L)
        }
        verifyNoInteractions(audio)
    }

    @Test
    fun `nonpositive seek amount uses the default step for a paused session`() {
        val controls = mock<MediaController.TransportControls>()
        val paused = controller(PlaybackState.STATE_PAUSED, controls)
        whenever(paused.playbackState!!.position).thenReturn(12_000L)
        whenever(sessions.getActiveSessions(any<ComponentName>())).thenReturn(listOf(paused))

        assertTrue(executor.skipBackward(0))
        verify(controls).seekTo(7_000L)
    }

    @Test
    fun `missing notification access falls back to an ordered media key pair`() {
        whenever(sessions.getActiveSessions(any<ComponentName>())).thenThrow(SecurityException("notification access"))
        val payloads = mutableListOf<List<*>>()
        mockConstruction(KeyEvent::class.java) { _, call -> payloads.add(call.arguments()) }.use { events ->
            assertTrue(executor.previousTrack())
            val (down, up) = events.constructed()
            inOrder(audio) {
                verify(audio).dispatchMediaKeyEvent(down)
                verify(audio).dispatchMediaKeyEvent(up)
            }
        }
        assertEquals(
            listOf(
                listOf(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS),
                listOf(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PREVIOUS),
            ),
            payloads,
        )
    }

    @Test
    fun `volume commands adjust music and report failure if audio service refuses`() {
        assertTrue(executor.volumeUp())
        verify(audio).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)

        doThrow(SecurityException("volume policy")).whenever(audio)
            .adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        assertFalse(executor.volumeDown())
    }

    private fun controller(state: Int, controls: MediaController.TransportControls): MediaController {
        val playback = mock<PlaybackState> {
            on { this.state }.thenReturn(state)
            on { actions }.thenReturn(PlaybackState.ACTION_SEEK_TO)
        }
        return mock {
            on { playbackState }.thenReturn(playback)
            on { transportControls }.thenReturn(controls)
        }
    }
}
