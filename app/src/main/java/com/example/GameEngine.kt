package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GameEngine(
    private val level: Level,
    private val onStateChanged: () -> Unit,
    private val onGameOver: (Boolean, Int) -> Unit,
    private val context: android.content.Context? = null
) {
    var isPaused by mutableStateOf(false)
    var autoRestartOnMiss by mutableStateOf(false)
    var autoPauseOnFocusLoss by mutableStateOf(true)

    var blocks by mutableStateOf<List<Block>>(emptyList())
    var enemies by mutableStateOf<List<Enemy>>(emptyList())
    var cats by mutableStateOf<List<CatProjectile>>(emptyList())
    var currentCatIndex by mutableStateOf(0)
    var particles by mutableStateOf<List<Particle>>(emptyList())
    var score by mutableStateOf(0)
    
    // Sling status
    val slingX = 150f
    val slingY = 430f
    val maxDragDist = 100f
    var dragX by mutableStateOf(150f)
    var dragY by mutableStateOf(430f)
    var isDragging by mutableStateOf(false)
    
    // Physics & Game state
    val gravity: Float get() = level.climate.gravity
    val groundY = 510f // ground visual boundary
    var isSimulating by mutableStateOf(false)
    var showLightningEffect by mutableStateOf(false)
    var lightningX by mutableStateOf(0f)
    val levelId: Int get() = level.id
    var ambientFlashAlpha by mutableStateOf(0f)

    private val engineScope = CoroutineScope(Dispatchers.Main)
    private var gameLoopJob: Job? = null

    init {
        context?.let { ctx ->
            val prefs = ctx.getSharedPreferences("cat_game_prefs", android.content.Context.MODE_PRIVATE)
            autoRestartOnMiss = prefs.getBoolean("auto_restart_on_miss", false)
            autoPauseOnFocusLoss = prefs.getBoolean("auto_pause_on_focus_loss", true)
        }
        resetLevel()
    }

    fun toggleAutoRestartOnMiss(ctx: android.content.Context) {
        autoRestartOnMiss = !autoRestartOnMiss
        val prefs = ctx.getSharedPreferences("cat_game_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putBoolean("auto_restart_on_miss", autoRestartOnMiss).apply()
        onStateChanged()
    }

    fun toggleAutoPauseOnFocusLoss(ctx: android.content.Context) {
        autoPauseOnFocusLoss = !autoPauseOnFocusLoss
        val prefs = ctx.getSharedPreferences("cat_game_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().putBoolean("auto_pause_on_focus_loss", autoPauseOnFocusLoss).apply()
        onStateChanged()
    }

    fun resetLevel() {
        // Deep copy level assets to prevent modifying original template
        blocks = level.blocks.map { it.copy() }
        enemies = level.enemies.map { it.copy() }
        
        // Generate projectiles
        cats = level.cats.mapIndexed { idx, elem ->
            CatProjectile(
                id = "cat_$idx",
                x = slingX,
                y = slingY,
                element = elem
            )
        }
        currentCatIndex = 0
        particles = emptyList()
        score = 0
        isSimulating = false
        isDragging = false
        dragX = slingX
        dragY = slingY
        showLightningEffect = false
        stopGameLoop()
        startGameLoop()
    }

    fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    private fun startGameLoop() {
        gameLoopJob = engineScope.launch {
            var lastFrameTimeNanos = 0L
            while (true) {
                withFrameNanos { frameTimeNanos ->
                    val dt = if (lastFrameTimeNanos == 0L) {
                        0.0166f
                    } else {
                        (frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f
                    }
                    lastFrameTimeNanos = frameTimeNanos
                    
                    // Cap dt to prevent massive jumps when app is paused/lagging or on resume
                    val cappedDt = dt.coerceIn(0.001f, 0.033f)
                    
                    if (!isPaused) {
                        updatePhysics(cappedDt)
                    } else {
                        lastFrameTimeNanos = 0L
                    }
                }
            }
        }
    }

    // Handle user touch for sling drag
    fun handleDragStart(x: Float, y: Float) {
        if (isPaused) return
        if (isSimulating) return
        val activeCat = getActiveCat() ?: return
        if (activeCat.isLaunched) return
        
        val dx = x - slingX
        val dy = y - slingY
        val dist = sqrt(dx * dx + dy * dy)
        
        if (dist < 80f) { // Touch close enough to catapult
            isDragging = true
            updateDragPosition(x, y)
        }
    }

    fun handleDragMove(x: Float, y: Float) {
        if (!isDragging) return
        updateDragPosition(x, y)
    }

    fun handleDragRelease() {
        if (!isDragging) return
        isDragging = false
        
        val activeCat = getActiveCat() ?: return
        
        // Calculate launching velocity based on drag displacement
        val dx = slingX - dragX
        val dy = slingY - dragY
        val dist = sqrt(dx * dx + dy * dy)
        
        if (dist > 15f) {
            // Launch the cat!
            val speedMultiplier = 6.8f
            activeCat.vx = dx * speedMultiplier
            activeCat.vy = dy * speedMultiplier
            activeCat.isLaunched = true
            isSimulating = true
            
            SoundEffects.playSlingTwang()
            SoundEffects.playMeow()
            
            // Create puff particles at launch
            createPuffParticles(slingX, slingY, activeCat.color)
        } else {
            // Cancel drag
            dragX = slingX
            dragY = slingY
        }
    }

    private fun updateDragPosition(touchX: Float, touchY: Float) {
        val dx = touchX - slingX
        val dy = touchY - slingY
        val dist = sqrt(dx * dx + dy * dy)
        
        if (dist <= maxDragDist) {
            dragX = touchX
            dragY = touchY
        } else {
            // Constrain drag to circle of maxDragDist radius
            val angle = atan2(dy, dx)
            dragX = slingX + cos(angle) * maxDragDist
            dragY = slingY + sin(angle) * maxDragDist
        }
    }

    // Precalculate trajectory dots for the active projectile
    fun getTrajectoryPoints(): List<Pair<Float, Float>> {
        val activeCat = getActiveCat() ?: return emptyList()
        if (activeCat.isLaunched) return emptyList()
        if (!isDragging) return emptyList()
        
        val dx = slingX - dragX
        val dy = slingY - dragY
        
        val speedMultiplier = 6.8f
        var vx = dx * speedMultiplier
        var vy = dy * speedMultiplier
        
        var curX = slingX
        var curY = slingY
        
        val points = mutableListOf<Pair<Float, Float>>()
        val dt = 0.045f // step interval for dots
        
        for (i in 0..22) {
            // Physics math step
            vy += gravity * dt
            vx += level.climate.windForce * dt
            curX += vx * dt
            curY += vy * dt
            
            // Limit trajectory to screen boundaries or ground
            if (curY >= groundY) {
                points.add(Pair(curX, groundY))
                break
            }
            points.add(Pair(curX, curY))
        }
        return points
    }

    fun getActiveCat(): CatProjectile? {
        return cats.getOrNull(currentCatIndex)
    }

    // Trigger Mid-air Special Element spell!
    fun triggerActiveSpell() {
        if (isPaused) return
        val activeCat = getActiveCat() ?: return
        if (!activeCat.isLaunched || activeCat.isSpent || activeCat.isActivated) return
        
        activeCat.isActivated = true
        
        when (activeCat.element) {
            ElementType.FIRE -> {
                // Detonate instantly in mid-air!
                triggerExplosion(activeCat.x, activeCat.y, radius = 160f, damage = 180f)
                activeCat.isSpent = true
                activeCat.hasHitSomething = true
                activeCat.vx = 0f
                activeCat.vy = 0f
            }
            ElementType.ICE -> {
                // Split into 3 smaller cats!
                SoundEffects.playIceShatter()
                
                val currentVx = activeCat.vx
                val currentVy = activeCat.vy
                
                // Main continues, create 2 secondary sub-projectiles
                val upCat = activeCat.copy(
                    id = activeCat.id + "_up",
                    vx = currentVx * 1.05f,
                    vy = currentVy - 120f,
                    isActivated = true,
                    hasHitSomething = activeCat.hasHitSomething
                )
                val downCat = activeCat.copy(
                    id = activeCat.id + "_down",
                    vx = currentVx * 1.05f,
                    vy = currentVy + 120f,
                    isActivated = true,
                    hasHitSomething = activeCat.hasHitSomething
                )
                
                // Add these split cats to our active projectile tracking list!
                val updatedCats = cats.toMutableList()
                updatedCats.add(upCat)
                updatedCats.add(downCat)
                cats = updatedCats
                
                // Little puff particles for split
                createPuffParticles(activeCat.x, activeCat.y, Color(0xFFC4E5FC))
            }
            ElementType.STORM -> {
                activeCat.hasHitSomething = true
                // Neon lightning strikes down from heavens at cat's x-coordinate
                SoundEffects.playLightning()
                lightningX = activeCat.x
                showLightningEffect = true
                
                engineScope.launch {
                    delay(200)
                    showLightningEffect = false
                }
                
                // Columns lighting strike damage to all blocks/enemies directly below lightningX
                blocks.forEach { b ->
                    if (!b.isDestroyed && Math.abs(b.x - lightningX) < b.width / 2f + 40f) {
                        b.health -= 120f // Heavy shockwave damage
                        score += 20
                        createShatterParticles(b.x, b.y, b.color, count = 6)
                    }
                }
                enemies.forEach { e ->
                    if (!e.isDead && Math.abs(e.x - lightningX) < e.radius + 40f) {
                        e.health -= 100f
                        createShatterParticles(e.x, e.y, Color.Green, count = 8)
                    }
                }
                
                // Storm Cat shoots forward with a blazing velocity burst ("Lightning Thrust")!
                activeCat.vx = activeCat.vx * 2.2f
                activeCat.vy = activeCat.vy * 0.1f // level off horizontally
                
                // Generate massive electric spark trail
                createPuffParticles(activeCat.x, activeCat.y, Color.Yellow)
            }
            ElementType.STONE -> {
                // Stone Cat is passive, has no active mid-air spell
                activeCat.isActivated = false // keep as false
            }
        }
        onStateChanged()
    }

    fun didTurnMiss(): Boolean {
        val baseId = "cat_$currentCatIndex"
        val turnCats = cats.filter { it.id.startsWith(baseId) && it.isLaunched }
        if (turnCats.isEmpty()) return false
        return turnCats.all { it.isSpent } && turnCats.all { !it.hasHitSomething }
    }

    private fun updatePhysics(dt: Float) {
        // 1. Spawn dynamic weather climate particles
        val currentParticles = particles.toMutableList()
        val random = java.util.Random()
        
        // Decay ambient flash alpha for storms
        if (level.id == 3) {
            if (ambientFlashAlpha > 0f) {
                ambientFlashAlpha = (ambientFlashAlpha - 3f * dt).coerceAtLeast(0f)
            }
            // Occasional storm sky flashes
            if (random.nextFloat() < 0.005f) { // ~once every 4 seconds on average
                ambientFlashAlpha = 0.55f
            }
        }

        // Limit weather particles to maintain fluid 60fps performance
        val weatherCount = currentParticles.count { it.decay < 0.3f } 
        if (weatherCount < 85) {
            when (level.id) {
                1 -> {
                    // Level 1: Temperate climate (pollen & gentle floating forest leaves)
                    if (random.nextFloat() < 0.08f) {
                        currentParticles.add(
                            Particle(
                                x = random.nextFloat() * 950f,
                                y = -10f,
                                vx = 20f + random.nextFloat() * 30f, 
                                vy = 25f + random.nextFloat() * 25f,  
                                color = if (random.nextBoolean()) Color(0xFF81C784).copy(alpha = 0.65f) else Color(0xFFFFD54F).copy(alpha = 0.55f), 
                                size = 5f + random.nextFloat() * 6f,
                                decay = 0.04f + random.nextFloat() * 0.04f, 
                                shape = ParticleShape.CIRCLE
                            )
                        )
                    }
                }
                2 -> {
                    // Level 2: Frost/Snow climate (falling snow flurries and ice stars)
                    if (random.nextFloat() < 0.35f) {
                        val spawnFromTop = random.nextBoolean()
                        val sx = if (spawnFromTop) random.nextFloat() * 950f else -10f
                        val sy = if (spawnFromTop) -10f else random.nextFloat() * 400f
                        currentParticles.add(
                            Particle(
                                x = sx,
                                y = sy,
                                vx = 35f + random.nextFloat() * 55f, 
                                vy = 65f + random.nextFloat() * 75f, 
                                color = if (random.nextBoolean()) Color.White.copy(alpha = 0.85f) else Color(0xFFE0F7FA).copy(alpha = 0.75f),
                                size = 3f + random.nextFloat() * 5f,
                                decay = 0.06f + random.nextFloat() * 0.06f, 
                                shape = if (random.nextFloat() < 0.25f) ParticleShape.STAR else ParticleShape.CIRCLE
                            )
                        )
                    }
                }
                3 -> {
                    // Level 3: Stormy climate (fast rain streaks slanted by wind)
                    val rainBursters = random.nextInt(3) + 1
                    for (i in 0 until rainBursters) {
                        currentParticles.add(
                            Particle(
                                x = random.nextFloat() * 1100f - 150f, 
                                y = -20f,
                                vx = -80f - random.nextFloat() * 40f, 
                                vy = 480f + random.nextFloat() * 140f, 
                                color = Color(0xFF90A4AE).copy(alpha = 0.5f), 
                                size = 2f + random.nextFloat() * 2f,
                                decay = 0.55f + random.nextFloat() * 0.25f, 
                                shape = ParticleShape.BLOCK
                            )
                        )
                    }
                }
            }
        }

        // Apply physics to all particles
        val iterator = currentParticles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.alpha -= p.decay * dt
            if (p.alpha <= 0f) {
                iterator.remove()
            }
        }
        particles = currentParticles

        // If not simulating, nothing else to update physics-wise
        if (!isSimulating) return

        var activeLaunchedCatsStillFlying = false

        // 2. Update Cat Projectiles
        cats.forEach { cat ->
            if (cat.isLaunched && !cat.isSpent) {
                activeLaunchedCatsStillFlying = true
                
                // Apply gravity
                cat.vy += gravity * dt
                // Apply climate wind force
                cat.vx += level.climate.windForce * dt
                // Apply air resistance
                cat.vx *= (1f - 0.25f * dt)
                cat.vy *= (1f - 0.25f * dt)
                
                // Update position
                cat.x += cat.vx * dt
                cat.y += cat.vy * dt
                
                // Magic trail trail
                if (System.currentTimeMillis() % 3 == 0L) {
                    val newTrail = cat.trail.toMutableList()
                    newTrail.add(Pair(cat.x, cat.y))
                    if (newTrail.size > 12) newTrail.removeAt(0)
                    cat.trail = newTrail
                }
                
                // Ground collision
                if (cat.y >= groundY - cat.radius) {
                    cat.y = groundY - cat.radius
                    
                    if (cat.element == ElementType.FIRE && !cat.isActivated) {
                        cat.isActivated = true
                        triggerExplosion(cat.x, cat.y, radius = 175f, damage = 150f)
                        cat.isSpent = true
                        cat.vx = 0f
                        cat.vy = 0f
                    } else {
                        cat.vy = -cat.vy * 0.25f // Bounce dampening
                        val groundFrictionFactor = 1f - (1f - 0.85f) * level.climate.frictionMultiplier
                        cat.vx *= groundFrictionFactor
                        
                        if (Math.abs(cat.vx) < 15f && Math.abs(cat.vy) < 15f) {
                            cat.isSpent = true
                        }
                    }
                }
                
                // Left/Right boundaries check
                if (cat.x < 0f || cat.x > 900f) {
                    cat.isSpent = true
                }
                
                // Collide with Blocks
                blocks.forEach { block ->
                    if (!block.isDestroyed) {
                        checkCatBlockCollision(cat, block)
                    }
                }
                
                // Collide with Enemies
                enemies.forEach { enemy ->
                    if (!enemy.isDead) {
                        checkCatEnemyCollision(cat, enemy)
                    }
                }
            }
        }

        // 3. Update Blocks Physics (Gravity & Collapsing)
        var blocksMoving = false
        blocks.forEach { b ->
            if (!b.isDestroyed && !b.isStatic) {
                // Apply gravity
                b.vy += gravity * dt
                
                // Update position
                b.x += b.vx * dt
                b.y += b.vy * dt
                
                // Dampen velocities
                b.vx *= (1f - 0.6f * dt)
                b.vy *= (1f - 0.1f * dt)
                
                if (Math.abs(b.vx) > 5f || Math.abs(b.vy) > 5f) {
                    blocksMoving = true
                }
                
                // Ground collision
                if (b.y >= groundY - b.height / 2f) {
                    val impactSpeed = b.vy
                    b.y = groundY - b.height / 2f
                    b.vy = -b.vy * 0.12f // solid stone damping
                    val groundFrictionFactor = 1f - (1f - 0.70f) * level.climate.frictionMultiplier
                    b.vx *= groundFrictionFactor
                    
                    if (impactSpeed > 150f) {
                        val fallDamage = impactSpeed * 0.12f
                        b.health -= fallDamage
                        score += 5
                        SoundEffects.playBlockHit()
                        createShatterParticles(b.x, b.y, b.color, count = 4)
                    }
                }
            }
        }

        // 4. Resolve Block-to-Block Collisions
        for (i in blocks.indices) {
            for (j in i + 1 until blocks.size) {
                val b1 = blocks[i]
                val b2 = blocks[j]
                if (!b1.isDestroyed && !b2.isDestroyed) {
                    resolveBlockCollision(b1, b2)
                }
            }
        }

        // 5. Update Goblins (Enemies) collapsing
        enemies.forEach { e ->
            if (!e.isDead) {
                e.vy += gravity * dt
                e.x += e.vx * dt
                e.y += e.vy * dt
                e.vx *= (1f - 0.5f * dt)
                
                if (Math.abs(e.vx) > 5f || Math.abs(e.vy) > 5f) {
                    blocksMoving = true
                }
                
                // Ground collision
                if (e.y >= groundY - e.radius) {
                    val fallSpeed = e.vy
                    e.y = groundY - e.radius
                    e.vy = -e.vy * 0.1f
                    e.vx *= 0.7f
                    
                    if (fallSpeed > 120f) {
                        e.health -= fallSpeed * 0.2f
                        SoundEffects.playRatSqueak()
                    }
                }
                
                // Collide enemies with moving blocks
                blocks.forEach { b ->
                    if (!b.isDestroyed) {
                        checkEnemyBlockCollision(e, b)
                    }
                }
                
                // Check if health depleted
                if (e.health <= 0f) {
                    e.isDead = true
                    score += 1000
                    SoundEffects.playRatSqueak()
                    createShatterParticles(e.x, e.y, Color.Green, count = 15)
                }
            }
        }

        // 6. Handle TNT or destroyed blocks chain reaction
        val activeBlocks = blocks
        var tntExplosionTriggered = false
        activeBlocks.forEach { b ->
            if (b.health <= 0f && !b.isDestroyed) {
                // Mark destroyed
                b.health = 0f
                score += 200
                createShatterParticles(b.x, b.y, b.color, count = 10)
                
                if (b.type == BlockType.TNT) {
                    tntExplosionTriggered = true
                    triggerExplosion(b.x, b.y, radius = 170f, damage = 220f)
                } else if (b.type == BlockType.ICE) {
                    SoundEffects.playIceShatter()
                } else {
                    SoundEffects.playBlockHit()
                }
            }
        }

        // 7. Check if Turn has Settled
        // Settlement occurs when the flying cat is spent, and all fortress structures stop moving
        val allCatsSpent = cats.all { it.isSpent || !it.isLaunched }
        if (!activeLaunchedCatsStillFlying && !blocksMoving && !tntExplosionTriggered) {
            isSimulating = false
            
            if (autoRestartOnMiss && didTurnMiss()) {
                resetLevel()
                return
            }
            
            // Check victory/defeat conditions
            val allEnemiesDead = enemies.all { it.isDead }
            if (allEnemiesDead) {
                // Victory! Add points for remaining unused cats
                val unusedCatsCount = cats.count { !it.isLaunched }
                score += unusedCatsCount * 2000
                stopGameLoop()
                SoundEffects.playVictory()
                onGameOver(true, score)
            } else if (allCatsSpent) {
                // Defeat! No more projectiles
                stopGameLoop()
                SoundEffects.playDefeat()
                onGameOver(false, score)
            } else {
                // Progress to the next cat projectile!
                val currentActiveCat = getActiveCat()
                if (currentActiveCat != null && currentActiveCat.isSpent) {
                    currentCatIndex++
                }
            }
        }
        onStateChanged()
    }

    private fun getBlockMass(b: Block): Float {
        if (b.isStatic) return Float.MAX_VALUE
        return when (b.type) {
            BlockType.WOOD -> 1.0f
            BlockType.ICE -> 1.5f
            BlockType.STONE -> 3.0f
            BlockType.TNT -> 1.2f
            else -> 1.0f
        }
    }

    private fun getBlockRestitution(b: Block): Float {
        return when (b.type) {
            BlockType.ICE -> 0.35f
            BlockType.WOOD -> 0.20f
            BlockType.STONE -> 0.10f
            BlockType.TNT -> 0.15f
            else -> 0.15f
        }
    }

    private fun getBlockFriction(b: Block): Float {
        val base = when (b.type) {
            BlockType.ICE -> 0.02f
            BlockType.WOOD -> 0.45f
            BlockType.STONE -> 0.65f
            BlockType.TNT -> 0.40f
            else -> 0.40f
        }
        return base * level.climate.frictionMultiplier
    }

    private fun checkCatBlockCollision(cat: CatProjectile, block: Block) {
        val closestX = cat.x.coerceIn(block.x - block.width / 2f, block.x + block.width / 2f)
        val closestY = cat.y.coerceIn(block.y - block.height / 2f, block.y + block.height / 2f)
        
        val dx = cat.x - closestX
        val dy = cat.y - closestY
        val distSq = dx * dx + dy * dy
        
        if (distSq < cat.radius * cat.radius) {
            cat.hasHitSomething = true
            // Penetration depth
            val dist = sqrt(distSq)
            val overlap = cat.radius - dist
            
            if (dist > 0.01f) {
                cat.x += (dx / dist) * overlap
                cat.y += (dy / dist) * overlap
            } else {
                cat.y -= overlap
            }
            
            // Speed calculation
            val speed = sqrt(cat.vx * cat.vx + cat.vy * cat.vy)
            
            // Collision normal
            val nx = if (dist > 0.01f) dx / dist else 0f
            val ny = if (dist > 0.01f) dy / dist else -1f
            
            // Rigid body impulse calculation
            val catMass = if (cat.element == ElementType.STONE) 5.4f else 1.8f
            val invCatMass = 1f / catMass
            val invBlockMass = if (block.isStatic) 0f else 1f / getBlockMass(block)
            val totalInvMass = invCatMass + invBlockMass
            
            val rvx = cat.vx - block.vx
            val rvy = cat.vy - block.vy
            val velAlongNormal = rvx * nx + rvy * ny
            
            if (velAlongNormal < 0f) {
                val restitution = Math.min(0.55f, getBlockRestitution(block))
                val impulseScalar = -(1f + restitution) * velAlongNormal / totalInvMass
                
                cat.vx += nx * impulseScalar * invCatMass
                cat.vy += ny * impulseScalar * invCatMass
                
                if (!block.isStatic) {
                    block.vx -= nx * impulseScalar * invBlockMass
                    block.vy -= ny * impulseScalar * invBlockMass
                }
                
                // Tangent vector for friction
                val tx = -ny
                val ty = nx
                val velAlongTangent = rvx * tx + rvy * ty
                val frictionImpulseScalar = -velAlongTangent / totalInvMass
                val mu = (0.25f + getBlockFriction(block)) / 2f
                val maxFriction = mu * impulseScalar
                val clampedFriction = frictionImpulseScalar.coerceIn(-maxFriction, maxFriction)
                
                cat.vx += tx * clampedFriction * invCatMass
                cat.vy += ty * clampedFriction * invCatMass
                if (!block.isStatic) {
                    block.vx -= tx * clampedFriction * invBlockMass
                    block.vy -= ty * clampedFriction * invBlockMass
                }
            }
            
            // Elements interaction damage rules!
            var damage = speed * 0.65f
            if (cat.element == ElementType.STONE) {
                damage *= 3.0f // Heavy Stone Cat deals massive collision damage
            }
            if (block.type == BlockType.ICE && cat.element == ElementType.FIRE) {
                damage *= 3.5f // Fire melts Ice blocks instantly
                createSuffuseStreamParticles(block.x, block.y, Color(0xFFE0F7FA))
            } else if (block.type == BlockType.STONE && cat.element == ElementType.ICE) {
                block.isFrozen = true // Ice freezes solid Stone blocks
                SoundEffects.playIceShatter()
                createPuffParticles(block.x, block.y, Color(0xFF8CD3FF))
            }
            
            if (block.isFrozen) {
                damage *= 2.5f // Frozen stone is extremely brittle and shatters easily
            }
            
            block.health -= damage
            score += (damage * 0.1f).toInt().coerceAtLeast(1)
            
            // Trigger special element collisions
            if (cat.element == ElementType.FIRE && !cat.isActivated) {
                // Fire cat triggers explosion on first solid impact!
                triggerExplosion(cat.x, cat.y, radius = 150f, damage = 140f)
                cat.isSpent = true
                cat.vx = 0f
                cat.vy = 0f
            } else {
                SoundEffects.playBlockHit()
            }
            
            createShatterParticles(closestX, closestY, block.color, count = 5)
        }
    }

    private fun checkCatEnemyCollision(cat: CatProjectile, enemy: Enemy) {
        val dx = cat.x - enemy.x
        val dy = cat.y - enemy.y
        val distSq = dx * dx + dy * dy
        val minDist = cat.radius + enemy.radius
        
        if (distSq < minDist * minDist) {
            cat.hasHitSomething = true
            val dist = sqrt(distSq)
            val overlap = minDist - dist
            
            // Separate
            if (dist > 0.01f) {
                enemy.x -= (dx / dist) * overlap * 0.5f
                cat.x += (dx / dist) * overlap * 0.5f
            } else {
                enemy.y += overlap
            }
            
            val speed = sqrt(cat.vx * cat.vx + cat.vy * cat.vy)
            
            // Deal heavy squashing damage to Goblin Rat!
            var damage = speed * 0.8f
            if (cat.element == ElementType.STONE) {
                damage *= 3.0f // Heavy Stone Cat deals massive squashing damage
            }
            enemy.health -= damage
            score += 100
            
            // Bounce
            val nx = if (dist > 0.01f) dx / dist else 0f
            val ny = if (dist > 0.01f) dy / dist else -1f
            val dot = cat.vx * nx + cat.vy * ny
            cat.vx = (cat.vx - 2f * dot * nx) * 0.3f
            cat.vy = (cat.vy - 2f * dot * ny) * 0.3f
            
            enemy.vx -= nx * speed * 0.5f
            enemy.vy -= ny * speed * 0.5f
            
            SoundEffects.playRatSqueak()
            
            if (cat.element == ElementType.FIRE && !cat.isActivated) {
                triggerExplosion(cat.x, cat.y, radius = 150f, damage = 140f)
                cat.isSpent = true
            }
        }
    }

    private fun checkEnemyBlockCollision(e: Enemy, b: Block) {
        val closestX = e.x.coerceIn(b.x - b.width / 2f, b.x + b.width / 2f)
        val closestY = e.y.coerceIn(b.y - b.height / 2f, b.y + b.height / 2f)
        
        val dx = e.x - closestX
        val dy = e.y - closestY
        val distSq = dx * dx + dy * dy
        
        if (distSq < e.radius * e.radius) {
            val dist = sqrt(distSq)
            val overlap = e.radius - dist
            
            if (dist > 0.01f) {
                e.x += (dx / dist) * overlap
                e.y += (dy / dist) * overlap
            } else {
                e.y -= overlap
            }
            
            val bSpeed = sqrt(b.vx * b.vx + b.vy * b.vy)
            if (bSpeed > 50f) {
                // Squashed by moving/falling block!
                val damage = bSpeed * 0.45f
                e.health -= damage
                SoundEffects.playRatSqueak()
                createShatterParticles(e.x, e.y, Color.Red, count = 3)
            }
        }
    }

    private fun resolveBlockCollision(b1: Block, b2: Block) {
        if (b1.isStatic && b2.isStatic) return
        
        val dx = b1.x - b2.x
        val dy = b1.y - b2.y
        
        val halfWidths = (b1.width + b2.width) / 2f
        val halfHeights = (b1.height + b2.height) / 2f
        
        if (Math.abs(dx) < halfWidths && Math.abs(dy) < halfHeights) {
            val overlapX = halfWidths - Math.abs(dx)
            val overlapY = halfHeights - Math.abs(dy)
            
            var nx = 0f
            var ny = 0f
            val overlap = if (overlapX < overlapY) {
                nx = if (dx > 0) 1f else -1f
                overlapX
            } else {
                ny = if (dy > 0) 1f else -1f
                overlapY
            }
            
            val invMass1 = if (b1.isStatic) 0f else 1f / getBlockMass(b1)
            val invMass2 = if (b2.isStatic) 0f else 1f / getBlockMass(b2)
            val totalInvMass = invMass1 + invMass2
            if (totalInvMass <= 0f) return
            
            // Positional correction to prevent block penetration/sinking (mimicking Matter.js)
            val percent = 0.8f
            val slop = 0.05f
            val correctionMagnitude = (Math.max(overlap - slop, 0f) / totalInvMass) * percent
            
            b1.x += nx * correctionMagnitude * invMass1
            b1.y += ny * correctionMagnitude * invMass1
            b2.x -= nx * correctionMagnitude * invMass2
            b2.y -= ny * correctionMagnitude * invMass2
            
            // Relative velocity
            val rvx = b1.vx - b2.vx
            val rvy = b1.vy - b2.vy
            
            // Relative velocity along normal
            val velAlongNormal = rvx * nx + rvy * ny
            
            // Only resolve impulse if they are moving towards each other
            if (velAlongNormal < 0f) {
                val restitution = Math.min(getBlockRestitution(b1), getBlockRestitution(b2))
                val impulseScalar = -(1f + restitution) * velAlongNormal / totalInvMass
                
                if (!b1.isStatic) {
                    b1.vx += nx * impulseScalar * invMass1
                    b1.vy += ny * impulseScalar * invMass1
                }
                if (!b2.isStatic) {
                    b2.vx -= nx * impulseScalar * invMass2
                    b2.vy -= ny * impulseScalar * invMass2
                }
                
                // Tangent vector for friction
                val tx = -ny
                val ty = nx
                val velAlongTangent = rvx * tx + rvy * ty
                val frictionImpulseScalar = -velAlongTangent / totalInvMass
                val mu = (getBlockFriction(b1) + getBlockFriction(b2)) / 2f
                val maxFriction = mu * impulseScalar
                val clampedFriction = frictionImpulseScalar.coerceIn(-maxFriction, maxFriction)
                
                if (!b1.isStatic) {
                    b1.vx += tx * clampedFriction * invMass1
                    b1.vy += ty * clampedFriction * invMass1
                }
                if (!b2.isStatic) {
                    b2.vx -= tx * clampedFriction * invMass2
                    b2.vy -= ty * clampedFriction * invMass2
                }
            }
            
            // Deal physics crash damage to blocks on high-impact collapses!
            val relSpeed = sqrt((b1.vx - b2.vx) * (b1.vx - b2.vx) + (b1.vy - b2.vy) * (b1.vy - b2.vy))
            if (relSpeed > 70f) {
                val crashDmg = relSpeed * 0.15f
                b1.health -= crashDmg
                b2.health -= crashDmg
                score += 5
                SoundEffects.playBlockHit()
            }
        }
    }

    // Process massive explosion radius damage (TNT, Fire Cat Spell)
    fun triggerExplosion(ex: Float, ey: Float, radius: Float, damage: Float) {
        SoundEffects.playExplosion()
        createExplosionParticles(ex, ey)
        
        // Damage nearby blocks
        blocks.forEach { b ->
            if (!b.isDestroyed) {
                val dx = b.x - ex
                val dy = b.y - ey
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < radius) {
                    // Falloff damage calculation
                    val factor = 1f - (dist / radius)
                    val dealDmg = damage * factor
                    
                    // Fire deals massive multipliers against Ice and Wood!
                    val multiplier = when (b.type) {
                        BlockType.ICE -> 3.0f
                        BlockType.WOOD -> 1.8f
                        BlockType.STONE -> 1.0f
                        BlockType.TNT -> 2.0f // Chain detonate TNT!
                    }
                    
                    b.health -= dealDmg * multiplier
                    
                    // Propel blocks away from the epicenter!
                    if (!b.isStatic) {
                        val force = 320f * factor
                        val angle = atan2(dy, dx)
                        b.vx += cos(angle) * force
                        b.vy += sin(angle) * force - 60f // lift up slightly
                    }
                    score += 15
                }
            }
        }
        
        // Damage Goblins
        enemies.forEach { e ->
            if (!e.isDead) {
                val dx = e.x - ex
                val dy = e.y - ey
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < radius) {
                    val factor = 1f - (dist / radius)
                    val dealDmg = damage * factor * 1.5f
                    e.health -= dealDmg
                    
                    // Propel Goblins away
                    val force = 400f * factor
                    val angle = atan2(dy, dx)
                    e.vx += cos(angle) * force
                    e.vy += sin(angle) * force - 100f // heavy blast lift
                    
                    SoundEffects.playRatSqueak()
                    score += 50
                }
            }
        }
    }

    // --- PARTICLE EMITTERS ---
    private fun createShatterParticles(x: Float, y: Float, color: Color, count: Int) {
        val currentParticles = particles.toMutableList()
        val random = java.util.Random()
        for (i in 0 until count) {
            val angle = random.nextFloat() * 2f * Math.PI
            val speed = 50f + random.nextFloat() * 100f
            currentParticles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed - 50f).toFloat(), // float upwards
                    color = color,
                    size = 5f + random.nextFloat() * 10f,
                    decay = 1.5f + random.nextFloat() * 1f,
                    shape = if (random.nextBoolean()) ParticleShape.BLOCK else ParticleShape.CIRCLE
                )
            )
        }
        particles = currentParticles
    }

    private fun createPuffParticles(x: Float, y: Float, color: Color) {
        val currentParticles = particles.toMutableList()
        val random = java.util.Random()
        for (i in 0 until 12) {
            val angle = random.nextFloat() * 2f * Math.PI
            val speed = 20f + random.nextFloat() * 50f
            currentParticles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    color = color.copy(alpha = 0.6f),
                    size = 8f + random.nextFloat() * 10f,
                    decay = 1.0f + random.nextFloat() * 1.2f,
                    shape = ParticleShape.CIRCLE
                )
            )
        }
        particles = currentParticles
    }

    private fun createExplosionParticles(x: Float, y: Float) {
        val currentParticles = particles.toMutableList()
        val random = java.util.Random()
        val colors = listOf(Color(0xFFFF3D00), Color(0xFFFF9100), Color(0xFFFFEA00), Color(0xFF3E2723))
        
        for (i in 0 until 35) {
            val angle = random.nextFloat() * 2f * Math.PI
            val speed = 60f + random.nextFloat() * 250f
            currentParticles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    color = colors[random.nextInt(colors.size)],
                    size = 8f + random.nextFloat() * 18f,
                    decay = 0.8f + random.nextFloat() * 1.2f,
                    shape = if (random.nextBoolean()) ParticleShape.STAR else ParticleShape.CIRCLE
                )
            )
        }
        particles = currentParticles
    }

    private fun createSuffuseStreamParticles(x: Float, y: Float, color: Color) {
        val currentParticles = particles.toMutableList()
        val random = java.util.Random()
        for (i in 0 until 10) {
            currentParticles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = -30f + random.nextFloat() * 60f,
                    vy = -80f - random.nextFloat() * 80f, // stream upwards
                    color = color,
                    size = 6f + random.nextFloat() * 8f,
                    decay = 0.8f + random.nextFloat() * 0.8f,
                    shape = ParticleShape.CIRCLE
                )
            )
        }
        particles = currentParticles
    }
}
