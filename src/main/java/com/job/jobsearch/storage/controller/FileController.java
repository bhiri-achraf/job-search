package com.job.jobsearch.storage.controller;


import com.job.jobsearch.auth.security.CurrentUserId;
import com.job.jobsearch.storage.service.FileAccessService;
import com.job.jobsearch.storage.service.StoredFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
public class FileController {
    private final FileAccessService fileAccessService;

    // any logged-in user: the SERVICE decides, because the rule depends on the row, not the role
    @GetMapping("/api/files/{id}")
    public ResponseEntity<Resource> download(@CurrentUserId Long userId, @PathVariable Long id) {
        StoredFileService.FileDownload file = fileAccessService.download(userId, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8)
                        .build().toString())
                .cacheControl(CacheControl.noStore())
                .body(new InputStreamResource(file.stream()));
    }
}
