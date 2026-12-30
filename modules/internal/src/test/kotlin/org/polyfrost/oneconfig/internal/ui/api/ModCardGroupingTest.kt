/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.internal.ui.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.ui.v1.ModCardType
import org.polyfrost.oneconfig.api.ui.v1.ModCardTypes
import org.polyfrost.oneconfig.internal.ui.api.UNTYPED_MOD_CARD_RANK
import org.polyfrost.oneconfig.internal.ui.api.buildModGridEntries
import org.polyfrost.oneconfig.internal.ui.api.modCardGroupRank
import org.polyfrost.oneconfig.internal.ui.api.modFavoriteAt
import org.polyfrost.oneconfig.internal.ui.api.modGroupBounds
import java.util.Arrays
import java.util.Comparator

class ModCardGroupingTest {

    @Test
    fun untypedModsRankAheadOfEveryGroup() {
        val untyped = modCardGroupRank("grouping-untyped")
        val first = modCardGroupRank("grouping-a")
        val second = modCardGroupRank("grouping-c")

        assertEquals(UNTYPED_MOD_CARD_RANK, untyped)
        assertTrue(untyped < first, "untyped should sort first")
        assertTrue(first < second, "higher priority types should sort first")
    }

    @Test
    fun headersAreInsertedWhereTheGroupChanges() {
        val entries = build(setOf(), "grouping-untyped", "grouping-a", "grouping-b", "grouping-c")

        assertEquals(
                listOf("grouping-untyped", "modCardType:" + FIRST_TYPE, "grouping-a", "grouping-b",
                        "modCardType:" + SECOND_TYPE, "grouping-c"),
                entries.stream().map { e -> e.key.toString() }.toList()
        )
    }

    @Test
    fun aGroupWithNoVisibleCardsProducesNothing() {
        val entries = build(setOf(), "grouping-untyped", "grouping-c")

        assertEquals(
                listOf("grouping-untyped", "modCardType:" + SECOND_TYPE, "grouping-c"),
                entries.stream().map { e -> e.key.toString() }.toList()
        )
    }

    @Test
    fun collapsedGroupsKeepTheirHeaderAndDropTheirCards() {
        val entries = build(setOf(FIRST_TYPE), "grouping-a", "grouping-b")

        assertEquals(1, entries.size)
        val header = entries[0] as ModGridEntry.Header
        assertFalse(header.expanded)
        assertEquals(2, header.cardCount)
    }

    @Test
    fun cardIsFavoriteAboveTheOtherFavorites() {
        // [HEADER, a, b]
        val entries = build(setOf(), "grouping-a", "grouping-b")
        val onlyA = setOf("grouping-a")

        assertTrue(modFavoriteAt(entries, 1, onlyA::contains), "a lone favorite dropped in place must stay a favorite")
        assertFalse(modFavoriteAt(entries, 2, onlyA::contains), "a card dropped right after the favorites must keep its state")
        assertFalse(modFavoriteAt(entries, 1) { _ -> false }, "the top of a group with no favorites must not become one")
    }

    @Test
    fun groupBoundsCoverTheContiguousCardBlock() {
        val entries = build(setOf(), "grouping-untyped", "grouping-a", "grouping-b", "grouping-c")

        val untyped = modGroupBounds(entries, 0)
        assertEquals(0, untyped.first)
        assertEquals(0, untyped.last)

        val first = modGroupBounds(entries, 3)
        assertEquals(2, first.first)
        assertEquals(3, first.last)

        assertTrue(modGroupBounds(entries, 1).isEmpty(), "a header has no card block")
    }

    private class TestConfigData(override val id: String) : ConfigData {
        override val title: Any
            get() = id

        override val icon: String?
            get() = null

        override val source: ConfigSource
            get() = ConfigSource.OC

        override val category: Config.Category
            get() = Config.Category.OTHER
    }

    companion object {
        private const val FIRST_TYPE = "grouping.first"
        private const val SECOND_TYPE = "grouping.second"

        @BeforeAll
        @JvmStatic
        fun registerTypes() {
            ModCardTypes.register(ModCardType(FIRST_TYPE, "First", null, 20))
            ModCardTypes.register(ModCardType(SECOND_TYPE, "Second", null, 10))
            ModCardTypes.assignAll(FIRST_TYPE, "grouping-a", "grouping-b")
            ModCardTypes.assignAll(SECOND_TYPE, "grouping-c")
        }

        private fun build(collapsed: Set<String>, vararg ids: String): List<ModGridEntry> {
            val cards = Arrays.stream(ids)
                    .map { id -> TestConfigData(id) as ConfigData }
                    .sorted(Comparator.comparingInt { card -> modCardGroupRank(card.id) })
                    .toList()
            return buildModGridEntries(cards, collapsed::contains)
        }
    }
}
