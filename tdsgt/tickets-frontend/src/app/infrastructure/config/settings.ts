import { InjectionToken } from "@angular/core";
// Vacío usa el proxy local o un gateway del mismo origen.
export const api = "";
export const tokenReader = new InjectionToken<() => string | null>(
  "accessToken",
  { factory: () => () => null },
);
export const requireAuth = false;
