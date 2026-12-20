import { inject } from "@angular/core";
import { CanActivateFn, Router } from "@angular/router";
import { requireAuth, tokenReader } from "./settings";

// Fábrica compartida de guards de ruta: bloquea solo cuando se exige
// autenticación y no hay token. Cada feature pasa su ruta de redirección.
export function createAccessGuard(redirectTo: string): CanActivateFn {
  return () =>
    !requireAuth ||
    !!inject(tokenReader)() ||
    inject(Router).parseUrl(redirectTo);
}
