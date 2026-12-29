package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer

class SecureShareCodeTest {
    private fun secure(id: String, value: String): Property<String> =
        Properties.simple(id, id, "", value).also { it.addMetadata("secure", true) }

    @Test
    fun shareCodesLeaveOutValuesNoOptionDeclares() {
        val tree = Tree.tree("leftover_share_code").put(Properties.simple("name", "Name", "", "mine"))
        tree.overwrite(NightConfigSerializer.JSON.deserialize("""{ "name": "stored", "oldKey": "dropped-secret" }"""), true)
        val other = Tree.tree("leftover_share_code").put(Properties.simple("name", "Name", "", ""), Properties.simple("oldKey", "Key", "", "mine"))

        val result = other.applyShareCode(tree.toShareCode("t:"), "t:")

        assertEquals(ShareCodeResult.Success(listOf("name"), emptyList()), result)
        assertEquals("mine", other.getProp("oldKey").get())
    }

    @Test
    fun leavesSecureValuesOutOfCodes() {
        val key = secure("key", "secret")
        val name = Properties.simple("name", "Name", "", "shared")
        val tree = Tree.tree("secure_share_code").put(key, name)
        val code = tree.toShareCode("t:")
        key.setAs("mine")
        name.setAs("changed")

        val result = tree.applyShareCode(code, "t:")

        assertEquals(ShareCodeResult.Success(listOf("name"), emptyList()), result)
        assertEquals("mine", key.get())
        assertEquals("shared", name.get())
    }

    @Test
    fun doesNotApplyValuesToSecureOptions() {
        val code = Tree.tree("secure_share_code").put(Properties.simple("key", "Key", "", "theirs")).toShareCode("t:")
        val key = secure("key", "mine")
        val tree = Tree.tree("secure_share_code").put(key)

        val result = tree.applyShareCode(code, "t:")

        assertEquals(ShareCodeResult.Success(emptyList(), listOf("key")), result)
        assertEquals("mine", key.get())
    }

    @Test
    fun codesKeepEnumsAndSectionsOfListEntries() {
        fun list(rows: List<Row>): Pair<Tree, () -> List<Row>> {
            var current = rows
            val prop = TreeList.property("rows", "Rows", null, { current }, { current = it }, { Row() }, { row, _ ->
                Tree.tree("row").put(
                    Properties.functional({ row.side }, { row.side = it }, "side", null, null, Side::class.java),
                    Tree.tree("size").put(Properties.functional({ row.width }, { row.width = it }, "width", null, null, Int::class.javaObjectType)),
                )
            })
            return Tree.tree("enum_share_code").put(prop) to { current }
        }
        val receiver = list(emptyList())

        receiver.first.applyShareCode(list(listOf(Row(Side.RIGHT, 5), Row(Side.LEFT, 6))).first.toShareCode("t:"), "t:")

        assertEquals(listOf(Side.RIGHT to 5, Side.LEFT to 6), receiver.second().map { it.side to it.width })
    }

    enum class Side { LEFT, RIGHT }

    class Row(var side: Side = Side.LEFT, var width: Int = 1)

    @Test
    fun leavesUndeclaredFieldsOfMapEntriesOutOfCodes() {
        fun list(entries: List<Map<String, String>>): Tree {
            var current = entries
            return Tree.tree("map_share_code").put(TreeList.property("accounts", "Accounts", null, { current }, { current = it }, { HashMap() }, { _, _ ->
                Tree.tree("account").put(Properties.simple("name", "Name", "", ""))
            }))
        }
        val receiver = Tree.tree("map_share_code").put(Properties.simple("accounts", "Accounts", "", emptyList<Any>(), List::class.java))

        receiver.applyShareCode(list(listOf(mapOf("name" to "work", "token" to "old-secret"))).toShareCode("t:"), "t:")

        assertEquals(listOf(mapOf("name" to "work")), receiver.getProp("accounts").get())
    }

    @Test
    fun leavesTreeListsWithSecureOptionsOutOfCodes() {
        var entries = listOf(arrayOf("work", "secret"))
        val list = TreeList.property(
            "accounts", "Accounts", null,
            { entries }, { entries = it },
            { arrayOf("", "") },
            { entry, _ ->
                Tree.tree("account").put(
                    Properties.functional({ entry[0] }, { entry[0] = it }, "label", null, null, String::class.java),
                    Properties.functional({ entry[1] }, { entry[1] = it }, "secret", null, null, String::class.java)
                        .also { it.addMetadata("secure", true) },
                )
            },
        )
        val name = Properties.simple("name", "Name", "", "shared")
        val tree = Tree.tree("secure_share_code").put(list, name)
        val code = tree.toShareCode("t:")
        entries = listOf(arrayOf("mine", "my-secret"))
        name.setAs("changed")

        val result = tree.applyShareCode(code, "t:")

        assertEquals(ShareCodeResult.Success(listOf("name"), emptyList()), result)
        assertEquals("mine", entries.single()[0])
        assertEquals("my-secret", entries.single()[1])
        assertEquals("shared", name.get())

        val incoming = Tree.tree("secure_share_code")
            .put(Properties.simple("accounts", "Accounts", "", listOf(mapOf("label" to "theirs", "secret" to "their-secret"))))
            .toShareCode("t:")
        val blocked = tree.applyShareCode(incoming, "t:")

        assertEquals(ShareCodeResult.Success(emptyList(), listOf("accounts")), blocked)
        assertEquals("mine", entries.single()[0])
        assertEquals("my-secret", entries.single()[1])
    }
}
