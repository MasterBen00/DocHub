package com.developer.dochubbackend.common.storage;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/files")
class FileController {
    private final FileStorage storage;

    FileController(FileStorage storage) {
        this.storage = storage;
    }

    @GetMapping("/{key}")
    ResponseEntity<byte[]> get(@PathVariable String key) {
        return storage.load(key)
                .map(object -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(object.contentType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic())
                        .body(object.data()))
                .orElse(ResponseEntity.notFound().build());
    }
}
