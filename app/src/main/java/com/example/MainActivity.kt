package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.MyApplicationTheme

enum class Screen {
    MAIN_MENU,
    LEVEL_SELECTION,
    GAME_PLAY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                CatBiteGameApp()
            }
        }
    }
}

@Composable
fun CatBiteGameApp() {
    var currentScreen by remember { mutableStateOf(Screen.MAIN_MENU) }
    var selectedLevelId by remember { mutableStateOf(1) }
    val levels = remember { LevelGenerator.getLevels() }
    val currentLevel = remember(selectedLevelId) { levels.first { it.id == selectedLevelId } }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                Screen.MAIN_MENU -> {
                    MainMenuScreen(
                        onPlayClick = { currentScreen = Screen.LEVEL_SELECTION }
                    )
                }
                Screen.LEVEL_SELECTION -> {
                    LevelSelectionScreen(
                        levels = levels,
                        onLevelSelected = { levelId ->
                            selectedLevelId = levelId
                            currentScreen = Screen.GAME_PLAY
                        },
                        onBackClick = { currentScreen = Screen.MAIN_MENU }
                    )
                }
                Screen.GAME_PLAY -> {
                    GamePlayScreen(
                        level = currentLevel,
                        onBackClick = { currentScreen = Screen.LEVEL_SELECTION },
                        onNextLevel = {
                            if (selectedLevelId < levels.size) {
                                selectedLevelId++
                            } else {
                                currentScreen = Screen.LEVEL_SELECTION
                            }
                        }
                    )
                }
            }
        }
    }
}

// --- MAIN MENU ---
@Composable
fun MainMenuScreen(onPlayClick: () -> Unit) {
    var showHowToPlay by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Hero background image
        Image(
            painter = painterResource(id = R.drawable.img_main_menu),
            contentDescription = "Main Menu Art",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Dark fantasy vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Title block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                Text(
                    text = "CAT BITE",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.shadow(8.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Vanquish the Corrupted Goblin Rats with Magical Cats!",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    fontFamily = FontFamily.Serif
                )
            }

            // Buttons Block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 60.dp)
            ) {
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(260.dp)
                        .height(64.dp)
                        .shadow(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BEGIN SIEGE",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { showHowToPlay = true },
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(260.dp)
                        .height(56.dp)
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = "How To Play")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "HOW TO PLAY",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Sound Setting Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { SoundEffects.isSoundEnabled = !SoundEffects.isSoundEnabled }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (SoundEffects.isSoundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = "Sound Status",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (SoundEffects.isSoundEnabled) "Sound Effects: ON" else "Sound Effects: OFF",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    // How To Play Dialog
    if (showHowToPlay) {
        Dialog(onDismissRequest = { showHowToPlay = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Siege Manual",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "1. Aim & Fire:\nDrag back the magical cat on the slingshot, utilize the predictive trajectory path, and let fly!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "2. Cast Elemental Spells:\nTap the screen while the cat is flying in mid-air to trigger magical spells!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth(),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Spells
                    Text(
                        text = "🔥 Ignis Cat: Detonates a fiery radius explosion shattering Stone and melting Ice blocks instantly.\n" +
                                "❄️ Glacies Cat: Splits into 3 frost projectile daggers. Freezes Stone, causing it to take triple damage.\n" +
                                "⚡ Fulgur Cat: Calls lightning down from the sky, and gets a piercing hyper-velocity boost forward.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.3f))
                            .padding(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "3. Destruction:\nHit supportive weak points! Trigger chain-reactions using TNT barrels to cause maximum damage. Defeat all goblin rats to win!",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showHowToPlay = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Ready for Battle", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- LEVEL SELECTION ---
@Composable
fun LevelSelectionScreen(
    levels: List<Level>,
    onLevelSelected: (Int) -> Unit,
    onBackClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        Image(
            painter = painterResource(id = R.drawable.img_game_bg),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.15f), CircleShape)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "SELECT LEVEL",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Level List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(levels) { lvl ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLevelSelected(lvl.id) }
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Icon element representing cat counts
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Lvl", fontSize = 11.sp, color = Color.Black)
                                    Text(lvl.id.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lvl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lvl.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.LightGray,
                                    maxLines = 2
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                // Projectiles and Climate indicators
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Cats: ", fontSize = 11.sp, color = Color.LightGray)
                                        lvl.cats.forEach { cat ->
                                            val emoji = when (cat) {
                                                ElementType.FIRE -> "🔥"
                                                ElementType.ICE -> "❄️"
                                                ElementType.STORM -> "⚡"
                                                ElementType.STONE -> "🪨"
                                            }
                                            Text(emoji, fontSize = 12.sp)
                                        }
                                    }
                                    val clm = lvl.climate
                                    val emoji = when (clm.type) {
                                        ClimateType.SNOWY -> "❄️"
                                        ClimateType.STORMY -> "⛈️"
                                        else -> "☀️"
                                    }
                                    Text(
                                        text = "$emoji ${clm.name}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (clm.type) {
                                            ClimateType.SNOWY -> Color(0xFF80DEEA)
                                            ClimateType.STORMY -> Color(0xFFB0BEC5)
                                            else -> Color(0xFFA5D6A7)
                                        }
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Play Level",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- GAMEPLAY SCREEN ---
@Composable
fun GamePlayScreen(
    level: Level,
    onBackClick: () -> Unit,
    onNextLevel: () -> Unit
) {
    val context = LocalContext.current
    var engineStateCounter by remember { mutableStateOf(0) }
    
    // Instantiate game physics engine
    val engine = remember(level) {
        GameEngine(
            level = level,
            onStateChanged = { engineStateCounter++ },
            onGameOver = { won, finalScore ->
                // Handled in dialog state
            },
            context = context
        )
    }

    // Handle focus / app pause lifecycle observation
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, engine) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                if (engine.autoPauseOnFocusLoss) {
                    engine.isPaused = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Handle back cleanups
    DisposableEffect(level) {
        onDispose {
            engine.stopGameLoop()
        }
    }

    var showWinDialog by remember { mutableStateOf(false) }
    var showLoseDialog by remember { mutableStateOf(false) }
    var finalScoreState by remember { mutableStateOf(0) }

    // Listen to game conditions
    val unusedCats = engine.cats.filter { !it.isLaunched }
    val remainingEnemies = engine.enemies.filter { !it.isDead }
    val activeCat = engine.getActiveCat()

    // Trigger dialogs when finished
    val allCatsSpent = engine.cats.all { it.isSpent || !it.isLaunched }
    val allEnemiesDead = engine.enemies.all { it.isDead }

    if (allEnemiesDead && !showWinDialog) {
        showWinDialog = true
        finalScoreState = engine.score
    } else if (allCatsSpent && !allEnemiesDead && !engine.isSimulating && !showLoseDialog) {
        showLoseDialog = true
        finalScoreState = engine.score
    }

    val backgroundRes = when (level.id) {
        2 -> R.drawable.img_bg_frost
        3 -> R.drawable.img_bg_storm
        else -> R.drawable.img_game_bg
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Base Level Landscape Background
        Image(
            painter = painterResource(id = backgroundRes),
            contentDescription = "Game Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Overlay Game Canvas & Simulation Space
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(level) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            engine.handleDragStart(offset.x, offset.y)
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            engine.handleDragMove(change.position.x, change.position.y)
                        },
                        onDragEnd = {
                            engine.handleDragRelease()
                        }
                    )
                }
        ) {
            // Read state counter to force recompositions of Canvas
            val stateTrigger = engineStateCounter

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Ambient thunder lightning flash overlay for storms (drawn over the sky/background)
                if (level.id == 3 && engine.ambientFlashAlpha > 0f) {
                    drawRect(
                        color = Color(0xFFFFFDE7).copy(alpha = engine.ambientFlashAlpha),
                        topLeft = Offset(0f, 0f),
                        size = size
                    )
                }

                // Game ground is situated at groundY
                val groundLimit = engine.groundY

                // Draw realistic dynamic climate ground
                val groundHeight = size.height - groundLimit
                when (level.id) {
                    2 -> {
                        // Level 2: Frozen glacier / snow ground
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF80DEEA), Color(0xFF00ACC1))
                            ),
                            topLeft = Offset(0f, groundLimit),
                            size = Size(size.width, groundHeight)
                        )
                        // Snow fluff top layer
                        drawRect(
                            color = Color(0xFFF0FDFD),
                            topLeft = Offset(0f, groundLimit),
                            size = Size(size.width, 14.dp.toPx())
                        )
                        // Dynamic snow drift contours
                        for (i in 0..size.width.toInt() step 60) {
                            drawCircle(
                                color = Color(0xFFF0FDFD),
                                radius = 16.dp.toPx(),
                                center = Offset(i.toFloat(), groundLimit + 4.dp.toPx())
                            )
                        }
                    }
                    3 -> {
                        // Level 3: Storm Citadel dark wet stone blocks ground
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF263238), Color(0xFF11171A))
                            ),
                            topLeft = Offset(0f, groundLimit),
                            size = Size(size.width, groundHeight)
                        )
                        // Wet sheen highlight line
                        drawLine(
                            color = Color(0xFF78909C).copy(alpha = 0.5f),
                            start = Offset(0f, groundLimit),
                            end = Offset(size.width, groundLimit),
                            strokeWidth = 3.dp.toPx()
                        )
                        // Wet raindrops ripples on wet ground
                        val random = java.util.Random(13)
                        for (j in 0 until 12) {
                            val rx = random.nextFloat() * size.width
                            val ry = groundLimit + random.nextFloat() * groundHeight
                            drawCircle(
                                color = Color.White.copy(alpha = 0.25f),
                                radius = 6.dp.toPx(),
                                center = Offset(rx, ry),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                    else -> {
                        // Level 1: Temperate grasslands green pasture and soil
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF5D4037), Color(0xFF3E2723))
                            ),
                            topLeft = Offset(0f, groundLimit),
                            size = Size(size.width, groundHeight)
                        )
                        // Green pasture grass top layer
                        drawRect(
                            color = Color(0xFF4CAF50),
                            topLeft = Offset(0f, groundLimit),
                            size = Size(size.width, 10.dp.toPx())
                        )
                        // Grass tussocks
                        for (i in 0..size.width.toInt() step 45) {
                            drawCircle(
                                color = Color(0xFF4CAF50),
                                radius = 10.dp.toPx(),
                                center = Offset(i.toFloat(), groundLimit + 2.dp.toPx())
                            )
                        }
                    }
                }
                
                // Draw trailing path for spent trajectory projection
                val trailPoints = engine.getTrajectoryPoints()
                trailPoints.forEachIndexed { i, pt ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.5f - (i * 0.02f).coerceAtMost(0.45f)),
                        radius = 4.dp.toPx() - (i * 0.15f).coerceAtMost(3f),
                        center = Offset(pt.first, pt.second)
                    )
                }

                // 1. Draw Medieval Slingshot (Left side)
                drawSlingshot(engine.slingX, engine.slingY, groundLimit)

                // 2. Draw Sling Elastic Rubber Bands if Dragging
                if (engine.isDragging) {
                    // Back rubber string
                    drawLine(
                        color = Color(0xFF4E342E),
                        start = Offset(engine.slingX - 15f, engine.slingY - 10f),
                        end = Offset(engine.dragX, engine.dragY),
                        strokeWidth = 6.dp.toPx()
                    )
                    // Front rubber string
                    drawLine(
                        color = Color(0xFF5D4037),
                        start = Offset(engine.slingX + 15f, engine.slingY - 10f),
                        end = Offset(engine.dragX, engine.dragY),
                        strokeWidth = 4.dp.toPx()
                    )
                }

                // 3. Draw Cat Projectiles
                engine.cats.forEach { cat ->
                    if (cat.isLaunched && !cat.isSpent) {
                        // Draw smoke trail
                        cat.trail.forEachIndexed { idx, pair ->
                            drawCircle(
                                color = cat.color.copy(alpha = 0.25f * (idx.toFloat() / cat.trail.size)),
                                radius = cat.radius * 0.7f,
                                center = Offset(pair.first, pair.second)
                            )
                        }
                        
                        // Draw flying cat
                        drawWizardCat(cat.x, cat.y, cat.radius, cat.color, cat.element)
                    }
                }

                // 4. Draw loaded Cat on slingshot (idle waiting)
                if (activeCat != null && !activeCat.isLaunched) {
                    val catX = if (engine.isDragging) engine.dragX else engine.slingX
                    val catY = if (engine.isDragging) engine.dragY else engine.slingY
                    drawWizardCat(catX, catY, activeCat.radius, activeCat.color, activeCat.element)
                }

                // 5. Draw Destructible Fortress Blocks
                engine.blocks.forEach { block ->
                    if (!block.isDestroyed) {
                        drawFortressBlock(block)
                    }
                }

                // 6. Draw Goblin Rats (Enemies)
                engine.enemies.forEach { enemy ->
                    if (!enemy.isDead) {
                        drawGoblinRat(enemy.x, enemy.y, enemy.radius, enemy.color, enemy.health, enemy.maxHealth)
                    }
                }

                // 7. Draw Lightning strike visual effect
                if (engine.showLightningEffect) {
                    drawLightningBolt(engine.lightningX, groundLimit)
                }

                // 8. Draw active Particles
                engine.particles.forEach { p ->
                    val colorWithAlpha = p.color.copy(alpha = p.alpha)
                    when (p.shape) {
                        ParticleShape.CIRCLE -> {
                            drawCircle(
                                color = colorWithAlpha,
                                radius = p.size,
                                center = Offset(p.x, p.y)
                            )
                        }
                        ParticleShape.BLOCK -> {
                            drawRect(
                                color = colorWithAlpha,
                                topLeft = Offset(p.x - p.size / 2, p.y - p.size / 2),
                                size = Size(p.size, p.size)
                            )
                        }
                        ParticleShape.STAR -> {
                            drawStarParticle(p.x, p.y, p.size, colorWithAlpha)
                        }
                    }
                }
            }
        }

        // --- HUD Overlay (Top Bar & Controls) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back & Title
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = level.name,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                fontFamily = FontFamily.Serif
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val climate = level.climate
                            val climateIcon = when (climate.type) {
                                ClimateType.SNOWY -> "❄️"
                                ClimateType.STORMY -> "⛈️"
                                else -> "☀️"
                            }
                            val climateBg = when (climate.type) {
                                ClimateType.SNOWY -> Color(0xFF006064).copy(alpha = 0.8f)
                                ClimateType.STORMY -> Color(0xFF37474F).copy(alpha = 0.8f)
                                else -> Color(0xFF2E7D32).copy(alpha = 0.8f)
                            }
                            Box(
                                modifier = Modifier
                                    .background(climateBg, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$climateIcon ${climate.name}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Score: ${engine.score}",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            val climate = level.climate
                            Text(
                                text = "Gravity: ${climate.gravity.toInt()} | Wind: ${climate.windForce.toInt()}",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                }

                Row {
                    // Pause level icon
                    IconButton(
                        onClick = {
                            engine.isPaused = !engine.isPaused
                        },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (engine.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (engine.isPaused) "Resume" else "Pause",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    // Restart level icon
                    IconButton(
                        onClick = {
                            showWinDialog = false
                            showLoseDialog = false
                            engine.resetLevel()
                        },
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Restart Level", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Unused projectile ammunition display
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Reserve cats: ", fontSize = 11.sp, color = Color.White)
                engine.cats.forEachIndexed { i, c ->
                    if (!c.isLaunched) {
                        val emoji = when (c.element) {
                            ElementType.FIRE -> "🔥"
                            ElementType.ICE -> "❄️"
                            ElementType.STORM -> "⚡"
                            ElementType.STONE -> "🪨"
                        }
                        Text(
                            text = emoji,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .border(
                                    width = if (i == engine.currentCatIndex) 1.dp else 0.dp,
                                    color = if (i == engine.currentCatIndex) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .padding(2.dp)
                        )
                    }
                }
            }
        }

        // --- SPELL TRIGER BUTTON (Floating bottom centre) ---
        if (activeCat != null && activeCat.isLaunched && !activeCat.isSpent && !activeCat.isActivated && activeCat.element != ElementType.STONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 40.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Button(
                    onClick = { engine.triggerActiveSpell() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeCat.color,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .shadow(16.dp, RoundedCornerShape(30.dp))
                        .border(2.dp, Color.White, RoundedCornerShape(30.dp))
                        .height(60.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    val spellIcon = when (activeCat.element) {
                        ElementType.FIRE -> "🔥 CAST BURST!"
                        ElementType.ICE -> "❄️ SPLIT FROST!"
                        ElementType.STORM -> "⚡ CALL LIGHTNING!"
                        ElementType.STONE -> ""
                    }
                    Text(
                        text = spellIcon,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Serif
                    )
                }
            }
        }

        // --- Victory Dialog Overlay ---
        if (showWinDialog) {
            Dialog(onDismissRequest = { /* forced action */ }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "VICTORY!",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "You smashed the goblin fortress!",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        // Star ratings (based on remaining cats ammo)
                        val stars = (unusedCats.size + 1).coerceAtMost(3)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (s in 1..3) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Star",
                                    tint = if (s <= stars) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Final Score: $finalScoreState",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    showWinDialog = false
                                    engine.resetLevel()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Replay", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    showWinDialog = false
                                    onNextLevel()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Next Siege", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // --- Defeat Dialog Overlay ---
        if (showLoseDialog) {
            Dialog(onDismissRequest = { /* forced action */ }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .border(3.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "DEFEATED",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Goblins survived! The fortress holds.",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Score: $finalScoreState",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Levels")
                            }
                            Button(
                                onClick = {
                                    showLoseDialog = false
                                    engine.resetLevel()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Retry Siege", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // --- Pause Dialog Overlay ---
        if (engine.isPaused) {
            Dialog(onDismissRequest = { engine.isPaused = false }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Paused",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "GAME PAUSED",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Siege is temporarily halted.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Option Toggles (Persistent preferences)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Automatically Missed option (Auto-Restart on Miss)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { engine.toggleAutoRestartOnMiss(context) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Restart on Miss",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Automatically retry level if a shot misses completely",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = engine.autoRestartOnMiss,
                                    onCheckedChange = { engine.toggleAutoRestartOnMiss(context) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                            
                            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                            
                            // Auto-Pause on Focus Loss option
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { engine.toggleAutoPauseOnFocusLoss(context) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Pause on Focus Loss",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Pause gameplay if you leave the app",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = engine.autoPauseOnFocusLoss,
                                    onCheckedChange = { engine.toggleAutoPauseOnFocusLoss(context) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Resume / Restart action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    engine.isPaused = false
                                    showWinDialog = false
                                    showLoseDialog = false
                                    engine.resetLevel()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Restart", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { engine.isPaused = false },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Black)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Resume", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- CUSTOM DRAWING API HELPERS FOR COMPOSE CANVAS ---

// Draw the wood sling
fun DrawScope.drawSlingshot(x: Float, y: Float, ground: Float) {
    // Left fork branch
    drawLine(
        color = Color(0xFF7D562E), // Rich wood brown
        start = Offset(x, y),
        end = Offset(x - 15f, y - 25f),
        strokeWidth = 8.dp.toPx()
    )
    // Right fork branch
    drawLine(
        color = Color(0xFF7D562E),
        start = Offset(x, y),
        end = Offset(x + 15f, y - 25f),
        strokeWidth = 8.dp.toPx()
    )
    // Vertical wooden support shaft
    drawLine(
        color = Color(0xFF5D3A1A),
        start = Offset(x, y),
        end = Offset(x, ground),
        strokeWidth = 12.dp.toPx()
    )
}

// Custom Draw decorative Wizard/Elemental Cat
fun DrawScope.drawWizardCat(cx: Float, cy: Float, radius: Float, baseColor: Color, element: ElementType) {
    // 1. Draw cat body
    drawCircle(
        color = baseColor,
        radius = radius,
        center = Offset(cx, cy)
    )

    // 2. Draw kitty ears
    val pathLeftEar = Path().apply {
        moveTo(cx - radius * 0.9f, cy - radius * 0.2f)
        lineTo(cx - radius * 0.7f, cy - radius * 1.1f)
        lineTo(cx - radius * 0.2f, cy - radius * 0.8f)
        close()
    }
    drawPath(pathLeftEar, color = baseColor)

    val pathRightEar = Path().apply {
        moveTo(cx + radius * 0.9f, cy - radius * 0.2f)
        lineTo(cx + radius * 0.7f, cy - radius * 1.1f)
        lineTo(cx + radius * 0.2f, cy - radius * 0.8f)
        close()
    }
    drawPath(pathRightEar, color = baseColor)

    // Inner pink ears
    val innerLeftEar = Path().apply {
        moveTo(cx - radius * 0.8f, cy - radius * 0.3f)
        lineTo(cx - radius * 0.65f, cy - radius * 0.95f)
        lineTo(cx - radius * 0.3f, cy - radius * 0.75f)
        close()
    }
    drawPath(innerLeftEar, color = Color(0xFFFFB74D))

    val innerRightEar = Path().apply {
        moveTo(cx + radius * 0.8f, cy - radius * 0.3f)
        lineTo(cx + radius * 0.65f, cy - radius * 0.95f)
        lineTo(cx + radius * 0.3f, cy - radius * 0.75f)
        close()
    }
    drawPath(innerRightEar, color = Color(0xFFFFB74D))

    // 3. Draw magical wizard hat or crown based on elements
    when (element) {
        ElementType.FIRE -> {
            // Pointy wizard hat (Fire wizard)
            val wizardHat = Path().apply {
                moveTo(cx - radius * 0.5f, cy - radius * 0.8f)
                lineTo(cx, cy - radius * 2.1f) // high spike
                lineTo(cx + radius * 0.5f, cy - radius * 0.8f)
                close()
            }
            drawPath(wizardHat, color = Color(0xFF4A148C)) // Purple hat
            
            // Draw wizard hat brim
            drawLine(
                color = Color(0xFFFFD700),
                start = Offset(cx - radius * 0.7f, cy - radius * 0.8f),
                end = Offset(cx + radius * 0.7f, cy - radius * 0.8f),
                strokeWidth = 3.dp.toPx()
            )
        }
        ElementType.ICE -> {
            // Frost crown spikes
            val crown = Path().apply {
                moveTo(cx - radius * 0.5f, cy - radius * 0.8f)
                lineTo(cx - radius * 0.4f, cy - radius * 1.5f)
                lineTo(cx - radius * 0.15f, cy - radius * 1.1f)
                lineTo(cx, cy - radius * 1.7f) // Center spire
                lineTo(cx + radius * 0.15f, cy - radius * 1.1f)
                lineTo(cx + radius * 0.4f, cy - radius * 1.5f)
                lineTo(cx + radius * 0.5f, cy - radius * 0.8f)
                close()
            }
            drawPath(crown, color = Color(0xFFE0F7FA))
        }
        ElementType.STORM -> {
            // Lightning halo
            drawCircle(
                color = Color(0xFFFFEB3B),
                radius = radius * 1.2f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        ElementType.STONE -> {
            // Heavy Stone Cat Helm/Plate armor
            val stoneHelm = Path().apply {
                moveTo(cx - radius * 0.7f, cy - radius * 0.5f)
                lineTo(cx - radius * 0.4f, cy - radius * 1.3f)
                lineTo(cx, cy - radius * 1.1f)
                lineTo(cx + radius * 0.4f, cy - radius * 1.3f)
                lineTo(cx + radius * 0.7f, cy - radius * 0.5f)
                lineTo(cx, cy - radius * 0.3f)
                close()
            }
            drawPath(stoneHelm, color = Color(0xFF455A64))
            drawLine(
                color = Color(0xFF37474F),
                start = Offset(cx - radius * 0.2f, cy - radius * 1.0f),
                end = Offset(cx + radius * 0.1f, cy - radius * 0.6f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }

    // 4. Draw face features (angry / determined eyes, small pink nose, whiskers)
    // Left eye (angry brow slanted in)
    drawLine(
        color = Color.Black,
        start = Offset(cx - radius * 0.6f, cy - radius * 0.3f),
        end = Offset(cx - radius * 0.15f, cy - radius * 0.1f),
        strokeWidth = 3.dp.toPx()
    )
    drawCircle(
        color = Color.White,
        radius = radius * 0.22f,
        center = Offset(cx - radius * 0.35f, cy - radius * 0.1f)
    )
    drawCircle(
        color = Color.Black,
        radius = radius * 0.1f,
        center = Offset(cx - radius * 0.35f, cy - radius * 0.1f)
    )

    // Right eye (slanted brow)
    drawLine(
        color = Color.Black,
        start = Offset(cx + radius * 0.6f, cy - radius * 0.3f),
        end = Offset(cx + radius * 0.15f, cy - radius * 0.1f),
        strokeWidth = 3.dp.toPx()
    )
    drawCircle(
        color = Color.White,
        radius = radius * 0.22f,
        center = Offset(cx + radius * 0.35f, cy - radius * 0.1f)
    )
    drawCircle(
        color = Color.Black,
        radius = radius * 0.1f,
        center = Offset(cx + radius * 0.35f, cy - radius * 0.1f)
    )

    // Small pink nose
    drawCircle(
        color = Color(0xFFFF8A80),
        radius = radius * 0.12f,
        center = Offset(cx, cy + radius * 0.15f)
    )

    // Whisker lines
    drawLine(Color.White, Offset(cx - radius * 0.2f, cy + radius * 0.15f), Offset(cx - radius * 0.9f, cy + radius * 0.1f), 1.5.dp.toPx())
    drawLine(Color.White, Offset(cx - radius * 0.2f, cy + radius * 0.22f), Offset(cx - radius * 0.9f, cy + radius * 0.3f), 1.5.dp.toPx())
    
    drawLine(Color.White, Offset(cx + radius * 0.2f, cy + radius * 0.15f), Offset(cx + radius * 0.9f, cy + radius * 0.1f), 1.5.dp.toPx())
    drawLine(Color.White, Offset(cx + radius * 0.2f, cy + radius * 0.22f), Offset(cx + radius * 0.9f, cy + radius * 0.3f), 1.5.dp.toPx())
}

// Custom Draw Destructible Stone/Wood/Ice/TNT blocks
fun DrawScope.drawFortressBlock(block: Block) {
    val px = block.x - block.width / 2
    val py = block.y - block.height / 2
    
    // Draw block base body
    drawRect(
        color = block.color,
        topLeft = Offset(px, py),
        size = Size(block.width, block.height)
    )

    // Draw secondary detailed textures to look highly authentic and beautiful!
    when (block.type) {
        BlockType.STONE -> {
            // Draw stone borders and cracks
            drawRect(
                color = Color.Black.copy(alpha = 0.3f),
                topLeft = Offset(px, py),
                size = Size(block.width, block.height),
                style = Stroke(width = 2.dp.toPx())
            )
            // Crack lines
            drawLine(
                color = Color.White.copy(alpha = 0.4f),
                start = Offset(px + block.width * 0.2f, py),
                end = Offset(px + block.width * 0.35f, py + block.height * 0.7f),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(alpha = 0.4f),
                start = Offset(px + block.width * 0.35f, py + block.height * 0.7f),
                end = Offset(px + block.width * 0.8f, py + block.height * 0.85f),
                strokeWidth = 1.5.dp.toPx()
            )
        }
        BlockType.WOOD -> {
            // Wood grains circles
            drawRect(
                color = Color(0xFF5D3A1A),
                topLeft = Offset(px, py),
                size = Size(block.width, block.height),
                style = Stroke(width = 1.5.dp.toPx())
            )
            // Wood Grain decorative lines
            for (offsetY in listOf(0.25f, 0.5f, 0.75f)) {
                drawLine(
                    color = Color(0xFF7D562E),
                    start = Offset(px, py + block.height * offsetY),
                    end = Offset(px + block.width, py + block.height * offsetY),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
        BlockType.ICE -> {
            // Shiny highlight lines
            drawRect(
                color = Color.White,
                topLeft = Offset(px, py),
                size = Size(block.width, block.height),
                style = Stroke(width = 1.5.dp.toPx())
            )
            // Snowflake sparkle detail
            drawLine(
                color = Color.White,
                start = Offset(px + block.width * 0.5f, py + 4f),
                end = Offset(px + block.width * 0.5f, py + block.height - 4f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White,
                start = Offset(px + 4f, py + block.height * 0.5f),
                end = Offset(px + block.width - 4f, py + block.height * 0.5f),
                strokeWidth = 1.dp.toPx()
            )
        }
        BlockType.TNT -> {
            // Yellow warning stripes and "TNT" label
            drawRect(
                color = Color.Black,
                topLeft = Offset(px, py),
                size = Size(block.width, block.height),
                style = Stroke(width = 2.dp.toPx())
            )
            
            // Yellow diagonal strap
            val pathStrap = Path().apply {
                moveTo(px, py + block.height * 0.2f)
                lineTo(px + block.width, py + block.height * 0.7f)
                lineTo(px + block.width, py + block.height * 0.9f)
                lineTo(px, py + block.height * 0.4f)
                close()
            }
            drawPath(pathStrap, color = Color(0xFFFFD700))
        }
    }

    // Freeze overlay shading
    if (block.isFrozen) {
        drawRect(
            color = Color(0x66B2EBF2),
            topLeft = Offset(px, py),
            size = Size(block.width, block.height)
        )
    }
}

// Custom Draw Goblins (Rats) with shielding details
fun DrawScope.drawGoblinRat(cx: Float, cy: Float, radius: Float, bodyColor: Color, health: Float, max: Float) {
    // 1. Draw green goblin/rat body
    drawCircle(
        color = bodyColor,
        radius = radius,
        center = Offset(cx, cy)
    )

    // 2. Draw rat ears
    drawCircle(
        color = bodyColor,
        radius = radius * 0.35f,
        center = Offset(cx - radius * 0.8f, cy - radius * 0.6f)
    )
    drawCircle(
        color = Color(0xFFFF8A80), // Pink inner ear
        radius = radius * 0.18f,
        center = Offset(cx - radius * 0.8f, cy - radius * 0.6f)
    )

    drawCircle(
        color = bodyColor,
        radius = radius * 0.35f,
        center = Offset(cx + radius * 0.8f, cy - radius * 0.6f)
    )
    drawCircle(
        color = Color(0xFFFF8A80),
        radius = radius * 0.18f,
        center = Offset(cx + radius * 0.8f, cy - radius * 0.6f)
    )

    // 3. Red angry glow eyes
    drawCircle(
        color = Color.Red,
        radius = radius * 0.22f,
        center = Offset(cx - radius * 0.35f, cy - radius * 0.1f)
    )
    drawCircle(
        color = Color.Black,
        radius = radius * 0.08f,
        center = Offset(cx - radius * 0.35f, cy - radius * 0.1f)
    )

    drawCircle(
        color = Color.Red,
        radius = radius * 0.22f,
        center = Offset(cx + radius * 0.35f, cy - radius * 0.1f)
    )
    drawCircle(
        color = Color.Black,
        radius = radius * 0.08f,
        center = Offset(cx + radius * 0.35f, cy - radius * 0.1f)
    )

    // Angry brow slant
    drawLine(Color.Black, Offset(cx - radius * 0.55f, cy - radius * 0.35f), Offset(cx - radius * 0.1f, cy - radius * 0.15f), 2.5.dp.toPx())
    drawLine(Color.Black, Offset(cx + radius * 0.55f, cy - radius * 0.35f), Offset(cx + radius * 0.1f, cy - radius * 0.15f), 2.5.dp.toPx())

    // Small snout nose
    drawCircle(
        color = Color(0xFF4E342E),
        radius = radius * 0.12f,
        center = Offset(cx, cy + radius * 0.15f)
    )

    // Snarl mouth line
    drawLine(
        color = Color.Black,
        start = Offset(cx - radius * 0.3f, cy + radius * 0.45f),
        end = Offset(cx + radius * 0.3f, cy + radius * 0.45f),
        strokeWidth = 2.dp.toPx()
    )

    // 4. Mini HP bar on top of goblin
    val pct = (health / max).coerceIn(0f, 1f)
    val barW = radius * 1.6f
    val barH = 4.dp.toPx()
    val bx = cx - barW / 2
    val by = cy - radius - 12.dp.toPx()
    
    // Grey background
    drawRect(
        color = Color.DarkGray,
        topLeft = Offset(bx, by),
        size = Size(barW, barH)
    )
    // Red/Green health fill
    drawRect(
        color = if (pct > 0.4f) Color.Green else Color.Red,
        topLeft = Offset(bx, by),
        size = Size(barW * pct, barH)
    )
}

// Draw lightning bolt
fun DrawScope.drawLightningBolt(lx: Float, ground: Float) {
    val boltPath = Path().apply {
        moveTo(lx, 0f)
        lineTo(lx - 25f, ground * 0.35f)
        lineTo(lx + 20f, ground * 0.55f)
        lineTo(lx - 30f, ground * 0.75f)
        lineTo(lx + 15f, ground * 0.85f)
        lineTo(lx, ground)
    }
    
    // Outer white spark
    drawPath(
        path = boltPath,
        color = Color.White,
        style = Stroke(width = 6.dp.toPx())
    )
    // Inner neon yellow flare
    drawPath(
        path = boltPath,
        color = Color(0xFFFFEB3B),
        style = Stroke(width = 3.dp.toPx())
    )
}

// Draw generic stars for explosion decoration
fun DrawScope.drawStarParticle(x: Float, y: Float, size: Float, color: Color) {
    val starPath = Path().apply {
        moveTo(x, y - size)
        lineTo(x + size * 0.3f, y - size * 0.3f)
        lineTo(x + size, y)
        lineTo(x + size * 0.3f, y + size * 0.3f)
        lineTo(x, y + size)
        lineTo(x - size * 0.3f, y + size * 0.3f)
        lineTo(x - size, y)
        lineTo(x - size * 0.3f, y - size * 0.3f)
        close()
    }
    drawPath(starPath, color)
}
