package com.tanahlaut.origin

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    private var gameThread: Thread? = null
    @Volatile
    private var running = false

    private val assets = AssetLoader(context)
    private val audio = AudioManager(context)
    private val particles = ParticleSystem()
    private val joystick = VirtualJoystick()
    private val world = WorldMap()

    private lateinit var player: Player
    private lateinit var boss: Boss
    private lateinit var elder: Npc
    private val enemies = mutableListOf<Enemy>()
    private val relics = mutableListOf<Relic>()
    private var hud = HudState()

    private var screenW = 1080f
    private var screenH = 1920f
    private var camX = 0f
    private var camY = 0f
    private var shakeTime = 0f
    private var animTime = 0f

    // FPS tracking
    private var fpsTimer = 0f
    private var fpsFrames = 0

    // Textures
    private lateinit var texGrass: Bitmap
    private lateinit var texSand: Bitmap
    private lateinit var texWater1: Bitmap
    private lateinit var texWater2: Bitmap
    private lateinit var texStone: Bitmap
    private lateinit var texSavana: Bitmap
    private lateinit var texDock: Bitmap
    private lateinit var texAsphalt: Bitmap
    private lateinit var texTree: Bitmap
    private lateinit var texRock: Bitmap
    private lateinit var texShrine: Bitmap
    private lateinit var texRelic: Bitmap
    private lateinit var texPlayer: Bitmap
    private lateinit var texEnemy: Bitmap
    private lateinit var texBoss: Bitmap
    private lateinit var texElder: Bitmap

    private lateinit var uiAttack: Bitmap
    private lateinit var uiDash: Bitmap
    private lateinit var uiSoundOn: Bitmap
    private lateinit var uiSoundOff: Bitmap

    private val attackBtn = RectF()
    private val dashBtn = RectF()
    private val muteBtn = RectF()
    private val loreBtn = RectF()
    private val pauseBtn = RectF()
    private val radioBtn = RectF()
    private val restartBtn = RectF()
    private val menuBtn = RectF()
    private val resumeBtn = RectF()
    private val npcDialogCloseBtn = RectF()

    private val radarPath = Path()
    private var vignettePaint: Paint? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        isFakeBoldText = true
    }
    private val smallTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(225, 240, 238)
        textSize = 23f
    }

    private val elderMessages = listOf(
        "Selamat datang di Tanah Laut, Pengelana. Jalan raya pesisir kini dijaga oleh Roh Bayangan.",
        "Gunakan radar bulat & garis GPS di kanan atas untuk mencari 5 Batu Asal-Usul.",
        "Kumpulkan kelima batu, kalahkan Penjaga Altar, lalu nyalakan Altar Asal-Usul di timur laut!"
    )

    init {
        holder.addCallback(this)
        isFocusable = true
        loadTextures()
        resetWorld()
    }

    private fun loadTextures() {
        val ts = world.tileSize.toInt()
        texGrass = assets.loadTexture("grass.png", ts)
        texSand = assets.loadTexture("sand.png", ts)
        texWater1 = assets.loadTexture("water.png", ts)
        texWater2 = assets.loadTexture("water_frame2.png", ts)
        texStone = assets.loadTexture("stone_path.png", ts)
        texSavana = assets.loadTexture("savana_grass.png", ts)
        texDock = assets.loadTexture("wooden_dock.png", ts)
        texAsphalt = assets.loadTexture("asphalt_road.png", ts)
        texTree = assets.loadTexture("tree.png", (ts * 1.24f).toInt())
        texRock = assets.loadTexture("rock.png", ts)
        texShrine = assets.loadTexture("shrine.png", (ts * 1.55f).toInt())
        texRelic = assets.loadTexture("relic.png", 78)
        texPlayer = assets.loadTexture("player.png", 104)
        texEnemy = assets.loadTexture("enemy.png", 92)
        texBoss = assets.loadTexture("boss.png", 150)
        texElder = assets.loadTexture("npc_elder.png", 96)

        uiSoundOn = assets.loadUi("btn_sound_on.png", 98, 66)
        uiSoundOff = assets.loadUi("btn_sound_off.png", 98, 66)
    }

    private fun resetWorld() {
        val ts = world.tileSize
        player = Player(x = 7.5f * ts, y = 19.5f * ts)
        elder = Npc(x = world.npcX, y = world.npcY)
        boss = Boss(x = world.shrineX, y = world.shrineY + ts * 1.7f, homeX = world.shrineX, homeY = world.shrineY + ts * 1.7f)
        hud = HudState(radioLabel = audio.getRadioLabel())
        particles.clear()
        particles.initFireflies(world.worldWidth, world.worldHeight, 52)
        shakeTime = 0f

        relics.clear()
        val relicPositions = listOf(
            4.5f to 17.5f,
            13.5f to 14.5f,
            23.5f to 20.5f,
            27.5f to 12.5f,
            19.5f to 4.5f
        )
        relicPositions.forEachIndexed { idx, (c, r) ->
            relics.add(Relic(x = c * ts, y = r * ts, loreIndex = idx, bobPhase = idx * 1.2f))
        }

        enemies.clear()
        val enemyPositions = listOf(
            12.5f to 11.5f,
            17.5f to 14.5f,
            22.5f to 16.5f,
            26.5f to 11.5f,
            21.5f to 6.5f,
            28.5f to 18.5f
        )
        enemyPositions.forEachIndexed { idx, (c, r) ->
            enemies.add(Enemy(x = c * ts, y = r * ts, homeX = c * ts, homeY = r * ts, patrolAngle = idx * 1.4f))
        }
        camX = (player.x - screenW / 2f).coerceIn(0f, (world.worldWidth - screenW).coerceAtLeast(0f))
        camY = (player.y - screenH / 2f).coerceIn(0f, (world.worldHeight - screenH).coerceAtLeast(0f))
        audio.updateZoneAmbient(hud.zoneName, false)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                holder.surface.setFrameRate(120f, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
            } catch (_: Exception) { }
        }
        resumeGame()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        screenW = width.toFloat()
        screenH = height.toFloat()
        joystick.layout(screenW, screenH)

        val jbSize = (joystick.baseRadius * 2f).toInt()
        val jkSize = (joystick.knobRadius * 2f).toInt()
        joystick.setSprites(assets.loadUi("joystick_base.png", jbSize), assets.loadUi("joystick_knob.png", jkSize))

        val btnSize = (screenW.coerceAtMost(screenH) * 0.165f).coerceIn(124f, 170f)
        attackBtn.set(screenW - 44f - btnSize, screenH - 64f - btnSize, screenW - 44f, screenH - 64f)
        dashBtn.set(attackBtn.left - btnSize * 0.90f - 22f, attackBtn.bottom - btnSize * 0.84f, attackBtn.left - 22f, attackBtn.bottom)
        uiAttack = assets.loadUi("btn_attack.png", btnSize.toInt())
        uiDash = assets.loadUi("btn_dash.png", dashBtn.width().toInt(), dashBtn.height().toInt())

        muteBtn.set(screenW - 122f, 24f, screenW - 24f, 90f)
        pauseBtn.set(screenW - 222f, 24f, screenW - 132f, 90f)
        loreBtn.set(screenW - 344f, 24f, screenW - 232f, 90f)
        radioBtn.set(24f, 174f, 286f, 224f)

        restartBtn.set(screenW / 2f - 200f, screenH / 2f + 120f, screenW / 2f + 200f, screenH / 2f + 216f)
        resumeBtn.set(screenW / 2f - 200f, screenH / 2f - 40f, screenW / 2f + 200f, screenH / 2f + 56f)
        menuBtn.set(screenW / 2f - 200f, screenH / 2f + 78f, screenW / 2f + 200f, screenH / 2f + 174f)
        npcDialogCloseBtn.set(screenW / 2f - 130f, screenH - 250f, screenW / 2f + 130f, screenH - 184f)

        vignettePaint = Paint().apply {
            shader = RadialGradient(
                screenW / 2f, screenH / 2f, screenW.coerceAtLeast(screenH) * 0.74f,
                intArrayOf(Color.TRANSPARENT, Color.argb(92, 4, 14, 20)),
                floatArrayOf(0.56f, 1.0f), Shader.TileMode.CLAMP
            )
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        pauseGame()
    }

    fun resumeGame() {
        if (running) return
        running = true
        audio.startAmbient()
        gameThread = Thread(this)
        gameThread?.start()
    }

    fun pauseGame() {
        running = false
        audio.pauseAmbient()
        try { gameThread?.join(500) } catch (_: InterruptedException) { }
        gameThread = null
    }

    fun releaseResources() {
        pauseGame()
        audio.release()
        assets.release()
    }

    override fun run() {
        var lastTime = System.nanoTime()
        while (running) {
            val now = System.nanoTime()
            val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.0005f, 0.033f)
            lastTime = now

            fpsFrames++
            fpsTimer += dt
            if (fpsTimer >= 0.5f) {
                hud.currentFps = (fpsFrames / fpsTimer).toInt().coerceAtMost(120)
                fpsFrames = 0
                fpsTimer = 0f
            }

            update(dt)
            drawFrame()
        }
    }

    private fun update(dt: Float) {
        animTime += dt
        if (shakeTime > 0f) shakeTime -= dt
        particles.update(dt)
        if (hud.loreTimer > 0f) hud.loreTimer -= dt
        if (hud.status != GameStatus.PLAYING || hud.showLoreBook || hud.showNpcDialog) return

        hud.elapsedSeconds += dt
        val zone = world.getZoneName(player.x, player.y)
        val inBossFight = boss.active && boss.alive && hud.relicsCollected >= hud.totalRelics
        if (zone != hud.zoneName || inBossFight) {
            hud.zoneName = zone
            audio.updateZoneAmbient(zone, inBossFight)
        }

        if (player.attackTimer > 0f) player.attackTimer -= dt
        if (player.attackCooldown > 0f) player.attackCooldown -= dt
        if (player.dashTimer > 0f) player.dashTimer -= dt
        if (player.dashCooldown > 0f) player.dashCooldown -= dt
        if (player.hurtTimer > 0f) player.hurtTimer -= dt
        player.energy = (player.energy + 22f * dt).coerceAtMost(player.maxEnergy)

        // Smooth acceleration & damping physics (120 FPS buttery movement!)
        val speedMul = if (player.dashTimer > 0f) 2.55f else 1.0f
        val inputX = if (player.dashTimer > 0f) player.facingX else joystick.dirX
        val inputY = if (player.dashTimer > 0f) player.facingY else joystick.dirY
        val targetVx = inputX * player.speed * speedMul
        val targetVy = inputY * player.speed * speedMul
        val accel = (16f * dt).coerceAtMost(1f)
        player.vx += (targetVx - player.vx) * accel
        player.vy += (targetVy - player.vy) * accel

        val moveMag = hypot(player.vx, player.vy)
        if (moveMag > 8f) {
            if (player.dashTimer <= 0f) {
                player.facingX = player.vx / moveMag
                player.facingY = player.vy / moveMag
            }
            val nx = player.x + player.vx * dt
            val ny = player.y + player.vy * dt
            if (world.isWalkable(nx, player.y, player.radius)) player.x = nx else player.vx = 0f
            if (world.isWalkable(player.x, ny, player.radius)) player.y = ny else player.vy = 0f

            player.walkPhase += dt * (moveMag * 0.045f)
            player.tiltAngle = (player.vx / player.speed) * 6.5f

            player.stepSoundTimer -= dt
            if (player.stepSoundTimer <= 0f) {
                audio.playStepForTile(world.getTileAt(player.x, player.y))
                player.stepSoundTimer = 0.25f
            }
        } else {
            player.tiltAngle *= (1f - (10f * dt).coerceAtMost(1f))
        }

        // Elder auto dialog
        if (!hud.talkedToElder && hypot(player.x - elder.x, player.y - elder.y) < 120f) {
            hud.talkedToElder = true
            hud.showNpcDialog = true
            hud.npcMessageIndex = 0
            audio.playNpcTalk()
        }

        // Relics
        for (r in relics) {
            if (r.collected) continue
            r.bobPhase += dt * 3.5f
            if (hypot(player.x - r.x, player.y - r.y) < player.radius + 44f) {
                r.collected = true
                hud.relicsCollected++
                hud.score += 200
                audio.playCollect()
                particles.burst(r.x, r.y, 26, Color.rgb(255, 214, 72), 250f)
                LoreData.RELIC_LORE.getOrNull(r.loreIndex)?.let { lore ->
                    hud.activeLoreTitle = lore.title
                    hud.activeLoreText = lore.text
                    hud.loreTimer = 5.4f
                }
                if (hud.relicsCollected >= hud.totalRelics) audio.playQuestComplete()
            }
        }

        // Wanted level (GTA stars!) based on nearby chasing enemies / boss
        var threatCount = 0
        for (e in enemies) {
            if (!e.alive) continue
            if (e.hitFlash > 0f) e.hitFlash -= dt
            if (e.attackCooldown > 0f) e.attackCooldown -= dt
            val dist = hypot(player.x - e.x, player.y - e.y)
            if (dist < 350f) threatCount++
            val (tx, ty) = if (dist < 350f) player.x to player.y else {
                e.patrolAngle += dt * 0.9f
                (e.homeX + cos(e.patrolAngle) * 78f) to (e.homeY + sin(e.patrolAngle) * 78f)
            }
            val dx = tx - e.x
            val dy = ty - e.y
            val d = hypot(dx, dy)
            if (d > 6f) {
                val nx = e.x + (dx / d) * e.speed * dt
                val ny = e.y + (dy / d) * e.speed * dt
                if (world.isWalkable(nx, e.y, e.radius * 0.85f)) e.x = nx
                if (world.isWalkable(e.x, ny, e.radius * 0.85f)) e.y = ny
            }
            if (dist < player.radius + e.radius + 10f && e.attackCooldown <= 0f && player.hurtTimer <= 0f && player.dashTimer <= 0f) {
                player.hp = (player.hp - 12).coerceAtLeast(0)
                player.hurtTimer = 0.72f
                e.attackCooldown = 1.1f
                shakeTime = 0.18f
                audio.playHit()
                particles.burst(player.x, player.y, 14, Color.rgb(255, 82, 102), 190f)
                if (player.hp <= 0) hud.status = GameStatus.GAME_OVER
            }
        }

        // Boss AI
        if (hud.relicsCollected >= hud.totalRelics && boss.alive) {
            val dBoss = hypot(player.x - boss.x, player.y - boss.y)
            if (dBoss < 480f && !boss.active) {
                boss.active = true
                if (!boss.roarPlayed) {
                    boss.roarPlayed = true
                    audio.playBossRoar()
                }
                audio.updateZoneAmbient(hud.zoneName, true)
            }
            if (boss.active) {
                threatCount = 3
                if (boss.hitFlash > 0f) boss.hitFlash -= dt
                if (boss.attackCooldown > 0f) boss.attackCooldown -= dt
                val dx = player.x - boss.x
                val dy = player.y - boss.y
                val d = hypot(dx, dy).coerceAtLeast(1f)
                val nx = boss.x + (dx / d) * boss.speed * dt
                val ny = boss.y + (dy / d) * boss.speed * dt
                if (world.isWalkable(nx, boss.y, boss.radius * 0.7f)) boss.x = nx
                if (world.isWalkable(boss.x, ny, boss.radius * 0.7f)) boss.y = ny

                if (d < player.radius + boss.radius + 12f && boss.attackCooldown <= 0f && player.hurtTimer <= 0f && player.dashTimer <= 0f) {
                    player.hp = (player.hp - 18).coerceAtLeast(0)
                    player.hurtTimer = 0.75f
                    boss.attackCooldown = 1.25f
                    shakeTime = 0.22f
                    audio.playHit()
                    particles.burst(player.x, player.y, 18, Color.rgb(198, 92, 255), 210f)
                    if (player.hp <= 0) hud.status = GameStatus.GAME_OVER
                }
            }
        }
        hud.wantedLevel = threatCount.coerceIn(0, 3)

        // Victory check
        if (hud.relicsCollected >= hud.totalRelics && hud.bossDefeated &&
            hypot(player.x - world.shrineX, player.y - world.shrineY) < world.tileSize * 1.25f
        ) {
            hud.status = GameStatus.VICTORY
            hud.score += 1000
            audio.playVictory()
            particles.burst(world.shrineX, world.shrineY, 50, Color.rgb(72, 232, 214), 310f)
        }

        // Smooth GTA Camera Lerp with subtle velocity look-ahead
        val leadX = player.vx * 0.16f
        val leadY = player.vy * 0.16f
        val targetX = (player.x + leadX - screenW / 2f).coerceIn(0f, (world.worldWidth - screenW).coerceAtLeast(0f))
        val targetY = (player.y + leadY - screenH / 2f).coerceIn(0f, (world.worldHeight - screenH).coerceAtLeast(0f))
        val camSmooth = (9.5f * dt).coerceAtMost(1f)
        camX += (targetX - camX) * camSmooth
        camY += (targetY - camY) * camSmooth
    }

    private fun performAttack() {
        if (hud.status != GameStatus.PLAYING || player.attackCooldown > 0f) return
        player.attackTimer = 0.22f
        player.attackCooldown = 0.30f
        audio.playAttack()

        val hitX = player.x + player.facingX * 70f
        val hitY = player.y + player.facingY * 70f
        particles.burst(hitX, hitY, 12, Color.rgb(63, 214, 200), 180f)

        for (e in enemies) {
            if (!e.alive) continue
            if (hypot(e.x - hitX, e.y - hitY) < e.radius + 64f) {
                e.hp -= 25
                e.hitFlash = 0.16f
                val kx = e.x - player.x; val ky = e.y - player.y
                val kd = hypot(kx, ky).coerceAtLeast(1f)
                val nx = e.x + (kx / kd) * 44f; val ny = e.y + (ky / kd) * 44f
                if (world.isWalkable(nx, ny, e.radius * 0.8f)) { e.x = nx; e.y = ny }
                shakeTime = 0.11f
                audio.playHit()
                particles.burst(e.x, e.y, 14, Color.rgb(210, 120, 255), 185f)
                if (e.hp <= 0) {
                    e.alive = false
                    hud.score += 100
                    audio.playEnemyDefeat()
                    particles.burst(e.x, e.y, 26, Color.rgb(190, 90, 255), 240f)
                }
            }
        }

        if (boss.active && boss.alive && hypot(boss.x - hitX, boss.y - hitY) < boss.radius + 74f) {
            boss.hp -= 28
            boss.hitFlash = 0.16f
            shakeTime = 0.14f
            audio.playHit()
            particles.burst(boss.x, boss.y, 18, Color.rgb(112, 244, 232), 220f)
            if (boss.hp <= 0) {
                boss.alive = false; boss.active = false
                hud.bossDefeated = true; hud.score += 500
                audio.playQuestComplete()
                audio.updateZoneAmbient(hud.zoneName, false)
                particles.burst(boss.x, boss.y, 44, Color.rgb(245, 197, 66), 280f)
                hud.activeLoreTitle = "Penjaga Altar Tumbang!"
                hud.activeLoreText = "Altar Asal-Usul terbuka! Masuki cahaya kristal untuk menamatkan misi."
                hud.loreTimer = 6.0f
            }
        }
    }

    private fun performDash() {
        if (hud.status != GameStatus.PLAYING || player.dashCooldown > 0f || player.energy < 30f) return
        player.energy -= 30f
        player.dashTimer = 0.18f
        player.dashCooldown = 0.80f
        audio.playDash()
        particles.burst(player.x, player.y, 16, Color.rgb(245, 197, 66), 175f)
    }

    private fun drawFrame() {
        if (!holder.surface.isValid) return
        val canvas: Canvas = holder.lockCanvas() ?: return
        try {
            val sx = if (shakeTime > 0f) (Random.nextFloat() - 0.5f) * 14f else 0f
            val sy = if (shakeTime > 0f) (Random.nextFloat() - 0.5f) * 14f else 0f
            val cx = camX + sx
            val cy = camY + sy

            canvas.drawColor(Color.rgb(12, 34, 40))

            val ts = world.tileSize
            val startCol = (cx / ts).toInt().coerceAtLeast(0)
            val endCol = ((cx + screenW) / ts).toInt().coerceAtMost(world.cols - 1)
            val startRow = (cy / ts).toInt().coerceAtLeast(0)
            val endRow = ((cy + screenH) / ts).toInt().coerceAtMost(world.rows - 1)
            val waterFrame = if (((animTime * 2.4f).toInt() % 2) == 0) texWater1 else texWater2

            for (r in startRow..endRow) {
                for (c in startCol..endCol) {
                    val t = world.tiles[r][c]
                    val bmp = when (t) {
                        TileType.GRASS -> texGrass
                        TileType.SAND -> texSand
                        TileType.WATER -> waterFrame
                        TileType.STONE_PATH -> texStone
                        TileType.SAVANA -> texSavana
                        TileType.WOODEN_DOCK -> texDock
                        TileType.ASPHALT -> texAsphalt
                    }
                    val dx = c * ts - cx
                    val dy = r * ts - cy
                    canvas.drawBitmap(bmp, dx, dy, paint)
                    // Subtle GTA road dashed yellow center line on horizontal road
                    if (t == TileType.ASPHALT && r == 14 && c % 2 == 0) {
                        paint.color = Color.argb(185, 245, 206, 84)
                        canvas.drawRect(dx + 16f, dy + ts - 6f, dx + ts - 16f, dy + ts + 2f, paint)
                    }
                }
            }

            // Elder NPC
            val ex0 = elder.x - cx; val ey0 = elder.y - cy
            canvas.drawBitmap(texElder, ex0 - texElder.width / 2f, ey0 - texElder.height / 2f, paint)
            smallTextPaint.textSize = 20f; smallTextPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(elder.name, ex0, ey0 - 54f, smallTextPaint)
            smallTextPaint.textAlign = Paint.Align.LEFT

            // Relics
            for (r in relics) {
                if (r.collected) continue
                val bob = sin(r.bobPhase) * 7f
                canvas.drawBitmap(texRelic, r.x - cx - texRelic.width / 2f, r.y - cy - texRelic.height / 2f + bob, paint)
            }

            // Props
            for (p in world.props) {
                val px = p.x - cx; val py = p.y - cy
                if (px < -180f || px > screenW + 180f || py < -180f || py > screenH + 180f) continue
                val bmp = when (p.type) {
                    PropType.TREE -> texTree
                    PropType.ROCK -> texRock
                    PropType.SHRINE -> texShrine
                }
                if (p.type == PropType.SHRINE && hud.relicsCollected >= hud.totalRelics) {
                    paint.color = if (hud.bossDefeated) Color.argb(125, 72, 240, 224) else Color.argb(95, 198, 92, 255)
                    canvas.drawCircle(px, py, 84f + sin(animTime * 5f) * 14f, paint)
                }
                canvas.drawBitmap(bmp, px - bmp.width / 2f, py - bmp.height / 2f, paint)
            }

            // Enemies
            for (e in enemies) {
                if (!e.alive) continue
                val ex = e.x - cx; val ey = e.y - cy
                if (e.hitFlash > 0f) {
                    paint.color = Color.argb(185, 255, 255, 255)
                    canvas.drawCircle(ex, ey, e.radius + 9f, paint)
                }
                canvas.drawBitmap(texEnemy, ex - texEnemy.width / 2f, ey - texEnemy.height / 2f, paint)
                val bw = 58f; val ratio = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
                paint.color = Color.argb(190, 18, 18, 22)
                canvas.drawRect(ex - bw / 2f, ey - 52f, ex + bw / 2f, ey - 44f, paint)
                paint.color = Color.rgb(232, 91, 91)
                canvas.drawRect(ex - bw / 2f, ey - 52f, ex - bw / 2f + bw * ratio, ey - 44f, paint)
            }

            // Mini-Boss
            if (boss.alive && (boss.active || hud.relicsCollected >= hud.totalRelics)) {
                val bx = boss.x - cx; val by = boss.y - cy
                val hover = sin(animTime * 3.0f) * 6f
                if (boss.hitFlash > 0f) {
                    paint.color = Color.argb(195, 255, 255, 255)
                    canvas.drawCircle(bx, by, boss.radius + 14f, paint)
                }
                canvas.drawBitmap(texBoss, bx - texBoss.width / 2f, by - texBoss.height / 2f + hover, paint)
            }

            // Attack Arc
            if (player.attackTimer > 0f) {
                val ax = player.x + player.facingX * 62f - cx
                val ay = player.y + player.facingY * 62f - cy
                paint.color = Color.argb(175, 112, 244, 232)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 10f
                canvas.drawCircle(ax, ay, 54f, paint); paint.style = Paint.Style.FILL
            }

            // Hero with smooth bobbing & velocity tilt (120 FPS animation!)
            val plx = player.x - cx
            val ply = player.y - cy
            val moveBob = sin(player.walkPhase * 2f) * (hypot(player.vx, player.vy) / player.speed * 4.5f).coerceAtMost(5.5f)
            if (player.dashTimer > 0f) {
                paint.alpha = 90
                canvas.drawBitmap(texPlayer, plx - player.vx * 0.03f - texPlayer.width / 2f, ply - player.vy * 0.03f - texPlayer.height / 2f, paint)
            }
            paint.alpha = if (player.hurtTimer > 0f && ((player.hurtTimer * 16).toInt() % 2 == 0)) 145 else 255
            canvas.save()
            canvas.translate(plx, ply + moveBob)
            canvas.rotate(player.tiltAngle)
            canvas.drawBitmap(texPlayer, -texPlayer.width / 2f, -texPlayer.height / 2f, paint)
            canvas.restore()
            paint.alpha = 255

            particles.draw(canvas, cx, cy, screenW, screenH)

            // Dynamic Day -> Dusk -> Night cycle
            val cycle = sin(animTime / 14.3f) * 0.5f + 0.5f
            if (cycle > 0.55f) {
                val nightAlpha = ((cycle - 0.55f) / 0.45f * 68f).toInt().coerceIn(0, 68)
                canvas.drawColor(Color.argb(nightAlpha, 12, 22, 48))
            }

            vignettePaint?.let { canvas.drawRect(0f, 0f, screenW, screenH, it) }

            drawGtaHud(canvas)
            drawGtaRadar(canvas)

            if (boss.active && boss.alive) drawBossBar(canvas)

            if (hud.showNpcDialog) {
                drawNpcDialog(canvas)
            } else if (hud.showLoreBook) {
                drawLoreBookOverlay(canvas)
            } else if (hud.status == GameStatus.PLAYING) {
                joystick.draw(canvas)
                canvas.drawBitmap(uiAttack, attackBtn.left, attackBtn.top, null)
                canvas.drawBitmap(uiDash, dashBtn.left, dashBtn.top, null)
            } else if (hud.status == GameStatus.PAUSED) {
                drawPauseOverlay(canvas)
            } else {
                drawEndOverlay(canvas)
            }

        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    private fun drawGtaRadar(canvas: Canvas) {
        val radius = 78f
        val rcx = screenW - radius - 26f
        val rcy = muteBtn.bottom + radius + 16f

        paint.color = Color.argb(215, 8, 20, 26)
        canvas.drawCircle(rcx, rcy, radius + 6f, paint)

        canvas.save()
        radarPath.reset()
        radarPath.addCircle(rcx, rcy, radius, Path.Direction.CW)
        canvas.clipPath(radarPath)

        val scale = 0.085f
        val ts = world.tileSize * scale
        for (r in 0 until world.rows) {
            for (c in 0 until world.cols) {
                val sx = rcx + (c * world.tileSize - player.x) * scale
                val sy = rcy + (r * world.tileSize - player.y) * scale
                if (sx < rcx - radius - ts || sx > rcx + radius + ts || sy < rcy - radius - ts || sy > rcy + radius + ts) continue
                paint.color = when (world.tiles[r][c]) {
                    TileType.WATER -> Color.rgb(20, 88, 122)
                    TileType.SAND -> Color.rgb(206, 178, 118)
                    TileType.STONE_PATH -> Color.rgb(122, 120, 112)
                    TileType.SAVANA -> Color.rgb(126, 134, 62)
                    TileType.WOODEN_DOCK -> Color.rgb(128, 94, 66)
                    TileType.ASPHALT -> Color.rgb(74, 76, 80)
                    TileType.GRASS -> Color.rgb(38, 102, 54)
                }
                canvas.drawRect(sx, sy, sx + ts + 1f, sy + ts + 1f, paint)
            }
        }

        // GPS Line to nearest objective (GTA yellow/teal route!)
        val nextRelic = relics.filter { !it.collected }.minByOrNull { hypot(it.x - player.x, it.y - player.y) }
        val tx = nextRelic?.x ?: world.shrineX
        val ty = nextRelic?.y ?: world.shrineY
        val gx = rcx + (tx - player.x) * scale
        val gy = rcy + (ty - player.y) * scale
        paint.color = if (nextRelic != null) Color.argb(230, 255, 214, 68) else Color.argb(235, 72, 240, 226)
        paint.strokeWidth = 3.5f
        canvas.drawLine(rcx, rcy, gx, gy, paint)

        // Relics & Enemies dots
        for (r in relics) {
            if (r.collected) continue
            paint.color = Color.rgb(255, 220, 72)
            canvas.drawCircle(rcx + (r.x - player.x) * scale, rcy + (r.y - player.y) * scale, 4.2f, paint)
        }
        paint.color = Color.rgb(240, 76, 92)
        for (e in enemies) {
            if (!e.alive) continue
            canvas.drawCircle(rcx + (e.x - player.x) * scale, rcy + (e.y - player.y) * scale, 3.2f, paint)
        }
        // Center Player Arrow
        paint.color = Color.WHITE
        canvas.drawCircle(rcx, rcy, 5f, paint)
        canvas.restore()

        // Sleek radar outer ring
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 4f
        paint.color = Color.argb(220, 72, 228, 214)
        canvas.drawCircle(rcx, rcy, radius, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawGtaHud(canvas: Canvas) {
        paint.color = Color.argb(195, 8, 22, 28)
        canvas.drawRoundRect(24f, 24f, 430f, 162f, 16f, 16f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.color = Color.argb(165, 245, 197, 66)
        canvas.drawRoundRect(24f, 24f, 430f, 162f, 16f, 16f, paint); paint.style = Paint.Style.FILL

        val hpRatio = (player.hp.toFloat() / player.maxHp).coerceIn(0f, 1f)
        paint.color = Color.rgb(42, 24, 28)
        canvas.drawRoundRect(40f, 40f, 296f, 66f, 7f, 7f, paint)
        paint.color = Color.rgb(72, 214, 122)
        canvas.drawRoundRect(40f, 40f, 40f + 256f * hpRatio, 66f, 7f, 7f, paint)
        smallTextPaint.textSize = 19f
        canvas.drawText("HP ${player.hp}/${player.maxHp}  •  ${hud.currentFps} FPS", 48f, 59f, smallTextPaint)

        val enRatio = (player.energy / player.maxEnergy).coerceIn(0f, 1f)
        paint.color = Color.rgb(20, 44, 52)
        canvas.drawRoundRect(40f, 74f, 296f, 92f, 6f, 6f, paint)
        paint.color = Color.rgb(63, 214, 232)
        canvas.drawRoundRect(40f, 74f, 40f + 256f * enRatio, 92f, 6f, 6f, paint)

        // Wanted / Alert Stars (GTA Style!)
        val starStart = 312f
        for (i in 0 until 3) {
            paint.color = if (i < hud.wantedLevel) Color.rgb(255, 214, 62) else Color.argb(90, 150, 160, 165)
            canvas.drawCircle(starStart + i * 32f, 66f, 11f, paint)
        }

        smallTextPaint.textSize = 22f
        canvas.drawText("Batu: ${hud.relicsCollected}/${hud.totalRelics}  •  Skor: ${hud.score}", 40f, 124f, smallTextPaint)
        smallTextPaint.textSize = 19f
        canvas.drawText(hud.zoneName, 40f, 150f, smallTextPaint)

        // Radio Station Switcher Pill
        paint.color = Color.argb(195, 10, 26, 34)
        canvas.drawRoundRect(radioBtn, 12f, 12f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.color = Color.rgb(72, 228, 214)
        canvas.drawRoundRect(radioBtn, 12f, 12f, paint); paint.style = Paint.Style.FILL
        smallTextPaint.textSize = 19f
        canvas.drawText("RADIO: ${hud.radioLabel}", radioBtn.left + 14f, radioBtn.centerY() + 6f, smallTextPaint)

        // Top-right buttons
        canvas.drawBitmap(if (audio.isMuted) uiSoundOff else uiSoundOn, muteBtn.left, muteBtn.top, null)
        paint.color = Color.argb(190, 14, 38, 44)
        canvas.drawRoundRect(pauseBtn, 12f, 12f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.color = Color.rgb(245, 197, 66)
        canvas.drawRoundRect(pauseBtn, 12f, 12f, paint); paint.style = Paint.Style.FILL
        smallTextPaint.textAlign = Paint.Align.CENTER; smallTextPaint.textSize = 22f
        canvas.drawText("||", pauseBtn.centerX(), pauseBtn.centerY() + 8f, smallTextPaint)

        paint.color = Color.argb(190, 14, 38, 44)
        canvas.drawRoundRect(loreBtn, 12f, 12f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.color = Color.rgb(72, 228, 214)
        canvas.drawRoundRect(loreBtn, 12f, 12f, paint); paint.style = Paint.Style.FILL
        smallTextPaint.textSize = 19f
        canvas.drawText("LORE", loreBtn.centerX(), loreBtn.centerY() + 7f, smallTextPaint)
        smallTextPaint.textAlign = Paint.Align.LEFT

        if (hud.loreTimer > 0f && hud.activeLoreTitle.isNotEmpty() && !hud.showLoreBook && !hud.showNpcDialog) {
            val box = RectF(28f, 240f, screenW - 220f, 344f)
            paint.color = Color.argb(225, 12, 34, 40)
            canvas.drawRoundRect(box, 14f, 14f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.5f; paint.color = Color.rgb(245, 197, 66)
            canvas.drawRoundRect(box, 14f, 14f, paint); paint.style = Paint.Style.FILL
            textPaint.textSize = 24f; textPaint.color = Color.rgb(245, 197, 66)
            canvas.drawText(hud.activeLoreTitle, box.left + 20f, box.top + 38f, textPaint)
            textPaint.color = Color.WHITE; smallTextPaint.textSize = 19f
            canvas.drawText(hud.activeLoreText, box.left + 20f, box.top + 74f, smallTextPaint)
        }
    }

    private fun drawBossBar(canvas: Canvas) {
        val barW = (screenW - 140f).coerceAtMost(560f)
        val left = (screenW - barW) / 2f
        val top = 264f
        paint.color = Color.argb(215, 16, 12, 26)
        canvas.drawRoundRect(left - 8f, top - 28f, left + barW + 8f, top + 28f, 12f, 12f, paint)
        val ratio = (boss.hp.toFloat() / boss.maxHp).coerceIn(0f, 1f)
        paint.color = Color.rgb(174, 72, 238)
        canvas.drawRoundRect(left, top, left + barW * ratio, top + 20f, 8f, 8f, paint)
        smallTextPaint.textSize = 20f; smallTextPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("PENJAGA ALTAR  (${boss.hp}/${boss.maxHp})", screenW / 2f, top - 6f, smallTextPaint)
        smallTextPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawNpcDialog(canvas: Canvas) {
        val box = RectF(28f, screenH - 360f, screenW - 28f, screenH - 160f)
        paint.color = Color.argb(235, 10, 28, 34)
        canvas.drawRoundRect(box, 20f, 20f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3.5f; paint.color = Color.rgb(245, 197, 66)
        canvas.drawRoundRect(box, 20f, 20f, paint); paint.style = Paint.Style.FILL
        textPaint.textSize = 26f; textPaint.color = Color.rgb(245, 197, 66)
        canvas.drawText("Tetua Pesisir", box.left + 32f, box.top + 44f, textPaint)
        textPaint.color = Color.WHITE; smallTextPaint.textSize = 22f
        val msg = elderMessages.getOrElse(hud.npcMessageIndex) { elderMessages.last() }
        msg.chunked(46).forEachIndexed { idx, line -> canvas.drawText(line.trim(), box.left + 32f, box.top + 84f + idx * 30f, smallTextPaint) }
        paint.color = Color.rgb(217, 168, 44)
        canvas.drawRoundRect(npcDialogCloseBtn, 14f, 14f, paint)
        textPaint.textAlign = Paint.Align.CENTER; textPaint.textSize = 24f; textPaint.color = Color.rgb(16, 32, 34)
        canvas.drawText(if (hud.npcMessageIndex < elderMessages.lastIndex) "LANJUT" else "MENGERTI", npcDialogCloseBtn.centerX(), npcDialogCloseBtn.centerY() + 8f, textPaint)
        textPaint.color = Color.WHITE; textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawLoreBookOverlay(canvas: Canvas) {
        canvas.drawColor(Color.argb(205, 6, 18, 22))
        textPaint.textAlign = Paint.Align.CENTER; textPaint.textSize = 40f; textPaint.color = Color.rgb(245, 197, 66)
        canvas.drawText("BUKU LORE ASAL-USUL", screenW / 2f, 210f, textPaint)
        textPaint.color = Color.WHITE; textPaint.textAlign = Paint.Align.LEFT
        LoreData.RELIC_LORE.forEachIndexed { idx, lore ->
            val unlocked = idx < hud.relicsCollected
            val top = 260f + idx * 170f
            val card = RectF(44f, top, screenW - 44f, top + 146f)
            paint.color = Color.argb(220, 14, 38, 44)
            canvas.drawRoundRect(card, 16f, 16f, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f
            paint.color = if (unlocked) Color.rgb(245, 197, 66) else Color.rgb(72, 92, 96)
            canvas.drawRoundRect(card, 16f, 16f, paint); paint.style = Paint.Style.FILL
            textPaint.textSize = 26f
            textPaint.color = if (unlocked) Color.rgb(245, 197, 66) else Color.rgb(140, 160, 162)
            canvas.drawText(if (unlocked) lore.title else "??? (Belum Ditemukan)", card.left + 26f, card.top + 46f, textPaint)
            smallTextPaint.textSize = 21f
            (if (unlocked) lore.text else "Jelajahi Tanah Laut untuk menemukan Batu Asal-Usul ini.")
                .chunked(46).forEachIndexed { li, line -> canvas.drawText(line.trim(), card.left + 26f, card.top + 86f + li * 28f, smallTextPaint) }
        }
        textPaint.color = Color.WHITE; textPaint.textAlign = Paint.Align.CENTER; textPaint.textSize = 24f
        canvas.drawText("Ketuk di mana saja untuk menutup", screenW / 2f, screenH - 80f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawPauseOverlay(canvas: Canvas) {
        canvas.drawColor(Color.argb(185, 6, 18, 22))
        textPaint.textAlign = Paint.Align.CENTER; textPaint.textSize = 52f; textPaint.color = Color.rgb(245, 197, 66)
        canvas.drawText("DIJEDA", screenW / 2f, screenH / 2f - 110f, textPaint)
        paint.color = Color.rgb(217, 168, 44); canvas.drawRoundRect(resumeBtn, 16f, 16f, paint)
        textPaint.textSize = 28f; textPaint.color = Color.rgb(16, 32, 34)
        canvas.drawText("LANJUTKAN", resumeBtn.centerX(), resumeBtn.centerY() + 10f, textPaint)
        paint.color = Color.rgb(34, 68, 74); canvas.drawRoundRect(menuBtn, 16f, 16f, paint)
        textPaint.color = Color.WHITE; canvas.drawText("MENU UTAMA", menuBtn.centerX(), menuBtn.centerY() + 10f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawEndOverlay(canvas: Canvas) {
        canvas.drawColor(Color.argb(180, 5, 16, 18))
        textPaint.textAlign = Paint.Align.CENTER; textPaint.textSize = 52f
        textPaint.color = if (hud.status == GameStatus.VICTORY) Color.rgb(245, 197, 66) else Color.rgb(232, 91, 91)
        canvas.drawText(if (hud.status == GameStatus.VICTORY) "ASAL-USUL TERBONGKAR!" else "PERJALANAN TERHENTI", screenW / 2f, screenH / 2f - 60f, textPaint)
        textPaint.textSize = 30f; textPaint.color = Color.WHITE
        canvas.drawText("Skor Akhir: ${hud.score}  •  Batu: ${hud.relicsCollected}/${hud.totalRelics}", screenW / 2f, screenH / 2f + 10f, textPaint)
        paint.color = Color.rgb(217, 168, 44); canvas.drawRoundRect(restartBtn, 16f, 16f, paint)
        textPaint.textSize = 30f; textPaint.color = Color.rgb(16, 32, 34)
        canvas.drawText("MAIN LAGI", restartBtn.centerX(), restartBtn.centerY() + 10f, textPaint)
        textPaint.color = Color.WHITE; textPaint.textAlign = Paint.Align.LEFT
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionIndex = event.actionIndex
        val pointerId = event.getPointerId(actionIndex)
        val x = event.getX(actionIndex); val y = event.getY(actionIndex)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (hud.showNpcDialog) {
                    if (npcDialogCloseBtn.contains(x, y)) {
                        audio.playButton()
                        if (hud.npcMessageIndex < elderMessages.lastIndex) hud.npcMessageIndex++ else hud.showNpcDialog = false
                    }
                    return true
                }
                if (hud.showLoreBook) { hud.showLoreBook = false; audio.playButton(); return true }
                if (hud.status == GameStatus.PAUSED) {
                    if (resumeBtn.contains(x, y)) { hud.status = GameStatus.PLAYING; audio.playButton() }
                    else if (menuBtn.contains(x, y)) { audio.playButton(); (context as? Activity)?.finish() }
                    return true
                }
                if (radioBtn.contains(x, y)) { hud.radioLabel = audio.cycleRadio(); return true }
                if (muteBtn.contains(x, y)) { audio.toggleMute(); return true }
                if (pauseBtn.contains(x, y) && hud.status == GameStatus.PLAYING) { hud.status = GameStatus.PAUSED; audio.playButton(); return true }
                if (loreBtn.contains(x, y) && hud.status == GameStatus.PLAYING) { hud.showLoreBook = true; audio.playLoreOpen(); return true }
                if (hud.status != GameStatus.PLAYING) { if (restartBtn.contains(x, y)) { audio.playButton(); resetWorld() }; return true }
                if (attackBtn.contains(x, y)) { performAttack(); return true }
                if (dashBtn.contains(x, y)) { performDash(); return true }
                joystick.handleDown(pointerId, x, y)
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) joystick.handleMove(event.getPointerId(i), event.getX(i), event.getY(i))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> joystick.handleUp(pointerId)
        }
        return true
    }
}
