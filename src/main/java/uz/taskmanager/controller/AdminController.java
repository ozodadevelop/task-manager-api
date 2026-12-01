package uz.taskmanager.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import uz.taskmanager.dto.PageResponse;
import uz.taskmanager.dto.TaskResponse;
import uz.taskmanager.dto.UserResponse;
import uz.taskmanager.entity.Role;
import uz.taskmanager.entity.TaskPriority;
import uz.taskmanager.entity.TaskStatus;
import uz.taskmanager.service.AdminService;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')") // class'dagi barcha metodlar faqat ADMIN uchun
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public PageResponse<UserResponse> getAllUsers(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return adminService.getAllUsers(pageable);
    }

    @GetMapping("/tasks")
    public PageResponse<TaskResponse> getAllTasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.getAllTasks(status, priority, pageable);
    }

    @PatchMapping("/users/{id}/role")
    public UserResponse changeRole(@AuthenticationPrincipal UserDetails admin,
                                   @PathVariable Long id,
                                   @RequestParam Role role) {
        return adminService.changeRole(admin.getUsername(), id, role);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal UserDetails admin, @PathVariable Long id) {
        adminService.deleteUser(admin.getUsername(), id);
    }
}
