package ar.leveling.system

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF050B16)
private val Panel = Color(0xFF0B1728)
private val Panel2 = Color(0xFF10243A)
private val Cyan = Color(0xFF42C8FF)
private val Blue = Color(0xFF287BFF)
private val Muted = Color(0xFF8DA9C4)
private val White = Color(0xFFEAF6FF)
private val Green = Color(0xFF55E6AE)

data class Quest(
    val title: String,
    val detail: String,
    val target: Int,
    val unit: String,
    val exp: Int,
    val coins: Int,
    val category: String,
    val isRecovery: Boolean = false,
    val progress: Int = 0
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LevelingApp() }
    }
}

@Composable
fun LevelingApp() {
    var experience by remember { mutableIntStateOf(0) }
    var coins by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(1) }
    var completed by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var rank by remember { mutableStateOf("E") }
    var selectedTab by remember { mutableStateOf("SYSTEM") }
    var difficulty by remember { mutableStateOf("Principiante") }
    var onboardingDone by remember { mutableStateOf(false) }
    var showReward by remember { mutableStateOf(false) }
    var lastReward by remember { mutableStateOf("") }

    val initialQuests = remember(difficulty) {
        when (difficulty) {
            "Intermedio" -> listOf(
                Quest("Flexiones", "En series cómodas, descansando entre ellas.", 18, "reps", 35, 18, "FUERZA"),
                Quest("Sentadillas", "Movimiento controlado y rango cómodo.", 30, "reps", 35, 18, "FUERZA"),
                Quest("Caminata activa", "Ritmo que te permita hablar.", 20, "min", 30, 15, "RESISTENCIA"),
                Quest("Plancha", "Detenete si perdés la postura.", 45, "seg", 25, 12, "CORE")
            )
            "Avanzado" -> listOf(
                Quest("Flexiones", "Dividí el total en series con buena técnica.", 30, "reps", 40, 20, "FUERZA"),
                Quest("Sentadillas", "Controlá la bajada y evitá rebotes.", 45, "reps", 40, 20, "FUERZA"),
                Quest("Caminata o trote suave", "Elegí el ritmo según cómo te sientas.", 30, "min", 35, 18, "RESISTENCIA"),
                Quest("Plancha", "Mantené una postura estable.", 60, "seg", 25, 12, "CORE")
            )
            else -> listOf(
                Quest("Flexiones adaptadas", "Podés hacerlas contra una pared o apoyado en una superficie firme.", 8, "reps", 25, 12, "FUERZA"),
                Quest("Sentadillas a silla", "Sentate y levantate de una silla estable.", 10, "reps", 25, 12, "FUERZA"),
                Quest("Caminata", "A un ritmo cómodo, sin exigirte de más.", 10, "min", 25, 12, "RESISTENCIA"),
                Quest("Movilidad", "Mové suavemente hombros, cadera y tobillos.", 5, "min", 20, 10, "RECUPERACIÓN", true)
            )
        }
    }
    var quests by remember(difficulty) { mutableStateOf(initialQuests) }

    fun updateProgress(index: Int, value: Int) {
        val old = quests[index]
        val newValue = value.coerceIn(0, old.target)
        if (old.progress < old.target && newValue == old.target) {
            experience += old.exp
            coins += old.coins
            completed += 1
            val newLevel = (experience / 250) + 1
            if (newLevel > level) level = newLevel
            rank = when (level) { in 1..3 -> "E"; in 4..6 -> "D"; in 7..10 -> "C"; in 11..15 -> "B"; in 16..22 -> "A"; in 23..32 -> "S"; else -> "NACIONAL" }
            lastReward = "+${old.exp} EXP  •  +${old.coins} COINS"
            showReward = true
        }
        quests = quests.toMutableList().also { it[index] = old.copy(progress = newValue) }
    }

    if (!onboardingDone) {
        AwakeningScreen(
            difficulty = difficulty,
            onDifficulty = { difficulty = it },
            onStart = { onboardingDone = true }
        )
    } else {
        Surface(color = Night) {
            Scaffold(
                containerColor = Night,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF081321), contentColor = Cyan) {
                        val items = listOf(
                            Triple("SYSTEM", "Sistema", Icons.Default.Home),
                            Triple("QUEST", "Misiones", Icons.Default.FitnessCenter),
                            Triple("RANK", "Liga", Icons.Default.EmojiEvents),
                            Triple("PLAYER", "Jugador", Icons.Default.Person),
                            Triple("SHOP", "Tienda", Icons.Default.ShoppingBag)
                        )
                        items.forEach { item ->
                            NavigationBarItem(
                                selected = selectedTab == item.first,
                                onClick = { selectedTab = item.first },
                                icon = { Icon(item.third, contentDescription = item.second) },
                                label = { Text(item.second, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Cyan,
                                    selectedTextColor = Cyan,
                                    indicatorColor = Panel2,
                                    unselectedIconColor = Muted,
                                    unselectedTextColor = Muted
                                )
                            )
                        }
                    }
                }
            ) { padding ->
                when (selectedTab) {
                    "QUEST" -> QuestScreen(quests, ::updateProgress, padding)
                    "RANK" -> LeagueScreen(padding)
                    "PLAYER" -> PlayerScreen(level, experience, rank, completed, streak, difficulty, padding)
                    "SHOP" -> ShopScreen(coins, padding)
                    else -> DashboardScreen(level, experience, coins, rank, streak, quests, padding) {
                        selectedTab = "QUEST"
                    }
                }
            }
        }
    }

    if (showReward) {
        AlertDialog(
            onDismissRequest = { showReward = false },
            containerColor = Panel,
            title = { Text("QUEST COMPLETE", color = Green, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Objetivo completado. Recompensa obtenida:", color = White)
                    Text(lastReward, color = Cyan, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("El progreso se suma a tu evolución.", color = Muted)
                }
            },
            confirmButton = {
                TextButton(onClick = { showReward = false }) { Text("RECIBIR", color = Cyan) }
            }
        )
    }
}

@Composable
fun AwakeningScreen(difficulty: String, onDifficulty: (String) -> Unit, onStart: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF102C4A), Night, Color(0xFF030711)))
        ).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("SYSTEM", color = Cyan, fontSize = 14.sp, letterSpacing = 8.sp, fontWeight = FontWeight.Bold)
            Text("¿ESTÁS LISTO
PARA DESPERTAR?", color = White, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Text("Tu progreso comienza con una decisión. Elegí tu punto de partida; el Sistema ajustará tus desafíos gradualmente.", color = Muted, textAlign = TextAlign.Center)
            PanelCard {
                Text("SELECCIONÁ TU NIVEL INICIAL", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                listOf("Principiante", "Intermedio", "Avanzado").forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onDifficulty(option) }.padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = difficulty == option, onClick = { onDifficulty(option) }, colors = RadioButtonDefaults.colors(selectedColor = Cyan))
                        Text(option.uppercase(), color = if (difficulty == option) White else Muted, fontWeight = FontWeight.Bold)
                    }
                }
            }
            NeonButton("INICIAR DESPERTAR", onStart)
            Text("Entrená con técnica. Descansar también es progresar.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun DashboardScreen(level: Int, exp: Int, coins: Int, rank: String, streak: Int, quests: List<Quest>, padding: PaddingValues, onQuests: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("SYSTEM INTERFACE", color = Cyan, letterSpacing = 3.sp, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("PLAYER DASHBOARD", color = White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                }
                RankChip(rank)
            }
        }
        item {
            PanelCard {
                Text("PLAYER STATUS", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("LV. $level", color = White, fontSize = 36.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(12.dp))
                    Text("RANGO $rank", color = Cyan, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                }
                ProgressBar((exp % 250) / 250f)
                Text("$exp EXP TOTAL  •  ${250 - (exp % 250)} EXP PARA SUBIR", color = Muted, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatPill("COINS", coins.toString())
                    StatPill("RACHA", "$streak días")
                    StatPill("QUESTS", quests.count { it.progress >= it.target }.toString())
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("DAILY QUEST", color = White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("24H", color = Cyan, fontWeight = FontWeight.Bold)
            }
            Text("El Sistema ha asignado tus objetivos.", color = Muted, fontSize = 12.sp)
        }
        items(quests.size) { index ->
            val quest = quests[index]
            QuestCard(quest, compact = true, onIncrement = {
                if (quest.progress < quest.target) updateQuestFromCard(index, quest, quests)
            })
        }
        item { NeonButton("VER TODAS LAS MISIONES", onQuests) }
        item { Text("SYSTEM NOTICE  •  La constancia supera a la intensidad.", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
    }
}

private fun updateQuestFromCard(index: Int, quest: Quest, quests: List<Quest>) {
    // El botón de avance detallado está disponible en la pestaña Misiones.
}

@Composable
fun QuestScreen(quests: List<Quest>, onProgress: (Int, Int) -> Unit, padding: PaddingValues) {
    LazyColumn(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
        contentPadding = PaddingValues(vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("DAILY QUEST", color = Cyan, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
            Text("Tus objetivos", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black)
            Text("Completá cada objetivo a tu ritmo y con buena técnica.", color = Muted, fontSize = 12.sp)
        }
        items(quests.size) { index ->
            val quest = quests[index]
            PanelCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(quest.category, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(if (quest.progress >= quest.target) "COMPLETE" else "ACTIVE", color = if (quest.progress >= quest.target) Green else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(quest.title, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(quest.detail, color = Muted, fontSize = 12.sp)
                ProgressBar(quest.progress.toFloat() / quest.target)
                Text("${quest.progress} / ${quest.target} ${quest.unit}", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { onProgress(index, (quest.progress - 1).coerceAtLeast(0)) },
                        enabled = quest.progress > 0,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Muted)
                    ) { Text("−") }
                    OutlinedButton(
                        onClick = { onProgress(index, (quest.progress + 1).coerceAtMost(quest.target)) },
                        enabled = quest.progress < quest.target,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan)
                    ) { Text("+1") }
                    Spacer(Modifier.weight(1f))
                    Text("+${quest.exp} EXP", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("+${quest.coins} C", color = Color(0xFFFFD36A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Text("Si sentís dolor, mareos o malestar, detené la actividad. Podés ajustar el objetivo o descansar.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun LeagueScreen(padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("HUNTER LEAGUE", color = Cyan, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Text("Clasificación", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        PanelCard {
            Text("LIGAS COMPETITIVAS", color = Cyan, fontWeight = FontWeight.Bold)
            Text("La competencia global llegará con cuentas y sincronización online.", color = White)
            Text("Esta versión todavía no publica ni compara resultados entre usuarios.", color = Muted, fontSize = 12.sp)
        }
        PanelCard {
            Text("TU CAMINO", color = Cyan, fontWeight = FontWeight.Bold)
            Text("E  →  D  →  C  →  B  →  A  →  S", color = White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Text("Los rangos se basarán en constancia y progreso verificable, no solamente en volumen de ejercicio.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun PlayerScreen(level: Int, exp: Int, rank: String, completed: Int, streak: Int, difficulty: String, padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("PLAYER PROFILE", color = Cyan, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Text("Cazador", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        PanelCard {
            Text("NIVEL $level  •  RANGO $rank", color = Cyan, fontWeight = FontWeight.Bold)
            ProgressBar((exp % 250) / 250f)
            Text("$exp EXP acumulada", color = Muted, fontSize = 12.sp)
            StatRow("FUERZA", "En desarrollo")
            StatRow("RESISTENCIA", "En desarrollo")
            StatRow("AGILIDAD", "En desarrollo")
            StatRow("DISCIPLINA", "En desarrollo")
            StatRow("CONSTANCIA", "En desarrollo")
        }
        PanelCard {
            StatRow("MISIONES COMPLETADAS", completed.toString())
            StatRow("RACHA ACTUAL", "$streak días")
            StatRow("DIFICULTAD INICIAL", difficulty)
        }
    }
}

@Composable
fun ShopScreen(coins: Int, padding: PaddingValues) {
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("SYSTEM SHOP", color = Cyan, fontSize = 11.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
        Text("Tienda", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        PanelCard {
            Text("SALDO: $coins COINS", color = Color(0xFFFFD36A), fontSize = 18.sp, fontWeight = FontWeight.Black)
            ShopItem("Marco de perfil azul", "Cosmético de perfil", 120)
            ShopItem("Título: Despertado", "Título permanente", 250)
            ShopItem("Tema: Portal", "Personalización visual", 300)
        }
        Text("Los objetos se habilitarán con inventario persistente en la siguiente iteración.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
fun ShopItem(name: String, detail: String, price: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, color = White, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 11.sp)
        }
        Text("$price C", color = Cyan, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(color = Color(0xFF1C3A55))
}

@Composable
fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = White, fontSize = 12.sp)
    }
}

@Composable
fun RankChip(rank: String) {
    Surface(color = Panel2, shape = RoundedCornerShape(10.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = 0.5f))) {
        Text("RANK $rank", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
fun StatPill(label: String, value: String) {
    Column(Modifier.background(Color(0xFF10243A), RoundedCornerShape(9.dp)).padding(10.dp)) {
        Text(label, color = Muted, fontSize = 9.sp)
        Text(value, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ProgressBar(progress: Float) {
    Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0xFF1A3047), RoundedCornerShape(20.dp))) {
        Box(
            Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Blue, Cyan)), RoundedCornerShape(20.dp))
        )
    }
}

@Composable
fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Panel2, Panel)), RoundedCornerShape(15.dp))
            .border(1.dp, Cyan.copy(alpha = 0.22f), RoundedCornerShape(15.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun QuestCard(quest: Quest, compact: Boolean, onIncrement: () -> Unit) {
    PanelCard {
        Text(quest.category, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(quest.title, color = White, fontWeight = FontWeight.Bold)
        ProgressBar(quest.progress.toFloat() / quest.target)
        Text("${quest.progress}/${quest.target} ${quest.unit}", color = Muted, fontSize = 11.sp)
        if (compact) {
            Text("Abrí Misiones para registrar tu progreso.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun NeonButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Blue, contentColor = White),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(label, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
    }
}
