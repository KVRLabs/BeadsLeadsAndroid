package com.kvrae.beadsleads.domain.model

import com.kvrae.beadsleads.domain.game.Player

/** Each player's wins over the games played in a row in one mode */
data class Series(val one: Int = 0, val two: Int = 0) {
    operator fun get(player: Player) = if (player == Player.One) one else two

    /** [winner] is null for a draw or a game still going */
    fun plus(winner: Player?) = when (winner) {
        Player.One -> copy(one = one + 1)
        Player.Two -> copy(two = two + 1)
        null -> this
    }
}
