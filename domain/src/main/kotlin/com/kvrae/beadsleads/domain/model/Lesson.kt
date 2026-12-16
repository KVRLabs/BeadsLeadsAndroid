package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Arcade
import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power

/** The tutorial: positions where player one has one thing to do. [solution] is the move to show. */
enum class Lesson(beads: Beads, val solution: Move) {
    /** Any bead, anywhere */
    Place(Beads(), Move(0, 4)),

    /** All beads are down: any slide will do */
    Slide(Beads(listOf(0, 5, 7, 2, 3, 8)), Move(0, 4)),

    /** Player two has the top left and the top middle */
    Block(Beads(listOf(4, 8, Beads.TRAY, 0, 1, Beads.TRAY)), Move(2, 2)),

    /** One slide finishes the diagonal */
    Win(Beads(listOf(0, 4, 7, 2, 3, 5)), Move(2, 8)),

    // One for each power. Player two is about to finish a line, and no slide can stop it.

    /** The top row: a bead has to get to the far corner */
    Jump(Beads(listOf(3, 6, 7, 0, 1, 4)), Move(2, 2, Power.Jump)),

    /** The right column: only the bead in the center can finish it */
    Freeze(Beads(listOf(3, 6, 7, 5, 8, 4)), Move(5, 4, Power.Freeze)),

    /** The left column: the bead in the center is the one to take away */
    Swap(Beads(listOf(1, 2, 8, 0, 3, 4)), Move(0, 4, Power.Swap));

    /** With only the power the lesson is about, if it is about one */
    val start = Match(Mode.VsCpu, beads = beads, arcade = solution.power?.let { Arcade(one = setOf(it)) })

    /** Whether a legal [move] does what the lesson asks */
    fun isSolvedBy(move: Move) = when (this) {
        Place, Slide -> true
        Block -> move.to == solution.to
        Win -> start.play(move).winner == Player.One
        Jump, Freeze, Swap -> start.play(move).let { next -> Player.Two.beads.flatMap { next.movesOf(it) }.none(next::finishesLine) }
    }
}
