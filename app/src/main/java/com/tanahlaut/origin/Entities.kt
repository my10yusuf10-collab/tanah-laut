package com.tanahlaut.origin

data class Player(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float = 26f,
    var hp: Int = 120,
    val maxHp: Int = 120,
    var energy: Float = 100f,
    val maxEnergy: Float = 100f,
    var speed: Float = 345f,
    var facingX: Float = 1f,
    var facingY: Float = 0f,
    var walkPhase: Float = 0f,
    var tiltAngle: Float = 0f,
    var attackTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var hurtTimer: Float = 0f,
    var stepSoundTimer: Float = 0f
)

data class Enemy(
    var x: Float,
    var y: Float,
    val homeX: Float,
    val homeY: Float,
    val radius: Float = 26f,
    var hp: Int = 45,
    val maxHp: Int = 45,
    val speed: Float = 152f,
    var alive: Boolean = true,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f,
    var patrolAngle: Float = 0f
)

data class Boss(
    var x: Float,
    var y: Float,
    val homeX: Float,
    val homeY: Float,
    val radius: Float = 44f,
    var hp: Int = 220,
    val maxHp: Int = 220,
    val speed: Float = 142f,
    var active: Boolean = false,
    var alive: Boolean = true,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f,
    var roarPlayed: Boolean = false
)

data class Npc(
    val x: Float,
    val y: Float,
    val name: String = "Tetua Pesisir",
    val radius: Float = 30f
)

data class Relic(
    var x: Float,
    var y: Float,
    val loreIndex: Int,
    var collected: Boolean = false,
    var bobPhase: Float = 0f
)
