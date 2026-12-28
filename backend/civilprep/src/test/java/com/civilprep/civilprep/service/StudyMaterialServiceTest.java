package com.civilprep.civilprep.service;

import com.civilprep.civilprep.repository.StudyMaterialRepository;
import com.civilprep.civilprep.entity.StudyMaterial;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudyMaterialServiceTest {

    @TempDir
    Path storageDirectory;

    @Test
    void uploadRequiresRightsConfirmationBeforeSaving() {
        StudyMaterialRepository repository = mock(StudyMaterialRepository.class);
        StudyMaterialService service =
                new StudyMaterialService(repository, storageDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                "%PDF-1.4".getBytes()
        );

        assertThrows(ResponseStatusException.class, () -> service.upload(
                "Notes",
                null,
                "UPSC",
                "Polity",
                null,
                false,
                1L,
                file
        ));
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uploadRejectsFilesWithoutPdfSignature() {
        StudyMaterialRepository repository = mock(StudyMaterialRepository.class);
        StudyMaterialService service =
                new StudyMaterialService(repository, storageDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.pdf",
                "application/pdf",
                "not a pdf".getBytes()
        );

        assertThrows(ResponseStatusException.class, () -> service.upload(
                "Notes",
                null,
                "UPSC",
                "Polity",
                null,
                true,
                1L,
                file
        ));
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uploadRejectsFileLargerThanTwentyMegabytesBeforeReadingIt() throws Exception {
        StudyMaterialRepository repository = mock(StudyMaterialRepository.class);
        StudyMaterialService service =
                new StudyMaterialService(repository, storageDirectory.toString());
        MultipartFile oversized = mock(MultipartFile.class);
        org.mockito.Mockito.when(oversized.isEmpty()).thenReturn(false);
        org.mockito.Mockito.when(oversized.getSize()).thenReturn(20L * 1024 * 1024 + 1);

        assertThrows(ResponseStatusException.class, () -> service.upload(
                "Notes",
                null,
                "UPSC",
                "Polity",
                null,
                true,
                1L,
                oversized
        ));
        verify(oversized, never()).getInputStream();
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uploadStoresPdfOutsideThePublicTreeAndSanitizesOriginalFilename() throws Exception {
        StudyMaterialRepository repository = mock(StudyMaterialRepository.class);
        StudyMaterialService service =
                new StudyMaterialService(repository, storageDirectory.toString());
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "..\\private\\notes.pdf",
                "application/pdf",
                "%PDF-1.4".getBytes()
        );
        when(repository.save(any(StudyMaterial.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.upload(
                "Notes",
                null,
                "UPSC",
                "Polity",
                null,
                true,
                1L,
                file
        );

        ArgumentCaptor<StudyMaterial> savedMaterial = ArgumentCaptor.forClass(StudyMaterial.class);
        verify(repository).save(savedMaterial.capture());
        assertEquals("notes.pdf", response.originalFilename());
        assertTrue(Files.isRegularFile(
                storageDirectory.resolve(savedMaterial.getValue().getStorageKey() + ".pdf")
        ));
    }

    @Test
    void activePdfCanBeReadButInactivePdfIsNotAvailableToStudents() throws Exception {
        StudyMaterialRepository repository = mock(StudyMaterialRepository.class);
        StudyMaterialService service =
                new StudyMaterialService(repository, storageDirectory.toString());
        StudyMaterial material = new StudyMaterial();
        material.setStorageKey("stored-pdf");
        material.setTitle("Polity Notes");
        material.setActive(true);
        byte[] content = "%PDF-1.4 test".getBytes();
        Files.write(storageDirectory.resolve("stored-pdf.pdf"), content);
        when(repository.findById(5L)).thenReturn(Optional.of(material));

        assertEquals(
                new String(content),
                new String(service.getAvailableFile(5L).resource().getInputStream().readAllBytes())
        );

        material.setActive(false);
        assertThrows(ResponseStatusException.class, () -> service.getAvailableFile(5L));
    }
}
