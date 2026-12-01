import type { NextConfig } from "next";

/**
 * The persona photo is owned by the Spring Boot backend (it is the thing that
 * stores uploads), so requests for it are routed to :8080 instead of the local
 * `public/` folder.
 */
const API_ORIGIN = (
  process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080/api"
).replace(/\/+$/, "").replace(/\/api$/, "");

const nextConfig: NextConfig = {
  async rewrites() {
    return {
      beforeFiles: [
        {
          source: "/persona/:path*",
          destination: `${API_ORIGIN}/persona/:path*`,
        },
      ],
    };
  },
};

export default nextConfig;
