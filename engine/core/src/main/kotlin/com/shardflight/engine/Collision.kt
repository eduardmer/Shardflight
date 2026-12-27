package com.shardflight.engine

/** Circle against the two walls of an obstacle. Slightly forgiving because the circle is the hitbox. */
fun circleHitsObstacle(cx: Float, cy: Float, r: Float, o: Obstacle): Boolean {
    val nx = cx.coerceIn(o.x, o.x + o.width)
    val dx = cx - nx
    if (dx * dx >= r * r) return false
    return circleHitsRect(cx, cy, r, nx, 0f, o.top) || circleHitsRect(cx, cy, r, nx, o.bottom, World.FLOOR)
}

private fun circleHitsRect(cx: Float, cy: Float, r: Float, nx: Float, top: Float, bottom: Float): Boolean {
    if (bottom <= top) return false
    val ny = cy.coerceIn(top, bottom)
    val dx = cx - nx
    val dy = cy - ny
    return dx * dx + dy * dy < r * r
}
