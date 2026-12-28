package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.StudyMaterialResponse;
import com.civilprep.civilprep.entity.StudyMaterial;
import com.civilprep.civilprep.repository.StudyMaterialRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StudyMaterialService {

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private final StudyMaterialRepository materialRepository;
    private final Path storageDirectory;

    public StudyMaterialService(
            StudyMaterialRepository materialRepository,
            @Value("${civilprep.material-storage.path}") String storageDirectory
    ) {
        this.materialRepository = materialRepository;
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<StudyMaterialResponse> getAvailableMaterials(
            String category,
            String subject,
            String query
    ) {
        String normalizedCategory = category == null || category.isBlank()
                ? null
                : category.trim().toUpperCase(Locale.ROOT);
        if (normalizedCategory != null
                && !normalizedCategory.equals("UPSC")
                && !normalizedCategory.equals("MPSC")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category must be UPSC or MPSC.");
        }

        String normalizedSubject = subject == null ? "" : subject.trim().toLowerCase(Locale.ROOT);
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return materialRepository.findAllByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .filter(material -> normalizedCategory == null
                        || material.getCategory().equals(normalizedCategory))
                .filter(material -> normalizedSubject.isEmpty()
                        || material.getSubject().toLowerCase(Locale.ROOT).contains(normalizedSubject))
                .filter(material -> normalizedQuery.isEmpty()
                        || matches(material, normalizedQuery))
                .map(StudyMaterialService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudyMaterialResponse> getAllMaterialsForAdmin() {
        return materialRepository.findAll().stream()
                .map(StudyMaterialService::toResponse)
                .toList();
    }

    @Transactional
    public StudyMaterialResponse upload(
            String title,
            String description,
            String category,
            String subject,
            String topic,
            boolean rightsConfirmed,
            Long uploaderId,
            MultipartFile file
    ) {
        if (!rightsConfirmed) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Confirm that you have permission to distribute this PDF."
            );
        }
        String normalizedCategory = category == null ? "" : category.trim().toUpperCase(Locale.ROOT);
        if (!normalizedCategory.equals("UPSC") && !normalizedCategory.equals("MPSC")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category must be UPSC or MPSC.");
        }
        if (title == null || title.isBlank() || subject == null || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title and subject are required.");
        }
        requireMaxLength(title, 150, "Title");
        requireMaxLength(description, 1000, "Description");
        requireMaxLength(subject, 100, "Subject");
        requireMaxLength(topic, 150, "Topic");
        validatePdf(file);
        String originalFilename = safeFilename(file.getOriginalFilename());
        requireMaxLength(originalFilename, 255, "File name");

        String storageKey = UUID.randomUUID().toString();
        Path target = storageDirectory.resolve(storageKey + ".pdf").normalize();
        if (!target.startsWith(storageDirectory)) {
            throw new IllegalStateException("Generated study-material path escaped storage directory.");
        }
        try {
            Files.createDirectories(storageDirectory);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store the PDF file.",
                    exception
            );
        }

        StudyMaterial material = new StudyMaterial();
        material.setTitle(title.trim());
        material.setDescription(trimToNull(description));
        material.setCategory(normalizedCategory);
        material.setSubject(subject.trim());
        material.setTopic(trimToNull(topic));
        material.setOriginalFilename(originalFilename);
        material.setStorageKey(storageKey);
        material.setContentType("application/pdf");
        material.setFileSize(file.getSize());
        material.setRightsConfirmed(true);
        material.setActive(true);
        material.setUploadedBy(uploaderId);

        try {
            return toResponse(materialRepository.save(material));
        } catch (RuntimeException exception) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional
    public void setActive(Long id, boolean active) {
        StudyMaterial material = materialRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Study material not found."
                ));
        material.setActive(active);
    }

    @Transactional(readOnly = true)
    public StudyMaterialFile getAvailableFile(Long id) {
        StudyMaterial material = materialRepository.findById(id)
                .filter(StudyMaterial::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Study material not found."
                ));
        return readFile(material);
    }

    @Transactional(readOnly = true)
    public StudyMaterialFile getFileForAdmin(Long id) {
        StudyMaterial material = materialRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Study material not found."
                ));
        return readFile(material);
    }

    private StudyMaterialFile readFile(StudyMaterial material) {
        Path file = storageDirectory.resolve(material.getStorageKey() + ".pdf").normalize();
        if (!file.startsWith(storageDirectory)) {
            throw new IllegalStateException("Stored study-material path escaped storage directory.");
        }
        if (!Files.isRegularFile(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "PDF file is unavailable.");
        }
        return new StudyMaterialFile(new FileSystemResource(file), material.getTitle());
    }

    private static void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Upload a PDF file no larger than 20 MB."
            );
        }
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())
                || !safeFilename(file.getOriginalFilename()).toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PDF files are accepted.");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] prefix = input.readNBytes(5);
            if (prefix.length != 5
                    || prefix[0] != '%'
                    || prefix[1] != 'P'
                    || prefix[2] != 'D'
                    || prefix[3] != 'F'
                    || prefix[4] != '-') {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file is not a valid PDF.");
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read uploaded PDF.", exception);
        }
    }

    private static String safeFilename(String originalFilename) {
        String filename = originalFilename == null ? "" : originalFilename.replace('\\', '/');
        int separator = filename.lastIndexOf('/');
        return separator >= 0 ? filename.substring(separator + 1) : filename;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void requireMaxLength(String value, int maxLength, String fieldName) {
        if (value != null && value.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must be no longer than " + maxLength + " characters."
            );
        }
    }

    private static boolean matches(StudyMaterial material, String query) {
        return material.getTitle().toLowerCase(Locale.ROOT).contains(query)
                || material.getSubject().toLowerCase(Locale.ROOT).contains(query)
                || (material.getTopic() != null
                && material.getTopic().toLowerCase(Locale.ROOT).contains(query))
                || (material.getDescription() != null
                && material.getDescription().toLowerCase(Locale.ROOT).contains(query));
    }

    private static StudyMaterialResponse toResponse(StudyMaterial material) {
        return new StudyMaterialResponse(
                material.getId(),
                material.getTitle(),
                material.getDescription(),
                material.getCategory(),
                material.getSubject(),
                material.getTopic(),
                material.getOriginalFilename(),
                material.getFileSize(),
                material.isActive(),
                material.getCreatedAt()
        );
    }

    public record StudyMaterialFile(Resource resource, String title) {
    }
}
