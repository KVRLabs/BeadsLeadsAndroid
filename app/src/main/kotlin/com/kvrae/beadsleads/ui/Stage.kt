package com.kvrae.beadsleads.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.kvrae.beadsleads.game.Beads
import com.kvrae.beadsleads.game.Player

/** Centres of the points on board.webp, as fractions of its size */
private val GRID = floatArrayOf(0.11f, 0.496f, 0.882f)

fun pointOnBoard(point: Int) = Offset(GRID[point % 3], GRID[point / 3])

/**
 * Where everything sits, in pixels. Portrait stacks player two's card and tray, the board, then player one's tray
 * and card. A screen wider than tall puts each player in a column beside the board.
 */
class Stage(size: Size, private val dp: Float) {
    private val gap = 12 * dp
    val landscape = size.width > size.height * 1.15f
    val cardHeight = (if (landscape) 76 else 62) * dp
    private val column = (size.width * 0.22f).coerceIn(140 * dp, 220 * dp)
    val board: Rect
    val bead: Float
    private val cards: Map<Player, Rect>
    private val trays: Map<Player, List<Offset>>

    init {
        if (landscape) {
            val side = minOf(size.height * 0.94f, size.width - 2 * column - 6 * gap, 640 * dp).coerceAtLeast(120 * dp)
            bead = side * BEAD
            board = Rect(Offset((size.width - side) / 2, (size.height - side) / 2), Size(side, side))
            val x = mapOf(Player.One to board.left - 2 * gap - column / 2, Player.Two to board.right + 2 * gap + column / 2)
            cards = x.mapValues { (_, x) -> Rect(Offset(x - column / 2, board.top + gap), Size(column, cardHeight)) }
            trays = x.mapValues { (_, x) -> List(3) { Offset(x, board.top + cardHeight + 2.5f * gap + bead * (0.6f + it * 1.3f)) } }
        } else {
            val side = minOf(size.width * 0.88f, (size.height - 2 * cardHeight - 5 * gap) / (1 + 3 * BEAD), 600 * dp).coerceAtLeast(120 * dp)
            bead = side * BEAD
            val tray = bead * 1.5f
            val top = ((size.height - (2 * cardHeight + 4 * gap + 2 * tray + side)) / 2).coerceAtLeast(0f)
            board = Rect(Offset((size.width - side) / 2, top + cardHeight + 2 * gap + tray), Size(side, side))
            val width = minOf(size.width - 2 * gap, side + 2 * gap)
            val left = (size.width - width) / 2
            cards = mapOf(
                Player.Two to Rect(Offset(left, top), Size(width, cardHeight)),
                Player.One to Rect(Offset(left, board.bottom + 2 * gap + tray), Size(width, cardHeight)),
            )
            val y = mapOf(Player.Two to board.top - gap - tray / 2, Player.One to board.bottom + gap + tray / 2)
            trays = y.mapValues { (_, y) -> List(3) { Offset(size.width / 2 + (it - 1) * bead * 1.4f, y) } }
        }
    }

    fun card(player: Player) = cards.getValue(player)

    fun tray(player: Player) = trays.getValue(player)

    fun point(point: Int) = board.topLeft + pointOnBoard(point) * board.width

    /** Where a bead rests: its point, or its place in the tray */
    fun rest(beads: Beads, bead: Int) =
        if (beads[bead] == Beads.TRAY) tray(com.kvrae.beadsleads.game.ownerOf(bead))[bead % 3] else point(beads[bead])

    /** The point a bead let go at [at] snaps to, if one is close enough */
    fun pointAt(at: Offset) = Beads.POINTS.minBy { (point(it) - at).getDistance() }.takeIf { (point(it) - at).getDistance() <= board.width * SNAP }

    private companion object {
        const val BEAD = 0.17f
        const val SNAP = 0.16f
    }
}
