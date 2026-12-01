package uz.taskmanager.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import uz.taskmanager.entity.TaskPriority;
import uz.taskmanager.entity.TaskStatus;

import java.time.LocalDate;

public record TaskRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 1000) String description,
        TaskStatus status,
        TaskPriority priority,
        @FutureOrPresent LocalDate dueDate
) {
}
