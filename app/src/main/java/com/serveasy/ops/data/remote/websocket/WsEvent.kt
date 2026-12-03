package com.serveasy.ops.data.remote.websocket

import com.google.gson.JsonElement
import com.google.gson.JsonNull

data class WsEvent(
    val type: String = "",
    val data: JsonElement = JsonNull.INSTANCE,
)
