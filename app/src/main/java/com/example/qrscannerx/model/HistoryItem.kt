package com.example.qrscannerx.model

import java.util.Date

data class HistoryItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val content: String,
    val timestamp: Date = Date(),
    val type: HistoryItemType
)

enum class HistoryItemType {
    SCANNED,
    GENERATED
}