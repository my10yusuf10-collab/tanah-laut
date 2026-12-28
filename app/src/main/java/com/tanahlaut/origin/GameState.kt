package com.tanahlaut.origin

enum class GameStatus {
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER
}

data class HudState(
    var relicsCollected: Int = 0,
    val totalRelics: Int = 5,
    var score: Int = 0,
    var elapsedSeconds: Float = 0f,
    var activeLoreTitle: String = "",
    var activeLoreText: String = "",
    var loreTimer: Float = 0f,
    var zoneName: String = "Dermaga Awal",
    var bossDefeated: Boolean = false,
    var showLoreBook: Boolean = false,
    var showNpcDialog: Boolean = false,
    var npcMessageIndex: Int = 0,
    var talkedToElder: Boolean = false,
    var wantedLevel: Int = 0,
    var radioLabel: String = "AUTO AMBIENT",
    var currentFps: Int = 0,
    var status: GameStatus = GameStatus.PLAYING
)
