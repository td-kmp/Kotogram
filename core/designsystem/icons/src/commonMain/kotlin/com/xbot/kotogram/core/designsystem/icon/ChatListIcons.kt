@file:Suppress("MagicNumber")

package com.xbot.kotogram.core.designsystem.icon

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import com.xbot.kotogram.core.designsystem.extensions.fill
import com.xbot.kotogram.core.designsystem.extensions.line
import com.xbot.kotogram.core.designsystem.extensions.lineFill
import com.xbot.kotogram.core.designsystem.extensions.polyline
import com.xbot.kotogram.core.designsystem.extensions.roundRect
import com.xbot.kotogram.core.designsystem.extensions.stroke

// Copied from Telegram for iOS's Chat List/ComposeIcon (ic_create.pdf), 3 points up and left onto the 24 grid.
internal fun composeIcon() = icon("Compose") {
    lineFill {
        moveTo(15.5f, 3.335f)
        curveTo(15.8673f, 3.335f, 16.165f, 3.6327f, 16.165f, 4f)
        curveTo(16.165f, 4.3673f, 15.8673f, 4.665f, 15.5f, 4.665f)
        lineTo(6f, 4.665f)
        curveTo(5.2627f, 4.665f, 4.665f, 5.2627f, 4.665f, 6f)
        lineTo(4.665f, 18f)
        curveTo(4.665f, 18.7373f, 5.2627f, 19.335f, 6f, 19.335f)
        lineTo(18f, 19.335f)
        curveTo(18.7373f, 19.335f, 19.335f, 18.7373f, 19.335f, 18f)
        lineTo(19.335f, 8.5f)
        curveTo(19.335f, 8.1327f, 19.6327f, 7.835f, 20f, 7.835f)
        curveTo(20.3673f, 7.835f, 20.665f, 8.1327f, 20.665f, 8.5f)
        lineTo(20.665f, 18f)
        curveTo(20.665f, 19.4718f, 19.4718f, 20.665f, 18f, 20.665f)
        lineTo(6f, 20.665f)
        curveTo(4.5282f, 20.665f, 3.335f, 19.4718f, 3.335f, 18f)
        lineTo(3.335f, 6f)
        curveTo(3.335f, 4.5282f, 4.5282f, 3.335f, 6f, 3.335f)
        lineTo(15.5f, 3.335f)
        close()
        moveTo(20.5592f, 2.5736f)
        lineTo(20.6111f, 2.6111f)
        lineTo(21.3889f, 3.3889f)
        curveTo(21.4514f, 3.4514f, 21.4639f, 3.5449f, 21.4264f, 3.6198f)
        lineTo(21.3889f, 3.6717f)
        lineTo(11.5303f, 13.5303f)
        curveTo(11.3608f, 13.6998f, 10.8208f, 13.9734f, 9.9102f, 14.3511f)
        curveTo(9.8612f, 14.3714f, 9.8061f, 14.3714f, 9.7571f, 14.3511f)
        curveTo(9.6722f, 14.3159f, 9.6244f, 14.2288f, 9.6353f, 14.1418f)
        lineTo(9.6491f, 14.09f)
        curveTo(9.9975f, 13.2493f, 10.2574f, 12.7245f, 10.4287f, 12.5154f)
        lineTo(10.4697f, 12.4697f)
        lineTo(20.3283f, 2.6111f)
        curveTo(20.3907f, 2.5486f, 20.4843f, 2.5361f, 20.5592f, 2.5736f)
        close()
        moveTo(22.5303f, 1.4697f)
        curveTo(22.7966f, 1.7359f, 22.8208f, 2.1526f, 22.6029f, 2.4462f)
        lineTo(22.5303f, 2.5303f)
        lineTo(22.1419f, 2.9187f)
        curveTo(22.0795f, 2.9811f, 21.9861f, 2.9937f, 21.9112f, 2.9564f)
        lineTo(21.8593f, 2.919f)
        lineTo(21.08f, 2.1427f)
        curveTo(21.0173f, 2.08f, 21.0048f, 1.9864f, 21.0423f, 1.9115f)
        lineTo(21.0798f, 1.8596f)
        lineTo(21.4697f, 1.4697f)
        curveTo(21.7626f, 1.1768f, 22.2374f, 1.1768f, 22.5303f, 1.4697f)
        close()
    }
}

// Copied from Telegram for iOS's Chat List/AddStoryIcon (ic_newstory.pdf), 3 points up and left onto the 24 grid.
@Suppress("LongMethod")
internal fun newStoryIcon() = icon("NewStory") {
    lineFill(PathFillType.EvenOdd) {
        moveTo(11.7848f, 3.6677f)
        curveTo(11.8563f, 3.6659f, 11.928f, 3.665f, 12f, 3.665f)
        curveTo(12.3695f, 3.665f, 12.7332f, 3.689f, 13.0894f, 3.7354f)
        curveTo(13.4536f, 3.7829f, 13.7874f, 3.5262f, 13.8349f, 3.162f)
        curveTo(13.8824f, 2.7979f, 13.6256f, 2.4641f, 13.2615f, 2.4166f)
        curveTo(12.8483f, 2.3627f, 12.4272f, 2.335f, 12f, 2.335f)
        curveTo(9.4144f, 2.335f, 7.0661f, 3.3502f, 5.3317f, 5.0038f)
        curveTo(5.2047f, 5.1248f, 5.0811f, 5.2493f, 4.9608f, 5.377f)
        curveTo(3.3326f, 7.1069f, 2.335f, 9.4369f, 2.335f, 12f)
        curveTo(2.335f, 14.5021f, 3.2858f, 16.7821f, 4.8458f, 18.4985f)
        curveTo(5.1384f, 18.8204f, 5.4524f, 19.1226f, 5.7856f, 19.4026f)
        curveTo(7.377f, 20.7399f, 9.4057f, 21.5735f, 11.6264f, 21.6579f)
        curveTo(11.7503f, 21.6626f, 11.8749f, 21.665f, 12f, 21.665f)
        curveTo(12.4272f, 21.665f, 12.8483f, 21.6372f, 13.2615f, 21.5833f)
        curveTo(13.6256f, 21.5358f, 13.8824f, 21.2021f, 13.8349f, 20.8379f)
        curveTo(13.7874f, 20.4737f, 13.4536f, 20.217f, 13.0894f, 20.2645f)
        curveTo(12.7332f, 20.311f, 12.3695f, 20.335f, 12f, 20.335f)
        curveTo(11.8651f, 20.335f, 11.731f, 20.3318f, 11.5977f, 20.3254f)
        curveTo(9.5983f, 20.2304f, 7.7834f, 19.4309f, 6.3957f, 18.1697f)
        curveTo(6.1736f, 17.9678f, 5.9625f, 17.7542f, 5.7633f, 17.5297f)
        curveTo(4.502f, 16.1082f, 3.7193f, 14.2525f, 3.6677f, 12.2151f)
        curveTo(3.6659f, 12.1436f, 3.665f, 12.0719f, 3.665f, 12f)
        curveTo(3.665f, 11.9071f, 3.6665f, 11.8145f, 3.6695f, 11.7223f)
        curveTo(3.7389f, 9.6024f, 4.5999f, 7.6827f, 5.9665f, 6.2493f)
        curveTo(6.0715f, 6.1392f, 6.1794f, 6.032f, 6.2902f, 5.9278f)
        curveTo(7.7333f, 4.5703f, 9.6603f, 3.7215f, 11.7848f, 3.6677f)
        close()
        moveTo(17.8842f, 4.3321f)
        curveTo(17.593f, 4.1083f, 17.1755f, 4.1629f, 16.9517f, 4.4542f)
        curveTo(16.7279f, 4.7454f, 16.7826f, 5.1629f, 17.0738f, 5.3867f)
        curveTo(17.6515f, 5.8306f, 18.1694f, 6.3485f, 18.6133f, 6.9261f)
        curveTo(18.8371f, 7.2173f, 19.2545f, 7.272f, 19.5458f, 7.0482f)
        curveTo(19.837f, 6.8244f, 19.8916f, 6.4069f, 19.6678f, 6.1157f)
        curveTo(19.1535f, 5.4464f, 18.5535f, 4.8464f, 17.8842f, 4.3321f)
        close()
        moveTo(21.5833f, 10.7385f)
        curveTo(21.5358f, 10.3743f, 21.2021f, 10.1176f, 20.8379f, 10.1651f)
        curveTo(20.4737f, 10.2126f, 20.217f, 10.5463f, 20.2645f, 10.9105f)
        curveTo(20.311f, 11.2668f, 20.335f, 11.6304f, 20.335f, 12f)
        curveTo(20.335f, 12.3695f, 20.311f, 12.7332f, 20.2645f, 13.0894f)
        curveTo(20.217f, 13.4536f, 20.4737f, 13.7874f, 20.8379f, 13.8349f)
        curveTo(21.2021f, 13.8824f, 21.5358f, 13.6256f, 21.5833f, 13.2615f)
        curveTo(21.6372f, 12.8483f, 21.665f, 12.4272f, 21.665f, 12f)
        curveTo(21.665f, 11.5727f, 21.6372f, 11.1516f, 21.5833f, 10.7385f)
        close()
        moveTo(19.6678f, 17.8842f)
        curveTo(19.8916f, 17.593f, 19.837f, 17.1755f, 19.5458f, 16.9517f)
        curveTo(19.2545f, 16.7279f, 18.8371f, 16.7826f, 18.6133f, 17.0738f)
        curveTo(18.1694f, 17.6515f, 17.6515f, 18.1694f, 17.0738f, 18.6133f)
        curveTo(16.7826f, 18.8371f, 16.7279f, 19.2545f, 16.9517f, 19.5458f)
        curveTo(17.1755f, 19.837f, 17.593f, 19.8916f, 17.8842f, 19.6678f)
        curveTo(18.5535f, 19.1535f, 19.1535f, 18.5535f, 19.6678f, 17.8842f)
        close()
        moveTo(12f, 7.335f)
        curveTo(12.3672f, 7.335f, 12.665f, 7.6327f, 12.665f, 8f)
        lineTo(12.665f, 11.335f)
        lineTo(16f, 11.335f)
        curveTo(16.3672f, 11.335f, 16.665f, 11.6327f, 16.665f, 12f)
        curveTo(16.665f, 12.3672f, 16.3672f, 12.665f, 16f, 12.665f)
        lineTo(12.665f, 12.665f)
        lineTo(12.665f, 16f)
        curveTo(12.665f, 16.3672f, 12.3672f, 16.665f, 12f, 16.665f)
        curveTo(11.6327f, 16.665f, 11.335f, 16.3672f, 11.335f, 16f)
        lineTo(11.335f, 12.665f)
        lineTo(8f, 12.665f)
        curveTo(7.6327f, 12.665f, 7.335f, 12.3672f, 7.335f, 12f)
        curveTo(7.335f, 11.6327f, 7.6327f, 11.335f, 8f, 11.335f)
        lineTo(11.335f, 11.335f)
        lineTo(11.335f, 8f)
        curveTo(11.335f, 7.6327f, 11.6327f, 7.335f, 12f, 7.335f)
        close()
    }
}

// Copied from Material Icons' edit (baseline_create_24, Telegram X's new message button), Apache 2.0.
internal fun editFilledIcon() = icon("EditFilled") {
    fill {
        moveTo(3f, 17.25f)
        verticalLineTo(21f)
        horizontalLineToRelative(3.75f)
        lineTo(17.81f, 9.94f)
        lineToRelative(-3.75f, -3.75f)
        lineTo(3f, 17.25f)
        close()
        moveTo(20.71f, 7.04f)
        curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
        lineToRelative(-2.34f, -2.34f)
        curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
        lineToRelative(-1.83f, 1.83f)
        lineToRelative(3.75f, 3.75f)
        lineToRelative(1.83f, -1.83f)
        close()
    }
}

internal fun editIcon() = icon("Edit") {
    pencil(Center, length = 15f, width = 3f)
}

internal fun pinIcon() = icon("Pin") {
    group(rotate = 45f, pivotX = 12f, pivotY = 12f) {
        stroke(width = LINE) {
            roundRect(9f, 3.5f, 15f, 6f, 1f)
            polyline(
                [
                    Offset(10f, 6f),
                    Offset(10f, 10.5f),
                    Offset(7.5f, 13.5f),
                    Offset(16.5f, 13.5f),
                    Offset(14f, 10.5f),
                    Offset(14f, 6f),
                ],
            )
            line(Offset(12f, 13.5f), Offset(12f, 20.5f))
        }
    }
}

internal fun archiveIcon() = icon("Archive") {
    stroke(width = LINE) {
        roundRect(4f, 4.5f, 20f, 8.5f, 1.5f)
        moveTo(5.5f, 8.5f)
        lineTo(5.5f, 17.5f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7.5f, 19.5f)
        lineTo(16.5f, 19.5f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.5f, 17.5f)
        lineTo(18.5f, 8.5f)
        line(Offset(10f, 12f), Offset(14f, 12f))
    }
}

internal fun folderIcon() = icon("Folder") {
    stroke(width = LINE) {
        moveTo(3.5f, 8f)
        lineTo(3.5f, 17f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 5.5f, 19f)
        lineTo(18.5f, 19f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.5f, 17f)
        lineTo(20.5f, 10f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.5f, 8f)
        lineTo(11.5f, 8f)
        lineTo(9.5f, 6f)
        lineTo(5.5f, 6f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 3.5f, 8f)
        close()
    }
}

internal fun bookmarkIcon() = icon("Bookmark") {
    stroke(width = LINE) {
        moveTo(6.5f, 19.5f)
        lineTo(6.5f, 6.5f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.5f, 4.5f)
        lineTo(15.5f, 4.5f)
        arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 6.5f)
        lineTo(17.5f, 19.5f)
        lineTo(12f, 15.5f)
        close()
    }
}

private fun ImageVector.Builder.pencil(
    center: Offset,
    length: Float,
    width: Float,
) {
    group(rotate = 45f, pivotX = center.x, pivotY = center.y) {
        val left = center.x - width / 2
        val right = center.x + width / 2
        val top = center.y - length / 2
        val tip = center.y + length / 2
        val bodyEnd = tip - width * 1.2f
        stroke(width = LINE) {
            roundRect(left, top, right, bodyEnd, width / 4)
            polyline([Offset(left, bodyEnd), Offset(center.x, tip), Offset(right, bodyEnd)])
            line(Offset(left, top + width), Offset(right, top + width))
        }
    }
}
