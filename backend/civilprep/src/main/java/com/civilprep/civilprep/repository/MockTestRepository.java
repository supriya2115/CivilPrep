package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.MockTest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MockTestRepository extends JpaRepository<MockTest, Long> {

    Optional<MockTest> findBySlug(String slug);

    Optional<MockTest> findByIdAndActiveTrue(Long id);

    List<MockTest> findAllByActiveTrueOrderByIdAsc();
}
