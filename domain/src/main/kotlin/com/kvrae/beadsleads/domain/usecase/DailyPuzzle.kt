package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Puzzle
import com.kvrae.beadsleads.domain.game.Puzzles
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The puzzle of a day. Finding them all takes a moment the first time, so it is kept off the main thread. */
class DailyPuzzle(private val background: CoroutineDispatcher = Dispatchers.Default) {
    suspend operator fun invoke(day: Long): Puzzle = withContext(background) { Puzzles.of(day) }
}
