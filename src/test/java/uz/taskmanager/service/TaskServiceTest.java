package uz.taskmanager.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uz.taskmanager.dto.TaskRequest;
import uz.taskmanager.dto.TaskResponse;
import uz.taskmanager.entity.*;
import uz.taskmanager.exception.ResourceNotFoundException;
import uz.taskmanager.repository.TaskRepository;
import uz.taskmanager.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit test: Spring konteksti va baza ishlatilmaydi.
 * Repository'lar Mockito bilan "soxta" (mock) qilinadi, faqat TaskService logikasi tekshiriladi.
 */
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskService taskService;

    private User owner;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).email("ali@mail.uz").role(Role.USER).build();
    }

    @Test
    void create_setsDefaultStatusAndPriority_whenNotProvided() {
        when(userRepository.findByEmail("ali@mail.uz")).thenReturn(Optional.of(owner));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse response = taskService.create("ali@mail.uz",
                new TaskRequest("Yangi task", null, null, null, null));

        assertThat(response.status()).isEqualTo(TaskStatus.TODO);
        assertThat(response.priority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(response.ownerEmail()).isEqualTo("ali@mail.uz");

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        assertThat(captor.getValue().getOwner()).isSameAs(owner);
    }

    @Test
    void getById_throwsNotFound_whenTaskBelongsToAnotherUser() {
        when(userRepository.findByEmail("ali@mail.uz")).thenReturn(Optional.of(owner));
        when(taskRepository.findByIdAndOwnerId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getById("ali@mail.uz", 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStatus_changesStatus() {
        Task task = Task.builder().id(5L).title("T").status(TaskStatus.TODO)
                .priority(TaskPriority.LOW).owner(owner).build();
        when(userRepository.findByEmail("ali@mail.uz")).thenReturn(Optional.of(owner));
        when(taskRepository.findByIdAndOwnerId(5L, 1L)).thenReturn(Optional.of(task));

        TaskResponse response = taskService.updateStatus("ali@mail.uz", 5L, TaskStatus.DONE);

        assertThat(response.status()).isEqualTo(TaskStatus.DONE);
        verify(taskRepository).flush();
    }

    @Test
    void delete_removesOwnedTask() {
        Task task = Task.builder().id(5L).owner(owner).build();
        when(userRepository.findByEmail("ali@mail.uz")).thenReturn(Optional.of(owner));
        when(taskRepository.findByIdAndOwnerId(5L, 1L)).thenReturn(Optional.of(task));

        taskService.delete("ali@mail.uz", 5L);

        verify(taskRepository).delete(task);
    }
}
