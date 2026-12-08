package com.project.taskmindai.dto;

import com.project.taskmindai.model.TaskPriority;
import com.project.taskmindai.model.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskRequest (
    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    String title,

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    String description,

    TaskStatus status,
    TaskPriority priority,
    LocalDate dueDate
    ) {

}
