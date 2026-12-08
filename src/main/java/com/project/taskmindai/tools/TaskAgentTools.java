package com.project.taskmindai.tools;

import com.project.taskmindai.dto.TaskRequest;
import com.project.taskmindai.dto.TaskResponse;
import com.project.taskmindai.model.TaskPriority;
import com.project.taskmindai.model.TaskStatus;
import com.project.taskmindai.service.TaskService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class TaskAgentTools {

    private final TaskService taskService;

    public TaskAgentTools(TaskService taskService) {
        this.taskService = taskService;
    }

    @Tool(description = "Create a new task in the MySQL database with title, description, priority (LOW, MEDIUM, HIGH), and due date (YYYY-MM-DD).")
    @McpTool(name = "create_task", description = "Create a new task in the MySQL database")
    public TaskResponse createTask(
            @ToolParam(description = "Short title of the task")
            @McpToolParam(description = "Short title of the task", required = true) String title,

            @ToolParam(description = "Detailed description of the task")
            @McpToolParam(description = "Detailed description", required = false) String description,

            @ToolParam(description = "Priority level: LOW, MEDIUM, or HIGH")
            @McpToolParam(description = "Priority: LOW, MEDIUM, HIGH", required = false) TaskPriority priority,

            @ToolParam(description = "Due date in YYYY-MM-DD format, or null if none")
            @McpToolParam(description = "Due date in YYYY-MM-DD format", required = false) String dueDate) {

        LocalDate parsedDate = (dueDate != null && !dueDate.isBlank()) ? LocalDate.parse(dueDate) : null;
        TaskRequest request = new TaskRequest(
                title,
                description,
                TaskStatus.TODO,
                priority != null ? priority : TaskPriority.MEDIUM,
                parsedDate
        );
        return taskService.createTask(request);
    }

    @Tool(description = "Get all tasks, optionally filtered by status (TODO, IN_PROGRESS, DONE) and/or priority (LOW, MEDIUM, HIGH).")
    @McpTool(name = "list_tasks", description = "List tasks optionally filtered by status or priority")
    public List<TaskResponse> listTasks(
            @ToolParam(description = "Filter by status: TODO, IN_PROGRESS, DONE, or null for all")
            @McpToolParam(description = "Filter by status: TODO, IN_PROGRESS, DONE", required = false) TaskStatus status,

            @ToolParam(description = "Filter by priority: LOW, MEDIUM, HIGH, or null for all")
            @McpToolParam(description = "Filter by priority: LOW, MEDIUM, HIGH", required = false) TaskPriority priority) {

        return taskService.getTasks(status, priority);
    }

    @Tool(description = "Get all overdue tasks whose due date is before today and status is not DONE.")
    @McpTool(name = "get_overdue_tasks", description = "Get all overdue incomplete tasks")
    public List<TaskResponse> getOverdueTasks() {
        return taskService.getOverdueTasks();
    }

    @Tool(description = "Update the status of a specific task by its numeric ID to TODO, IN_PROGRESS, or DONE.")
    @McpTool(name = "update_task_status", description = "Update a task status by ID")
    public TaskResponse updateTaskStatus(
            @ToolParam(description = "Numeric ID of the task")
            @McpToolParam(description = "Numeric ID of the task", required = true) Long id,

            @ToolParam(description = "New status: TODO, IN_PROGRESS, or DONE")
            @McpToolParam(description = "New status: TODO, IN_PROGRESS, or DONE", required = true) TaskStatus status) {

        return taskService.updateTaskStatus(id, status);
    }

    @Tool(description = "Delete a task permanently from the database by its numeric ID.")
    @McpTool(name = "delete_task", description = "Delete a task by ID")
    public String deleteTask(
            @ToolParam(description = "Numeric ID of the task to delete")
            @McpToolParam(description = "Numeric ID of the task", required = true) Long id) {

        taskService.deleteTask(id);
        return "Successfully deleted task with ID: " + id;
    }
}
