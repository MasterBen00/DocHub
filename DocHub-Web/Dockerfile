FROM node:24-alpine AS build
WORKDIR /workspace
RUN corepack enable
# Copy manifests first (incl. pnpm-workspace.yaml which allowlists build scripts
# like esbuild/vue-demi) so they run during install and the cache stays warm.
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile
COPY . .
RUN pnpm build

FROM nginx:1.29-alpine
COPY --from=build /workspace/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
