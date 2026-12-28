package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.StudyMaterialResponse;
import com.civilprep.civilprep.service.StudyMaterialService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/study-materials")
public class StudyMaterialController {

    private final StudyMaterialService studyMaterialService;

    public StudyMaterialController(StudyMaterialService studyMaterialService) {
        this.studyMaterialService = studyMaterialService;
    }

    @GetMapping
    public List<StudyMaterialResponse> getMaterials(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String query
    ) {
        return studyMaterialService.getAvailableMaterials(category, subject, query);
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<Resource> viewPdf(@PathVariable Long id) {
        StudyMaterialService.StudyMaterialFile file = studyMaterialService.getAvailableFile(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(file.title(), false))
                .body(file.resource());
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadPdf(@PathVariable Long id) {
        StudyMaterialService.StudyMaterialFile file = studyMaterialService.getAvailableFile(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(file.title(), true))
                .body(file.resource());
    }

    private static String contentDisposition(String title, boolean attachment) {
        String filename = title.replaceAll("[\\r\\n\\\\/]", "_") + ".pdf";
        ContentDisposition disposition = attachment
                ? ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build()
                : ContentDisposition.inline().filename(filename, StandardCharsets.UTF_8).build();
        return disposition.toString();
    }
}
