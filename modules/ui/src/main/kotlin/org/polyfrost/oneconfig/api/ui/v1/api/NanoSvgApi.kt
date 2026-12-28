package org.polyfrost.oneconfig.api.ui.v1.api

import java.nio.ByteBuffer

public interface NanoSvgApi {
    public fun parse(data: ByteBuffer): SVG

    public fun delete(address: Long)

    public fun rasterize(address: Long, x: Float, y: Float, scale: Float, data: ByteBuffer, w: Int, h: Int, stride: Int)

    public class SVG public constructor(@JvmField public val address: Long, @JvmField public val width: Float, @JvmField public val height: Float)
}
