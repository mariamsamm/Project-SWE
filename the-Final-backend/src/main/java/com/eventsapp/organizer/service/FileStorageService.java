package com.eventsapp.organizer.service;

import com.eventsapp.common.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Saves uploaded pictures in the database (table stored_images) and returns the path the frontend should store.
 * Not on disk: Railway wipes the server's disk on every redeploy, so pictures saved there disappeared.
 * Pictures uploaded before this change may still be in the local uploads folder; find() also looks there.
 */
@Service
public class FileStorageService {

    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/gif", ".gif",
            "image/webp", ".webp");

    /** A UUID plus one of the extensions above, so nobody can ask for another file. */
    private static final Pattern FILE_NAME = Pattern.compile("[0-9a-f-]{36}\\.(png|jpg|gif|webp)");

    /** One picture: its type (e.g. image/jpeg) and its bytes. */
    public record StoredImage(String contentType, byte[] data) {}

    private final JdbcTemplate jdbc;
    private final Path oldUploadDir;

    public FileStorageService(JdbcTemplate jdbc, @Value("${app.upload-dir}") String uploadDir) {
        this.jdbc = jdbc;
        this.oldUploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /** @return a path like /uploads/3f2a....png */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please choose a picture.");
        }
        String contentType = file.getContentType();
        String extension = ALLOWED_TYPES.get(contentType);
        if (extension == null) {
            throw new BadRequestException("Only PNG, JPG, GIF or WEBP pictures are allowed.");
        }
        String fileName = UUID.randomUUID() + extension;
        try {
            jdbc.update("INSERT INTO stored_images (file_name, content_type, data) VALUES (?, ?, ?)",
                    fileName, contentType, file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the picture", e);
        }
        return "/uploads/" + fileName;
    }

    /** The picture saved under this name: first in the database, then in the old uploads folder. */
    public Optional<StoredImage> find(String fileName) {
        if (fileName == null || !FILE_NAME.matcher(fileName).matches()) {
            return Optional.empty();
        }
        List<StoredImage> rows = jdbc.query(
                "SELECT content_type, data FROM stored_images WHERE file_name = ?",
                (rs, i) -> new StoredImage(rs.getString("content_type"), rs.getBytes("data")),
                fileName);
        if (!rows.isEmpty()) {
            return Optional.of(rows.get(0));
        }
        return findOnDisk(fileName);
    }

    private Optional<StoredImage> findOnDisk(String fileName) {
        Path file = oldUploadDir.resolve(fileName).normalize();
        if (!file.startsWith(oldUploadDir) || !Files.isRegularFile(file)) {
            return Optional.empty();
        }
        String extension = fileName.substring(fileName.lastIndexOf('.'));
        String contentType = ALLOWED_TYPES.entrySet().stream()
                .filter(e -> e.getValue().equals(extension))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");
        try {
            return Optional.of(new StoredImage(contentType, Files.readAllBytes(file)));
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
