FROM node:26-slim AS build
WORKDIR /src
COPY package.json package-lock.json ./
COPY apps/web/package.json apps/web/
COPY packages/api-client/package.json packages/api-client/
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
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
