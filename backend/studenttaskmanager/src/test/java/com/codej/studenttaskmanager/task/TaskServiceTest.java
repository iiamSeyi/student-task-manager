package com.codej.studenttaskmanager.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.codej.studenttaskmanager.common.NotFoundException;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock TaskRepository repo;

    private TaskService service() {
        return new TaskService(repo);
    }

    private TaskRequest request(Boolean completed) {
        return new TaskRequest("Title", null, null, null, Priority.HIGH, null, null, null, completed);
    }

    @Test
    void getOtherUsersTaskIsNotFound() {
        when(repo.findByIdAndOwnerId("t1", "u2")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().get("u2", "t1")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void createSetsOwnerFromCallerNotBody() {
        when(repo.save(any(Task.class))).thenAnswer(i -> i.getArgument(0));
        Task saved = service().create("u1", request(null));
        assertThat(saved.getOwnerId()).isEqualTo("u1");
        assertThat(saved.isCompleted()).isFalse();
        assertThat(saved.isHasReminder()).isFalse();
        assertThat(saved.isShared()).isFalse();
    }

    @Test
    void updateWithNullCompletedKeepsExistingValue() {
        Task existing = Task.builder().id("t1").ownerId("u1").title("Old").completed(true).build();
        when(repo.findByIdAndOwnerId("t1", "u1")).thenReturn(Optional.of(existing));
        when(repo.save(any(Task.class))).thenAnswer(i -> i.getArgument(0));
        Task saved = service().update("u1", "t1", request(null));
        assertThat(saved.isCompleted()).isTrue();
        assertThat(saved.getTitle()).isEqualTo("Title");
        assertThat(saved.getOwnerId()).isEqualTo("u1");
    }

    @Test
    void updateWithNullReminderChannelKeepsExistingValue() {
        Task existing = Task.builder().id("t1").ownerId("u1").title("Old").hasReminder(true)
                .reminderChannel("EMAIL").build();
        when(repo.findByIdAndOwnerId("t1", "u1")).thenReturn(Optional.of(existing));
        when(repo.save(any(Task.class))).thenAnswer(i -> i.getArgument(0));
        Task saved = service().update("u1", "t1", request(null));
        assertThat(saved.getReminderChannel()).isEqualTo("EMAIL");
        assertThat(saved.isHasReminder()).isTrue();
    }

    @Test
    void deleteOtherUsersTaskIsNotFoundAndDeletesNothing() {
        when(repo.findByIdAndOwnerId("t1", "u2")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().delete("u2", "t1")).isInstanceOf(NotFoundException.class);
        verify(repo, never()).delete(any());
    }
}
