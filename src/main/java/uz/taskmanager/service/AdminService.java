package uz.taskmanager.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.taskmanager.dto.PageResponse;
import uz.taskmanager.dto.TaskResponse;
import uz.taskmanager.dto.UserResponse;
import uz.taskmanager.entity.Role;
import uz.taskmanager.entity.TaskPriority;
import uz.taskmanager.entity.TaskStatus;
import uz.taskmanager.entity.User;
import uz.taskmanager.exception.BadRequestException;
import uz.taskmanager.exception.ResourceNotFoundException;
import uz.taskmanager.repository.TaskRepository;
import uz.taskmanager.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public PageResponse<UserResponse> getAllUsers(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(UserResponse::from));
    }

    public PageResponse<TaskResponse> getAllTasks(TaskStatus status, TaskPriority priority, Pageable pageable) {
        return PageResponse.from(taskRepository.searchAll(status, priority, pageable).map(TaskResponse::from));
    }

    @Transactional
    public UserResponse changeRole(String currentAdminEmail, Long userId, Role role) {
        User user = getUser(userId);
        if (user.getEmail().equals(currentAdminEmail)) {
            throw new BadRequestException("O'zingizning rolingizni o'zgartira olmaysiz");
        }
        user.setRole(role); // dirty checking -> UPDATE
        return UserResponse.from(user);
    }

    @Transactional
    public void deleteUser(String currentAdminEmail, Long userId) {
        User user = getUser(userId);
        if (user.getEmail().equals(currentAdminEmail)) {
            throw new BadRequestException("O'zingizni o'chira olmaysiz");
        }
        // cascade = ALL tufayli userning tasklari ham o'chiriladi
        userRepository.delete(user);
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User topilmadi: id=" + id));
    }
}
