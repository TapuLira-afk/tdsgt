import { inject } from "@angular/core";
import { CanActivateFn, Router, Routes } from "@angular/router";
import { createAccessGuard } from "../../../shared/config/guards";
import { providers as ticketsFeatureProviders } from "./providers";

const access = createAccessGuard("/acceso");
const validId: CanActivateFn = (route) =>
  /^[1-9]\d*$/.test(route.params["id"]) || inject(Router).parseUrl("/lista");

// Un solo wrapper con los providers de la feature: el código de tickets se
// evalúa solo al entrar y ListStore queda con una instancia por sesión.
export const ticketsRoutes: Routes = [
  {
    path: "",
    providers: ticketsFeatureProviders,
    children: [
      {
        path: "",
        canActivate: [access],
        loadComponent: () =>
          import("../ui/pages/dashboard").then((m) => m.Dashboard),
      },
      {
        path: "lista",
        canActivate: [access],
        loadComponent: () =>
          import("../ui/pages/list").then((m) => m.ListPage),
      },
      {
        path: "nuevo",
        canActivate: [access],
        loadComponent: () =>
          import("../ui/pages/form").then((m) => m.FormPage),
      },
      {
        path: ":id/detalle",
        canActivate: [access, validId],
        loadComponent: () =>
          import("../ui/pages/detail").then((m) => m.DetailPage),
      },
      {
        path: "historial",
        canActivate: [access],
        loadComponent: () =>
          import("../ui/pages/list").then((m) => m.HistoryList),
      },
      {
        path: ":id/historial",
        canActivate: [access, validId],
        loadComponent: () =>
          import("../ui/pages/history").then((m) => m.HistoryPage),
      },
      {
        path: ":id/editar",
        canActivate: [access, validId],
        loadComponent: () =>
          import("../ui/pages/form").then((m) => m.FormPage),
      },
      {
        path: "acceso",
        loadComponent: () =>
          import("../../../shared/ui/components/notice").then(
            (m) => m.Denied,
          ),
      },
      { path: "**", redirectTo: "" },
    ],
  },
];
