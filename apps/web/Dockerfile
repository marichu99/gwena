# syntax=docker/dockerfile:1
# GWENA web image: production build served by nginx, which also proxies /api to the API.
# Build context: repository root (pnpm workspace).
#   docker build -f apps/web/Dockerfile -t gwena-web .

FROM node:22-alpine AS build
WORKDIR /src
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml tsconfig.base.json ./
COPY apps/web/package.json apps/web/
COPY tools/mock-afyalink/package.json tools/mock-afyalink/
RUN --mount=type=cache,target=/root/.local/share/pnpm/store \
    npx -y pnpm@9.15.0 install --frozen-lockfile
COPY apps/web apps/web
# Production build: sample patients are never included (they are dev-server only).
RUN npx -y pnpm@9.15.0 --filter @gwena/web build

FROM nginxinc/nginx-unprivileged:1.27-alpine
COPY apps/web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/apps/web/dist /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=6 \
  CMD wget -q --spider http://127.0.0.1:8080/ || exit 1
