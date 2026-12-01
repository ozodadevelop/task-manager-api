package uz.taskmanager.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.taskmanager.dto.PageResponse;
import uz.taskmanager.dto.TaskRequest;
import uz.taskmanager.dto.TaskResponse;
import uz.taskmanager.entity.Task;
import uz.taskmanager.entity.TaskPriority;
import uz.taskmanager.entity.TaskStatus;
import uz.taskmanager.entity.User;
import uz.taskmanager.exception.ResourceNotFoundException;
import uz.taskmanager.repository.TaskRepository;
import uz.taskmanager.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // default: faqat o'qish; yozuvchi metodlarda alohida @Transactional
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    @Transactional
    public TaskResponse create(String email, TaskRequest request) {
        User owner = getUser(email);

        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .status(request.status() != null ? request.status() : TaskStatus.TODO)
                .priority(request.priority() != null ? request.priority() : TaskPriority.MEDIUM)
                .dueDate(request.dueDate())
                .owner(owner)
                .build();

        return TaskResponse.from(taskRepository.save(task));
    }

    public PageResponse<TaskResponse> getAll(String email, TaskStatus status, TaskPriority priority, Pageable pageable) {
        User owner = getUser(email);
        return PageResponse.from(
                taskRepository.search(owner.getId(), status, priority, pageable).map(TaskResponse::from));
    }

    public TaskResponse getById(String email, Long id) {
        return TaskResponse.from(getOwnedTask(email, id));
    }

    @Transactional
    public TaskResponse update(String email, Long id, TaskRequest request) {
        Task task = getOwnedTask(email, id);

        task.setTitle(request.title());
        task.setDescription(request.description());
        if (request.status() != null) task.setStatus(request.status());
        if (request.priority() != null) task.setPriority(request.priority());
        task.setDueDate(request.dueDate());

        // save() shart emas: @Transactional ichida entity "managed" holatda,
        // Hibernate o'zgarishni o'zi aniqlaydi (dirty checking) va UPDATE qiladi.
        // flush() UPDATE'ni hozir yuboradi -> @UpdateTimestamp yangi qiymatni javobga beradi
        taskRepository.flush();
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse updateStatus(String email, Long id, TaskStatus status) {
        Task task = getOwnedTask(email, id);
        task.setStatus(status);
        taskRepository.flush();
        return TaskResponse.from(task);
    }

    @Transactional
    public void delete(String email, Long id) {
        taskRepository.delete(getOwnedTask(email, id));
    }

    // Boshqa userning taskini so'rasa ham 404 qaytadi -> task mavjudligi oshkor bo'lmaydi
    private Task getOwnedTask(String email, Long id) {
        User owner = getUser(email);
        return taskRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Task topilmadi: id=" + id));
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User topilmadi"));
    }
}
