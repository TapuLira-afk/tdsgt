import { TestBed } from "@angular/core/testing";
import { LOCALE_ID } from "@angular/core";
import { registerLocaleData } from "@angular/common";
import es from "@angular/common/locales/es";
import {
  HttpTestingController,
  provideHttpClientTesting,
} from "@angular/common/http/testing";
import { provideHttpClient, withInterceptors } from "@angular/common/http";
import { provideRouter } from "@angular/router";
import { it, expect, beforeEach } from "vitest";
import { providers as ticketsFeatureProviders } from "./infrastructure/config/providers";
import { pending, loading, errors, auth } from "../shared/http/interceptors/http";
import { Dashboard } from "./infrastructure/ui/pages/dashboard";
import { FormPage } from "./infrastructure/ui/pages/form";
import { TicketsHttp } from "./infrastructure/http/repositories/rest";
import type { Ticket, Change } from "./domain/models/entities";
import { mapTicket, ticketBody } from "./infrastructure/http/mappers/ticket";
import { mapChange } from "./infrastructure/http/mappers/history";

registerLocaleData(es);

beforeEach(() => {
  TestBed.configureTestingModule({
    providers: [
      ...ticketsFeatureProviders,
      provideHttpClient(withInterceptors([loading, errors, auth])),
      provideHttpClientTesting(),
      provideRouter([]),
      { provide: LOCALE_ID, useValue: "es" },
    ],
  });
});

const sample = (id: number, overrides: Partial<Ticket> = {}): Ticket => ({
  id,
  codigo: `TCK-${id}`,
  titulo: `Ticket ${id}`,
  descripcion: `Descripción ${id}`,
  categoria: "SOPORTE",
  urgencia: 3,
  estado: "PROCESADO",
  probabilidad: 0.85,
  decisionId: null,
  fechaCreacion: new Date(Date.now() - id * 86400000),
  fechaActualizacion: new Date(Date.now() - id * 3600000),
  fechaProcesado: new Date(Date.now() - id * 3600000),
  version: 1,
  ...overrides,
});

it("presenta indicadores y últimos registros", async () => {
  const view = TestBed.createComponent(Dashboard);
  TestBed.inject(HttpTestingController)
    .expectOne("/api/tickets")
    .flush([1, 2, 3, 4, 5].map((id) => ({ ...sample(id), fechaCreacion: sample(id).fechaCreacion.toISOString(), fechaActualizacion: sample(id).fechaActualizacion.toISOString(), fechaProcesado: sample(id).fechaProcesado?.toISOString() ?? null })));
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

it("convierte fechas y envía solo campos editables", async () => {
  const row = sample(1);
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
  const change: Change = {
    id: 1,
    estadoAnterior: "PENDIENTE",
    estadoNuevo: "PROCESADO",
    categoriaAnterior: null,
    categoriaNueva: "SOPORTE",
    urgenciaAnterior: 3,
    urgenciaNueva: 4,
    origen: "SISTEMA",
    fechaCambio: row.fechaCreacion,
  };
  expect(mapChange({ ...change, fechaCambio: iso }).fechaCambio).toEqual(
    row.fechaCreacion,
  );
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
