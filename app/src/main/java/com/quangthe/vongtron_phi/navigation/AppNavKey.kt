package com.quangthe.vongtron_phi.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class AppNavKey {
    @Serializable
    data object Main : AppNavKey()
    
    @Serializable
    data object Camera : AppNavKey()
    
    @Serializable
    data object Settings : AppNavKey()
}
