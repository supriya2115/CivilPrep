package com.civilprep.civilprep.service;

import com.civilprep.civilprep.dto.StudyTaskCompletionRequest;
import com.civilprep.civilprep.dto.StudyTaskRequest;
import com.civilprep.civilprep.dto.StudyTaskResponse;
import com.civilprep.civilprep.entity.StudyTask;
import com.civilprep.civilprep.entity.Student;
import com.civilprep.civilprep.repository.StudentRepository;
import com.civilprep.civilprep.repository.StudyTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudyTaskServiceTest {

    private StudyTaskRepository studyTaskRepository;
    private StudentRepository studentRepository;
    private StudyTaskService studyTaskService;

    @BeforeEach
    void setUp() {
        studyTaskRepository = mock(StudyTaskRepository.class);
        studentRepository = mock(StudentRepository.class);
        studyTaskService = new StudyTaskService(studyTaskRepository, studentRepository);
    }

    @Test
    void listsOnlyTheRequestingStudentsTasks() {
        StudyTask task = task("Revise polity", LocalDate.now(), "1.50", false);
        when(studyTaskRepository.findAllByStudentIdOrderByDateAscIdAsc(7L))
                .thenReturn(List.of(task));

        List<StudyTaskResponse> result = studyTaskService.getTasks(7L);

        assertEquals(1, result.size());
        assertEquals("Revise polity", result.get(0).title());
        verify(studyTaskRepository).findAllByStudentIdOrderByDateAscIdAsc(7L);
    }

    @Test
    void createsTaskForTheAuthenticatedStudent() {
        Student student = new Student();
        student.setId(7L);
        when(studentRepository.findById(7L)).thenReturn(Optional.of(student));
        when(studyTaskRepository.save(any(StudyTask.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        StudyTaskRequest request = request("  Read Constitution  ", "1.25");

        StudyTaskResponse result = studyTaskService.createTask(7L, request);

        assertEquals("Read Constitution", result.title());
        assertEquals(new BigDecimal("1.25"), result.hours());
        verify(studyTaskRepository).save(argThat(savedTask ->
                savedTask.getStudent() == student
                        && savedTask.getTitle().equals("Read Constitution")
        ));
    }

    @Test
    void updatesCompletionOnlyWhenTheTaskBelongsToTheStudent() {
        StudyTask task = task("Revise polity", LocalDate.now(), "1.50", false);
        when(studyTaskRepository.findByIdAndStudentId(12L, 7L))
                .thenReturn(Optional.of(task));
        when(studyTaskRepository.save(task)).thenReturn(task);
        StudyTaskCompletionRequest request = new StudyTaskCompletionRequest();
        request.setCompleted(true);

        StudyTaskResponse result =
                studyTaskService.updateCompletion(7L, 12L, request);

        assertEquals(true, result.completed());
        verify(studyTaskRepository).save(task);
    }

    @Test
    void doesNotUpdateATaskOwnedByAnotherStudent() {
        when(studyTaskRepository.findByIdAndStudentId(12L, 7L))
                .thenReturn(Optional.empty());
        StudyTaskCompletionRequest request = new StudyTaskCompletionRequest();
        request.setCompleted(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyTaskService.updateCompletion(7L, 12L, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(studyTaskRepository, never()).save(any(StudyTask.class));
    }

    @Test
    void deletesOnlyTheRequestingStudentsTask() {
        when(studyTaskRepository.deleteByIdAndStudentId(12L, 7L)).thenReturn(1L);

        studyTaskService.deleteTask(7L, 12L);

        verify(studyTaskRepository).deleteByIdAndStudentId(12L, 7L);
    }

    @Test
    void doesNotDeleteATaskOwnedByAnotherStudent() {
        when(studyTaskRepository.deleteByIdAndStudentId(12L, 7L)).thenReturn(0L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyTaskService.deleteTask(7L, 12L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void rejectsHoursThatAreNotQuarterHourIncrements() {
        StudyTaskRequest request = request("Read Constitution", "1.30");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studyTaskService.createTask(7L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(studentRepository, never()).findById(7L);
        verify(studyTaskRepository, never()).save(any(StudyTask.class));
    }

    private StudyTaskRequest request(String title, String hours) {
        StudyTaskRequest request = new StudyTaskRequest();
        request.setTitle(title);
        request.setDate(LocalDate.now());
        request.setHours(new BigDecimal(hours));
        return request;
    }

    private StudyTask task(String title, LocalDate date, String hours, boolean completed) {
        StudyTask task = new StudyTask();
        task.setTitle(title);
        task.setDate(date);
        task.setHours(new BigDecimal(hours));
        task.setCompleted(completed);
        return task;
    }
}
