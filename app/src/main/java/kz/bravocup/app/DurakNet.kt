package kz.bravocup.app

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

const val DURAK_PORT = 5050

// ---------- сериализация ----------
private fun cardJ(c: Card) = JSONArray().put(c.suit).put(c.rank)
private fun cardOf(a: JSONArray) = Card(a.getInt(0), a.getInt(1))
private fun JSONArray.strings() = List(length()) { getString(it) }
private fun JSONArray.ints() = List(length()) { getInt(it) }
private fun JSONArray.bools() = List(length()) { getBoolean(it) }

fun DurakView.toJson(): JSONObject {
    val o = JSONObject()
    o.put("n", n).put("me", me)
    o.put("names", JSONArray(names)).put("faces", JSONArray(faces))
    o.put("counts", JSONArray(counts)).put("outs", JSONArray(outs))
    o.put("hand", JSONArray().also { a -> hand.forEach { a.put(cardJ(it)) } })
    o.put("playable", JSONArray(playable))
    o.put("table", JSONArray().also { a ->
        table.forEach { p -> a.put(JSONArray().put(cardJ(p.first)).put(p.second?.let { cardJ(it) } ?: JSONObject.NULL)) }
    })
    o.put("deckSize", deckSize).put("trump", cardJ(trumpCard))
    o.put("attacker", attacker).put("defender", defender).put("taking", taking)
    o.put("over", over).put("result", result).put("acting", acting)
    o.put("canPass", canPass).put("showTake", showTake).put("canCatch", canCatch)
    o.put("event", event).put("transfer", transfer).put("cheat", cheat).put("stake", stake)
    o.put("unbeaten", unbeaten).put("gameId", gameId).put("idle", idle)
    return o
}

fun durakViewFromJson(o: JSONObject): DurakView {
    val tb = o.getJSONArray("table")
    val table = List(tb.length()) {
        val p = tb.getJSONArray(it)
        cardOf(p.getJSONArray(0)) to (if (p.isNull(1)) null else cardOf(p.getJSONArray(1)))
    }
    val hd = o.getJSONArray("hand")
    return DurakView(
        o.getInt("n"), o.getInt("me"),
        o.getJSONArray("names").strings(), o.getJSONArray("faces").strings(),
        o.getJSONArray("counts").ints(), o.getJSONArray("outs").bools(),
        List(hd.length()) { cardOf(hd.getJSONArray(it)) }, o.getJSONArray("playable").bools(),
        table, o.getInt("deckSize"), cardOf(o.getJSONArray("trump")),
        o.getInt("attacker"), o.getInt("defender"), o.getBoolean("taking"),
        o.getBoolean("over"), o.getInt("result"), o.getInt("acting"),
        o.getBoolean("canPass"), o.getBoolean("showTake"), o.getBoolean("canCatch"),
        o.getString("event"), o.getBoolean("transfer"), o.getBoolean("cheat"), o.getInt("stake"),
        o.getInt("unbeaten"), o.getInt("gameId"), o.optInt("idle", 0)
    )
}

private fun cfgJ(c: DurakSettings) = JSONObject()
    .put("players", c.players).put("stake", c.stake).put("transfer", c.transfer).put("cheat", c.cheat)

private fun cfgOf(o: JSONObject) = DurakSettings(o.getInt("players"), o.getInt("stake"), o.getBoolean("transfer"), o.getBoolean("cheat"))

// ---------- адреса ----------
fun localIps(): List<String> = try {
    NetworkInterface.getNetworkInterfaces().toList().flatMap { ni ->
        if (ni.isUp && !ni.isLoopback) ni.inetAddresses.toList().filter { it is Inet4Address }.map { it.hostAddress ?: "" }
        else emptyList()
    }.filter { it.isNotEmpty() }
} catch (e: Exception) { emptyList() }

// Адрес раздающего телефона: когда подключаешься к чужой точке доступа, это шлюз
@Suppress("DEPRECATION")
fun gatewayIp(ctx: Context): String = try {
    val wm = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    val g = wm.dhcpInfo.gateway
    if (g == 0) "" else "${g and 255}.${(g shr 8) and 255}.${(g shr 16) and 255}.${(g shr 24) and 255}"
} catch (e: Exception) { "" }

// ---------- сервер (хост) ----------
class DurakServer(private val port: Int = DURAK_PORT) {
    class Peer(val sock: Socket) {
        var name = ""
        var face = ""
        @Volatile var seat = 0
        @Volatile var alive = true
        @Volatile var joined = false
        val writer: BufferedWriter = sock.getOutputStream().bufferedWriter(Charsets.UTF_8)
    }

    val peers = CopyOnWriteArrayList<Peer>()
    var names by mutableStateOf(listOf<String>())
    var error by mutableStateOf("")
    var hostName = "Host"
    @Volatile var maxPeers = 7
    @Volatile var started = false
    var onAction: ((Int, DAct) -> Unit)? = null
    var onLeave: ((Int) -> Unit)? = null
    private val sender = Executors.newSingleThreadExecutor()
    private var ss: ServerSocket? = null
    private val lock = Any()

    fun start() {
        names = listOf(hostName)
        Thread {
            try {
                val s = ServerSocket()
                s.reuseAddress = true
                s.bind(InetSocketAddress(port))
                ss = s
                while (!s.isClosed) {
                    val c = s.accept()
                    Thread { serve(c) }.start()
                }
            } catch (e: Exception) {
                if (ss?.isClosed != true) error = L("Не удалось открыть порт $port", "$port портын ашу мүмкін болмады", "Cannot open port $port")
            }
        }.also { it.isDaemon = true }.start()
    }

    private fun serve(c: Socket) {
        val peer = Peer(c)
        try {
            val r = c.getInputStream().bufferedReader(Charsets.UTF_8)
            val hello = JSONObject(r.readLine() ?: return)
            val full = synchronized(lock) {
                if (started || peers.size >= maxPeers) true
                else {
                    peer.name = hello.optString("name", "Player").take(14)
                    peer.face = hello.optString("face", "🙂")
                    peer.joined = true
                    peers.add(peer)
                    false
                }
            }
            if (full) { sendTo(peer, JSONObject().put("t", "full")); return }
            refreshLobby()
            while (true) {
                val line = r.readLine() ?: break
                val o = JSONObject(line)
                if (o.optString("t") == "act") {
                    val card = if (o.has("s")) Card(o.getInt("s"), o.getInt("r")) else null
                    onAction?.invoke(peer.seat, DAct(o.getString("a"), card))
                }
            }
        } catch (e: Exception) {
        } finally {
            peer.alive = false
            if (peer.joined) {
                if (started) onLeave?.invoke(peer.seat)
                else { peers.remove(peer); refreshLobby() }
            }
            try { c.close() } catch (e: Exception) { }
        }
    }

    private fun refreshLobby() {
        val list = listOf(hostName) + peers.map { it.name }
        names = list
        val msg = JSONObject().put("t", "lobby").put("names", JSONArray(list))
        peers.forEach { sendTo(it, msg) }
    }

    fun sendTo(p: Peer, o: JSONObject) {
        sender.execute {
            try {
                p.writer.write(o.toString()); p.writer.write("\n"); p.writer.flush()
            } catch (e: Exception) { }
        }
    }

    // после этого новые игроки не принимаются; возвращает тех, кто в комнате
    fun freeze(): List<Peer> = synchronized(lock) {
        started = true
        peers.toList().filter { it.alive }.also { l -> l.forEachIndexed { i, p -> p.seat = i + 1 } }
    }

    fun announceStart(cfg: DurakSettings) {
        for (p in peers) if (p.alive) sendTo(p, JSONObject().put("t", "start").put("seat", p.seat).put("cfg", cfgJ(cfg)))
    }

    fun broadcast(game: DurakGame) {
        for (p in peers) if (p.alive) sendTo(p, JSONObject().put("t", "view").put("v", game.viewFor(p.seat).toJson()))
    }

    // выгнать игрока за бездействие
    fun kick(seat: Int) {
        val p = peers.firstOrNull { it.seat == seat && it.alive } ?: return
        sendTo(p, JSONObject().put("t", "kicked"))
        sender.execute { try { p.sock.close() } catch (e: Exception) { } }
    }

    fun aliveSeats(): Set<Int> = peers.filter { it.alive }.map { it.seat }.toSet()

    fun close() {
        try { ss?.close() } catch (e: Exception) { }
        peers.forEach { try { it.sock.close() } catch (e: Exception) { } }
        sender.shutdown()
    }
}

// ---------- клиент ----------
class DurakClient(private val host: String, private val port: Int, private val name: String, private val face: String) {
    var phase by mutableStateOf(0) // 0 подключение, 1 комната, 2 игра, 3 ошибка
    var lobby by mutableStateOf(listOf<String>())
    var cfg by mutableStateOf<DurakSettings?>(null)
    var view by mutableStateOf<DurakView?>(null)
    var error by mutableStateOf("")
    var startCount by mutableStateOf(0)
    @Volatile private var closed = false
    private var sock: Socket? = null
    private var writer: BufferedWriter? = null
    private val sender = Executors.newSingleThreadExecutor()

    fun connect() {
        Thread {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(host, port), 6000)
                sock = s
                writer = s.getOutputStream().bufferedWriter(Charsets.UTF_8)
                write(JSONObject().put("t", "hello").put("name", name).put("face", face))
                phase = 1
                val r = s.getInputStream().bufferedReader(Charsets.UTF_8)
                while (true) {
                    val line = r.readLine() ?: break
                    val o = JSONObject(line)
                    when (o.optString("t")) {
                        "lobby" -> lobby = o.getJSONArray("names").strings()
                        "full" -> fail(L("Комната занята или игра уже началась", "Бөлме толы немесе ойын басталған", "Room is full or the game has started"))
                        "start" -> { cfg = cfgOf(o.getJSONObject("cfg")); startCount++; phase = 2 }
                        "view" -> view = durakViewFromJson(o.getJSONObject("v"))
                        "kicked" -> { closed = true; fail(L("Вы вышли из игры: 40 секунд без действий", "Сіз ойыннан шықтыңыз: 40 секунд әрекетсіз", "You left the game: 40 seconds without action")) }
                    }
                }
                if (!closed) fail(L("Хост отключился", "Хост ажыратылды", "Host disconnected"))
            } catch (e: Exception) {
                if (!closed) fail(L("Не удалось подключиться к $host", "$host қосыла алмады", "Cannot connect to $host"))
            }
        }.also { it.isDaemon = true }.start()
    }

    fun fail(msg: String) { error = msg; phase = 3 }

    private fun write(o: JSONObject) {
        sender.execute {
            try { writer?.write(o.toString()); writer?.write("\n"); writer?.flush() } catch (e: Exception) { }
        }
    }

    fun send(a: DAct): Boolean {
        val o = JSONObject().put("t", "act").put("a", a.kind)
        a.card?.let { o.put("s", it.suit).put("r", it.rank) }
        write(o)
        return true
    }

    fun close() {
        closed = true
        try { sock?.close() } catch (e: Exception) { }
        sender.shutdown()
    }
}

// ---------- контроллеры стола ----------
interface TableCtl {
    val view: DurakView?
    val canAgain: Boolean
    fun send(a: DAct): Boolean
    fun again()
}

// Игра запущена на этом телефоне (против ботов или как хост сетевой игры)
class LocalCtl(
    val cfg: DurakSettings,
    private val humans: List<HumanInfo>,
    private val server: DurakServer?
) : TableCtl {
    private var gameNo = 1
    var game = DurakGame(cfg, humans, gameNo)
        private set
    override var view: DurakView? by mutableStateOf(game.viewFor(0))
        private set
    var tick by mutableStateOf(0)
        private set
    override val canAgain = true
    var kicked by mutableStateOf(false)
        private set

    init {
        server?.let { s ->
            val main = Handler(Looper.getMainLooper())
            s.onAction = { seat, a -> main.post { apply(seat, a) } }
            s.onLeave = { seat -> main.post { game.dropHuman(seat); refresh() } }
            s.announceStart(cfg)
            s.broadcast(game)
        }
    }

    fun refresh() {
        view = game.viewFor(0)
        server?.broadcast(game)
        tick++
    }

    // обновить таймер хода без перезапуска ботов
    fun pushIdle(s: Int) {
        game.idleLeft = s
        view = game.viewFor(0)
        server?.broadcast(game)
    }

    // игрок 40 секунд ничего не делал: он выходит из игры, дальше за него ходит бот
    fun kick(seat: Int) {
        if (seat == 0) kicked = true else server?.kick(seat)
        game.dropHuman(seat)
        game.idleLeft = 0
        refresh()
    }

    fun apply(seat: Int, a: DAct): Boolean {
        if (!game.isHuman(seat)) return false
        val c = a.card
        val ok = when (a.kind) {
            "play" -> c != null && game.play(seat, c)
            "take" -> game.take(seat)
            "pass" -> game.pass(seat)
            "cheat" -> c != null && game.cheatPlay(seat, c)
            "catch" -> game.catchCall(seat)
            else -> false
        }
        if (ok) refresh()
        return ok
    }

    override fun send(a: DAct) = apply(0, a)

    override fun again() {
        gameNo++
        val g = DurakGame(cfg, humans, gameNo)
        server?.let { s ->
            val alive = s.aliveSeats()
            g.humanSeats.retainAll(alive + 0)
            s.announceStart(cfg)
        }
        game = g
        refresh()
    }
}

// Игра идёт на телефоне хоста, этот телефон только показывает стол и отправляет ходы
class RemoteCtl(private val client: DurakClient) : TableCtl {
    override val view: DurakView? get() = client.view
    override val canAgain = false
    override fun send(a: DAct) = client.send(a)
    override fun again() {}
}
