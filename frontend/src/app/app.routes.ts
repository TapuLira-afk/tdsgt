import { Routes } from "@angular/router";
export const routes: Routes = [
  { path: "decisiones", loadChildren: () => import("./decisiones/infrastructure/config/decisiones.routes").then((m) => m.decisionesRoutes) },
  { path: "", loadChildren: () => import("./tickets/infrastructure/config/tickets.routes").then((m) => m.ticketsRoutes) },
  { path: "**", redirectTo: "" },
];
