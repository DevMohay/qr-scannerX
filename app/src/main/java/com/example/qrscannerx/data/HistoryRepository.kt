package com.example.qrscannerx.data

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.example.qrscannerx.model.HistoryItem
import com.example.qrscannerx.model.HistoryItemType

object HistoryRepository {
    private val _historyItems = mutableStateListOf<HistoryItem>()
    val historyItems: SnapshotStateList<HistoryItem> = _historyItems

    fun addScannedItem(content: String) {
        val newItem = HistoryItem(
            content = content,
            type = HistoryItemType.SCANNED
        )
        _historyItems.add(0, newItem) // Add to the beginning
    }

    fun addGeneratedItem(content: String) {
        val newItem = HistoryItem(
            content = content,
            type = HistoryItemType.GENERATED
        )
        _historyItems.add(0, newItem) // Add to the beginning
    }

    fun getScannedItems(): List<HistoryItem> {
        return _historyItems.filter { it.type == HistoryItemType.SCANNED }
    }

    fun getGeneratedItems(): List<HistoryItem> {
        return _historyItems.filter { it.type == HistoryItemType.GENERATED }
    }

    fun clearAll() {
        _historyItems.clear()
    }

    fun clearScanned() {
        val scannedItems = getScannedItems()
        _historyItems.removeAll(scannedItems.toSet())
    }

    fun clearGenerated() {
        val generatedItems = getGeneratedItems()
        _historyItems.removeAll(generatedItems.toSet())
    }
}