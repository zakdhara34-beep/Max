package com.example

import androidx.compose.ui.graphics.Color

enum class BlockType {
    STONE, WOOD, ICE, TNT
}

data class Block(
    val id: String,
    var x: Float,          // Center horizontal in pixels
    var y: Float,          // Center vertical in pixels
    val width: Float,
    val height: Float,
    val type: BlockType,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var health: Float,
    val maxHealth: Float,
    var isStatic: Boolean = false,
    var isFrozen: Boolean = false
) {
    // Helper to check if block is dead (destroyed)
    val isDestroyed: Boolean get() = health <= 0f

    val color: Color get() = when {
        isFrozen -> Color(0xFF8CD3FF)
        type == BlockType.STONE -> Color(0xFF7A7F85)
        type == BlockType.WOOD -> Color(0xFF9E7043)
        type == BlockType.ICE -> Color(0xFFC4E5FC)
        type == BlockType.TNT -> Color(0xFFDF3A25)
        else -> Color.Gray
    }

    val label: String get() = when (type) {
        BlockType.STONE -> "Stone"
        BlockType.WOOD -> "Wood"
        BlockType.ICE -> "Ice"
        BlockType.TNT -> "TNT"
        else -> ""
    }
}

enum class ElementType {
    FIRE,   // Ignis - Explodes on impact or mid-air tap, destroying nearby objects
    ICE,    // Glacies - Splits into 3 frozen projectiles in mid-air, freezes target stone blocks
    STORM,  // Fulgur - Striking neon bolt vertically, speed boost piercing through structures
    STONE   // Heavy Stone Cat - Extra mass, high impact collision damage, no active tap but hits like a truck!
}

data class CatProjectile(
    val id: String,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float = 22f, // custom drawing size
    val element: ElementType,
    var isLaunched: Boolean = false,
    var isActivated: Boolean = false, // Tap special power activated
    var isSpent: Boolean = false,
    var trail: List<Pair<Float, Float>> = emptyList(), // Trails of magic smoke
    var hasHitSomething: Boolean = false
) {
    val color: Color get() = when (element) {
        ElementType.FIRE -> Color(0xFFFF5722)
        ElementType.ICE -> Color(0xFF00BCD4)
        ElementType.STORM -> Color(0xFFFFEB3B)
        ElementType.STONE -> Color(0xFF90A4AE)
    }

    val name: String get() = when (element) {
        ElementType.FIRE -> "Ignis Cat"
        ElementType.ICE -> "Glacies Cat"
        ElementType.STORM -> "Fulgur Cat"
        ElementType.STONE -> "Heavy Stone Cat"
    }

    val description: String get() = when (element) {
        ElementType.FIRE -> "Fire Magic: Massive Explosion on Impact/Tap!"
        ElementType.ICE -> "Ice Magic: Tap to Split into 3 Projectiles!"
        ElementType.STORM -> "Storm Magic: Tap for Lightning & Piercing Speed!"
        ElementType.STONE -> "Heavy Stone: Crushing weight, triple collision damage!"
    }
}

data class Enemy(
    val id: String,
    var x: Float,
    var y: Float,
    val radius: Float = 18f,
    var health: Float = 100f,
    val maxHealth: Float = 100f,
    val isElite: Boolean = false,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var isDead: Boolean = false
) {
    val color: Color get() = if (isElite) Color(0xFF4A148C) else Color(0xFF33691E)
}

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var alpha: Float = 1f,
    val size: Float,
    val decay: Float,
    val shape: ParticleShape = ParticleShape.CIRCLE
)

enum class ParticleShape {
    CIRCLE, STAR, BLOCK
}

enum class ClimateType {
    TEMPERATE,
    SNOWY,
    STORMY
}

data class ClimateConfig(
    val type: ClimateType,
    val name: String,
    val gravity: Float,
    val frictionMultiplier: Float,
    val windForce: Float, // horizontal acceleration
    val description: String
)

val Level.climate: ClimateConfig
    get() = when (id) {
        2 -> ClimateConfig(
            type = ClimateType.SNOWY,
            name = "Frozen Frost",
            gravity = 320f,             // Lower gravity lets projectiles drift beautifully
            frictionMultiplier = 0.15f, // Slippery ice blocks
            windForce = 20f,            // Gentle wind drift to the right
            description = "Slippery blizzard. Low gravity floats projectiles, and friction is non-existent on ice!"
        )
        3 -> ClimateConfig(
            type = ClimateType.STORMY,
            name = "Thundering Gales",
            gravity = 500f,             // Heavy rain-soaked gravity
            frictionMultiplier = 0.55f, // Water-slicked blocks slide moderately
            windForce = -65f,           // Strong headwinds blowing projectiles back left!
            description = "Violent thunder-gales. Heavy gravity weighs objects down, and headwinds blow projectile cats backward!"
        )
        else -> ClimateConfig(
            type = ClimateType.TEMPERATE,
            name = "Temperate Woodlands",
            gravity = 430f,             // Standard comfortable gravity
            frictionMultiplier = 1.0f,  // Standard grip
            windForce = 0f,             // Calm air
            description = "Mild forest climate. Standard gravity and normal traction."
        )
    }

data class Level(
    val id: Int,
    val name: String,
    val description: String,
    val blocks: List<Block>,
    val enemies: List<Enemy>,
    val cats: List<ElementType>
)

object LevelGenerator {
    fun getLevels(): List<Level> {
        return listOf(
            Level(
                id = 1,
                name = "The Cobblestone Keep",
                description = "Learn the siege basics. Obliterate the stone towers and defeat the Goblin Rats!",
                cats = listOf(ElementType.FIRE, ElementType.STONE, ElementType.STORM),
                blocks = listOf(
                    // Foundation blocks (Static)
                    Block("g1", x = 500f, y = 520f, width = 120f, height = 20f, type = BlockType.STONE, isStatic = true, health = 1000f, maxHealth = 1000f),
                    Block("g2", x = 680f, y = 520f, width = 120f, height = 20f, type = BlockType.STONE, isStatic = true, health = 1000f, maxHealth = 1000f),
                    
                    // Main Tower Left Support
                    Block("b1", x = 460f, y = 430f, width = 30f, height = 120f, type = BlockType.STONE, health = 150f, maxHealth = 150f),
                    // Main Tower Right Support
                    Block("b2", x = 540f, y = 430f, width = 30f, height = 120f, type = BlockType.STONE, health = 150f, maxHealth = 150f),
                    // Horizontal ceiling
                    Block("b3", x = 500f, y = 360f, width = 140f, height = 20f, type = BlockType.WOOD, health = 80f, maxHealth = 80f),
                    
                    // Second level Support
                    Block("b4", x = 500f, y = 300f, width = 30f, height = 100f, type = BlockType.WOOD, health = 80f, maxHealth = 80f),
                    // Roof
                    Block("b5", x = 500f, y = 240f, width = 80f, height = 20f, type = BlockType.WOOD, health = 80f, maxHealth = 80f),

                    // Tower Right Support Left
                    Block("b6", x = 640f, y = 430f, width = 30f, height = 120f, type = BlockType.STONE, health = 150f, maxHealth = 150f),
                    Block("b7", x = 720f, y = 430f, width = 30f, height = 120f, type = BlockType.STONE, health = 150f, maxHealth = 150f),
                    Block("b8", x = 680f, y = 360f, width = 140f, height = 20f, type = BlockType.WOOD, health = 80f, maxHealth = 80f)
                ),
                enemies = listOf(
                    Enemy("e1", x = 500f, y = 430f, radius = 18f, health = 80f, maxHealth = 80f), // Sitting inside left tower
                    Enemy("e2", x = 680f, y = 430f, radius = 18f, health = 80f, maxHealth = 80f)  // Sitting inside right tower
                )
            ),
            Level(
                id = 2,
                name = "The Frostfire Spire",
                description = "Cold and heat collide. Fire melts Ice blocks, but Ice freezes Stone blocks for triple damage!",
                cats = listOf(ElementType.ICE, ElementType.STONE, ElementType.FIRE, ElementType.STORM),
                blocks = listOf(
                    // Tower foundations (Ground level y is around 480f for blocks center)
                    // Pillar 1 (Left side)
                    Block("p1_1", x = 450f, y = 420f, width = 40f, height = 100f, type = BlockType.STONE, health = 200f, maxHealth = 200f),
                    Block("p1_ice", x = 450f, y = 330f, width = 40f, height = 80f, type = BlockType.ICE, health = 50f, maxHealth = 50f),
                    Block("p1_2", x = 450f, y = 260f, width = 40f, height = 60f, type = BlockType.STONE, health = 200f, maxHealth = 200f),
                    
                    // Pillar 2 (Right side)
                    Block("p2_1", x = 650f, y = 420f, width = 40f, height = 100f, type = BlockType.STONE, health = 200f, maxHealth = 200f),
                    Block("p2_ice", x = 650f, y = 330f, width = 40f, height = 80f, type = BlockType.ICE, health = 50f, maxHealth = 50f),
                    Block("p2_2", x = 650f, y = 260f, width = 40f, height = 60f, type = BlockType.STONE, health = 200f, maxHealth = 200f),

                    // Bridges
                    Block("b_low", x = 550f, y = 380f, width = 160f, height = 20f, type = BlockType.WOOD, health = 80f, maxHealth = 80f),
                    Block("b_high", x = 550f, y = 220f, width = 240f, height = 20f, type = BlockType.STONE, health = 250f, maxHealth = 250f),
                    
                    // Central Ice Spire on high bridge
                    Block("sp_ice1", x = 520f, y = 160f, width = 30f, height = 100f, type = BlockType.ICE, health = 50f, maxHealth = 50f),
                    Block("sp_ice2", x = 580f, y = 160f, width = 30f, height = 100f, type = BlockType.ICE, health = 50f, maxHealth = 50f),
                    Block("sp_roof", x = 550f, y = 100f, width = 100f, height = 20f, type = BlockType.WOOD, health = 80f, maxHealth = 80f)
                ),
                enemies = listOf(
                    Enemy("e1", x = 550f, y = 440f, radius = 18f, health = 80f, maxHealth = 80f),  // Ground floor
                    Enemy("e2", x = 550f, y = 340f, radius = 18f, health = 80f, maxHealth = 80f),  // Hanging on wooden bridge
                    Enemy("e3", x = 550f, y = 160f, radius = 18f, health = 80f, maxHealth = 80f)   // Elite goblin in ice spire penthouse
                )
            ),
            Level(
                id = 3,
                name = "The Citadel of Storms",
                description = "Storm castle fortified with explosive barrels (TNT)! Detonate TNT or call Lightning down to trigger mass chaos!",
                cats = listOf(ElementType.STORM, ElementType.STONE, ElementType.FIRE, ElementType.STORM),
                blocks = listOf(
                    // Strong pillars left
                    Block("t1_b1", x = 440f, y = 430f, width = 35f, height = 120f, type = BlockType.STONE, health = 250f, maxHealth = 250f),
                    Block("t1_b2", x = 510f, y = 430f, width = 35f, height = 120f, type = BlockType.STONE, health = 250f, maxHealth = 250f),
                    Block("t1_tnt", x = 475f, y = 350f, width = 45f, height = 45f, type = BlockType.TNT, health = 10f, maxHealth = 10f), // TNT block nestled in tower
                    Block("t1_roof", x = 475f, y = 300f, width = 120f, height = 20f, type = BlockType.STONE, health = 250f, maxHealth = 250f),

                    // Strong pillars right
                    Block("t2_b1", x = 620f, y = 430f, width = 35f, height = 120f, type = BlockType.STONE, health = 250f, maxHealth = 250f),
                    Block("t2_b2", x = 690f, y = 430f, width = 35f, height = 120f, type = BlockType.STONE, health = 250f, maxHealth = 250f),
                    Block("t2_tnt", x = 655f, y = 350f, width = 45f, height = 45f, type = BlockType.TNT, health = 10f, maxHealth = 10f), // TNT block
                    Block("t2_roof", x = 655f, y = 300f, width = 120f, height = 20f, type = BlockType.STONE, health = 250f, maxHealth = 250f),

                    // Central hanging bridge supported by both towers
                    Block("c_bridge", x = 565f, y = 290f, width = 80f, height = 20f, type = BlockType.WOOD, health = 80f, maxHealth = 80f),
                    Block("c_p1", x = 565f, y = 230f, width = 30f, height = 100f, type = BlockType.WOOD, health = 80f, maxHealth = 80f),
                    Block("c_roof", x = 565f, y = 170f, width = 90f, height = 20f, type = BlockType.STONE, health = 200f, maxHealth = 200f),
                    
                    // Ground defensive barrier
                    Block("c_ground", x = 565f, y = 450f, width = 60f, height = 80f, type = BlockType.WOOD, health = 100f, maxHealth = 100f)
                ),
                enemies = listOf(
                    Enemy("e1", x = 475f, y = 440f, radius = 18f, health = 80f, maxHealth = 80f), // inside left tower base
                    Enemy("e2", x = 655f, y = 440f, radius = 18f, health = 80f, maxHealth = 80f), // inside right tower base
                    Enemy("e3", x = 565f, y = 380f, radius = 18f, health = 80f, maxHealth = 80f), // behind ground barrier
                    Enemy("e4", x = 565f, y = 130f, radius = 22f, health = 120f, maxHealth = 120f, isElite = true) // Elite goblin king sitting on top central roof!
                )
            )
        )
    }
}
