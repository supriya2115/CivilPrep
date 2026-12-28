package com.civilprep.civilprep.repository;

import com.civilprep.civilprep.entity.StudyTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyTaskRepository extends JpaRepository<StudyTask, Long> {

    List<StudyTask> findAllByStudentIdOrderByDateAscIdAsc(Long studentId);

    Optional<StudyTask> findByIdAndStudentId(Long id, Long studentId);

    long deleteByIdAndStudentId(Long id, Long studentId);
}
