package com.easypuzzlebox.games.tiles

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val leafGreen = Color(0xFF3C8B47)
private val stemBrown = Color(0xFF6B4528)

/** Draws picture [id] into a square of [size] pixels. All pictures are drawn on a 100 by 100 sheet. */
fun DrawScope.drawPicture(id: Int, at: Offset, size: Float) = withTransform({
    translate(at.x, at.y)
    scale(size / 100f, size / 100f, Offset.Zero)
}) {
    when (id) {
        0 -> apple()
        1 -> lemon()
        2 -> cherries()
        3 -> grapes()
        4 -> pear()
        5 -> strawberry()
        6 -> sunflower()
        7 -> tulip()
        8 -> leaf()
        9 -> mushroom()
        10 -> heart()
        11 -> star()
        12 -> moon()
        13 -> fish()
        14 -> cup()
        else -> bell()
    }
}

private fun DrawScope.dot(color: Color, x: Float, y: Float, r: Float) = drawCircle(color, r, Offset(x, y))
private fun DrawScope.oval(color: Color, x: Float, y: Float, w: Float, h: Float) = drawOval(color, Offset(x, y), Size(w, h))
private fun DrawScope.shape(color: Color, build: Path.() -> Unit) = drawPath(Path().apply(build).apply { close() }, color)
private fun DrawScope.line(color: Color, width: Float, build: Path.() -> Unit) =
    drawPath(Path().apply(build), color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

private fun DrawScope.smallLeaf(x: Float, y: Float, turn: Float, length: Float = 26f) = rotate(turn, Offset(x, y)) {
    shape(leafGreen) {
        moveTo(x, y)
        quadraticTo(x + length / 2, y - length * 0.45f, x + length, y)
        quadraticTo(x + length / 2, y + length * 0.45f, x, y)
    }
}

private fun DrawScope.apple() {
    val red = Color(0xFFD23B34)
    line(stemBrown, 6f) { moveTo(50f, 32f); quadraticTo(50f, 18f, 57f, 10f) }
    smallLeaf(54f, 22f, -18f)
    shape(red) {
        moveTo(50f, 31f)
        cubicTo(32f, 18f, 8f, 28f, 10f, 56f)
        cubicTo(12f, 80f, 32f, 98f, 50f, 88f)
        cubicTo(68f, 98f, 88f, 80f, 90f, 56f)
        cubicTo(92f, 28f, 68f, 18f, 50f, 31f)
    }
    oval(Color(0x66FFFFFF), 21f, 38f, 12f, 20f)
}

private fun DrawScope.lemon() = rotate(-28f, Offset(50f, 52f)) {
    shape(Color(0xFFF4C81E)) {
        moveTo(4f, 53f)
        cubicTo(14f, 50f, 18f, 24f, 50f, 24f)
        cubicTo(82f, 24f, 86f, 50f, 96f, 53f)
        cubicTo(86f, 58f, 82f, 82f, 50f, 82f)
        cubicTo(18f, 82f, 14f, 58f, 4f, 53f)
    }
    line(Color(0xFFD9A400), 4f) { moveTo(28f, 66f); quadraticTo(48f, 78f, 70f, 68f) }
    oval(Color(0x80FFFFFF), 28f, 33f, 24f, 10f)
    smallLeaf(90f, 50f, -75f, 24f)
}

private fun DrawScope.cherries() {
    line(leafGreen, 5f) { moveTo(58f, 12f); quadraticTo(34f, 26f, 28f, 58f) }
    line(leafGreen, 5f) { moveTo(58f, 12f); quadraticTo(70f, 34f, 70f, 60f) }
    smallLeaf(58f, 13f, 12f, 34f)
    dot(Color(0xFF9C1230), 28f, 70f, 21f)
    dot(Color(0xFF9C1230), 71f, 74f, 21f)
    dot(Color(0x80FFFFFF), 21f, 63f, 5f)
    dot(Color(0x80FFFFFF), 64f, 67f, 5f)
}

private fun DrawScope.grapes() {
    line(stemBrown, 6f) { moveTo(50f, 26f); lineTo(52f, 8f) }
    smallLeaf(52f, 18f, 8f, 32f)
    val rows = listOf(4 to 34f, 3 to 51f, 2 to 68f, 1 to 85f)
    for ((n, y) in rows) repeat(n) { i ->
        val x = 50f + (i - (n - 1) / 2f) * 20f
        dot(Color(0xFF5B2A86), x, y, 11.5f)
        dot(Color(0xFF8250B5), x - 1.5f, y - 1.5f, 8.5f)
        dot(Color(0x80FFFFFF), x - 4f, y - 4f, 2.6f)
    }
}

private fun DrawScope.pear() {
    line(stemBrown, 6f) { moveTo(50f, 20f); quadraticTo(50f, 10f, 58f, 5f) }
    smallLeaf(52f, 14f, -8f)
    shape(Color(0xFF9DB92C)) {
        moveTo(50f, 16f)
        cubicTo(36f, 16f, 35f, 32f, 33f, 42f)
        cubicTo(30f, 52f, 15f, 56f, 16f, 74f)
        cubicTo(17f, 92f, 34f, 96f, 50f, 96f)
        cubicTo(66f, 96f, 83f, 92f, 84f, 74f)
        cubicTo(85f, 56f, 70f, 52f, 67f, 42f)
        cubicTo(65f, 32f, 64f, 16f, 50f, 16f)
    }
    oval(Color(0x66FFFFFF), 26f, 58f, 11f, 20f)
}

private fun DrawScope.strawberry() {
    shape(Color(0xFFE8455A)) {
        moveTo(50f, 28f)
        cubicTo(30f, 18f, 8f, 28f, 14f, 50f)
        cubicTo(20f, 74f, 40f, 92f, 50f, 96f)
        cubicTo(60f, 92f, 80f, 74f, 86f, 50f)
        cubicTo(92f, 28f, 70f, 18f, 50f, 28f)
    }
    for ((x, y) in listOf(30f to 45f, 50f to 48f, 70f to 45f, 39f to 61f, 61f to 61f, 50f to 76f)) oval(Color(0xFFFFE28A), x - 2.5f, y - 4f, 5f, 8f)
    shape(leafGreen) {
        moveTo(50f, 6f); lineTo(57f, 19f); lineTo(80f, 16f); lineTo(66f, 29f); lineTo(70f, 40f); lineTo(50f, 32f)
        lineTo(30f, 40f); lineTo(34f, 29f); lineTo(20f, 16f); lineTo(43f, 19f)
    }
}

private fun DrawScope.sunflower() {
    val c = Offset(50f, 50f)
    repeat(12) { i ->
        rotate(i * 30f, c) { oval(if (i % 2 == 0) Color(0xFFF6B913) else Color(0xFFE79A0C), 41f, 3f, 18f, 36f) }
    }
    dot(Color(0xFF5A3418), 50f, 50f, 21f)
    dot(Color(0xFF7B4A24), 50f, 50f, 13f)
}

private fun DrawScope.tulip() {
    line(leafGreen, 7f) { moveTo(50f, 54f); lineTo(50f, 96f) }
    shape(leafGreen) { moveTo(50f, 95f); cubicTo(34f, 88f, 22f, 74f, 20f, 58f); cubicTo(36f, 64f, 46f, 76f, 50f, 95f) }
    shape(leafGreen) { moveTo(50f, 95f); cubicTo(66f, 88f, 78f, 74f, 80f, 58f); cubicTo(64f, 64f, 54f, 76f, 50f, 95f) }
    shape(Color(0xFFE25C9A)) {
        moveTo(26f, 10f); lineTo(39f, 24f); lineTo(50f, 6f); lineTo(61f, 24f); lineTo(74f, 10f)
        cubicTo(80f, 40f, 70f, 60f, 50f, 60f)
        cubicTo(30f, 60f, 20f, 40f, 26f, 10f)
    }
    line(Color(0xFFB93A76), 3.5f) { moveTo(40f, 27f); quadraticTo(38f, 44f, 48f, 56f) }
    line(Color(0xFFB93A76), 3.5f) { moveTo(60f, 27f); quadraticTo(62f, 44f, 52f, 56f) }
}

private fun DrawScope.leaf() {
    shape(Color(0xFF2F7F3C)) {
        moveTo(12f, 90f)
        cubicTo(2f, 40f, 40f, 6f, 92f, 8f)
        cubicTo(96f, 60f, 60f, 98f, 12f, 90f)
    }
    line(Color(0xFFBFE3B0), 4.5f) { moveTo(8f, 95f); lineTo(76f, 25f) }
    line(Color(0xFFBFE3B0), 3.5f) { moveTo(32f, 71f); lineTo(30f, 46f); moveTo(32f, 71f); lineTo(58f, 72f) }
    line(Color(0xFFBFE3B0), 3.5f) { moveTo(52f, 50f); lineTo(51f, 28f); moveTo(52f, 50f); lineTo(74f, 51f) }
}

private fun DrawScope.mushroom() {
    shape(Color(0xFFEBD9B8)) {
        moveTo(36f, 52f); lineTo(64f, 52f)
        cubicTo(62f, 70f, 66f, 80f, 70f, 90f)
        quadraticTo(50f, 99f, 30f, 90f)
        cubicTo(34f, 80f, 38f, 70f, 36f, 52f)
    }
    shape(Color(0xFFB83A26)) {
        moveTo(6f, 56f)
        cubicTo(6f, 24f, 28f, 8f, 50f, 8f)
        cubicTo(72f, 8f, 94f, 24f, 94f, 56f)
        quadraticTo(50f, 66f, 6f, 56f)
    }
    dot(Color.White, 50f, 27f, 9f)
    dot(Color.White, 26f, 43f, 7f)
    dot(Color.White, 74f, 43f, 7f)
}

private fun DrawScope.heart() {
    shape(Color(0xFFD9328A)) {
        moveTo(50f, 92f)
        cubicTo(-8f, 54f, 6f, 10f, 32f, 12f)
        cubicTo(42f, 13f, 48f, 20f, 50f, 28f)
        cubicTo(52f, 20f, 58f, 13f, 68f, 12f)
        cubicTo(94f, 10f, 108f, 54f, 50f, 92f)
    }
    oval(Color(0x80FFFFFF), 20f, 24f, 16f, 13f)
}

private fun DrawScope.star() {
    fun Path.points(scale: Float) = repeat(10) { i ->
        val r = (if (i % 2 == 0) 48f else 22f) * scale
        val a = -PI / 2 + i * PI / 5
        val x = 50f + r * cos(a).toFloat()
        val y = 53f + r * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    shape(Color(0xFFD98A00)) { points(1f) }
    shape(Color(0xFFFFC928)) { points(0.78f) }
}

private fun DrawScope.moon() {
    shape(Color(0xFF2B4C8C)) {
        moveTo(62f, 6f)
        cubicTo(20f, 2f, 2f, 40f, 14f, 66f)
        cubicTo(28f, 98f, 72f, 102f, 92f, 70f)
        cubicTo(48f, 80f, 26f, 40f, 62f, 6f)
    }
    dot(Color(0xFF7FA0DC), 26f, 52f, 5f)
    dot(Color(0xFF7FA0DC), 40f, 76f, 6f)
    dot(Color(0xFF7FA0DC), 78f, 30f, 5f)
}

private fun DrawScope.fish() {
    shape(Color(0xFF1C7CB0)) { moveTo(66f, 50f); lineTo(97f, 24f); lineTo(90f, 50f); lineTo(97f, 76f) }
    shape(Color(0xFF1C7CB0)) { moveTo(36f, 30f); lineTo(52f, 12f); lineTo(62f, 34f) }
    oval(Color(0xFF39A7DC), 4f, 24f, 72f, 52f)
    line(Color(0xFF1C7CB0), 4f) { moveTo(34f, 32f); quadraticTo(44f, 50f, 34f, 68f) }
    dot(Color.White, 21f, 44f, 7f)
    dot(Color(0xFF1B2A33), 20f, 44f, 3.8f)
}

private fun DrawScope.cup() {
    line(Color(0xFF1E8A82), 8f) { moveTo(70f, 48f); cubicTo(100f, 42f, 98f, 78f, 66f, 74f) }
    shape(Color(0xFF1E8A82)) {
        moveTo(12f, 40f); lineTo(76f, 40f)
        cubicTo(76f, 72f, 68f, 88f, 44f, 88f)
        cubicTo(20f, 88f, 12f, 72f, 12f, 40f)
    }
    oval(Color(0xFF6B3F1F), 14f, 35f, 60f, 11f)
    drawRoundRect(Color(0xFF14645E), Offset(10f, 88f), Size(68f, 7f), CornerRadius(4f))
    line(Color(0xFF9A8F80), 4.5f) { moveTo(34f, 28f); cubicTo(26f, 20f, 42f, 14f, 34f, 5f) }
    line(Color(0xFF9A8F80), 4.5f) { moveTo(54f, 28f); cubicTo(46f, 20f, 62f, 14f, 54f, 5f) }
}

private fun DrawScope.bell() {
    val bronze = Color(0xFFB87A1E)
    dot(Color(0xFF7D4F0E), 50f, 88f, 9f)
    shape(bronze) {
        moveTo(50f, 14f)
        cubicTo(26f, 16f, 24f, 40f, 23f, 56f)
        cubicTo(22f, 70f, 16f, 74f, 9f, 82f)
        lineTo(91f, 82f)
        cubicTo(84f, 74f, 78f, 70f, 77f, 56f)
        cubicTo(76f, 40f, 74f, 16f, 50f, 14f)
    }
    line(Color(0xFFF0C56B), 5f) { moveTo(35f, 32f); quadraticTo(31f, 46f, 32f, 62f) }
    shape(Color(0xFFC8303A)) { moveTo(50f, 16f); lineTo(24f, 4f); lineTo(26f, 28f) }
    shape(Color(0xFFC8303A)) { moveTo(50f, 16f); lineTo(76f, 4f); lineTo(74f, 28f) }
    dot(Color(0xFF96202A), 50f, 16f, 7f)
}
