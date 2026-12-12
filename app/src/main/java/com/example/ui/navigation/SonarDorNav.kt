package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface SonarDorRoute {
    @Serializable
    data object Rates : SonarDorRoute

    @Serializable
    data object Charts : SonarDorRoute

    @Serializable
    data object Alerts : SonarDorRoute
}
