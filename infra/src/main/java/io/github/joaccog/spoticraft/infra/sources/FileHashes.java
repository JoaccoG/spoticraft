package io.github.joaccog.spoticraft.infra.sources;

import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/**
 * The SHA-256 of the player's music files, which identifies an imported track (ADR-0011). Hashing reads a whole file,
 * so the {@code file_hashes} table of the library remembers each hash with the size and the time of change of the
 * file. A file that has neither changed is not read again.
 */
public final class FileHashes {
    private static final int BUFFER = 1 << 16;

    private final LibraryDatabase library;

    @Inject
    public FileHashes(LibraryDatabase library) {
        this.library = library;
    }

    /** The hash of a file as 64 lowercase hex digits. */
    public String of(Path file) throws IOException {
        String path = file.toAbsolutePath().normalize().toString();
        BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
        long size = attributes.size();
        long modified = attributes.lastModifiedTime().toMillis();
        String known = library.get().transaction(connection -> {
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT sha256 FROM file_hashes WHERE path = ? AND size = ? AND modified_ms = ?")) {
                select.setString(1, path);
                select.setLong(2, size);
                select.setLong(3, modified);
                try (ResultSet rows = select.executeQuery()) {
                    return rows.next() ? rows.getString(1) : null;
                }
            }
        });
        if (known != null) {
            return known;
        }
        String hash = hash(file);
        library.get().transaction(connection -> {
            try (PreparedStatement upsert = connection.prepareStatement(
                    "INSERT OR REPLACE INTO file_hashes (path, size, modified_ms, sha256) VALUES (?, ?, ?, ?)")) {
                upsert.setString(1, path);
                upsert.setLong(2, size);
                upsert.setLong(3, modified);
                upsert.setString(4, hash);
                upsert.executeUpdate();
            }
            return null;
        });
        return hash;
    }

    /** Forgets every file but the given ones, so the table holds only files the library still has. */
    public void keepOnly(Collection<Path> files) throws IOException {
        Set<String> kept = new HashSet<>();
        files.forEach(file -> kept.add(file.toAbsolutePath().normalize().toString()));
        library.get().transaction(connection -> {
            List<String> gone = new ArrayList<>();
            try (PreparedStatement select = connection.prepareStatement("SELECT path FROM file_hashes");
                    ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    if (!kept.contains(rows.getString(1))) {
                        gone.add(rows.getString(1));
                    }
                }
            }
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM file_hashes WHERE path = ?")) {
                for (String path : gone) {
                    delete.setString(1, path);
                    delete.addBatch();
                }
                delete.executeBatch();
            }
            return null;
        });
    }

    /** Reads a whole file to hash it. */
    static String hash(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java runtime has SHA-256", e);
        }
        byte[] buffer = new byte[BUFFER];
        try (InputStream in = Files.newInputStream(file)) {
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
