package com.chinesechess.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import com.chinesechess.app.engine.BoardState
import com.chinesechess.app.engine.Move
import com.chinesechess.app.engine.Pos
import com.chinesechess.app.engine.Side
import com.chinesechess.app.ui.theme.BoardThemePalette
import com.chinesechess.app.ui.theme.LocalBoardPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val RED_FILES = arrayOf("九", "八", "七", "六", "五", "四", "三", "二", "一")
private val BLACK_FILES = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9")

private val STAR_POINTS = listOf(
    Pos(2, 1), Pos(2, 7), Pos(7, 1), Pos(7, 7),
    Pos(3, 0), Pos(3, 2), Pos(3, 4), Pos(3, 6), Pos(3, 8),
    Pos(6, 0), Pos(6, 2), Pos(6, 4), Pos(6, 6), Pos(6, 8)
)

@Composable
fun XiangqiBoard(
    board: BoardState,
    modifier: Modifier = Modifier,
    isFlipped: Boolean = false,
    rotateTopSidePieces: Boolean = false,
    showCoordinates: Boolean = true,
    selectedPos: Pos? = null,
    legalTargets: Set<Pos> = emptySet(),
    lastMove: Move? = null,
    hintMove: Move? = null,
    inCheckSide: Side? = null,
    animateMoves: Boolean = true,
    enableDrag: Boolean = false,
    onSquareTap: (Pos) -> Unit,
    onDragStart: (Pos) -> Unit = {},
    onDragDrop: (Pos, Pos) -> Unit = { _, _ -> },
    onDragCancel: () -> Unit = {}
) {
    val palette = LocalBoardPalette.current
    val currentBoard by rememberUpdatedState(board)
    val currentEnableDrag by rememberUpdatedState(enableDrag)
    val currentOnTap by rememberUpdatedState(onSquareTap)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragDrop by rememberUpdatedState(onDragDrop)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    var draggingFrom by remember { mutableStateOf<Pos?>(null) }
    var dragFingerPos by remember { mutableStateOf(Offset.Zero) }
    var dragHoverPos by remember { mutableStateOf<Pos?>(null) }

    val animProgress = remember { Animatable(1f) }
    LaunchedEffect(lastMove, animateMoves) {
        if (animateMoves && lastMove != null) {
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        } else {
            animProgress.snapTo(1f)
        }
    }

    val checkPulse by if (inCheckSide != null) {
        val infinite = rememberInfiniteTransition(label = "checkPulse")
        infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val pieceTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    val riverTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    val coordPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }

        val coordPadCells = if (showCoordinates) 0.55f else 0.18f
        val sidePadCells = 0.68f
        val totalWUnits = 8f + sidePadCells * 2f
        val totalHUnits = 9f + sidePadCells * 2f + coordPadCells * 1.4f

        val cellSize = minOf(maxW / totalWUnits, maxH / totalHUnits).coerceAtLeast(16f)
        val boardW = totalWUnits * cellSize
        val boardH = totalHUnits * cellSize
        val originX = (boardW - 8f * cellSize) / 2f
        val originY = (boardH - 9f * cellSize) / 2f

        fun toDisplay(pos: Pos): Pair<Int, Int> {
            return if (isFlipped) (9 - pos.row) to (8 - pos.col) else pos.row to pos.col
        }

        fun toOffset(pos: Pos): Offset {
            val (dr, dc) = toDisplay(pos)
            return Offset(originX + dc * cellSize, originY + dr * cellSize)
        }

        fun offsetToPos(offset: Offset): Pos? {
            val dc = ((offset.x - originX) / cellSize).roundToInt()
            val dr = ((offset.y - originY) / cellSize).roundToInt()
            if (dr !in 0..9 || dc !in 0..8) return null
            val row = if (isFlipped) 9 - dr else dr
            val col = if (isFlipped) 8 - dc else dc
            return Pos(row, col)
        }

        val widthDp = with(density) { boardW.toDp() }
        val heightDp = with(density) { boardH.toDp() }

        Canvas(
            modifier = Modifier
                .size(widthDp, heightDp)
                .pointerInput(isFlipped, cellSize, originX, originY) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = offsetToPos(down.position)
                        var dragged = false
                        var startPos: Pos? = null
                        var lastPointer = down.position
                        var accumulated = Offset.Zero

                        val downPiece = downPos?.let { currentBoard.pieceAt(it) }
                        val canDragPiece = currentEnableDrag &&
                            downPos != null &&
                            downPiece != null &&
                            downPiece.side == currentBoard.sideToMove

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (dragged && startPos != null) {
                                    val liftedOffset = Offset(lastPointer.x, lastPointer.y - cellSize * 0.45f)
                                    val dropPos = offsetToPos(liftedOffset) ?: offsetToPos(lastPointer)
                                    if (dropPos != null) {
                                        currentOnDragDrop(startPos, dropPos)
                                    } else {
                                        currentOnDragCancel()
                                    }
                                } else if (downPos != null) {
                                    currentOnTap(downPos)
                                }
                                draggingFrom = null
                                dragHoverPos = null
                                break
                            }

                            val delta = change.positionChange()
                            accumulated += delta
                            lastPointer = change.position

                            if (canDragPiece) {
                                if (!dragged && accumulated.getDistance() > slop) {
                                    dragged = true
                                    startPos = downPos
                                    draggingFrom = downPos
                                    currentOnDragStart(downPos!!)
                                }
                                if (dragged) {
                                    change.consume()
                                    val lifted = Offset(lastPointer.x, lastPointer.y - cellSize * 0.45f)
                                    dragFingerPos = lifted
                                    dragHoverPos = offsetToPos(lifted)
                                }
                            }
                        }
                    }
                }
        ) {
            // Outer frame
            drawRoundRect(
                color = palette.boardFrame,
                topLeft = Offset.Zero,
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(cellSize * 0.28f, cellSize * 0.28f)
            )

            // Inner wood/paper surface
            val inset = cellSize * 0.16f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(palette.boardLight, palette.boardDark, palette.boardLight)
                ),
                topLeft = Offset(inset, inset),
                size = Size(boardW - inset * 2, boardH - inset * 2),
                cornerRadius = CornerRadius(cellSize * 0.18f, cellSize * 0.18f)
            )

            // Subtle texture grain bands
            val grainCount = 14
            for (i in 1 until grainCount) {
                val y = inset + (boardH - inset * 2) * i / grainCount
                drawLine(
                    color = palette.boardGrain,
                    start = Offset(inset, y),
                    end = Offset(boardW - inset, y),
                    strokeWidth = 1.4f
                )
            }

            // Double border around grid
            val borderPad = cellSize * 0.14f
            drawRect(
                color = palette.boardLine,
                topLeft = Offset(originX - borderPad, originY - borderPad),
                size = Size(8f * cellSize + borderPad * 2f, 9f * cellSize + borderPad * 2f),
                style = Stroke(width = 3.2f)
            )
            drawRect(
                color = palette.boardLine,
                topLeft = Offset(originX, originY),
                size = Size(8f * cellSize, 9f * cellSize),
                style = Stroke(width = 1.8f)
            )

            // Horizontal lines
            for (r in 1..8) {
                val y = originY + r * cellSize
                drawLine(
                    color = palette.boardLine,
                    start = Offset(originX, y),
                    end = Offset(originX + 8f * cellSize, y),
                    strokeWidth = 1.8f
                )
            }

            // Vertical lines (split at river for inner files 1..7)
            for (c in 1..7) {
                val x = originX + c * cellSize
                drawLine(
                    color = palette.boardLine,
                    start = Offset(x, originY),
                    end = Offset(x, originY + 4f * cellSize),
                    strokeWidth = 1.8f
                )
                drawLine(
                    color = palette.boardLine,
                    start = Offset(x, originY + 5f * cellSize),
                    end = Offset(x, originY + 9f * cellSize),
                    strokeWidth = 1.8f
                )
            }

            // Palace diagonals
            drawLine(palette.boardLine, Offset(originX + 3f * cellSize, originY), Offset(originX + 5f * cellSize, originY + 2f * cellSize), 1.8f)
            drawLine(palette.boardLine, Offset(originX + 5f * cellSize, originY), Offset(originX + 3f * cellSize, originY + 2f * cellSize), 1.8f)
            drawLine(palette.boardLine, Offset(originX + 3f * cellSize, originY + 7f * cellSize), Offset(originX + 5f * cellSize, originY + 9f * cellSize), 1.8f)
            drawLine(palette.boardLine, Offset(originX + 5f * cellSize, originY + 7f * cellSize), Offset(originX + 3f * cellSize, originY + 9f * cellSize), 1.8f)

            // Star markers
            for (sp in STAR_POINTS) {
                val pt = toOffset(sp)
                val showLeft = (if (isFlipped) 8 - sp.col else sp.col) > 0
                val showRight = (if (isFlipped) 8 - sp.col else sp.col) < 8
                drawStarMarker(palette.boardLine, pt, cellSize, showLeft, showRight)
            }

            // River text
            riverTextPaint.color = palette.riverText.toArgb()
            riverTextPaint.textSize = cellSize * 0.56f
            val riverY = originY + 4.5f * cellSize - (riverTextPaint.descent() + riverTextPaint.ascent()) / 2f
            val leftText = if (isFlipped) "汉  界" else "楚  河"
            val rightText = if (isFlipped) "楚  河" else "汉  界"
            drawContext.canvas.nativeCanvas.apply {
                drawText(leftText, originX + 2.0f * cellSize, riverY, riverTextPaint)
                drawText(rightText, originX + 6.0f * cellSize, riverY, riverTextPaint)
            }

            // Coordinates
            if (showCoordinates) {
                coordPaint.color = palette.coordText.toArgb()
                coordPaint.textSize = cellSize * 0.28f
                val topCenterY = originY * 0.44f
                val topY = topCenterY - (coordPaint.descent() + coordPaint.ascent()) / 2f
                val botY = (originY + 9f * cellSize + (boardH - (originY + 9f * cellSize)) * 0.56f) -
                    (coordPaint.descent() + coordPaint.ascent()) / 2f
                for (dc in 0..8) {
                    val col = if (isFlipped) 8 - dc else dc
                    val x = originX + dc * cellSize
                    val topLabel = if (isFlipped) RED_FILES[col] else BLACK_FILES[col]
                    val botLabel = if (isFlipped) BLACK_FILES[col] else RED_FILES[col]
                    val nc = drawContext.canvas.nativeCanvas
                    if (rotateTopSidePieces) {
                        nc.save()
                        nc.rotate(180f, x, topCenterY)
                        nc.drawText(topLabel, x, topY, coordPaint)
                        nc.restore()
                    } else {
                        nc.drawText(topLabel, x, topY, coordPaint)
                    }
                    nc.drawText(botLabel, x, botY, coordPaint)
                }
            }

            // Last move corner brackets
            if (lastMove != null) {
                drawCornerBracket(toOffset(lastMove.from), cellSize * 0.46f, palette.secondaryAccent.copy(alpha = 0.88f), 4.5f)
                drawCornerBracket(toOffset(lastMove.to), cellSize * 0.46f, palette.goldAccent, 5.2f)
            }

            // Check pulsing aura
            if (inCheckSide != null) {
                val gPos = board.findGeneral(inCheckSide)
                if (gPos != null) {
                    val center = toOffset(gPos)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.primaryAccent.copy(alpha = 0.72f * checkPulse), Color.Transparent),
                            center = center,
                            radius = cellSize * 0.72f
                        ),
                        radius = cellSize * 0.72f,
                        center = center
                    )
                }
            }

            // Drag hover crosshair
            if (draggingFrom != null && dragHoverPos != null) {
                val hoverPt = toOffset(dragHoverPos!!)
                val isLegal = dragHoverPos in legalTargets
                val ringColor = if (isLegal) palette.secondaryAccent else palette.goldAccent.copy(alpha = 0.7f)
                drawCircle(
                    color = ringColor.copy(alpha = 0.25f),
                    radius = cellSize * 0.56f,
                    center = hoverPt
                )
                drawCircle(
                    color = ringColor,
                    radius = cellSize * 0.52f,
                    center = hoverPt,
                    style = Stroke(width = 3.2f)
                )
            }

            // Selected square highlight
            if (selectedPos != null && draggingFrom == null) {
                drawCornerBracket(toOffset(selectedPos), cellSize * 0.49f, palette.secondaryAccent, 5.5f)
            }

            // Legal move dots (empty squares)
            for (target in legalTargets) {
                if (board.pieceAt(target) == null) {
                    val pt = toOffset(target)
                    drawCircle(
                        color = palette.secondaryAccent.copy(alpha = 0.88f),
                        radius = cellSize * 0.145f,
                        center = pt
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = cellSize * 0.06f,
                        center = pt
                    )
                }
            }

            // Pieces
            val topSide = if (isFlipped) Side.RED else Side.BLACK
            val animT = animProgress.value
            val animatingMove = if (animateMoves && lastMove != null && animT < 1f && draggingFrom == null) lastMove else null

            for (i in 0 until 90) {
                val piece = board.cells[i] ?: continue
                val pos = Pos.fromIndex(i)
                if (animatingMove != null && pos == animatingMove.to) continue
                val isDraggedSource = pos == draggingFrom
                val center = toOffset(pos)
                val isSelected = pos == selectedPos && !isDraggedSource
                drawPiece(
                    center = center,
                    radius = cellSize * (if (isSelected) 0.47f else 0.44f),
                    label = piece.label,
                    isRed = piece.side == Side.RED,
                    elevated = isSelected,
                    alpha = if (isDraggedSource) 0.3f else 1f,
                    rotate180 = rotateTopSidePieces && piece.side == topSide,
                    palette = palette,
                    textPaint = pieceTextPaint
                )
            }

            // Animated piece during slide transition
            if (animatingMove != null) {
                val movingPiece = board.pieceAt(animatingMove.to)
                if (movingPiece != null) {
                    val fromPt = toOffset(animatingMove.from)
                    val toPt = toOffset(animatingMove.to)
                    val cur = Offset(
                        x = fromPt.x + (toPt.x - fromPt.x) * animT,
                        y = fromPt.y + (toPt.y - fromPt.y) * animT
                    )
                    drawPiece(
                        center = cur,
                        radius = cellSize * 0.46f,
                        label = movingPiece.label,
                        isRed = movingPiece.side == Side.RED,
                        elevated = true,
                        alpha = 1f,
                        rotate180 = rotateTopSidePieces && movingPiece.side == topSide,
                        palette = palette,
                        textPaint = pieceTextPaint
                    )
                }
            }

            // Capture rings drawn over enemy pieces
            for (target in legalTargets) {
                if (board.pieceAt(target) != null) {
                    val pt = toOffset(target)
                    drawCircle(
                        color = palette.primaryAccent.copy(alpha = 0.9f),
                        radius = cellSize * 0.465f,
                        center = pt,
                        style = Stroke(width = 4.6f)
                    )
                }
            }

            // Hint move arrow
            if (hintMove != null) {
                drawArrow(
                    from = toOffset(hintMove.from),
                    to = toOffset(hintMove.to),
                    color = palette.secondaryAccent,
                    cellSize = cellSize
                )
            }

            // Lifted dragged piece rendered above everything else
            if (draggingFrom != null) {
                val draggedPiece = board.pieceAt(draggingFrom!!)
                if (draggedPiece != null) {
                    drawPiece(
                        center = dragFingerPos,
                        radius = cellSize * 0.50f,
                        label = draggedPiece.label,
                        isRed = draggedPiece.side == Side.RED,
                        elevated = true,
                        alpha = 0.96f,
                        rotate180 = rotateTopSidePieces && draggedPiece.side == topSide,
                        palette = palette,
                        textPaint = pieceTextPaint
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStarMarker(lineColor: Color, center: Offset, cellSize: Float, showLeft: Boolean, showRight: Boolean) {
    val gap = cellSize * 0.085f
    val len = cellSize * 0.17f
    val stroke = 1.6f
    if (showLeft) {
        drawLine(lineColor, Offset(center.x - gap - len, center.y - gap), Offset(center.x - gap, center.y - gap), stroke)
        drawLine(lineColor, Offset(center.x - gap, center.y - gap - len), Offset(center.x - gap, center.y - gap), stroke)
        drawLine(lineColor, Offset(center.x - gap - len, center.y + gap), Offset(center.x - gap, center.y + gap), stroke)
        drawLine(lineColor, Offset(center.x - gap, center.y + gap + len), Offset(center.x - gap, center.y + gap), stroke)
    }
    if (showRight) {
        drawLine(lineColor, Offset(center.x + gap, center.y - gap), Offset(center.x + gap + len, center.y - gap), stroke)
        drawLine(lineColor, Offset(center.x + gap, center.y - gap - len), Offset(center.x + gap, center.y - gap), stroke)
        drawLine(lineColor, Offset(center.x + gap, center.y + gap), Offset(center.x + gap + len, center.y + gap), stroke)
        drawLine(lineColor, Offset(center.x + gap, center.y + gap + len), Offset(center.x + gap, center.y + gap), stroke)
    }
}

private fun DrawScope.drawCornerBracket(center: Offset, half: Float, color: Color, strokeWidth: Float) {
    val seg = half * 0.42f
    drawLine(color, Offset(center.x - half, center.y - half), Offset(center.x - half + seg, center.y - half), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x - half, center.y - half), Offset(center.x - half, center.y - half + seg), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + half, center.y - half), Offset(center.x + half - seg, center.y - half), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + half, center.y - half), Offset(center.x + half, center.y - half + seg), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x - half, center.y + half), Offset(center.x - half + seg, center.y + half), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x - half, center.y + half), Offset(center.x - half, center.y + half - seg), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + half, center.y + half), Offset(center.x + half - seg, center.y + half), strokeWidth, cap = StrokeCap.Round)
    drawLine(color, Offset(center.x + half, center.y + half), Offset(center.x + half, center.y + half - seg), strokeWidth, cap = StrokeCap.Round)
}

private fun DrawScope.drawPiece(
    center: Offset,
    radius: Float,
    label: String,
    isRed: Boolean,
    elevated: Boolean,
    alpha: Float,
    rotate180: Boolean,
    palette: BoardThemePalette,
    textPaint: Paint
) {
    val shadowOffset = if (elevated) radius * 0.16f else radius * 0.09f
    drawCircle(
        color = Color(0x52210E05).copy(alpha = 0.34f * alpha),
        radius = radius * 1.02f,
        center = Offset(center.x + shadowOffset * 0.45f, center.y + shadowOffset)
    )
    drawCircle(
        color = palette.pieceRim.copy(alpha = alpha),
        radius = radius,
        center = Offset(center.x, center.y + radius * 0.05f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.pieceFaceLight.copy(alpha = alpha), palette.pieceFaceDark.copy(alpha = alpha)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.35f
        ),
        radius = radius * 0.96f,
        center = center
    )

    val inkColor = (if (isRed) palette.redInk else palette.blackInk).copy(alpha = alpha)
    drawCircle(
        color = inkColor.copy(alpha = 0.72f * alpha),
        radius = radius * 0.80f,
        center = center,
        style = Stroke(width = (radius * 0.065f).coerceAtLeast(1.8f))
    )
    if (elevated) {
        drawCircle(
            color = palette.goldAccent.copy(alpha = alpha),
            radius = radius * 1.03f,
            center = center,
            style = Stroke(width = 3.2f)
        )
    }

    textPaint.color = inkColor.toArgb()
    textPaint.textSize = radius * 1.16f
    val baseline = center.y - (textPaint.descent() + textPaint.ascent()) / 2f
    val nc = drawContext.canvas.nativeCanvas
    if (rotate180) {
        nc.save()
        nc.rotate(180f, center.x, center.y)
        nc.drawText(label, center.x, baseline, textPaint)
        nc.restore()
    } else {
        nc.drawText(label, center.x, baseline, textPaint)
    }
}

private fun DrawScope.drawArrow(from: Offset, to: Offset, color: Color, cellSize: Float) {
    val angle = atan2((to.y - from.y).toDouble(), (to.x - from.x).toDouble())
    val headLen = cellSize * 0.36f
    val lineEnd = Offset(
        to.x - (cos(angle) * headLen * 0.65).toFloat(),
        to.y - (sin(angle) * headLen * 0.65).toFloat()
    )
    drawLine(
        color = color.copy(alpha = 0.92f),
        start = from,
        end = lineEnd,
        strokeWidth = cellSize * 0.11f,
        cap = StrokeCap.Round
    )
    val path = Path().apply {
        moveTo(to.x, to.y)
        lineTo(
            to.x - (cos(angle - PI / 6.0) * headLen).toFloat(),
            to.y - (sin(angle - PI / 6.0) * headLen).toFloat()
        )
        lineTo(
            to.x - (cos(angle + PI / 6.0) * headLen).toFloat(),
            to.y - (sin(angle + PI / 6.0) * headLen).toFloat()
        )
        close()
    }
    drawPath(path, color = color.copy(alpha = 0.95f))
}
