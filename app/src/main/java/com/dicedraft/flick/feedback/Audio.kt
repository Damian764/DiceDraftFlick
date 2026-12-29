package com.dicedraft.flick.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.dicedraft.flick.R

enum class Sfx(val res: Int) {
    CLICK(R.raw.sfx_click), PICK(R.raw.sfx_pick), PLACE(R.raw.sfx_place), REJECT(R.raw.sfx_reject),
    ROLL(R.raw.sfx_roll), FLIP(R.raw.sfx_flip), HIT(R.raw.sfx_hit), HEAVY(R.raw.sfx_heavy),
    HURT(R.raw.sfx_hurt), BLOCK(R.raw.sfx_block), PARRY(R.raw.sfx_parry), DODGE(R.raw.sfx_dodge),
    HEAL(R.raw.sfx_heal), COIN(R.raw.sfx_coin), CHARGE(R.raw.sfx_charge), STUN(R.raw.sfx_stun),
    COMBO(R.raw.sfx_combo), DEATH(R.raw.sfx_death), WIN(R.raw.sfx_win), LOSE(R.raw.sfx_lose),
    BOSS(R.raw.sfx_boss), RATTLE(R.raw.sfx_rattle), BITE(R.raw.sfx_bite), TALK(R.raw.sfx_talk),
}

enum class Track(val res: Int) {
    MENU(R.raw.music_menu), ZONE1(R.raw.music_zone1), ZONE2(R.raw.music_zone2),
    ZONE3(R.raw.music_zone3), BOSS(R.raw.music_boss),
}

/**
 * Sound effects through SoundPool and one looping track. Audio is never worth a crash,
 * so every platform call is guarded.
 */
class Audio(context: Context) {
    private val app = context.applicationContext
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool: SoundPool? = runCatching {
        SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attributes).build()
    }.getOrNull()
    private val ids: Map<Sfx, Int> =
        Sfx.entries.mapNotNull { sfx -> pool?.let { p -> runCatching { sfx to p.load(app, sfx.res, 1) }.getOrNull() } }
            .toMap()
    private var player: MediaPlayer? = null
    private var track: Track? = null
    private var paused = false

    var soundOn = true
    var musicOn = true
        set(value) {
            if (field == value) return
            field = value
            restart()
        }

    /** [rate] raises or lowers the pitch, between half and double speed. */
    fun play(sfx: Sfx, rate: Float = 1f, volume: Float = 1f) {
        if (!soundOn || paused) return
        val id = ids[sfx] ?: return
        runCatching { pool?.play(id, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f)) }
    }

    /** Switches the looping track; null is silence. */
    fun music(next: Track?) {
        if (next == track) return
        track = next
        restart()
    }

    fun pause() {
        paused = true
        runCatching { player?.pause() }
        runCatching { pool?.autoPause() }
    }

    fun resume() {
        paused = false
        runCatching { player?.start() }
        runCatching { pool?.autoResume() }
    }

    fun release() {
        stopMusic()
        runCatching { pool?.release() }
    }

    private fun stopMusic() {
        runCatching { player?.release() }
        player = null
    }

    private fun restart() {
        stopMusic()
        val wanted = track ?: return
        if (!musicOn) return
        player = runCatching {
            MediaPlayer.create(app, wanted.res)?.apply {
                isLooping = true
                setVolume(0.35f, 0.35f)
                if (!paused) start()
            }
        }.getOrNull()
    }
}
