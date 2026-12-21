package kz.bravocup.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val FELT = Color(0xFF1B5E20)
private val RED = Color(0xFFD32F2F)
private val BLACK = Color(0xFF212121)

@Composable
fun PlayingCard(
    c: Card,
    w: Dp = 56.dp,
    h: Dp = 80.dp,
    dim: Boolean = false,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(8.dp)
    val col = if (c.isRed()) RED else BLACK
    val rankSp = (w.value * 0.30f).sp
    val smallSp = (w.value * 0.24f).sp
    var m = Modifier
        .size(w, h)
        .clip(shape)
        .background(Color.White)
        .border(if (highlight) 3.dp else 1.dp, if (highlight) Color(0xFFFFB300) else Color(0xFFBDBDBD), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m) {
        Column(Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(c.rankLabel(), color = col, fontWeight = FontWeight.Bold, fontSize = rankSp, lineHeight = rankSp)
            Text(c.suitSymbol(), color = col, fontSize = smallSp, lineHeight = smallSp)
        }
        Text(c.suitSymbol(), Modifier.align(Alignment.Center), color = col, fontSize = (w.value * 0.55f).sp)
        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 2.dp).rotate(180f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(c.rankLabel(), color = col, fontWeight = FontWeight.Bold, fontSize = rankSp, lineHeight = rankSp)
            Text(c.suitSymbol(), color = col, fontSize = smallSp, lineHeight = smallSp)
        }
        if (dim) Box(Modifier.matchParentSize().background(Color(0x77000000)))
    }
}

@Composable
fun CardBack(w: Dp = 40.dp, h: Dp = 58.dp) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier.size(w, h).clip(shape).background(Color(0xFF1E3A8A)).border(2.dp, Color.White, shape).padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().border(1.dp, Color(0xFF90CAF9), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("B", color = Color(0xFF90CAF9), fontWeight = FontWeight.Bold, fontSize = (w.value * 0.4f).sp)
        }
    }
}

// Появление карты с анимацией (раздача, ход на стол)
@Composable
fun Appear(key: Any, delayMs: Int = 0, content: @Composable () -> Unit) {
    var shown by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { delay(delayMs.toLong()); shown = true }
    AnimatedVisibility(visible = shown, enter = fadeIn() + scaleIn(initialScale = 0.5f) + slideInVertically { -it }) { content() }
}

// Карты веером: если не помещаются в ширину, накладываются друг на друга
@Composable
fun <T> Fan(items: List<T>, cardW: Dp, cardH: Dp, content: @Composable (Int, T) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(cardH)) {
        val n = items.size
        val maxStep = cardW + 6.dp
        val step: Dp = if (n <= 1) 0.dp else minOf(maxStep, (maxWidth - cardW) / (n - 1))
        val total: Dp = if (n == 0) 0.dp else cardW + step * (n - 1)
        val start: Dp = (maxWidth - total) / 2
        items.forEachIndexed { i, item ->
            Box(Modifier.offset(x = start + step * i)) { content(i, item) }
        }
    }
}

@Composable
fun DuelsScreen(onPlayDurak: () -> Unit) {
    Column {
        Text(t("duels"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(t("d_tip"), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth(), border = BorderStroke(2.dp, Color(0xFFAB47BC))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🃏 ${t("d_durak")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(t("d_durak_d"), style = MaterialTheme.typography.bodySmall)
                Button(onClick = onPlayDurak, modifier = Modifier.fillMaxWidth()) { Text(L("Играть", "Ойнау", "Play")) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("♟ ${t("d_soon")}", fontWeight = FontWeight.Bold)
                Text(t("d_soon_d"), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}


private data class DemoRoom(val host: String, val face: String, val players: Int, val joined: Int, val stake: Int, val transfer: Boolean, val cheat: Boolean = false)

private val DEMO_ROOMS = listOf(
    DemoRoom("Алмас", "🧔", 2, 1, 0, false),
    DemoRoom("Айгерим", "👩", 4, 2, 500, true),
    DemoRoom("Тимур", "👨‍🦱", 3, 1, 100, false, true),
    DemoRoom("Диана", "👧", 6, 4, 1000, true),
    DemoRoom("Ерлан", "👴", 8, 5, 5000, true)
)

@Composable
fun Chip(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val bg = if (selected) Color(0xFFAB47BC) else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier.padding(end = 8.dp).clip(shape).background(bg).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(text, color = if (enabled) fg else fg.copy(alpha = 0.4f), fontWeight = FontWeight.Medium) }
}

private fun deckInfo(n: Int): String {
    val d = deckTotal(n)
    return when (d) {
        36 -> L("Колода: 36 карт", "Рамка: 36 карта", "Deck: 36 cards")
        52 -> L("Колода: 52 карты (от двойки)", "Рамка: 52 карта (екіліктен)", "Deck: 52 cards (from 2)")
        else -> L("Колода: 72 карты (две колоды)", "Рамка: 72 карта (екі рамка)", "Deck: 72 cards (two decks)")
    }
}

private fun styleName(transfer: Boolean, cheat: Boolean = false): String {
    val base = if (transfer) L("Переводной", "Аударымды", "With transfer") else L("Подкидной", "Тастамалы", "Classic")
    return if (cheat) "$base 🃏" else base
}

@Composable
fun DurakScreen(st: AppState, onExit: () -> Unit) {
    var solo by remember { mutableStateOf<DurakSettings?>(null) }
    var hostCfg by remember { mutableStateOf<DurakSettings?>(null) }
    var page by remember { mutableStateOf(0) } // 0 меню, 1 создать, 2 найти, 3 комната хоста, 4 подключение по сети
    BackHandler(enabled = solo != null || page != 0) {
        when {
            solo != null -> solo = null
            page == 3 -> { hostCfg = null; page = 1 }
            else -> page = 0
        }
    }
    val s = solo
    val h = hostCfg
    when {
        s != null -> {
            val ctl = remember(s) { LocalCtl(s, listOf(HumanInfo(L("Вы", "Сіз", "You"), "😎")), null) }
            DurakTable(st, ctl, onLeave = { solo = null })
        }
        page == 3 && h != null -> DurakHostRoom(st, h, onBack = { hostCfg = null; page = 1 })
        page == 4 -> DurakJoin(st, onBack = { page = 2 })
        page == 1 -> DurakCreate(st, onBack = { page = 0 }, onStart = { c, lan -> if (lan) { hostCfg = c; page = 3 } else solo = c })
        page == 2 -> DurakFind(st, onBack = { page = 0 }, onJoinNet = { page = 4 }, onStart = { solo = it })
        else -> DurakMenu(onExit, onCreate = { page = 1 }, onFind = { page = 2 })
    }
}

@Composable
fun DurakMenu(onExit: () -> Unit, onCreate: () -> Unit, onFind: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onExit) { Text(t("dk_back")) }
        Text("🃏 ${t("d_durak")}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Text("➕ " + L("Создать игру", "Ойын құру", "Create game"), fontSize = 20.sp)
        }
        OutlinedButton(onClick = onFind, modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Text("🔎 " + L("Найти игру", "Ойын табу", "Find game"), fontSize = 20.sp)
        }
    }
}

@Composable
fun DurakCreate(st: AppState, onBack: () -> Unit, onStart: (DurakSettings, Boolean) -> Unit) {
    var lan by remember { mutableStateOf(false) }
    var players by remember { mutableStateOf(2) }
    var stake by remember { mutableStateOf(0) }
    var transfer by remember { mutableStateOf(false) }
    var cheat by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text(t("dk_back")) }
        Text(L("Создать игру", "Ойын құру", "Create game"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Text(L("С кем играть", "Кіммен ойнау", "Play with"), fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Chip("🤖 " + L("Боты", "Боттар", "Bots"), !lan) { lan = false }
            Chip("📶 " + L("Локальная сеть", "Жергілікті желі", "Local network"), lan) { lan = true }
            Chip("🎲 " + L("Случайные", "Кездейсоқ", "Random"), false, false) {}
            Chip("🔑 " + L("Комната", "Бөлме", "Room"), false, false) {}
        }
        Text(
            if (lan) L("Один телефон раздаёт интернет (точка доступа), остальные подключаются к нему. Свободные места займут боты.",
                "Бір телефон интернет таратады (қолжетімділік нүктесі), қалғандары қосылады. Бос орындарды боттар алады.",
                "One phone shares its hotspot, the others connect to it. Empty seats are filled by bots.")
            else L("Случайные игроки и комнаты появятся после подключения сервера", "Кездейсоқ ойыншылар мен бөлмелер сервер қосылған соң шығады", "Random players and rooms come with the server"),
            style = MaterialTheme.typography.bodySmall
        )

        Text(L("Сколько игроков", "Неше ойыншы", "Players"), fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            for (n in 2..8) Chip("$n", players == n) { players = n }
        }
        Text(deckInfo(players), style = MaterialTheme.typography.bodySmall)

        Text(L("Ставка (монеты)", "Ставка (тиын)", "Stake (coins)"), fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            for (s in listOf(0, 100, 500, 1000, 5000)) Chip(if (s == 0) L("Без ставки", "Ставкасыз", "Free") else "$s", stake == s) { stake = s }
        }
        Text("${L("Баланс", "Баланс", "Balance")}: ${st.balance}", style = MaterialTheme.typography.bodySmall)

        Text(L("Стиль", "Стиль", "Style"), fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Chip(styleName(false), !transfer) { transfer = false }
            Chip(styleName(true), transfer) { transfer = true }
            Chip("🃏 " + L("Жульничество", "Алаяқтық", "Cheating"), cheat) { cheat = !cheat }
        }
        if (cheat) Text(
            L("Можно класть карты не по правилам. Если соперник заметит и нажмёт «Поймал!», карта вернётся к вам + штрафная карта. Ложное обвинение: штраф обвинителю.",
                "Ережесіз карта тастауға болады. Қарсылас байқап «Ұстадым!» басса, карта қайтады + айып картасы. Жалған айыптау: айыппұл айыптаушыға.",
                "You may play cards against the rules. If caught with \"Caught!\", the card returns + penalty card. False accusation: penalty for the accuser."),
            style = MaterialTheme.typography.bodySmall
        )
        if (stake > 0) Text(
            L("Победители делят банк за вычетом комиссии 10%. Проигравший теряет ставку.",
                "Жеңімпаздар банкті 10% комиссиямен бөледі. Ұтылған ставкасын жоғалтады.",
                "Winners share the pot minus 10% fee. The loser loses the stake."),
            style = MaterialTheme.typography.bodySmall
        )
        if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                val cfg = DurakSettings(players, stake, transfer, cheat)
                if (lan) onStart(cfg, true)
                else if (st.duelStake(stake, L("Дурак", "Дурак", "Durak"))) onStart(cfg, false)
                else msg = L("Не хватает монет", "Тиын жеткіліксіз", "Not enough coins")
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (lan) "📶 " + L("Создать комнату", "Бөлме құру", "Create room") else "▶ " + L("Начать", "Бастау", "Start")) }
    }
}

@Composable
fun DurakFind(st: AppState, onBack: () -> Unit, onJoinNet: () -> Unit, onStart: (DurakSettings) -> Unit) {
    var msg by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text(t("dk_back")) }
        Text(L("Найти игру", "Ойын табу", "Find game"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Button(onClick = onJoinNet, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("📶 " + L("Подключиться по сети", "Желі арқылы қосылу", "Join over network"))
        }
        Text(
            L("Ниже демо-комнаты с ботами. Игры настоящих людей из интернета появятся после подключения сервера.",
                "Төменде боттармен демо бөлмелер. Интернеттегі нақты адамдардың ойындары сервер қосылған соң шығады.",
                "Below are demo rooms with bots. Real online games will appear once the server is connected."),
            style = MaterialTheme.typography.bodySmall
        )
        if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
        for (r in DEMO_ROOMS) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${r.face} ${r.host} · ${styleName(r.transfer, r.cheat)}", fontWeight = FontWeight.Bold)
                    Text(
                        "${L("Ставка", "Ставка", "Stake")}: ${if (r.stake == 0) L("нет", "жоқ", "none") else r.stake.toString()} · " +
                            "${L("Игроков", "Ойыншы", "Players")}: ${r.joined}/${r.players} · ${deckInfo(r.players)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = {
                        if (st.duelStake(r.stake, L("Дурак", "Дурак", "Durak"))) onStart(DurakSettings(r.players, r.stake, r.transfer, r.cheat))
                        else msg = L("Не хватает монет", "Тиын жеткіліксіз", "Not enough coins")
                    }, modifier = Modifier.fillMaxWidth()) { Text(L("Войти", "Кіру", "Join")) }
                }
            }
        }
    }
}

// Комната хоста: ждём игроков по сети, потом начинаем
@Composable
fun DurakHostRoom(st: AppState, cfg: DurakSettings, onBack: () -> Unit) {
    val hostName = L("Хост", "Хост", "Host")
    val server = remember { DurakServer().also { it.maxPeers = cfg.players - 1; it.hostName = hostName; it.start() } }
    DisposableEffect(Unit) { onDispose { server.close() } }
    var ctl by remember { mutableStateOf<LocalCtl?>(null) }
    var msg by remember { mutableStateOf("") }
    val ips = remember { localIps() }
    val c = ctl
    if (c != null) {
        DurakTable(st, c, onLeave = onBack)
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onBack) { Text(t("dk_back")) }
        Text("📶 " + L("Комната", "Бөлме", "Room"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            L("1. Включите на этом телефоне раздачу интернета (точку доступа).\n2. На втором телефоне подключитесь к этой сети Wi-Fi.\n3. Там откройте Дурак → Найти игру → Подключиться по сети.\nМожно и без точки доступа, если оба телефона в одной Wi-Fi сети: тогда введите адрес ниже.",
                "1. Бұл телефонда интернет тарату (қолжетімділік нүктесі) қосыңыз.\n2. Екінші телефонда осы Wi-Fi желісіне қосылыңыз.\n3. Онда Дурак → Ойын табу → Желі арқылы қосылу.\nЕкі телефон бір Wi-Fi желісінде болса, нүктесіз де болады: төмендегі мекенжайды енгізіңіз.",
                "1. Turn on the hotspot on this phone.\n2. Connect the other phone to this Wi-Fi.\n3. There open Durak → Find game → Join over network.\nIt also works on a shared Wi-Fi: enter the address below."),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            "${L("Адрес для подключения", "Қосылу мекенжайы", "Address")}: " + (if (ips.isEmpty()) "?" else ips.joinToString("  /  ")),
            fontWeight = FontWeight.Bold
        )
        Text("${L("Игроки в комнате", "Бөлмедегі ойыншылар", "Players in room")} (${server.names.size}/${cfg.players}):", fontWeight = FontWeight.Bold)
        for (nm in server.names) Text("• $nm")
        if (server.error.isNotEmpty()) Text(server.error, color = MaterialTheme.colorScheme.error)
        if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
        Text(
            L("Пустые места займут боты. ${deckInfo(cfg.players)}", "Бос орындарды боттар алады. ${deckInfo(cfg.players)}", "Empty seats go to bots. ${deckInfo(cfg.players)}"),
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = {
                if (st.duelStake(cfg.stake, L("Дурак", "Дурак", "Durak"))) {
                    val peers = server.freeze()
                    val humans = listOf(HumanInfo(hostName, "😎")) + peers.map { HumanInfo(it.name, it.face) }
                    ctl = LocalCtl(cfg, humans, server)
                } else msg = L("Не хватает монет", "Тиын жеткіліксіз", "Not enough coins")
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("▶ " + L("Начать игру", "Ойынды бастау", "Start game")) }
    }
}

// Подключение к чужой комнате по сети
@Composable
fun DurakJoin(st: AppState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var ip by remember { mutableStateOf(gatewayIp(ctx)) }
    var name by remember { mutableStateOf(L("Игрок", "Ойыншы", "Player") + Random.nextInt(10, 99)) }
    var client by remember { mutableStateOf<DurakClient?>(null) }
    val holder = remember { mutableListOf<DurakClient>() }
    DisposableEffect(Unit) { onDispose { holder.forEach { it.close() } } }
    val cl = client

    if (cl == null) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onBack) { Text(t("dk_back")) }
            Text("📶 " + L("Подключиться по сети", "Желі арқылы қосылу", "Join over network"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                L("Подключитесь к Wi-Fi (точке доступа) телефона-хоста. Адрес хоста обычно подставляется сам. Если нет, введите адрес с его экрана.",
                    "Хост телефонның Wi-Fi желісіне (қолжетімділік нүктесіне) қосылыңыз. Мекенжай әдетте өзі шығады. Болмаса, оның экранындағы мекенжайды енгізіңіз.",
                    "Connect to the host phone's Wi-Fi (hotspot). The host address is usually filled in. If not, enter the address from its screen."),
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(value = ip, onValueChange = { ip = it.trim() }, label = { Text(L("Адрес хоста", "Хост мекенжайы", "Host address")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = name, onValueChange = { name = it.take(14) }, label = { Text(L("Ваше имя", "Атыңыз", "Your name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val face = listOf("🙂", "😄", "🤠", "😺", "🦊", "🐼", "🐯", "🦁").random()
                    val nc = DurakClient(ip, DURAK_PORT, name.ifBlank { "Player" }, face)
                    holder.add(nc)
                    client = nc
                    nc.connect()
                },
                enabled = ip.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(L("Подключиться", "Қосылу", "Connect")) }
        }
        return
    }

    // оплата ставки в начале каждой игры
    LaunchedEffect(cl.startCount) {
        val c = cl.cfg
        if (cl.startCount > 0 && c != null && !st.duelStake(c.stake, L("Дурак", "Дурак", "Durak"))) {
            cl.close()
            cl.fail(L("Не хватает монет для ставки", "Ставкаға тиын жеткіліксіз", "Not enough coins for the stake"))
        }
    }

    when (cl.phase) {
        2 -> DurakTable(st, remember(cl) { RemoteCtl(cl) }, onLeave = onBack)
        3 -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("⚠ " + cl.error, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            Button(onClick = { cl.close(); client = null; onBack() }) { Text(t("dk_back")) }
        }
        else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { cl.close(); client = null }) { Text(t("dk_back")) }
            Text(
                if (cl.phase == 0) L("Подключаюсь...", "Қосылып жатыр...", "Connecting...")
                else L("Вы в комнате. Ждём, пока хост начнёт игру", "Сіз бөлмедесіз. Хост ойынды бастағанша күтеміз", "You are in the room. Waiting for the host to start"),
                fontWeight = FontWeight.Bold
            )
            for (nm in cl.lobby) Text("• $nm")
        }
    }
}

@Composable
fun DurakTable(st: AppState, ctl: TableCtl, onLeave: () -> Unit) {
    // боты ходят только там, где запущена игра (против ботов или у хоста)
    if (ctl is LocalCtl) {
        val g = ctl.game
        LaunchedEffect(ctl.tick, g) {
            if (g.cheatByHuman() && g.hasBots() && !g.over) {
                delay(1300)
                g.botCatchTry()
                ctl.refresh()
            } else if (g.botPending()) {
                delay(if (g.cheatByBot()) 3200 else 850)
                g.botStep()
                ctl.refresh()
            }
        }
        // 40 секунд без хода: игрок выходит из игры
        LaunchedEffect(ctl.tick, g) {
            val a = g.actor()
            if (!g.over && a >= 0 && g.isHuman(a)) {
                for (sec in 40 downTo 1) { ctl.pushIdle(sec); delay(1000) }
                ctl.kick(a)
            } else if (g.idleLeft != 0) ctl.pushIdle(0)
        }
    }
    val v = ctl.view
    if (ctl is LocalCtl && ctl.kicked) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "⏱ " + L("Вы вышли из игры: 40 секунд без действий", "Сіз ойыннан шықтыңыз: 40 секунд әрекетсіз", "You left the game: 40 seconds without action"),
                fontWeight = FontWeight.Bold
            )
            Button(onClick = onLeave) { Text(t("dk_back")) }
        }
    } else if (v == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(L("Загрузка...", "Жүктелуде...", "Loading...")) }
    } else {
        DurakTableBody(st, v, ctl, onLeave)
    }
}

@Composable
fun DurakTableBody(st: AppState, v: DurakView, ctl: TableCtl, onLeave: () -> Unit) {
    var paidGame by remember { mutableStateOf(-1) }
    var payText by remember(v.gameId) { mutableStateOf("") }
    var msg by remember(v.gameId) { mutableStateOf("") }
    var sneaky by remember(v.gameId) { mutableStateOf(false) }
    val title = L("Дурак", "Дурак", "Durak")

    // цвет стола медленно меняется
    val feltList = listOf(Color(0xFF1B5E20), Color(0xFF0D47A1), Color(0xFF4A148C), Color(0xFF004D40), Color(0xFF6D1B1B))
    var feltIdx by remember { mutableStateOf(Random.nextInt(feltList.size)) }
    LaunchedEffect(Unit) { while (true) { delay(45_000); feltIdx = (feltIdx + 1) % feltList.size } }
    val felt by animateColorAsState(feltList[feltIdx], tween(8000), label = "felt")

    LaunchedEffect(v.gameId, v.over) {
        if (v.over && paidGame != v.gameId) {
            paidGame = v.gameId
            val n = v.n
            val stake = v.stake
            if (v.result == 3) {
                st.duelPayout(stake, title)
                if (stake > 0) payText = L("Ставка возвращена: +$stake", "Ставка қайтарылды: +$stake", "Stake refunded: +$stake")
                Sound.ok()
            } else if (v.result == 1) {
                if (stake > 0) {
                    val pool = stake * n * 90 / 100
                    val share = pool / (n - 1)
                    st.duelPayout(share, title, (stake * n - pool) / (n - 1))
                    payText = L("Выигрыш: +$share", "Ұтыс: +$share", "Winnings: +$share")
                }
                Sound.win()
            } else {
                if (stake > 0) payText = L("Ставка потеряна: -$stake", "Ставка жоғалды: -$stake", "Stake lost: -$stake")
                Sound.bad()
            }
        }
    }

    fun act(a: DAct) { if (ctl.send(a)) Sound.tap() else Sound.bad() }

    val sneakyOn = sneaky && v.cheat
    val others = (1 until v.n).map { (v.me + it) % v.n }

    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(felt).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onLeave) { Text(t("dk_back"), color = Color.White) }
            Text(
                "${t("d_durak")} · ${styleName(v.transfer, v.cheat)}" + if (v.stake > 0) " · ${v.stake}" else "",
                Modifier.weight(1f), color = Color.White, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
            )
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 2.dp)) {
                Text(
                    v.trumpCard.suitSymbol(),
                    color = if (v.trump == 1 || v.trump == 2) RED else BLACK,
                    fontSize = 22.sp, fontWeight = FontWeight.Bold
                )
            }
        }

        // соперники
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in others) {
                val role = when {
                    v.outs[i] -> "✅"
                    i == v.defender -> "🛡"
                    i == v.attacker -> "⚔"
                    else -> " "
                }
                val shape = RoundedCornerShape(10.dp)
                val pulse by animateFloatAsState(if (v.acting == i) 1.12f else 1f, label = "pulse")
                Column(
                    Modifier.weight(1f).scale(pulse).clip(shape)
                        .border(if (v.acting == i) 2.dp else 0.dp, if (v.acting == i) Color(0xFFFFB300) else Color.Transparent, shape)
                        .background(Color(0x22000000)).padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(v.faces[i], fontSize = 24.sp)
                    Text(v.names[i], color = Color.White, fontSize = 10.sp, maxLines = 1)
                    Text("🂠 ${v.counts[i]} $role", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // колода + стол
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(92.dp).height(72.dp)) {
                if (v.deckSize > 0) {
                    Box(Modifier.offset(x = 30.dp, y = 5.dp).rotate(90f)) { PlayingCard(v.trumpCard, 44.dp, 62.dp) }
                    Box(Modifier.offset(x = 0.dp, y = 5.dp)) { CardBack(44.dp, 62.dp) }
                    Text(
                        "${v.deckSize}", Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = 24.dp),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp
                    )
                } else {
                    Text(v.trumpCard.suitSymbol(), Modifier.align(Alignment.Center), color = Color.White, fontSize = 40.sp)
                }
            }
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (rowPairs in v.table.chunked(3)) {
                    Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (pair in rowPairs) {
                            Box(Modifier.size(50.dp + 12.dp, 72.dp + 12.dp)) {
                                Appear(pair.first) { PlayingCard(pair.first, 50.dp, 72.dp) }
                                val d = pair.second
                                if (d != null) Box(Modifier.offset(x = 12.dp, y = 12.dp)) { Appear(d) { PlayingCard(d, 50.dp, 72.dp) } }
                            }
                        }
                    }
                }
            }
        }

        if (v.event.isNotEmpty()) Text(
            v.event, Modifier.fillMaxWidth(), color = Color(0xFFFFEE58), textAlign = TextAlign.Center, fontSize = 13.sp
        )
        Text(
            statusOf(v), Modifier.fillMaxWidth(), color = Color.White, textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold, fontSize = 15.sp
        )

        if (!v.over && v.acting == v.me && v.idle in 1..40) Text(
            "⏱ ${v.idle}", Modifier.fillMaxWidth(), color = if (v.idle <= 10) Color(0xFFFF8A80) else Color.White,
            textAlign = TextAlign.Center, fontWeight = FontWeight.Bold
        )
        if (v.cheat && !v.over) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                Button(
                    onClick = { sneaky = !sneaky },
                    colors = ButtonDefaults.buttonColors(containerColor = if (sneakyOn) Color(0xFF6A1B9A) else Color(0xFF455A64))
                ) { Text("🃏 " + L("Жульничать", "Алдау", "Cheat") + if (sneakyOn) ": ✓" else "") }
                Button(
                    onClick = { act(DAct("catch")) },
                    enabled = v.canCatch,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B))
                ) { Text("👀 " + L("Поймал!", "Ұстадым!", "Caught!")) }
            }
        }
        if (v.showTake || v.canPass) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                if (v.showTake) Button(
                    onClick = { act(DAct("take")) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) { Text(L("Беру", "Аламын", "Take")) }
                if (v.canPass) Button(
                    onClick = { act(DAct("pass")) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300), contentColor = Color.Black)
                ) { Text(if (v.taking) t("dk_ready") else t("dk_pass")) }
            }
        }

        if (v.over) {
            if (payText.isNotEmpty()) Text(payText, Modifier.fillMaxWidth(), color = Color(0xFFFFEE58), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            if (msg.isNotEmpty()) Text(msg, Modifier.fillMaxWidth(), color = Color(0xFFFFCDD2), textAlign = TextAlign.Center)
            if (!ctl.canAgain) Text(
                L("Ждём, пока хост начнёт новую игру", "Хост жаңа ойын бастағанша күтеміз", "Waiting for the host to start a new game"),
                Modifier.fillMaxWidth(), color = Color.White, textAlign = TextAlign.Center
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                if (ctl.canAgain) Button(onClick = {
                    if (st.duelStake(v.stake, title)) ctl.again()
                    else msg = L("Не хватает монет", "Тиын жеткіліксіз", "Not enough coins")
                }) { Text("🔄 " + L("Ещё раз", "Қайта", "Again")) }
                OutlinedButton(onClick = onLeave) { Text(L("В меню", "Мәзірге", "Menu"), color = Color.White) }
            }
        }

        val myRole = when {
            v.outs[v.me] -> "✅"
            v.defender == v.me -> "🛡"
            v.attacker == v.me -> "⚔"
            else -> ""
        }
        Text(
            "${v.faces[v.me]} ${t("dk_my")} (${v.hand.size}) $myRole", color = Color.White,
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold
        )
        Fan(v.hand, 62.dp, 90.dp) { i, c ->
            Appear(v.gameId, minOf(i, 5) * 100) {
                PlayingCard(c, 62.dp, 90.dp) {
                    act(DAct(if (sneakyOn) "cheat" else "play", c))
                }
            }
        }
    }
}
