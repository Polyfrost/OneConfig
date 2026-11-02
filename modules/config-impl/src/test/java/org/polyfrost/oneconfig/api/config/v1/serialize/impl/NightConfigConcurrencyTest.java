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

package org.polyfrost.oneconfig.api.config.v1.serialize.impl;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Tree;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class NightConfigConcurrencyTest {
    private static final int THREADS = 4;
    private static final int ITERATIONS = 500;

    @Test
    void yaml() throws Exception {
        stress(NightConfigSerializer.YAML);
    }

    @Test
    void toml() throws Exception {
        stress(NightConfigSerializer.TOML);
    }

    @Test
    void json() throws Exception {
        stress(NightConfigSerializer.JSON);
    }

    private static void stress(FileSerializer<String> serializer) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                // distinct data per thread so results leaking between threads are caught
                int id = i;
                Tree tree = Tree.tree().put(
                        Properties.simple("enabled", null, null, true),
                        Properties.simple("lines", null, null, List.of("a", "b", "line" + id)),
                        Tree.tree("position").put(
                                Properties.simple("x", null, null, 10),
                                Tree.tree("inner").put(Properties.simple("y", null, null, id))
                        )
                );
                String expected = serializer.serialize(tree);
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int j = 0; j < ITERATIONS; j++) {
                        assertEquals(expected, serializer.serialize(tree));
                        Tree parsed = serializer.deserialize(expected);
                        assertEquals(id, ((Number) parsed.getChild("position").getChild("inner").getProp("y").get()).intValue());
                        assertEquals(List.of("a", "b", "line" + id), parsed.getProp("lines").get());
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> f : futures) f.get();
        } finally {
            pool.shutdownNow();
        }
    }
}
