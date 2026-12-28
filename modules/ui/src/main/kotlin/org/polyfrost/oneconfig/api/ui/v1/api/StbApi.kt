package org.polyfrost.oneconfig.api.ui.v1.api

import java.nio.ByteBuffer

@Suppress("FunctionNaming", "FunctionParameterNaming") // named after the stb functions they call
public interface StbApi {

    public fun image_load_from_memory(buffer: ByteBuffer, widthOutput: IntArray, heightOutput: IntArray, channelsOutput: IntArray, desiredChannels: Int): ByteBuffer?

    public fun image_failure_reason(): String?

    public fun image_free(image: ByteBuffer)

    public fun image_write_png(filename: String, w: Int, h: Int, comp: Int, data: ByteBuffer, strideInBytes: Int)

    public fun font_CreateFontInfo(): StbFontInfo

    public fun font_CreatePackRange(): Long

    public fun font_CreatePackedCharArray(capacity: Int): Long

    public fun font_CreatePackContext(): Long

    public fun font_InitFont(info: StbFontInfo, data: ByteBuffer): Boolean

    public fun font_FindGlyphIndex(info: StbFontInfo, codepoint: Int): Int

    public fun font_ScaleForMappingEmToPixels(info: StbFontInfo, pixels: Float): Float

    public fun font_GetFontVMetrics(info: StbFontInfo, ascent: IntArray, descent: IntArray, lineGap: IntArray)

    public fun font_GetGlyphHMetrics(info: StbFontInfo, glyphIndex: Int, advanceWidth: IntArray, leftSideBearing: IntArray)

    public fun font_GetGlyphBitmap(info: StbFontInfo, scaleX: Float, scaleY: Float, glyphIndex: Int, w: IntArray, h: IntArray, x_off: IntArray, y_off: IntArray): ByteBuffer?

    public fun font_GetGlyphSDF(
        info: StbFontInfo,
        scale: Float,
        glyphIndex: Int,
        padding: Int,
        onEdgeValue: Byte,
        pixelDistScale: Float,
        w: IntArray,
        h: IntArray,
        x_off: IntArray,
        y_off: IntArray,
    ): ByteBuffer?

    public fun font_PackBegin(packCtx: Long, pixels: ByteBuffer, width: Int, height: Int, strideInBytes: Int, padding: Int, allocCtx: Long): Boolean

    public fun font_PackFontRange(
        packCtx: Long,
        fontData: ByteBuffer,
        fontIndex: Int,
        fontSize: Float,
        firstUnicodeCodepointInRange: Int,
        numCharsInRange: Int,
        packedCharArray: Long,
    ): Boolean

    public fun font_PackEnd(packCtx: Long)

    public fun font_RangeSetFontSize(range: Long, size: Float)

    public fun font_RangeSetFirstUnicodeCodepointInRange(range: Long, firstUnicodeCodepointInRange: Int)

    public fun font_RangeSetNumChars(range: Long, numCharsInRange: Int)

    public fun font_RangeSetChardata(range: Long, packedCharArray: Long)

    public fun font_GetPackedGlyph(packedCharArray: Long, index: Int): Long

    public fun glyph_x0(glyph: Long): Short

    public fun glyph_y0(glyph: Long): Short

    public fun glyph_x1(glyph: Long): Short

    public fun glyph_y1(glyph: Long): Short

    public fun glyph_xadvance(glyph: Long): Float

    public fun glyph_xoff(glyph: Long): Float

    public fun glyph_yoff(glyph: Long): Float

    public interface StbFontInfo {
        public fun address(): Long
        public fun free()
    }
}
