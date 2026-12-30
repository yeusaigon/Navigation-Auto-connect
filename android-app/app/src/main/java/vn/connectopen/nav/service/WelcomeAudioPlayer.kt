package vn.connectopen.nav.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import vn.connectopen.nav.R

/**
 * Plays the bundled offline warm-male welcome greeting (chime + ambient piano + voice)
 * with smooth AudioFocus ducking so FM/Spotify/YouTube dip gently and resume cleanly.
 */
object WelcomeAudioPlayer {

    private var activePlayer: MediaPlayer? = null
    private var activeFocusRequest: AudioFocusRequest? = null
    private var audioManagerRef: AudioManager? = null

    @Synchronized
    fun play(context: Context): Boolean {
        stop()
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManagerRef = am

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        if (am != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .build()
                activeFocusRequest = req
                runCatching { am.requestAudioFocus(req) }
            } else {
                @Suppress("DEPRECATION")
                runCatching {
                    am.requestAudioFocus(
                        null,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                    )
                }
            }
        }

        return runCatching {
            val afd = appCtx.resources.openRawResourceFd(R.raw.welcome_drive) ?: return false
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { stop() }
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
                start()
            }
            activePlayer = mp
            true
        }.getOrElse {
            stop()
            false
        }
    }

    @Synchronized
    fun isPlaying(): Boolean = runCatching { activePlayer?.isPlaying == true }.getOrDefault(false)

    @Synchronized
    fun stop() {
        activePlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
        activePlayer = null

        val am = audioManagerRef
        val req = activeFocusRequest
        if (am != null && req != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { am.abandonAudioFocusRequest(req) }
        }
        activeFocusRequest = null
    }
}
