# Free deployment — Render (backend) + Vercel (frontend)

Both tiers are genuinely ₹0. The only paid thing you'll ever need is the OpenAI
credit on your own key.

```
Browser ──►  Vercel (Next.js, free)  ──HTTPS──►  Render (Spring Boot, free)
              localhost:3000 replaced by         /api/chat streams SSE back
              https://your-app.vercel.app
```

> **Known free-tier trade-offs** are listed at the bottom — read them before
> demoing the project in an interview.

---

## 0. One-time: push to GitHub

```powershell
cd C:\Users\PC\Desktop\springai
git init
git add .
git commit -m "Spring Boot + Next.js persona chat"
# create an empty repo on github.com, then:
git remote add origin https://github.com/<you>/springai.git
git push -u origin main
```

`backend/.env`, `frontend/.env.local` and `target/`, `.next/`, `node_modules/`
are already gitignored — **your OpenAI key will not be committed.**

---

## 1. Backend on Render (free)

1. <https://dashboard.render.com/register> → sign up with GitHub.
2. **New → Web Service** → import the `springai` repo.
3. Settings (the repo already contains `render.yaml`, so most fields auto-fill):

   | Field | Value |
   |---|---|
   | Runtime | **Docker** |
   | Plan | **Free** |
   | Build Command | *(from `render.yaml` — Dockerfile at repo root)* |
   | Health Check Path | `/api/health` |

4. **Environment** → add:

   | Key | Value |
   |---|---|
   | `OPENAI_API_KEY` | `sk-...` (paste from `backend/.env`) |
   | `OPENAI_MODEL` | `gpt-4o-mini` |
   | `SEARCH_ENABLED` | `false` |
   | `ALLOWED_ORIGINS` | *(fill in after step 2 — your Vercel URL)* |

5. **Create Web Service** → first build takes ~3–5 min (Maven downloads).
6. Copy the URL it gives you, e.g. `https://pulkit-ai-backend.onrender.com`.
   Verify: `https://pulkit-ai-backend.onrender.com/api/health` → `{"status":"UP"}`.

---

## 2. Frontend on Vercel (free)

1. <https://vercel.com/new> → import the **same** `springai` repo.
2. Settings:

   | Field | Value |
   |---|---|
   | Root Directory | **`frontend`** |
   | Framework Preset | Next.js (auto-detected) |
   | Build Command | `npm run build` (default) |

3. **Environment Variables**:

   | Key | Value |
   |---|---|
   | `NEXT_PUBLIC_API_BASE_URL` | `https://pulkit-ai-backend.onrender.com/api` |

4. **Deploy** → you get `https://<project>.vercel.app`.

---

## 3. Wire CORS (30 seconds, easy to forget)

Go back to Render → **Environment** → set:

```
ALLOWED_ORIGINS=https://<your-project>.vercel.app
```

Redeploy (Manual Deploy → Trigger build). Without this the browser blocks every
API call with a CORS error.

---

## 4. Smoke test

- `https://<vercel-url>` loads the chat UI with the avatar.
- Ask a question → tokens stream in.
- `https://<vercel-url>/admin` loads and saves the profile.
- `https://<vercel-url>/persona/main.jpg` returns the image.

---

## Free-tier limitations (know these)

| Limitation | Impact | Mitigation |
|---|---|---|
| **Render sleeps after ~15 min idle** | First request after idle takes **~30–60 s** (cold start), then everything is fast | Mention it in a demo, or ping `/api/health` every 10 min with a free cron |
| **Ephemeral filesystem** | Profile edits + uploaded avatar are **lost on redeploy / spin-down** | Defaults are re-seeded from the classpath automatically, so the app never breaks — it just resets to the committed persona |
| **750 free instance-hours/month** | Roughly 31 days of *running*, but only if never sleeping; sleep doesn't count | Fine for a demo/portfolio |
| **512 MB RAM** | `gpt-4o-mini` streaming is fine; don't raise `max-tokens` to huge values | `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75.0` is preset in `render.yaml` |
| **No persistent DB on free tier** | — | Intentional: the project uses `profile.json`, no DB needed |
| Vercel Hobby | Non-commercial use, 100 GB bandwidth | Portfolio/interview project is fine |

**If you need 24/7 with no sleep:** Oracle Cloud *Always Free* VM (1 GB ARM or
AMD micro) — persistent disk, no sleep, still ₹0. Same `Dockerfile` works there
with `docker build -t pulkit-ai . && docker run -p 8080:8080 pulkit-ai`.

---

## Local vs production config

| Variable | Local default | Production |
|---|---|---|
| `ALLOWED_ORIGINS` | `http://localhost:3000,...` (built in) | Vercel URL |
| `NEXT_PUBLIC_API_BASE_URL` | `http://localhost:8080/api` | Render URL + `/api` |
| `OPENAI_API_KEY` | `backend/.env` | Render env var |
| `PORT` | `8080` | Render injects `$PORT` — already honoured in `application.yml` |
