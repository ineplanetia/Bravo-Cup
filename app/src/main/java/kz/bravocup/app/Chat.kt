package kz.bravocup.app

import androidx.compose.runtime.*

// Один чат: личный (dm) или групповой чат задания (task)
class Chat(val id: String, val title: String, val kind: String, val peer: String) {
    val messages = mutableStateListOf<Msg>()
    var unread by mutableStateOf(0)
}
