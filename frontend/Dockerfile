# syntax=docker/dockerfile:1.7
# SPA unica de Veridec (tickets en /, decisiones en /decisiones/*, un solo build)
# nginx sirve la SPA y hace de gateway mismo origen hacia los microservicios
# (settings.api = "" en el frontend, por lo que no se necesita CORS).

FROM node:22-alpine AS build
WORKDIR /app
COPY frontend/package*.json frontend/.npmrc ./
RUN --mount=type=cache,target=/root/.npm \
    npm ci
COPY frontend/ ./
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist/veridec/browser  /usr/share/nginx/html
COPY frontend/nginx.conf     /etc/nginx/conf.d/default.conf
EXPOSE 80
