package org.polyfrost.oneconfig.utils.v1

public object TableHelper {
    @JvmStatic
    public fun makeTableFromRows(message: String, vararg rows: Array<String>): String {
        val widths = IntArray(rows[0].size)
        for (row in rows) {
            for (i in row.indices) {
                widths[i] = Math.max(widths[i], row[i].length)
            }
        }
        var maxSize = 1
        for (width in widths) {
            maxSize += width + 3
        }
        val cap = message.length + maxSize * (rows.size + 4)
        val sb = StringBuilder(cap)
        sb.append(message).append('\n')

        for (_ in 0 until maxSize) {
            sb.append('-')
        }
        sb.append('\n')
        var first = true
        for (row in rows) {
            sb.append("| ")
            for (i in row.indices) {
                sb.append(row[i])
                for (_ in 0 until widths[i] - row[i].length) {
                    sb.append(' ')
                }
                sb.append(" | ")
            }
            sb.append('\n')
            if (first) {
                for (_ in 0 until maxSize) {
                    sb.append('-')
                }
                sb.append('\n')
                first = false
            }
        }
        for (_ in 0 until maxSize) {
            sb.append('-')
        }

        return sb.toString()
    }

    @JvmStatic
    public fun makeTableFromColumns(message: String, vararg columns: Array<String>): String {
        val rows = Array(columns[0].size) { row -> Array(columns.size) { column -> columns[column][row] } }
        return makeTableFromRows(message, *rows)
    }
}
