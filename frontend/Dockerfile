# syntax=docker/dockerfile:1.7
# Frontend combinado de Veridec:
#   - tickets-frontend    -> /             (base href /)
#   - decisiones-frontend -> /decisiones/  (base href /decisiones/, config "make")
# nginx sirve ambas SPAs y hace de gateway mismo origen hacia los microservicios
# (settings.api = "" en ambos frontends, por lo que no se necesita CORS).

FROM node:22-alpine AS build-tickets
WORKDIR /app/tickets
COPY tickets-frontend/package*.json tickets-frontend/.npmrc ./
RUN --mount=type=cache,target=/root/.npm \
    npm ci
COPY tickets-frontend/ ./
RUN npm run build

FROM node:22-alpine AS build-decisiones
WORKDIR /app/decisiones
COPY decisiones-frontend/package*.json decisiones-frontend/.npmrc ./
RUN --mount=type=cache,target=/root/.npm \
    npm ci
COPY decisiones-frontend/ ./
RUN npm run build -- --base-href=/decisiones/

FROM nginx:alpine
COPY --from=build-tickets    /app/tickets/dist/tickets/browser       /usr/share/nginx/html
COPY --from=build-decisiones /app/decisiones/dist/decisiones/browser /usr/share/nginx/html/decisiones
COPY frontend/nginx.conf     /etc/nginx/conf.d/default.conf
EXPOSE 80