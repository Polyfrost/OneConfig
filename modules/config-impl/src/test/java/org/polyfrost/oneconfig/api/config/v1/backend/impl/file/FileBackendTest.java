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

package org.polyfrost.oneconfig.api.config.v1.backend.impl.file;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileBackendTest {
    @TempDir
    Path dir;

    // stateless, so only the file writes race (the bundled NightConfig writers are not thread-safe)
    private static final FileSerializer<String> RAW = new FileSerializer<>() {
        @Override
        public String[] getExtensions() {
            return new String[]{".txt"};
        }

        @Override
        public String serialize(Tree config) {
            return (String) config.getProp("value").get();
        }

        @Override
        public Tree deserialize(String src) {
            throw new UnsupportedOperationException();
        }
    };

    @Test
    void concurrentSavesNeverTearTheFile() throws Exception {
        FileBackend backend = new FileBackend(dir, RAW);
        Path file = dir.resolve("race.txt");
        List<Tree> trees = new ArrayList<>();
        Set<String> whole = new HashSet<>();
        for (int i = 1; i <= 4; i++) {
            Tree tree = Tree.tree("race.txt");
            tree.put(Properties.simple("value", null, null, "x".repeat(i * 50_000), String.class));
            trees.add(tree);
            backend.save0(tree);
            whole.add(Files.readString(file));
        }

        ExecutorService pool = Executors.newFixedThreadPool(trees.size());
        try {
            for (int round = 0; round < 50; round++) {
                List<Future<?>> saves = new ArrayList<>();
                for (Tree tree : trees) saves.add(pool.submit(() -> backend.save0(tree)));
                for (Future<?> save : saves) save.get();
                assertTrue(whole.contains(Files.readString(file)), "round " + round + " left a torn file");
            }
        } finally {
            pool.shutdownNow();
        }

        if (dir.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Path plain = Files.write(dir.resolve("plain.txt"), new byte[0]);
            assertEquals(Files.getPosixFilePermissions(plain), Files.getPosixFilePermissions(file));
        }
    }

    @Test
    void corruptedFileIsKeptWhenItCannotBeMoved() throws Exception {
        String broken = "{ \"flag\": ";
        Files.writeString(dir.resolve("bad.json"), broken);
        // a non-empty directory in the way makes the usual move to bad.json.corrupted fail
        Files.writeString(Files.createDirectory(dir.resolve("bad.json.corrupted")).resolve("keep"), "");
        @SuppressWarnings("unchecked") // ALL is declared as FileSerializer<?>[] but only holds string serializers
        FileSerializer<String>[] serializers = (FileSerializer<String>[]) NightConfigSerializer.ALL;
        FileBackend backend = new FileBackend(dir, serializers);
        Tree tree = Tree.tree("bad.json");
        tree.put(Properties.simple("flag", null, null, false));

        backend.register(tree);

        List<Path> backups;
        try (Stream<Path> files = Files.list(dir)) {
            backups = files.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().startsWith("bad.json.corrupted"))
                    .collect(Collectors.toList());
        }
        assertEquals(1, backups.size(), "the unreadable file must be backed up before the config is reset");
        assertEquals(broken, Files.readString(backups.get(0)));
    }
}
