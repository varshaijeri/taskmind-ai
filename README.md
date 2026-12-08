# 🧠 TaskMind AI

**Autonomous Task & Productivity Agent built with Java 25, Spring Boot, MySQL, Spring AI, RAG, and MCP.**

TaskMind AI bridges traditional relational CRUD persistence with agentic AI workflows. Beyond standard REST task management backed by MySQL, it features an autonomous AI agent capable of managing tasks via natural language, cross-referencing personal notes and project checklists through Retrieval-Augmented Generation (RAG), maintaining multi-turn conversation memory, generating structured daily execution plans, and exposing task tools over the **Model Context Protocol (MCP)**—secured with API key authentication.

---

## ✨ Key Features

- **Relational Task CRUD (MySQL + Spring Data JPA):** Full lifecycle management (`TODO`, `IN_PROGRESS`, `DONE`), priority levels (`LOW`, `MEDIUM`, `HIGH`), due dates, and overdue tracking.
- **Agentic Tool Calling (`@Tool`):** Natural-language assistant powered by **Google Gemini (`gemini-2.5-flash`)** that translates user prompts into real database mutations (create, filter, update status, delete).
- **Retrieval-Augmented Generation (RAG):** Ingest Markdown/text project specs and checklists into a vector store (`SimpleVectorStore` + Gemini Embeddings) using `QuestionAnswerAdvisor` so the agent can identify missing tasks from your documentation.
- **Multi-Turn Chat Memory:** Stateful conversations per `conversationId` via `MessageChatMemoryAdvisor` for seamless follow-up commands.
- **Structured JSON Output:** Generates typed daily execution summaries (`DailyPlanResponse`) combining database tasks, overdue alerts, and RAG insights.
- **MCP Server (`@McpTool`):** Exposes core task operations over **Streamable HTTP (`/mcp`)** using `spring-ai-starter-mcp-server-webmvc`, allowing external MCP clients (such as Claude Desktop or MCP Inspector) to interact directly with your live database.
- **API Key Security (`ApiKeyAuthFilter`):** Protects `/mcp` and `/api/ai/*` endpoints using constant-time validation of the `X-API-KEY` request header.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & Framework** | Java 25, Spring Boot 4.2.0 |
| **AI Framework** | Spring AI 2.1.0 (`ChatClient`, Advisors, Tool Calling, MCP Server) |
| **LLM & Embeddings** | Google Gemini (`gemini-2.5-flash` & Google GenAI Embeddings) |
| **Relational Database** | MySQL 8+ (Hosted on Railway) |
| **Vector Store** | `SimpleVectorStore` (File-persisted JSON embeddings) |
| **Security** | Custom `OncePerRequestFilter` (`X-API-KEY` header validation) |
| **Containerization & Cloud** | Multi-stage Docker (`eclipse-temurin:25`), Railway |

---

## 🏗️ Architecture Overview

```text
                        ┌──────────────────────────────┐
                        │   REST Clients / Bruno / MCP │
                        └──────────────┬───────────────┘
                                       │
                        ┌──────────────▼───────────────┐
                        │   ApiKeyAuthFilter (X-API-KEY)│
                        │    (Guards /mcp & /api/ai/*) │
                        └──────────────┬───────────────┘
                                       │
       ┌───────────────────────────────┼───────────────────────────────┐
       ▼                               ▼                               ▼
┌──────────────┐               ┌───────────────┐               ┌───────────────┐
│  /api/tasks  │               │   /api/ai/*   │               │     /mcp      │
│ (CRUD REST)  │               │ (Agent & RAG) │               │ (MCP Server)  │
└──────┬───────┘               └───────┬───────┘               └───────┬───────┘
       │                               │                               │
       │                       ┌───────┴───────┐                       │
       │                       ▼               ▼                       │
       │               ┌──────────────┐ ┌──────────────┐               │
       │               │  ChatMemory  │ │ VectorStore  │               │
       │               │  (Advisors)  │ │    (RAG)     │               │
       │               └──────────────┘ └──────────────┘               │
       │                               │                               │
       └───────────────────────► TaskAgentTools ◄──────────────────────┘
                                       │
                                       ▼
                                ┌─────────────┐
                                │ TaskService │
                                └──────┬──────┘
                                       │
                                       ▼
                                ┌─────────────┐
                                │    MySQL    │
                                └─────────────┘
```

---

## 🚀 Getting Started

### Prerequisites
- **Java 25** (or Docker)
- **Maven 3.9+** (or use the included `./mvnw` wrapper)
- **MySQL** instance (local or [Railway MySQL](https://railway.com))
- **Google Gemini API Key** from [Google AI Studio](https://google.com)

### Environment Variables

Configure the following environment variables locally or in your cloud provider:

| Variable | Description | Example / Default |
| :--- | :--- | :--- |
| `MYSQLHOST` | MySQL server hostname | `localhost` |
| `MYSQLPORT` | MySQL server port | `3306` |
| `MYSQLDATABASE` | Target database name | `railway` |
| `MYSQLUSER` | MySQL username | `root` |
| `MYSQLPASSWORD` | MySQL password | `root` |
| `GEMINI_API_KEY` | Google AI Studio API key | `AIzaSy...` |
| `APP_API_KEY` | Secret key required in `X-API-KEY` header | `dev-secret-key-123` |
| `PORT` | HTTP server port | `8080` |

### Run Locally

```bash
export MYSQLHOST=localhost
export MYSQLPORT=3306
export MYSQLDATABASE=taskmind_db
export MYSQLUSER=root
export MYSQLPASSWORD=root
export GEMINI_API_KEY=your_gemini_api_key
export APP_API_KEY=dev-secret-key-123

./mvnw spring-boot:run
```

---

## 📡 API Reference

> **Authentication Note:** All `/api/ai/*` and `/mcp` endpoints require the header `X-API-KEY: <APP_API_KEY>`.

### 1. Core Task CRUD (`/api/tasks`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/tasks` | Create a new task |
| `GET` | `/api/tasks` | List all tasks (optional `?status=TODO&priority=HIGH`) |
| `GET` | `/api/tasks/{id}` | Get a single task by ID |
| `GET` | `/api/tasks/overdue` | List incomplete tasks past their due date |
| `PUT` | `/api/tasks/{id}` | Full update of an existing task |
| `PATCH` | `/api/tasks/{id}/status?status=DONE` | Update only the task status |
| `DELETE` | `/api/tasks/{id}` | Delete a task by ID |

### 2. AI Agent, RAG & Planning (`/api/ai`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/ai/notes` | Ingest and embed a Markdown/text note for RAG |
| `POST` | `/api/ai/chat` | Chat with the AI agent (with Tool Calling, RAG & Chat Memory) |
| `GET` | `/api/ai/plan` | Generate a structured JSON daily execution plan |

#### Example: Ingest a Note (`POST /api/ai/notes`)
```json
{
  "title": "Release Checklist",
  "content": "Before deploying to production: 1) Verify Dockerfile builds cleanly, 2) Run API smoke tests, 3) Rotate API keys."
}
```

#### Example: Chat with the Agent (`POST /api/ai/chat`)
```json
{
  "conversationId": "session-1",
  "message": "Check my Release Checklist note and create any missing high-priority tasks due tomorrow."
}
```

### 3. Model Context Protocol (`/mcp`)
- **Transport:** Streamable HTTP (`spring.ai.mcp.server.protocol=STREAMABLE`)
- **Endpoint:** `https://<your-domain>/mcp`
- **Required Header:** `X-API-KEY: <APP_API_KEY>`
- **Exposed Tools:** `create_task`, `list_tasks`, `get_overdue_tasks`, `update_task_status`, `delete_task`

---

## 🐳 Docker & Railway Deployment

### Build & Run with Docker
```bash
docker build -t taskmind-ai .
docker run -p 8080:8080 \
  -e MYSQLHOST=<host> \
  -e MYSQLPORT=<port> \
  -e MYSQLDATABASE=<db> \
  -e MYSQLUSER=<user> \
  -e MYSQLPASSWORD=<password> \
  -e GEMINI_API_KEY=<key> \
  -e APP_API_KEY=<secret> \
  taskmind-ai
```

### Deploy on Railway
1. Push this repository to GitHub.
2. Create a project on **Railway** with a **MySQL** service and a **GitHub Repo** service.
3. Railway automatically detects the `Dockerfile` and builds the Java 25 container.
4. Add environment variables in the service's **Variables** tab:
   - `MYSQLHOST=${{MySQL.MYSQLHOST}}`
   - `MYSQLPORT=${{MySQL.MYSQLPORT}}`
   - `MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}`
   - `MYSQLUSER=${{MySQL.MYSQLUSER}}`
   - `MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}`
   - `GEMINI_API_KEY=<your-key>`
   - `APP_API_KEY=<your-strong-secret>`
5. *(Optional)* Attach a Railway **Volume** mounted at `/app/data` so `SimpleVectorStore` (`vectorstore.json`) persists across redeployments.
6. Generate a public domain under **Settings → Networking**.

---

## 📄 License
This project is open source and available under the [MIT License](LICENSE).
