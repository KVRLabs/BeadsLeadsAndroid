package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Player

/** Each player's wins over the games played in a row in one mode. With a [target], the first to reach it wins the match. */
data class Series(val one: Int = 0, val two: Int = 0, val target: Int = 0) {
    /** Who has won the match, if it is one */
    val winner get() = Player.entries.firstOrNull { target > 0 && this[it] >= target }

    /** A match with games won and more to play */
    val isHalfway get() = target > 0 && winner == null && one + two > 0

    operator fun get(player: Player) = if (player == Player.One) one else two

    /** [winner] is null for a draw or a game still going */
    fun plus(winner: Player?) = when (winner) {
        Player.One -> copy(one = one + 1)
        Player.Two -> copy(two = two + 1)
        null -> this
    }
}
