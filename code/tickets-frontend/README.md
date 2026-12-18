# Veridec · Tickets

Aplicación standalone Angular 22 para `tickets-service`. No requiere instalar ni compilar la otra interfaz.

## Contrato implementado

Fuente: controladores y DTO de `microservices/tickets-service`. No se añadieron endpoints.

| Método | Ruta | Función | Puerto → caso de uso | Store → vista |
|---|---|---|---|---|
| GET | `/api/tickets` | Listar | TicketReader.list → GetTickets | ListStore → Dashboard / ListPage |
| GET | `/api/tickets/{id}` | Detalle | TicketReader.get → GetTicketById | DetailStore → DetailPage |
| POST | `/api/tickets` | Alta | TicketWriter.create → CreateTicket | EditStore → FormPage |
| PUT | `/api/tickets/{id}` | Edición | TicketWriter.update → UpdateTicket | EditStore → FormPage |
| DELETE | `/api/tickets/{id}?usuario=…` | Baja lógica | TicketWriter.remove → DeleteTicket | DetailStore → DetailPage |
| GET | `/api/tickets/{ticketId}/historial` | Cambios | TicketHistory.history → GetTicketHistory | HistoryStore → HistoryPage |
| GET | `/api/tickets/{ticketId}/historial/ultimo` | Último cambio | TicketHistory.latest → GetLastTicketChange | HistoryStore → DetailPage |

El formulario envía únicamente título, descripción y urgencia. La clasificación y el estado son responsabilidad del servicio. El historial se consulta por ticket; no hay endpoint de historial global. La gráfica agrupa por fecha de creación y estado actual, no mide transiciones por día. Búsqueda, filtros, orden y páginas de diez filas se calculan localmente. No se envían parámetros no admitidos.

## Ejecución

Desde `tickets-frontend` con Node 22.22.3+ de la serie 22 y npm 10:

```sh
npm ci
npm start
# En otra terminal
npm test
npm run build
```

- Angular CLI: `http://localhost:4200/`. Salida: `dist/tickets/browser`. En Make: `/`. Los enlaces entre aplicaciones presuponen el montaje conjunto de Make.
- El selector superior comienza en **Datos de ejemplo**. Los cambios viven en memoria y se pierden al recargar o salir. Solo se recuerda el modo en la pestaña. Para datos reales elige **API REST**. No hay sustitución silenciosa por ejemplos ante un fallo.
- `proxy.conf.json` dirige las solicitudes a `127.0.0.1:8081` en desarrollo. Inicia el servicio y sus dependencias por separado. El `docker-compose.yml` original referencia un frontend externo; no es el mecanismo para construir esta aplicación.
- En producción configura un gateway del mismo origen para las rutas de la tabla o ajusta `api` en `src/app/infrastructure/config/settings.ts` con una URL permitida por CORS, sin barra final. Un alojamiento estático no ejecuta Spring. Para enlaces profundos sirve el índice de esta aplicación solo en rutas de navegación, nunca como respuesta de API.
- Sin login inventado. Para exigir sesión proporciona `tokenReader` con el lector de sesión de tu proveedor en `app.config.ts` y activa `requireAuth`. El interceptor añade Bearer solo a la API configurada. No guardes credenciales en la aplicación. La autorización real corresponde al servidor.

## Arquitectura y SOLID

```text
pages / components → stores (signals) → casos de uso → puertos → modelos
                                                        ↑
                          adaptadores HTTP y Demo ──────┘
app.config.ts → infrastructure/config/providers.ts (composición)
```

- **S**: una acción por clase, transformación de DTO en mappers y estado de carga/error en Task. La vista presenta datos y captura entradas.
- **O**: un nuevo adaptador se registra mediante providers sin tocar las acciones.
- **L**: los puertos usan promesas y entidades puras; el adaptador en memoria permite probar el flujo sin red. No pretende reproducir los procesos asíncronos del servidor.
- **I**: contratos separados de lectura, escritura e historial.
- **D**: los casos de uso reciben interfaces por constructor; las fábricas de Angular resuelven InjectionToken. El dominio no importa Angular, RxJS ni infraestructura. No hay imports entre proyectos.

Vitest prueba casos de uso, mappers, HTTP simulado, formularios y renderizado. No sustituye a pruebas contra servicios reales. Comprobación de fronteras desde esta carpeta (ambas búsquedas deben quedar vacías):

```sh
rg '@angular|rxjs|infrastructure' src/app/domain
rg 'HttpClient|http/repositories' src/app/infrastructure/ui
```

## Estructura del código

```text
src/app/actions.spec.ts
src/app/app.config.ts
src/app/app.html
src/app/app.routes.ts
src/app/app.spec.ts
src/app/app.ts
src/app/domain/models/entities.ts
src/app/domain/ports/contracts.ts
src/app/domain/use-cases/actions.ts
src/app/infrastructure/config/providers.ts
src/app/infrastructure/config/settings.ts
src/app/infrastructure/demo/repository.ts
src/app/infrastructure/http/interceptors/http.ts
src/app/infrastructure/http/mappers/history.ts
src/app/infrastructure/http/mappers/ticket.ts
src/app/infrastructure/http/repositories/rest.ts
src/app/infrastructure/ui/components/common.ts
src/app/infrastructure/ui/components/icon.ts
src/app/infrastructure/ui/components/records.ts
src/app/infrastructure/ui/pages/dashboard.html
src/app/infrastructure/ui/pages/dashboard.ts
src/app/infrastructure/ui/pages/detail.ts
src/app/infrastructure/ui/pages/form.ts
src/app/infrastructure/ui/pages/history.ts
src/app/infrastructure/ui/pages/list.ts
src/app/infrastructure/ui/state/detail.store.ts
src/app/infrastructure/ui/state/list.store.ts
src/app/infrastructure/ui/state/metrics.ts
src/app/infrastructure/ui/state/task.ts
src/index.html
src/main.ts
src/styles.scss
```
