package net.maxurhino.loom_engine.backend.utils.extensions

import com.badlogic.gdx.math.Vector2
import org.joml.Vector2f

operator fun Vector2f.plusAssign(other: Vector2f) {
    add(other)
}
operator fun Vector2f.plus(other: Vector2f): Vector2f = this.add(other)
operator fun Vector2f.times(other: Vector2f): Vector2f = this.mul(other)

operator fun Vector2.plusAssign(other: Vector2) {
    add(other)
}
operator fun Vector2.plus(other: Vector2): Vector2 = this.add(other)
operator fun Vector2.times(other: Vector2): Vector2 = this.set(this.x * other.x, this.y * other.y)
operator fun Vector2.times(other: Pair<Float, Float>): Vector2 = this * Vector2(other.first, other.second)

fun Vector2f.toGdx(): Vector2 = Vector2(this.x, this.y)

fun Vector2f.invertY(): Vector2f = this * Vector2f(1f, -1f)
fun Vector2.invertY (): Vector2  = this * Vector2( 1f, -1f)