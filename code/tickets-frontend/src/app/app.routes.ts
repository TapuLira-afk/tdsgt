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
  /^[1-9]\d*$/.test(route.params["id"]) || inject(Router).parseUrl("/lista");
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
    path: "nuevo",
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
    path: "historial",
    canActivate: [access],
    loadComponent: () =>
      import("./infrastructure/ui/pages/list").then((m) => m.HistoryList),
  },
  {
    path: ":id/historial",
    canActivate: [access, validId],
    loadComponent: () =>
      import("./infrastructure/ui/pages/history").then((m) => m.HistoryPage),
  },
  {
    path: ":id/editar",
    canActivate: [access, validId],
    loadComponent: () =>
      import("./infrastructure/ui/pages/form").then((m) => m.FormPage),
  },
  {
    path: "acceso",
    loadComponent: () =>
      import("./infrastructure/ui/components/common").then((m) => m.Denied),
  },
  { path: "**", redirectTo: "" },
];
