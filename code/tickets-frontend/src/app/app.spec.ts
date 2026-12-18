import { TestBed } from "@angular/core/testing";
import {
  HttpTestingController,
  provideHttpClientTesting,
} from "@angular/common/http/testing";
import { it, expect, beforeEach } from "vitest";
import { config } from "./app.config";
import { Dashboard } from "./infrastructure/ui/pages/dashboard";
import { FormPage } from "./infrastructure/ui/pages/form";
import { Demo } from "./infrastructure/demo/repository";
import { pending } from "./infrastructure/http/interceptors/http";
import { TicketsHttp } from "./infrastructure/http/repositories/rest";
beforeEach(() => {
  TestBed.configureTestingModule({
    providers: [...config.providers, provideHttpClientTesting()],
  });
});
it("presenta indicadores y últimos registros", async () => {
  const view = TestBed.createComponent(Dashboard);
  await view.whenStable();
  view.detectChanges();
  const el: HTMLElement = view.nativeElement;
  expect(el.querySelectorAll(".kpi")).toHaveLength(4);
  expect(el.querySelectorAll("tbody tr")).toHaveLength(5);
});
it("rechaza formularios vacíos", () => {
  const view = TestBed.createComponent(FormPage);
  view.detectChanges();
  expect(view.componentInstance.form.invalid).toBe(true);
  view.componentInstance.save();
  expect(view.componentInstance.form.touched).toBe(true);
});
it("mapea errores y finaliza la carga", async () => {
  const result = TestBed.inject(TicketsHttp).get(5);
  expect(pending()).toBe(1);
  TestBed.inject(HttpTestingController)
    .expectOne("/api/tickets/5")
    .flush(null, { status: 404, statusText: "Not found" });
  await expect(result).rejects.toMatchObject({ status: 404 });
  expect(pending()).toBe(0);
});
import { mapTicket, ticketBody } from "./infrastructure/http/mappers/ticket";
import { mapChange } from "./infrastructure/http/mappers/history";
it("convierte fechas y envía solo campos editables", async () => {
  const repo = new Demo();
  const row = await repo.get(1284);
  const iso = row.fechaCreacion.toISOString();
  expect(
    mapTicket({
      ...row,
      fechaCreacion: iso,
      fechaActualizacion: iso,
      fechaProcesado: null,
    }).fechaCreacion,
  ).toEqual(row.fechaCreacion);
  expect(Object.keys(ticketBody(row))).toEqual([
    "titulo",
    "descripcion",
    "urgencia",
  ]);
  expect(
    mapChange({ ...(await repo.history(row.id))[0], fechaCambio: iso })
      .fechaCambio,
  ).toEqual(row.fechaCreacion);
});
it("transmite el usuario y procesa un 204", async () => {
  const result = TestBed.inject(TicketsHttp).remove(2, "Ana");
  const req = TestBed.inject(HttpTestingController).expectOne(
    "/api/tickets/2?usuario=Ana",
  );
  expect(req.request.method).toBe("DELETE");
  req.flush(null, { status: 204, statusText: "No Content" });
  await expect(result).resolves.toBeUndefined();
});
