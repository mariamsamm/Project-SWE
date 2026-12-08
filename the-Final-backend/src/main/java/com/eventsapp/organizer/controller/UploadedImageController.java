package com.eventsapp.organizer.controller;

import com.eventsapp.organizer.service.FileStorageService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * Shows an uploaded picture: GET /uploads/3f2a....jpg (the path saved as imagePath).
 * The bytes come from the database, so pictures survive redeploys.
 */
@RestController
public class UploadedImageController {

    private final FileStorageService storage;

    public UploadedImageController(FileStorageService storage) {
        this.storage = storage;
    }

    @GetMapping("/uploads/{fileName:.+}")
    public ResponseEntity<byte[]> show(@PathVariable String fileName) {
        return storage.find(fileName)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(image.contentType()))
                        // A file name is never reused, so browsers can keep it for a long time.
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic())
                        .body(image.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
