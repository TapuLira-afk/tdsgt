import { InjectionToken } from "@angular/core";
export const modes = {
  demo: "Datos de ejemplo",
  rest: "API REST",
  graphql: "GraphQL + REST",
} as const;
export type Mode = keyof typeof modes;
export const modeKey = "nexo.decisiones.mode";
const selected = sessionStorage.getItem(modeKey);
export const mode: Mode =
  Object.keys(modes).find((key): key is Mode => key === selected) ?? "demo";
// Vacío usa el proxy local o un gateway del mismo origen.
export const api = "";
export const tokenReader = new InjectionToken<() => string | null>(
  "accessToken",
  { factory: () => () => null },
);
export const requireAuth = false;
