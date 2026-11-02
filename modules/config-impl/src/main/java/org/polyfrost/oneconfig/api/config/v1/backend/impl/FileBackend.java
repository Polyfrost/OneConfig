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

package org.polyfrost.oneconfig.api.config.v1.backend.impl;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.backend.Backend;
import org.polyfrost.oneconfig.api.config.v1.exceptions.SerializationException;
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer;
import org.polyfrost.oneconfig.api.platform.v1.Platform;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FileBackend extends Backend {
    private static final Charset CHARSET = StandardCharsets.UTF_8;
    public final Path folder;
    private final Map<String, FileSerializer<String>> serializers = new HashMap<>(4);
    private volatile WatchService watcherService = null;
    private final Set<String> selfEvents = ConcurrentHashMap.newKeySet();
    private final Map<String, byte[]> knownContent = new ConcurrentHashMap<>();

    @SafeVarargs
    @SuppressWarnings("this-escape") // addSerializer only touches the map initialized above
    public FileBackend(Path folder, FileSerializer<String>... serializers) {
        this.folder = folder;
        for (FileSerializer<String> s : serializers) {
            addSerializer(s);
        }
        mkdirs(folder);
    }

    protected static Path mkdirs(Path p) {
        try {
            return Files.createDirectories(p);
        } catch (IOException e) {
            throw new SerializationException("Failed to create directory", e);
        }
    }

    protected static String read(Path p) {
        try {
            return new String(Files.readAllBytes(p), CHARSET);
        } catch (Exception e) {
            throw new SerializationException("Failed to read file", e);
        }
    }

    protected static void write(Path p, String s) {
        write(p, s.getBytes(CHARSET));
    }

    private static void write(Path p, byte[] data) {
        Path tmp = p.resolveSibling(p.getFileName() + ".tmp");
        try {
            Files.createDirectories(p.getParent());
            AtomicFiles.write(p, data);
        } catch (Exception e) {
            throw new SerializationException("Failed to write file", e);
        }
    }

    public synchronized FileBackend addWatcher() throws IOException {
        if (watcherService != null) return this;
        WatchService service = folder.getFileSystem().newWatchService();
        // saves replace files by rename, which is reported as ENTRY_CREATE rather than ENTRY_MODIFY
        folder.register(service, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE);
        knownContent.clear();
        watcherService = service;

        Thread t = new Thread(() -> {
            int i = 0;
            while (watcherService == service) {
                try {
                    WatchKey key = service.take();
                    for (WatchEvent<?> event : key.pollEvents()) {
                        if (watcherService != service) break;
                        if (event.kind() == StandardWatchEventKinds.OVERFLOW) {
                            continue;
                        }
                        Path p = (Path) event.context();
                        String id = p.toString();
                        boolean deleted = event.kind() == StandardWatchEventKinds.ENTRY_DELETE;
                        // Windows may report the target of a replacing rename as deleted; keep the mark for its create event
                        if (deleted && Files.exists(folder.resolve(id))) continue;
                        if (selfEvents.remove(id)) {
                            Backend.LOGGER.debug("Dodged self-created event for {}!", id);
                            continue;
                        }
                        if (!exists(id)) continue;

                        if (deleted) {
                            LOGGER.info("config {} deleted? saving", id);
                            Platform.screen().runOnUiThread(() -> {
                                if (watcherService == service && exists(id) && !Files.exists(folder.resolve(id))) save(id);
                            });
                        } else if (isExternalChange(id)) {
                            LOGGER.info("config {} modified externally, reloading", id);
                            requestUpdate(id, () -> watcherService == service);
                        }
                    }
                    if (watcherService != service) break;
                    if (!key.reset()) {
                        LOGGER.error("file watcher is invalid; disabled!");
                        break;
                    }
                } catch (ClosedWatchServiceException e) {
                    break;
                } catch (Exception e) {
                    i++;
                    LOGGER.error("error with config file watcher (error no. {})", i, e);
                    if (i > 10) {
                        LOGGER.error("Too many errors, shutting down file watcher!");
                        break;
                    }
                }
            }
            synchronized (FileBackend.this) {
                if (watcherService == service) watcherService = null;
            }
            try {
                service.close();
            } catch (IOException e) {
                LOGGER.error("Failed to close file watcher service", e);
            }
        });
        t.setName("OneConfig Config Watcher");
        t.setDaemon(true);
        t.start();
        LOGGER.info("installed watcher to ./{}", folder);
        return this;
    }

    private synchronized boolean isExternalChange(String id) {
        if (!canUpdate(id)) return false;
        Path p = folder.resolve(id);
        if (!Files.isRegularFile(p)) return false;
        byte[] digest;
        try {
            digest = digest(Files.readAllBytes(p));
        } catch (IOException e) {
            return true;
        }
        byte[] known = knownContent.put(id, digest);
        if (known != null && MessageDigest.isEqual(known, digest)) {
            LOGGER.debug("config {} modified but content is unchanged, skipping reload", id);
            return false;
        }
        return true;
    }

    private static byte[] digest(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean hasWatcher() {
        return watcherService != null;
    }

    public synchronized void closeWatcher() {
        WatchService service = watcherService;
        watcherService = null;
        if (service == null) return;
        try {
            service.close();
        } catch (IOException e) {
            LOGGER.error("Failed to close file watcher service", e);
        }
    }

    public void dodge(String fileName) {
        if (fileName != null) selfEvents.add(fileName);
    }

    public Tree load0(Path p, String id) throws Exception {
        if (!Files.exists(p)) return null;
        FileSerializer<String> serializer = getSerializer(p);
        if (serializer == null) {
            LOGGER.error("No serializer found for loading file {}", p);
            return null;
        }
        String src = read(p);
        if (src.trim().isEmpty()) {
            LOGGER.warn("read empty contents for config ID {}, skipping update (not marking corrupted)", id);
            return null;
        }
        try {
            return serializer.deserialize(src);
        } catch (Exception e) {
            LOGGER.error("Failed to load config ID {}, marking file as corrupted, config will be reset!", id, e);
            try {
                Files.move(p, p.resolveSibling(p.getFileName() + ".corrupted"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveFailure) {
                // the reset saves defaults over p, so a backup must exist somewhere first
                LOGGER.error("Failed to move corrupted config {}, copying it instead", id, moveFailure);
                Files.copy(p, folder.resolve(id + ".corrupted." + System.currentTimeMillis()));
            }
            return null;
        }
    }

    @Override
    protected Tree load0(@NotNull String id) throws Exception {
        return load0(folder.resolve(id), id);
    }

    @Override
    public boolean save0(@NotNull Tree tree) {
        Path p = folder.resolve(tree.getID());
        FileSerializer<String> serializer = getSerializer(p);
        if (serializer == null) {
            LOGGER.error("No serializer found for saving file {}", p);
            return false;
        }
        // saves come from both the game thread and a worker; serializing and writing under one lock keeps them
        // from sharing the .tmp file and makes the last save the one that lands on disk
        synchronized (this) {
            byte[] data = serializer.serialize(tree).getBytes(CHARSET);
            String name = p.getFileName().toString();
            // marked first so the watcher can't see the rename before the mark exists
            dodge(name);
            try {
                write(p, data);
            } catch (RuntimeException e) {
                selfEvents.remove(name);
                throw e;
            }
            knownContent.put(tree.getID(), digest(data));
        }
        return true;
    }

    @Override
    protected boolean delete0(@NotNull Tree tree) throws Exception {
        Path p = folder.resolve(tree.getID());
        if (!Files.exists(p)) return false;
        Files.delete(p);
        knownContent.remove(tree.getID());
        return true;
    }

    /**
     * Gather all files in this directory and make trees of them where possible
     */
    public Collection<Tree> gatherAll() {
        return gatherAll(null);
    }

    /**
     * Inspect all files in this directory (and optionally the given directory) and make trees of them where possible
     */
    public Collection<Tree> gatherAll(@Nullable String sub) {
        ArrayList<Tree> out = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(mkdirs(sub != null ? folder.resolve(sub) : folder))) {
            for (Path p : stream) {
                if (!Files.isRegularFile(p) || p.toString().contains(".corrupted")) continue;
                FileSerializer<String> serializer = getSerializer(p);
                if (serializer == null) continue;
                try {
                    Tree t = serializer.deserialize(read(p));
                    String id = folder.relativize(p).toString();
                    String separator = p.getFileSystem().getSeparator();
                    if (!"/".equals(separator)) id = id.replace(separator, "/");
                    t.setID(id);
                    out.add(t);
                } catch (Exception e) {
                    LOGGER.error("didn't gather tree from {}: {}", p, e.getMessage());
                }
            }
        } catch (IOException e) {
            LOGGER.error("Failed to gather all configs", e);
        }
        out.trimToSize();
        return out;
    }

    @UnmodifiableView
    public Collection<FileSerializer<String>> getSerializers() {
        return serializers.values();
    }

    public void addSerializer(FileSerializer<String> serializer) {
        for (String ext : serializer.getExtensions()) {
            FileSerializer<?> out = this.serializers.putIfAbsent(ext, serializer);
            if (out != null) LOGGER.warn("Serializer already registered for extension {}", ext);
        }
    }

    @Override
    protected boolean corrupt0(Tree t) {
        Path p = folder.resolve(t.getID());
        try {
            Files.move(p, folder.resolve(t.getID() + ".corrupted"), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to mark config {} as corrupted", t.getID(), e);
            return false;
        }
    }

    protected FileSerializer<String> getSerializer(Path p) {
        String path = p.toString();
        int i = path.lastIndexOf('.');
        if (i == -1) {
            return serializers.get(".yml");
        }
        return serializers.get(path.substring(i));
    }
}
