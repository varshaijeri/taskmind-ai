package com.project.taskmindai.dto;

import jakarta.validation.constraints.NotBlank;

public record NoteIngestRequest(
        @NotBlank(message = "Title is required")
        String title,
        @NotBlank(message = "Content is required")
        String content
) {}