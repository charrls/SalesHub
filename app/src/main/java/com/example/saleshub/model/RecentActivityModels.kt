package com.example.saleshub.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.SimpleDateFormat
import java.util.*

enum class ActivityType {
    SALE, PRODUCT_ADDED, PRODUCT_OUT_OF_STOCK, CLIENT_ADDED, CLIENT_UPDATED, STOCK_UPDATED
}

data class RecentActivity(
    val id: String,
    val type: ActivityType,
    val title: String,
    val description: String,
    val timestamp: Long,
    val relatedData: Map<String, Any> = emptyMap()
) {
    val formattedTime: String
        get() {
            val now = System.currentTimeMillis()
            val diff = now - timestamp

            return when {
                diff < 60_000 -> "Hace menos de 1 min"
                diff < 3600_000 -> "Hace ${diff / 60_000} min"
                diff < 86400_000 -> "Hace ${diff / 3600_000}h"
                else -> {
                    val sdf = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())
                    sdf.format(Date(timestamp))
                }
            }
        }

    val icon: ImageVector
        get() = when (type) {
            ActivityType.SALE -> Icons.Default.ShoppingCart
            ActivityType.PRODUCT_ADDED -> Icons.Default.Add
            ActivityType.PRODUCT_OUT_OF_STOCK -> Icons.Default.Warning
            ActivityType.CLIENT_ADDED -> Icons.Default.PersonAdd
            ActivityType.CLIENT_UPDATED -> Icons.Default.Edit
            ActivityType.STOCK_UPDATED -> Icons.Default.Inventory
        }

    val iconColor: androidx.compose.ui.graphics.Color
        get() = when (type) {
            ActivityType.SALE -> androidx.compose.ui.graphics.Color(0xFF10B981)
            ActivityType.PRODUCT_ADDED -> androidx.compose.ui.graphics.Color(0xFF6366F1)
            ActivityType.PRODUCT_OUT_OF_STOCK -> androidx.compose.ui.graphics.Color(0xFFEF4444)
            ActivityType.CLIENT_ADDED -> androidx.compose.ui.graphics.Color(0xFF14B8A6)
            ActivityType.CLIENT_UPDATED -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
            ActivityType.STOCK_UPDATED -> androidx.compose.ui.graphics.Color(0xFF8B5CF6)
        }
}

data class RecentActivityUiState(
    val activities: List<RecentActivity> = emptyList(),
    val isLoading: Boolean = false,
    val hasActivities: Boolean = false
)
