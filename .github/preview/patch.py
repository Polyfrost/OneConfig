path = 'minecraft/src/main/kotlin/org/polyfrost/oneconfig/test/TestMod_Test.kt'
source = open(path).read()
start = source.index('            //? if > 1.8.9 {\n            tree.addMetadata("preview"')
end = source.index('            tree.addMetadata("previewGlow"')


def fill(args):
    return f"""//~ if = 1.8.9 'ctx.fill' -> 'GuiElement.fill'
                ctx.fill({args})
"""


preview = """            //? if > 1.8.9 {
            tree.addMetadata("preview", ConfigPreview { ctx, width, height, mouseX, mouseY, _ ->
            //?} else
            //tree.addMetadata("preview", ConfigPreview { width, height, mouseX, mouseY, _ ->
                for (y in 0 until height) for (x in 0 until width) {
                """ + fill('x, y, x + 1, y + 1, if ((x + y) % 2 == 0) 0xFFFF00FF.toInt() else 0xFF00FF00.toInt()') + """                }
                //? if > 1.8.9 {
                ctx.enableScissor(2, 2, 8, 8)
                ctx.fill(0, 0, width, height, 0xFF0000FF.toInt())
                ctx.disableScissor()
                //?}
                if (mouseX in 0 until width && mouseY in 0 until height) {
                """ + fill('mouseX, mouseY, mouseX + 1, mouseY + 1, -1') + """                }
            })
"""
open(path, 'w').write(source[:start] + preview + source[end:])
