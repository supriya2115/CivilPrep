package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.AccountActivationRequest;
import com.civilprep.civilprep.dto.StudyMaterialResponse;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.service.StudyMaterialService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/admin/study-materials")
public class AdminStudyMaterialController {

    private final StudyMaterialService studyMaterialService;

    public AdminStudyMaterialController(StudyMaterialService studyMaterialService) {
        this.studyMaterialService = studyMaterialService;
    }

    @GetMapping
    public List<StudyMaterialResponse> getMaterials() {
        return studyMaterialService.getAllMaterialsForAdmin();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StudyMaterialResponse> upload(
            @AuthenticationPrincipal PlatformAccountPrincipal uploader,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam("category") String category,
            @RequestParam("subject") String subject,
            @RequestParam(value = "topic", required = false) String topic,
            @RequestParam(value = "rightsConfirmed", defaultValue = "false") boolean rightsConfirmed,
            @RequestParam("file") MultipartFile file
    ) {
        if (uploader == null
                || !(uploader.role().equals("ADMIN") || uploader.role().equals("SUPER_ADMIN"))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A database-backed Admin account is required to upload materials."
            );
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(
                studyMaterialService.upload(
                        title,
                        description,
                        category,
                        subject,
                        topic,
                        rightsConfirmed,
                        uploader.id(),
                        file
                )
        );
    }

    @PatchMapping("/{id}/active")
    public ResponseEntity<Void> setActive(
            @PathVariable Long id,
            @Valid @RequestBody AccountActivationRequest request
    ) {
        studyMaterialService.setActive(id, request.getActive());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadForAdmin(@PathVariable Long id) {
        StudyMaterialService.StudyMaterialFile file =
                studyMaterialService.getFileForAdmin(id);
        String filename = file.title().replaceAll("[\\r\\n\\\\/]", "_") + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .header("X-Content-Type-Options", "nosniff")
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(filename, StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(file.resource());
    }
}
