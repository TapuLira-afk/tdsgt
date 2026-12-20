export { api, requireAuth, tokenReader } from "../../../shared/config/settings";
export const modes = {
  rest: "API REST",
  graphql: "GraphQL + REST",
} as const;
export type Mode = keyof typeof modes;
export const modeKey = "nexo.decisiones.mode";
const selected = sessionStorage.getItem(modeKey);
export const mode: Mode =
  Object.keys(modes).find((key): key is Mode => key === selected) ??
  "graphql";
