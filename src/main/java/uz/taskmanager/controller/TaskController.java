package uz.taskmanager.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import uz.taskmanager.dto.PageResponse;
import uz.taskmanager.dto.TaskRequest;
import uz.taskmanager.dto.TaskResponse;
import uz.taskmanager.entity.TaskPriority;
import uz.taskmanager.entity.TaskStatus;
import uz.taskmanager.service.TaskService;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 201
    public TaskResponse create(@AuthenticationPrincipal UserDetails user,
                               @Valid @RequestBody TaskRequest request) {
        return taskService.create(user.getUsername(), request);
    }

    // GET /api/tasks?status=TODO&priority=HIGH&page=0&size=10&sort=dueDate,asc
    @GetMapping
    public PageResponse<TaskResponse> getAll(@AuthenticationPrincipal UserDetails user,
                                             @RequestParam(required = false) TaskStatus status,
                                             @RequestParam(required = false) TaskPriority priority,
                                             @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
                                             Pageable pageable) {
        return taskService.getAll(user.getUsername(), status, priority, pageable);
    }

    @GetMapping("/{id}")
    public TaskResponse getById(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return taskService.getById(user.getUsername(), id);
    }

    // PUT -> butun resursni yangilash
    @PutMapping("/{id}")
    public TaskResponse update(@AuthenticationPrincipal UserDetails user,
                               @PathVariable Long id,
                               @Valid @RequestBody TaskRequest request) {
        return taskService.update(user.getUsername(), id, request);
    }

    // PATCH -> qisman yangilash (faqat status)
    @PatchMapping("/{id}/status")
    public TaskResponse updateStatus(@AuthenticationPrincipal UserDetails user,
                                     @PathVariable Long id,
                                     @RequestParam TaskStatus status) {
        return taskService.updateStatus(user.getUsername(), id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // 204
    public void delete(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        taskService.delete(user.getUsername(), id);
    }
}
