package com.kvrae.beadsleads

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kvrae.beadsleads.presentation.app.App
import com.kvrae.beadsleads.presentation.app.AppViewModel
import com.kvrae.beadsleads.presentation.game.GameViewModel
import com.kvrae.beadsleads.presentation.menu.MenuViewModel
import com.kvrae.beadsleads.presentation.puzzle.PuzzleViewModel
import com.kvrae.beadsleads.presentation.tutorial.TutorialViewModel

class MainActivity : ComponentActivity() {
    private val container get() = (application as BeadsLeadsApplication).container
    private val factory get() = container.viewModels
    private val app: AppViewModel by viewModels { factory }
    private val menu: MenuViewModel by viewModels { factory }
    private val tutorial: TutorialViewModel by viewModels { factory }
    private val puzzle: PuzzleViewModel by viewModels { factory }
    private val game: GameViewModel by viewModels { factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // No pale strip behind the navigation bar: the scenery goes all the way down
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent { App(app, menu, game, tutorial, puzzle, container.pretend) }
    }
}
