package io.hibihako.app.rendering.card

import io.hibihako.app.data.preferences.ArrowDirection

internal fun countdownArrow(distance: Long, futureArrow: ArrowDirection): ArrowDirection? = when {
    distance == 0L -> null
    distance > 0 -> futureArrow
    futureArrow == ArrowDirection.Right -> ArrowDirection.Left
    else -> ArrowDirection.Right
}
