package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Arcade
import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Mode
import com.kvrae.beadsleads.domain.game.Move
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Power

/** The tutorial: positions where player one has one thing to do. [solution] is the move to show. */
enum class Lesson(beads: Beads, val solution: Move, arcade: Arcade? = null) {
    /** Any bead, anywhere */
    Place(Beads(), Move(0, 4)),

    /** All beads are down: any slide will do */
    Slide(Beads(listOf(0, 5, 7, 2, 3, 8)), Move(0, 4)),

    /** Player two has the top left and the top middle */
    Block(Beads(listOf(4, 8, Beads.TRAY, 0, 1, Beads.TRAY)), Move(2, 2)),

    /** One slide finishes the diagonal */
    Win(Beads(listOf(0, 4, 7, 2, 3, 5)), Move(2, 8)),

    /** Player two is about to finish the top row, and no slide gets there: it takes a power, any of the three */
    UsePower(Beads(listOf(3, 6, 7, 0, 1, 4)), Move(2, 2, Power.Jump), Arcade());

    val start = Match(Mode.VsCpu, beads = beads, arcade = arcade)

    /** Whether a legal [move] does what the lesson asks */
    fun isSolvedBy(move: Move) = when (this) {
        Place, Slide -> true
        Block -> move.to == solution.to
        Win -> start.play(move).winner == Player.One
        UsePower -> start.play(move).let { next -> Player.Two.beads.flatMap { next.movesOf(it) }.none(next::finishesLine) }
    }
}
