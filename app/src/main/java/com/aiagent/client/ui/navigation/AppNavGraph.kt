package com.aiagent.client.ui.navigation

sealed class Screen(val route: String) {
    object Config : Screen("config")
    object Main : Screen("main")
    object Chat : Screen("chat")
    object Files : Screen("files")
    object Console : Screen("console")
    object Export : Screen("export")
}
