package com.project.taskmindai.service;

import com.project.taskmindai.config.AiConfig;
import com.project.taskmindai.dto.DailyPlanResponse;
import com.project.taskmindai.dto.NoteIngestRequest;
import com.project.taskmindai.tools.TaskAgentTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.SessionRepository;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.List;
import java.util.Map;

@Service
public class TaskAiService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final TaskAgentTools taskAgentTools;
    private final SessionRepository sessionRepository;

    public TaskAiService(
            ChatClient chatClient,
            VectorStore vectorStore,
            TaskAgentTools taskAgentTools,
            SessionRepository sessionRepository) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.taskAgentTools = taskAgentTools;
        this.sessionRepository = sessionRepository;
    }

    public String chat(String message, String conversationId) {
        String convId = (conversationId != null && !conversationId.isBlank()) ? conversationId : "default-user";

        return chatClient.prompt()
                .user(message)
                .tools(taskAgentTools)
                .advisors(SessionAdvisors.session(convId))
                .call()
                .content();
    }

    public void ingestNote(NoteIngestRequest request) {
        Document doc = new Document(
                request.content(),
                Map.of("title", request.title())
        );

        TokenTextSplitter splitter = TokenTextSplitter.builder().build();
        List<Document> chunks = splitter.apply(List.of(doc));
        vectorStore.add(chunks);

        if (vectorStore instanceof SimpleVectorStore simpleStore) {
            File file = new File(AiConfig.VECTOR_STORE_PATH);
            file.getParentFile().mkdirs();
            simpleStore.save(file);
        }
    }

    public DailyPlanResponse generateDailyPlan() {
        // Step 1: Use tools + RAG to gather current tasks, overdue items, and note guidelines
        String gatheredContext = chatClient.prompt()
                .user("""
                        Fetch all my current tasks and overdue tasks using your tools, and check my ingested project notes.
                        Summarize my active tasks, overdue warnings, and any missing tasks suggested by my notes in plain text.
                        """)
                .tools(taskAgentTools)
                .advisors(SessionAdvisors.session("daily-planner-gather"))
                .call()
                .content();

        // Step 2: Convert the gathered context into strict DailyPlanResponse JSON (without tools attached)
        return chatClient.prompt()
                .user("""
                        Based strictly on the following summary of my tasks and project notes, produce the structured daily execution plan:
                        
                        %s
                        """.formatted(gatheredContext))
                .advisors(SessionAdvisors.session("daily-planner-format"))
                .call()
                .entity(DailyPlanResponse.class);
    }

    public List<Map<String, Object>> getChatHistory(String conversationId) {
        return sessionRepository.findEvents(conversationId, EventFilter.builder().build())
                .stream()
                .filter(event -> event.getMessage() != null)
                .map(event -> Map.<String, Object>of(
                        "role", event.getMessage().getMessageType().name(),
                        "content", event.getMessage().getText() != null ? event.getMessage().getText() : "",
                        "timestamp", event.getTimestamp().toString()
                ))
                .toList();
    }
}