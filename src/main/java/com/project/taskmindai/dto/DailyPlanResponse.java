package com.project.taskmindai.dto;

import java.util.List;

public record DailyPlanResponse(
        String focusSummary,
        List<String> topPriorities,
        List<String> overdueWarnings,
        List<String> suggestedNewTasksFromNotes
) {}
