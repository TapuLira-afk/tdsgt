import { inject } from "@angular/core";
import { CanActivateFn, Router, Routes } from "@angular/router";
import { createAccessGuard } from "../../../shared/config/guards";
import { providers as decisionesFeatureProviders } from "./providers";

const access = createAccessGuard("/decisiones/acceso");
const validId: CanActivateFn = (route) =>
  /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(route.params["id"]) ||
  inject(Router).parseUrl("/decisiones/lista");

// Un solo wrapper con los providers de la feature: el código de decisiones se
// evalúa solo al entrar y ListStore queda con una instancia por sesión.
export const decisionesRoutes: Routes = [
  {
    path: "",
    providers: decisionesFeatureProviders,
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
        path: "analizar",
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
