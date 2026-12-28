package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlatformAccountRepository extends JpaRepository<PlatformAccount, Long> {

    Optional<PlatformAccount> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<PlatformAccount> findAllByRoleOrderByCreatedAtDesc(PlatformRole role);

    List<PlatformAccount> findAllByLibraryIdAndRoleOrderByCreatedAtDesc(
            Long libraryId,
            PlatformRole role
    );

    long countByRole(PlatformRole role);
}
