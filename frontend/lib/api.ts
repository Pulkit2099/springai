/**
 * Where the Spring Boot backend lives.
 *
 * The Next.js app only serves UI - every `/api/*` call is proxied to
 * `http://localhost:8080` unless you override the base URL at build/runtime.
 */
const configured = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api";

/** e.g. `http://localhost:8080/api` - trailing slashes are normalised away. */
export const API_BASE = configured.replace(/\/+$/, "");

/** e.g. `http://localhost:8080` - origin without the `/api` prefix. */
export const API_ORIGIN = API_BASE.replace(/\/api$/, "");

/** Builds a fully qualified endpoint URL: `api("/chat")` -> `http://localhost:8080/api/chat`. */
export function api(path: string): string {
  return `${API_BASE}${path.startsWith("/") ? path : `/${path}`}`;
}
