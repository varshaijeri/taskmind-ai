package com.project.taskmindai.controller;

import com.project.taskmindai.dto.ChatRequest;
import com.project.taskmindai.dto.DailyPlanResponse;
import com.project.taskmindai.dto.NoteIngestRequest;
import com.project.taskmindai.service.TaskAiService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class TaskAiController {

    private final TaskAiService taskAiService;

    public TaskAiController(TaskAiService taskAiService) {
        this.taskAiService = taskAiService;
    }

    @PostMapping("/chat")
    public ResponseEntity<Map<String, String>> chat(@Valid @RequestBody ChatRequest request) {
        String convId = (request.conversationId() != null && !request.conversationId().isBlank())
                ? request.conversationId()
                : "default-user";
        String reply = taskAiService.chat(request.message(), convId);
        return ResponseEntity.ok(Map.of(
                "conversationId", convId,
                "reply", reply
        ));
    }

    @PostMapping("/notes")
    public ResponseEntity<Map<String, String>> ingestNote(@Valid @RequestBody NoteIngestRequest request) {
        taskAiService.ingestNote(request);
        return ResponseEntity.ok(Map.of(
                "status", "Ingested and embedded note: " + request.title()
        ));
    }

    @GetMapping("/plan")
    public ResponseEntity<DailyPlanResponse> getDailyPlan() {
        return ResponseEntity.ok(taskAiService.generateDailyPlan());
    }

    @GetMapping("/sessions/{conversationId}/history")
    public ResponseEntity<List<Map<String, Object>>> getHistory(@PathVariable String conversationId) {
        return ResponseEntity.ok(taskAiService.getChatHistory(conversationId));
    }
}
