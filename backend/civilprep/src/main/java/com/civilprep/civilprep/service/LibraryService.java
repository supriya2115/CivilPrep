
package com.civilprep.civilprep.service;

import java.util.List;
import java.util.Optional;
import com.civilprep.civilprep.dto.LibraryUpdateRequest;
import com.civilprep.civilprep.dto.LibraryRegistrationRequest;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.repository.LibraryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
public class LibraryService {

    private final LibraryRepository libraryRepository;

    public LibraryService(LibraryRepository libraryRepository) {
        this.libraryRepository = libraryRepository;
    }

    @Transactional
    public Library addLibrary(LibraryRegistrationRequest request, Long reviewerId) {

        Library library = new Library();

        library.setLibraryName(request.getLibraryName().trim());
        library.setAddress(request.getAddress().trim());
        library.setCity(request.getCity().trim());
        library.setState(request.getState().trim());
        library.setPincode(request.getPincode());
        library.setContactNumber(request.getContactNumber());
        library.setDescription(request.getDescription());
        library.setApprovalStatus("APPROVED");
        library.setReviewedAt(LocalDateTime.now());
        library.setReviewedBy(reviewerId);

        return libraryRepository.save(library);
    }

    public List<Library> getAllLibraries() {
        return libraryRepository.findDiscoverableLibraries();
    }

    public List<Library> getAllLibrariesForAdmin() {
        return libraryRepository.findAll();
    }
    public Optional<Library> getLibraryById(Long id) {
    return libraryRepository.findDiscoverableById(id);
}
public List<Library> getLibrariesByCity(String city) {
    return libraryRepository.findDiscoverableLibrariesByCity(city);
}

public List<Library> getPendingLibraries() {
    return libraryRepository.findAllByApprovalStatusOrderByLibraryName("PENDING");
}

@Transactional
public Library reviewLibrary(Long id, String status, Long reviewerId) {
    Library library = libraryRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Library not found."
            ));

    if (!"PENDING".equals(library.getApprovalStatus())) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only pending libraries can be reviewed."
        );
    }

    library.setApprovalStatus(status.toUpperCase(java.util.Locale.ROOT));
    library.setReviewedAt(LocalDateTime.now());
    library.setReviewedBy(reviewerId);
    return libraryRepository.save(library);
}
public Optional<Library> updateLibrary(
        Long id,
        LibraryUpdateRequest request
) {
    return libraryRepository.findById(id).map(library -> {

        library.setLibraryName(request.getLibraryName().trim());
        library.setAddress(request.getAddress().trim());
        library.setCity(request.getCity().trim());
        library.setState(request.getState().trim());
        library.setPincode(request.getPincode());
        library.setContactNumber(request.getContactNumber());
        library.setDescription(request.getDescription());

        return libraryRepository.save(library);
    });
}
public boolean deleteLibrary(Long id) {

    if (!libraryRepository.existsById(id)) {
        return false;
    }

    libraryRepository.deleteById(id);
    return true;
}
}
