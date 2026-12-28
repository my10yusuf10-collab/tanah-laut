package com.tanahlaut.origin

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool

class AudioManager(private val context: Context) {

    private val soundPool: SoundPool
    private var oceanPlayer: MediaPlayer? = null
    private var forestPlayer: MediaPlayer? = null
    private var shrinePlayer: MediaPlayer? = null
    private var villagePlayer: MediaPlayer? = null
    private var battlePlayer: MediaPlayer? = null
    private var currentAmbient: String = "village"

    private var sfxAttack = 0
    private var sfxDash = 0
    private var sfxCollect = 0
    private var sfxHit = 0
    private var sfxEnemyDefeat = 0
    private var sfxStepGrass = 0
    private var sfxStepSand = 0
    private var sfxStepStone = 0
    private var sfxVictory = 0
    private var sfxButton = 0
    private var sfxBossRoar = 0
    private var sfxNpcTalk = 0
    private var sfxLoreOpen = 0
    private var sfxQuestComplete = 0

    var isMuted: Boolean = false
        private set

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        sfxAttack = loadSfx("sfx_attack.wav")
        sfxDash = loadSfx("sfx_dash.wav")
        sfxCollect = loadSfx("sfx_collect.wav")
        sfxHit = loadSfx("sfx_hit.wav")
        sfxEnemyDefeat = loadSfx("sfx_enemy_defeat.wav")
        sfxStepGrass = loadSfx("sfx_step_grass.wav")
        sfxStepSand = loadSfx("sfx_step_sand.wav")
        sfxStepStone = loadSfx("sfx_step_stone.wav")
        sfxVictory = loadSfx("sfx_victory.wav")
        sfxButton = loadSfx("sfx_button.wav")
        sfxBossRoar = loadSfx("sfx_boss_roar.wav")
        sfxNpcTalk = loadSfx("sfx_npc_talk.wav")
        sfxLoreOpen = loadSfx("sfx_lore_open.wav")
        sfxQuestComplete = loadSfx("sfx_quest_complete.wav")

        oceanPlayer = createAmbientPlayer("ambient_ocean.wav", 0.34f)
        forestPlayer = createAmbientPlayer("ambient_forest.wav", 0.34f)
        shrinePlayer = createAmbientPlayer("ambient_shrine.wav", 0.36f)
        villagePlayer = createAmbientPlayer("ambient_village.wav", 0.35f)
        battlePlayer = createAmbientPlayer("ambient_battle.wav", 0.40f)
    }

    private fun loadSfx(name: String): Int {
        return try {
            context.assets.openFd("audio/$name").use { afd ->
                soundPool.load(afd, 1)
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun createAmbientPlayer(name: String, vol: Float): MediaPlayer? {
        return try {
            val afd = context.assets.openFd("audio/$name")
            MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                setVolume(vol, vol)
                prepare()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun updateZoneAmbient(zoneName: String, inBossFight: Boolean = false) {
        val target = when {
            inBossFight -> "battle"
            zoneName.contains("Dermaga", ignoreCase = true) -> "village"
            zoneName.contains("Altar", ignoreCase = true) -> "shrine"
            zoneName.contains("Pesisir", ignoreCase = true) -> "ocean"
            else -> "forest"
        }
        if (target == currentAmbient) return
        currentAmbient = target
        if (!isMuted) {
            startAmbient()
        }
    }

    fun startAmbient() {
        if (isMuted) return
        val map = mapOf(
            "ocean" to oceanPlayer,
            "forest" to forestPlayer,
            "shrine" to shrinePlayer,
            "village" to villagePlayer,
            "battle" to battlePlayer
        )
        map.forEach { (key, player) ->
            try {
                if (key == currentAmbient) {
                    if (player?.isPlaying == false) player.start()
                } else {
                    if (player?.isPlaying == true) player.pause()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun pauseAmbient() {
        listOf(oceanPlayer, forestPlayer, shrinePlayer, villagePlayer, battlePlayer).forEach {
            try {
                if (it?.isPlaying == true) it.pause()
            } catch (_: Exception) {
            }
        }
    }

    fun toggleMute() {
        isMuted = !isMuted
        if (isMuted) {
            pauseAmbient()
        } else {
            startAmbient()
            playButton()
        }
    }

    fun playAttack() = play(sfxAttack, 0.78f)
    fun playDash() = play(sfxDash, 0.72f)
    fun playCollect() = play(sfxCollect, 0.90f)
    fun playHit() = play(sfxHit, 0.85f)
    fun playEnemyDefeat() = play(sfxEnemyDefeat, 0.82f)
    fun playVictory() = play(sfxVictory, 0.95f)
    fun playButton() = play(sfxButton, 0.65f)
    fun playBossRoar() = play(sfxBossRoar, 0.92f)
    fun playNpcTalk() = play(sfxNpcTalk, 0.70f)
    fun playLoreOpen() = play(sfxLoreOpen, 0.75f)
    fun playQuestComplete() = play(sfxQuestComplete, 0.88f)

    fun playStepForTile(tileType: TileType) {
        when (tileType) {
            TileType.SAND -> play(sfxStepSand, 0.34f)
            TileType.STONE_PATH, TileType.WOODEN_DOCK -> play(sfxStepStone, 0.30f)
            else -> play(sfxStepGrass, 0.28f)
        }
    }

    private fun play(id: Int, volume: Float) {
        if (!isMuted && id != 0) {
            soundPool.play(id, volume, volume, 1, 0, 1.0f)
        }
    }

    fun release() {
        listOf(oceanPlayer, forestPlayer, shrinePlayer, villagePlayer, battlePlayer).forEach {
            try {
                it?.stop()
                it?.release()
            } catch (_: Exception) {
            }
        }
        oceanPlayer = null
        forestPlayer = null
        shrinePlayer = null
        villagePlayer = null
        battlePlayer = null
        soundPool.release()
    }
}
