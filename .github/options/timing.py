import sys

p = sys.argv[1]
s = open(p).read()
test = r'''    @Test
    fun timing() {
        val file = dir.resolve("options.txt")
        Files.writeString(file, (0 until 60).joinToString("") { "unknownOption$it:1\n" })
        val options = Options(minecraft, dir.toFile())
        repeat(1500) { options.save() }
        val t = LongArray(3000) { val a = System.nanoTime(); options.save(); System.nanoTime() - a }
        t.sort()
        java.io.File("/tmp/timing.txt").appendText("lines=${Files.readAllLines(file).size} median=${t[1500] / 1000}us p99=${t[2970] / 1000}us max=${t[2999] / 1000}us\n")
    }

'''
mark = '    private fun names() ='
assert s.count(mark) == 1
open(p, 'w').write(s.replace(mark, test + mark))
