package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.Library;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LibraryRepository extends JpaRepository<Library, Long> {

    List<Library> findByCityIgnoreCase(String city);

    @Query("""
            SELECT library FROM Library library
            WHERE library.approvalStatus IS NULL OR library.approvalStatus = 'APPROVED'
            ORDER BY library.libraryName
            """)
    List<Library> findDiscoverableLibraries();

    @Query("""
            SELECT library FROM Library library
            WHERE (library.approvalStatus IS NULL OR library.approvalStatus = 'APPROVED')
              AND LOWER(library.city) = LOWER(:city)
            ORDER BY library.libraryName
            """)
    List<Library> findDiscoverableLibrariesByCity(String city);

    @Query("""
            SELECT library FROM Library library
            WHERE library.id = :id
              AND (library.approvalStatus IS NULL OR library.approvalStatus = 'APPROVED')
            """)
    Optional<Library> findDiscoverableById(Long id);

    List<Library> findAllByApprovalStatusOrderByLibraryName(String approvalStatus);

    List<Library> findAllByOwnerAccountIdOrderByLibraryName(Long ownerAccountId);

    Optional<Library> findByIdAndOwnerAccountId(Long id, Long ownerAccountId);

    long countByApprovalStatus(String approvalStatus);
}