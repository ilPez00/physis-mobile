package xyz.physis.mobile.model

import com.google.gson.annotations.SerializedName

data class Endpoint(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val token: String = "",
    val type: String = "physis",   // physis | hermes | opencode | ssh
    val priority: Int = 0
)
