package com.example.saleshub.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector


data class TutorialStep(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val color: Color,
    val route: String? = null
)

data class TutorialModule(
    val moduleId: String,
    val title: String,
    val subtitle: String,
    val steps: List<TutorialStep>,
    val completeTutorialRoute: String? = null
)


data class TutorialUiState(
    val currentModule: TutorialModule? = null,
    val isVisible: Boolean = true,
    val isExpanded: Boolean = false,
    val completedSteps: Set<String> = emptySet()
)

enum class ModuleType {
    HOME,
    SALES,
    INVENTORY,
    ACCOUNTS
}
