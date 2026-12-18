import { inject, signal } from "@angular/core";
import { HttpErrorResponse, HttpInterceptorFn } from "@angular/common/http";
import { catchError, finalize, throwError } from "rxjs";
import { api, tokenReader } from "../../config/settings";
import { DomainError } from "../../../domain/models/entities";
export const pending = signal(0);
export const loading: HttpInterceptorFn = (req, next) => {
  pending.update((n) => n + 1);
  return next(req).pipe(finalize(() => pending.update((n) => n - 1)));
};
export const auth: HttpInterceptorFn = (req, next) => {
  const token = inject(tokenReader)();
  const local =
    req.url.startsWith(api + "/api/") || req.url === api + "/graphql";
  return next(
    token && local
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req,
  );
};
const messages: Record<number, string> = {
  0: "No hay conexión con el servicio.",
  400: "Revisa los datos enviados.",
  401: "Debes iniciar sesión.",
  403: "No tienes permiso para esta acción.",
  404: "Registro no encontrado.",
  409: "Conflicto con otro cambio. Actualiza los datos.",
};
export const errors: HttpInterceptorFn = (req, next) =>
  next(req).pipe(
    catchError((e: HttpErrorResponse) =>
      throwError(
        () =>
          new DomainError(
            messages[e.status] ??
              "El servicio no está disponible. Vuelve a intentarlo.",
            e.status,
          ),
      ),
    ),
  );
