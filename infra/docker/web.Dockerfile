# 빌드 기준 폴더는 저장소의 루트다.
FROM node:26-slim AS build
WORKDIR /src
COPY apps/internal/client/package.json apps/internal/client/package-lock.json ./
COPY apps/internal/client/apps/web/package.json apps/web/
COPY apps/internal/client/packages/api-client/package.json packages/api-client/
RUN --mount=type=cache,target=/root/.npm npm ci
COPY apps/internal/client .
# 중계할 스토어 주소는 빌드할 때 고정된다.
ARG API_URL
ENV API_URL=$API_URL NEXT_TELEMETRY_DISABLED=1
RUN npm run build && npm prune --omit=dev

FROM node:26-slim
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1
COPY --from=build --chown=node:node /src /app
# next start는 실행한 폴더에서 .next와 public을 찾는다.
WORKDIR /app/apps/web
USER node
CMD ["node", "../../node_modules/next/dist/bin/next", "start"]
