# Pulkit AI — frontend (Next.js)

This is the **UI shell only**. Every server-side concern (chat streaming, profile
CRUD, image upload, web search) lives in the Spring Boot service in `../backend`.

```
lib/api.ts        → API_BASE, reads NEXT_PUBLIC_API_BASE_URL (default http://localhost:8080/api)
next.config.ts    → rewrites /persona/** to Spring Boot, which owns uploaded images
app/              → pages only; all app/api/* route handlers were removed
components/       → chat-interface, admin-form, message, avatar-panel, ...
```

See the [project README](../README.md) for the full architecture and setup steps.

```bash
npm install
npm run dev       # http://localhost:3000  (backend must be running on :8080)
```
