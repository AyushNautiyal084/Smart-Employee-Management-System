# syntax=docker/dockerfile:1

# =====================================================================
# SEMS Frontend — PRODUCTION image
#
# Multi-stage: builds the Vite bundle, then serves it from a minimal
# nginx image with SPA fallback routing and long-lived asset caching.
#
# The API base URL is baked in at build time via the VITE_API_BASE_URL
# build arg (defaults to the same-origin /api/v1 path handled by the
# nginx gateway). In dev the Vite dev server proxies /api instead.
# =====================================================================

# ---- Stage 1: build the static bundle -------------------------------
FROM node:20-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

ARG VITE_API_BASE_URL=/api/v1
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}

# tsc + vite build (see package.json "build")
RUN npm run build

# ---- Stage 2: serve from nginx ---------------------------------------
FROM nginx:1.27-alpine

# Drop the image's default welcome config; use the SPA config below.
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy the built assets
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD wget -qO- http://127.0.0.1/healthz >/dev/null || exit 1
