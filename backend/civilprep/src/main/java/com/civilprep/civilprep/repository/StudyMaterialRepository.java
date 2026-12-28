package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.StudyMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long> {

    List<StudyMaterial> findAllByActiveTrueOrderByCreatedAtDesc();
}
