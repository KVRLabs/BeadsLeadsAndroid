package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.game.Puzzle
import com.kvrae.beadsleads.domain.game.Puzzles
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The puzzles. Finding them all takes a moment the first time, so it is kept off the main thread. */
class FindPuzzle(private val background: CoroutineDispatcher = Dispatchers.Default) {
    /** The one everybody gets on a [day], counted from 1970 */
    suspend fun daily(day: Long): Puzzle = withContext(background) { Puzzles.of(day) }

    /** All of them, the shortest first. Their place in the list is their number, from 0. */
    suspend fun collection(): List<Puzzle> = withContext(background) { Puzzles.collection }
}
