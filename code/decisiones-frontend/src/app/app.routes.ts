import { inject } from "@angular/core";
import { CanActivateFn, Router, Routes } from "@angular/router";
import {
  mode,
  requireAuth,
  tokenReader,
} from "./infrastructure/config/settings";
const access: CanActivateFn = () =>
  mode === "demo" ||
  !requireAuth ||
  !!inject(tokenReader)() ||
  inject(Router).parseUrl("/acceso");
const validId: CanActivateFn = (route) =>
  /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(route.params["id"]) ||
  inject(Router).parseUrl("/lista");
export const routes: Routes = [
  {
    path: "",
    canActivate: [access],
    loadComponent: () =>
      import("./infrastructure/ui/pages/dashboard").then((m) => m.Dashboard),
  },
  {
    path: "lista",
    canActivate: [access],
    loadComponent: () =>
      import("./infrastructure/ui/pages/list").then((m) => m.ListPage),
  },
  {
    path: "analizar",
    canActivate: [access],
    loadComponent: () =>
      import("./infrastructure/ui/pages/form").then((m) => m.FormPage),
  },
  {
    path: ":id/detalle",
    canActivate: [access, validId],
    loadComponent: () =>
      import("./infrastructure/ui/pages/detail").then((m) => m.DetailPage),
  },
  {
    path: "acceso",
    loadComponent: () =>
      import("./infrastructure/ui/components/common").then((m) => m.Denied),
  },
  { path: "**", redirectTo: "" },
];
