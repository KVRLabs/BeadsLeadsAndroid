package com.kvrae.beadsleads.presentation.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kvrae.beadsleads.R
import com.kvrae.beadsleads.domain.game.Beads
import com.kvrae.beadsleads.domain.game.Match
import com.kvrae.beadsleads.domain.game.Player
import com.kvrae.beadsleads.domain.game.Result
import com.kvrae.beadsleads.domain.game.ownerOf
import com.kvrae.beadsleads.domain.model.Settings
import com.kvrae.beadsleads.presentation.theme.Candy
import com.kvrae.beadsleads.presentation.theme.LocalBeads
import com.kvrae.beadsleads.presentation.theme.LocalFonts
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val WEBSITE = "https://kvrlabs.github.io/BeadsLeadsAndroid/"

/** Draws a picture of the board under a title and opens the phone's share menu with it. Only the app picked there gets it. */
@Composable
fun rememberShare(match: Match, title: String, settings: Settings): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picture = rememberSharePicture(match, title, settings)
    val menuTitle = stringResource(R.string.share)
    return {
        scope.launch {
            val image = picture()
            val file = withContext(Dispatchers.IO) { save(context, image) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
            val send = Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, "$title\n$WEBSITE")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // For the preview in the share menu
            send.clipData = ClipData.newRawUri(null, uri)
            // The screen's context is a localized copy, not the activity
            context.startActivity(Intent.createChooser(send, menuTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** One file, written over each time */
private fun save(context: Context, image: ImageBitmap): File {
    val file = File(context.cacheDir, "share/beadsleads.png")
    file.parentFile?.mkdirs()
    file.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    return file
}

@Composable
internal fun rememberSharePicture(match: Match, title: String, settings: Settings): () -> ImageBitmap {
    val logo = painterResource(R.drawable.logo)
    val measurer = rememberTextMeasurer()
    val beads = LocalBeads.current
    val font = LocalFonts.current.display
    val direction = LocalLayoutDirection.current
    return {
        val size = Size(1080f, 1350f)
        val image = ImageBitmap(size.width.toInt(), size.height.toInt())
        // At a fixed density, so the picture is the same from every phone
        CanvasDrawScope().draw(Density(3f), direction, Canvas(image), size) {
            with(SceneryArt(settings.background.scene, size)) { draw() }
            logo(logo, 400f, 50f)
            title(measurer, title, TextStyle(Color.White, fontFamily = font, textDirection = TextDirection.Content)) { at, radius ->
                // Whose turn it is, in a puzzle: friends need to know which beads are theirs
                if (!match.isOver) bead(beads.one, at, radius, mark = Player.One.takeIf { beads.marks }, motion = beads.motion, time = 2.6f)
            }
            // Beads still to place are part of a puzzle: they get a row above and below a smaller board
            val placing = Beads.TRAY in match.beads.spots && !match.isOver
            val side = if (placing) 630f else 780f
            translate((size.width - side) / 2, if (placing) 585f else 490f) {
                drawRoundRect(Candy.Ink.copy(alpha = 0.3f), Offset(0f, 22f), Size(side, side), CornerRadius(side * 0.11f))
                board(settings.board, side)
                fun at(point: Int) = pointOnBoard(point) * side
                Beads.POINTS.forEach { drawCircle(Candy.Ink, side * 0.0255f, at(it)) }
                val line = (match.result as? Result.Win)?.line
                match.beads.spots.forEachIndexed { bead, point ->
                    val owner = ownerOf(bead)
                    val tray = Offset(side / 2 + (bead % 3 - 1) * side * 0.2f, if (owner == Player.One) side * 1.105f else side * -0.095f)
                    if (point != Beads.TRAY || placing) bead(beads[owner], if (point == Beads.TRAY) tray else at(point), side * 0.085f, mark = owner.takeIf { beads.marks }, motion = beads.motion, time = 2.6f)
                }
                if (line != null) {
                    drawLine(Candy.Ink, at(line.first()), at(line.last()), side * 0.061f, StrokeCap.Round)
                    drawLine(Candy.Yellow, at(line.first()), at(line.last()), side * 0.034f, StrokeCap.Round)
                }
            }
        }
        image
    }
}

private fun DrawScope.logo(logo: Painter, width: Float, top: Float) {
    val size = Size(width, width * logo.intrinsicSize.height / logo.intrinsicSize.width)
    translate((this.size.width - width) / 2, top) { with(logo) { draw(size) } }
}

/** On one line between the logo and the board, smaller when it is long. [before] draws in the room kept where reading starts. */
private fun DrawScope.title(measurer: TextMeasurer, text: String, style: TextStyle, before: DrawScope.(Offset, Float) -> Unit) {
    fun measure(size: Float): TextLayoutResult =
        measurer.measure(text, style.copy(fontSize = size.sp), maxLines = 1, softWrap = false, constraints = Constraints(), density = this, layoutDirection = LayoutDirection.Ltr)
    val radius = 34f
    val gap = 100f
    val room = size.width - 120f - 2 * gap
    val wide = measure(26f)
    val fitted = if (wide.size.width <= room) wide else measure(26f * room / wide.size.width)
    val at = Offset((size.width - fitted.size.width) / 2, 415f - fitted.size.height / 2)
    drawText(fitted, Candy.Ink, at + Offset(0f, 7f), drawStyle = Stroke(15f, join = StrokeJoin.Round))
    drawText(fitted, Candy.Ink, at, drawStyle = Stroke(15f, join = StrokeJoin.Round))
    // Said outright, as the outline's style would stay
    drawText(fitted, Color.White, at, drawStyle = Fill)
    val edge = fitted.size.width / 2 + gap / 2 + 5f
    before(Offset(size.width / 2 + if (layoutDirection == LayoutDirection.Rtl) edge else -edge, 415f), radius)
}
