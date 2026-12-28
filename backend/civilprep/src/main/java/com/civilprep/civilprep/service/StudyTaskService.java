package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.StudyTaskCompletionRequest;
import com.civilprep.civilprep.dto.StudyTaskRequest;
import com.civilprep.civilprep.dto.StudyTaskResponse;
import com.civilprep.civilprep.entity.StudyTask;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.StudentRepository;
import com.civilprep.civilprep.repository.StudyTaskRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class StudyTaskService {

    private final StudyTaskRepository studyTaskRepository;
    private final StudentRepository studentRepository;

    public StudyTaskService(
            StudyTaskRepository studyTaskRepository,
            StudentRepository studentRepository
    ) {
        this.studyTaskRepository = studyTaskRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<StudyTaskResponse> getTasks(Long studentId) {
        return studyTaskRepository.findAllByStudentIdOrderByDateAscIdAsc(studentId)
                .stream()
                .map(StudyTaskResponse::from)
                .toList();
    }

    @Transactional
    public StudyTaskResponse createTask(Long studentId, StudyTaskRequest request) {
        validateQuarterHourIncrement(request.getHours());

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student not found."
                ));

        StudyTask task = new StudyTask();
        task.setStudent(student);
        task.setTitle(request.getTitle().trim());
        task.setSubject(normalizeSubject(request.getSubject()));
        task.setDate(request.getDate());
        task.setHours(request.getHours());
        task.setCompleted(false);

        return StudyTaskResponse.from(studyTaskRepository.save(task));
    }

    @Transactional
    public StudyTaskResponse updateCompletion(
            Long studentId,
            Long taskId,
            StudyTaskCompletionRequest request
    ) {
        StudyTask task = studyTaskRepository.findByIdAndStudentId(taskId, studentId)
                .orElseThrow(() -> taskNotFound());

        task.setCompleted(request.getCompleted());
        return StudyTaskResponse.from(studyTaskRepository.save(task));
    }

    @Transactional
    public void deleteTask(Long studentId, Long taskId) {
        if (studyTaskRepository.deleteByIdAndStudentId(taskId, studentId) == 0) {
            throw taskNotFound();
        }
    }

    private void validateQuarterHourIncrement(BigDecimal hours) {
        if (hours != null
                && hours.multiply(BigDecimal.valueOf(4)).stripTrailingZeros().scale() > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Estimated hours must be in quarter-hour increments."
            );
        }
    }

    private String normalizeSubject(String subject) {
        if (subject == null || subject.isBlank()) {
            return null;
        }

        return subject.trim();
    }

    private ResponseStatusException taskNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Study task not found.");
    }
}
