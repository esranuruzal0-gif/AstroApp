package com.example.astroapp.domain.engine

import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

internal object AstroMath {
    fun rad(deg: Double): Double = Math.toRadians(deg)
    fun deg(rad: Double): Double = Math.toDegrees(rad)

    /** Açıyı [0, 360) aralığına getirir. */
    fun norm360(angle: Double): Double {
        val x = angle % 360.0
        return if (x < 0.0) x + 360.0 else x
    }

    /** Açıyı (-180, 180] aralığına getirir. */
    fun norm180(angle: Double): Double {
        val x = norm360(angle)
        return if (x > 180.0) x - 360.0 else x
    }

    fun sinD(a: Double): Double = sin(rad(a))
    fun cosD(a: Double): Double = cos(rad(a))
    fun tanD(a: Double): Double = tan(rad(a))
    fun acosD(x: Double): Double = deg(acos(x))
    fun atan2D(y: Double, x: Double): Double = norm360(deg(atan2(y, x)))
}
