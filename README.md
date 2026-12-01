# Pulkit AI — Persona Chat (Next.js + Spring Boot)

A personal AI chatbot that acts as a **digital twin**: it answers questions about a
person using their own profile data, speaks in first person, and streams its answers
token-by-token.

The original build ran everything inside Next.js API routes. This repository keeps the
**exact same frontend** (same UI, components, Tailwind theme and AI SDK client) and
moves every server-side concern into a **Spring Boot + Spring AI** backend.

```
┌──────────────────────────────┐          ┌──────────────────────────────────┐
│  frontend/  (Next.js 15)     │          │  backend/  (Spring Boot 3.5)     │
│                              │  HTTPS   │                                  │
│  React 19 + Tailwind CSS v4  │ ───────► │  POST /api/chat     → SSE stream │
│  @ai-sdk/react  (useChat)    │  CORS    │  GET  /api/profile  → JSON      │
│  app/, components/, lib/     │          │  POST /api/profile  → merge     │
│                              │          │  POST /api/profile/upload       │
│  NO API routes of its own    │          │  POST /api/search   → Tavily    │
└──────────────────────────────┘          │  GET  /persona/**   → images    │
                                          │                                  │
                                          │  Spring AI ChatClient → OpenAI  │
                                          └──────────────────────────────────┘
```

## Tech stack

| Layer | Tech |
|---|---|
| Frontend | Next.js 15 (App Router), React 19, TypeScript, Tailwind CSS v4 |
| AI client | Vercel AI SDK — `useChat()` + `DefaultChatTransport` |
| Backend | Spring Boot 3.5 (Maven), Java 21, Tomcat, Jackson |
| AI | **Spring AI 1.1** — `ChatClient` streaming over the OpenAI API |
| Transport | Server-Sent Events (`text/event-stream`) |
| Storage | Plain `data/profile.json` — deliberately no database |
| Search | Tavily HTTP API via `RestClient` (optional) |

## Project structure

```
springai/
├── backend/                          # Spring Boot service
│   ├── pom.xml
│   ├── run.ps1                       # loads .env then runs mvn spring-boot:run
│   ├── data/profile.json             # persona document (read + merged on write)
│   ├── persona/                      # uploaded persona images (served at /persona/**)
│   └── src/main/java/com/pulkitai/
│       ├── PulkitAiApplication.java
│       ├── config/
│       │   ├── AppProperties.java    # @ConfigurationProperties("app")
│       │   └── WebConfig.java        # CORS + persona resource handler
│       ├── chat/
│       │   ├── ChatController.java   # POST /api/chat  (SSE)
│       │   ├── ChatService.java      # orchestration + reactive subscription
│       │   ├── UiMessageStream.java  # AI SDK UI message stream writer
│       │   ├── PersonaPromptBuilder.java
│       │   └── ChatRequest.java      # record DTO for the AI SDK payload
│       ├── profile/                  # GET/POST /api/profile
│       ├── persona/                  # POST /api/profile/upload
│       ├── search/                   # POST /api/search + prompt grounding
│       └── web/ApiExceptionHandler.java
│
└── frontend/                         # unmodified UI, re-pointed at :8080
    ├── lib/api.ts                    # API_BASE helper (NEXT_PUBLIC_API_BASE_URL)
    ├── next.config.ts                # /persona/** rewrite → Spring Boot
    ├── app/                          # pages only — all app/api/* routes removed
    └── components/                   # chat-interface, admin-form, message, ...
```

> `data/profile.json` exists once, under `backend/`. The frontend is a pure UI shell
> and never reads it directly.

## Running it

> **Deploying for free?** See [DEPLOY.md](DEPLOY.md) — Render (backend) +
> Vercel (frontend), both on free tiers, with a one-click `render.yaml`.

### 1. Backend

```powershell
cd backend
copy .env.example .env      # add your OPENAI_API_KEY
./run.ps1                   # or: mvn spring-boot:run
```

Backend: <http://localhost:8080>

### 2. Frontend

```powershell
cd frontend
npm install
npm run dev
```

App: <http://localhost:3000> — admin editor at <http://localhost:3000/admin>

### 3. Tests

```powershell
cd backend
mvn test
```

## API contract

| Method | Path | Body | Response |
|---|---|---|---|
| `POST` | `/api/chat` | `{ messages: [{ role, parts:[{type,text}] }] }` | `text/event-stream` (AI SDK UI message stream) |
| `GET` | `/api/profile` | – | the persona document |
| `POST` | `/api/profile` | partial persona | `{ success, profile }` (deep merge) |
| `POST` | `/api/profile/upload` | `multipart/form-data: image` | `{ success, image }` |
| `POST` | `/api/search` | `{ query }` | raw Tavily JSON |
| `GET` | `/persona/main.*` | – | the stored persona photo |

### The streaming protocol

The React client is the stock Vercel AI SDK `useChat()`, so the Spring Boot endpoint
speaks the SDK's wire format by hand (`UiMessageStream`):

```
data:{"type":"start","messageId":"msg_..."}

data:{"type":"text-start","id":"txt_..."}

data:{"type":"text-delta","id":"txt_...","delta":"I"}

data:{"type":"text-end","id":"txt_..."}

data:{"type":"finish","finishReason":"stop"}

data:[DONE]
```

This is what lets a Java service stream tokens into a client written for a
TypeScript AI SDK — and it is the interesting bit to talk about in an interview.

## Talking points (Java / Spring interview)

- **Spring AI `ChatClient`** — fluent, provider-agnostic abstraction over
  `ChatModel`; the system prompt is rebuilt from `profile.json` on every turn so it
  can never drift from stored data.
- **Reactive streaming in a servlet stack** — the `ChatClient…stream().content()`
  `Flux<String>` is subscribed once per request and piped into an `SseEmitter`;
  `onCompletion`/`onError` dispose the subscription so a browser tab closing does not
  leak the upstream LLM connection.
- **SSE vs. WebSockets** — one-directional token delivery with automatic browser
  reconnection semantics; no server-side session state to keep.
- **CORS preflight** — explicit `CorsRegistry` config for `:3000`, since the AI SDK
  issues a real cross-origin `POST` (and an `OPTIONS` preflight before it).
- **Typed configuration** — `@ConfigurationProperties` records instead of scattered
  `@Value`, so `AppProperties` is injectable and testable.
- **Records as DTOs** — `ChatRequest`, `Profile`, `AppProperties` are immutable
  Java records; Jackson deserialises them natively, no setters or Lombok.
- **Jackson merge semantics** — partial admin payloads are applied onto the existing
  `ObjectNode` before serialising back, so an incomplete write never wipes sections.
- **Error contract** — `@RestControllerAdvice` keeps `{ "error": "..." }` responses
  identical to the Next.js handlers the frontend was written against.
- **Graceful degradation** — web search is best effort: if Tavily is off or fails,
  the chat still works, it just loses grounding for current-events questions.

## Configuration

Backend (`backend/.env` or environment variables):

| Variable | Default | Purpose |
|---|---|---|
| `OPENAI_API_KEY` | – | required for `/api/chat` |
| `OPENAI_MODEL` | `gpt-4o-mini` | chat model |
| `OPENAI_BASE_URL` | `https://api.openai.com` | any OpenAI-compatible endpoint |
| `SEARCH_ENABLED` | `false` | enable the Tavily fallback |
| `SEARCH_API_KEY` | – | Tavily key |
| `PROFILE_FILE` | `./data/profile.json` | persona document |
| `PERSONA_DIR` | `./persona` | uploaded images |
| `SERVER_PORT` | `8080` | API port |

Frontend (`frontend/.env.local`):

| Variable | Default |
|---|---|
| `NEXT_PUBLIC_API_BASE_URL` | `http://localhost:8080/api` |

## License

MIT
