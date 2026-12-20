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
import { providers as decisionesFeatureProviders } from "./infrastructure/config/providers";
import { pending, loading, errors, auth } from "../shared/http/interceptors/http";
import { Dashboard } from "./infrastructure/ui/pages/dashboard";
import { FormPage } from "./infrastructure/ui/pages/form";
import { DecisionsHttp } from "./infrastructure/http/repositories/rest";
import { mapDecision } from "./infrastructure/http/mappers/decision";
import { feedbackBody } from "./infrastructure/http/mappers/feedback";
import { feedbackForm } from "./infrastructure/ui/components/feedback";
import { GraphQL } from "./infrastructure/http/repositories/graphql";

registerLocaleData(es);

const sampleDecision = (id: string, overrides: Record<string, unknown> = {}) => ({
  id,
  ticketId: 5,
  eventType: "TICKET_CLASIFICADO",
  codigo: `TCK-${id}`,
  contexto: `Decisión ${id}`,
  categoria: "SOPORTE" as const,
  urgencia: "NIVEL_3" as const,
  probabilidad: 0.85,
  fechaDecision: new Date(Date.now() - 86400000).toISOString(),
  version: 1,
  ...overrides,
});

beforeEach(() => {
  TestBed.configureTestingModule({
    providers: [
      ...decisionesFeatureProviders,
      provideHttpClient(withInterceptors([loading, errors, auth])),
      provideHttpClientTesting(),
      provideRouter([]),
      { provide: LOCALE_ID, useValue: "es" },
    ],
  });
});

it("presenta indicadores y últimos registros", async () => {
  const view = TestBed.createComponent(Dashboard);
  TestBed.inject(HttpTestingController)
    .match((req) => req.url === "/graphql")
    .forEach((req) =>
      req.flush({ data: { decisiones: [1, 2, 3, 4, 5].map((i) => sampleDecision(`decision-${i}`)) } }),
    );
  TestBed.inject(HttpTestingController)
    .match((req) => req.url === "/api/decisions/stats")
    .forEach((req) =>
      req.flush({
        total: 5,
        porCategoria: { SOPORTE: 2, VENTAS: 1, FACTURACION: 1, INFORMATICA: 1 },
      }),
    );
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
  const result = TestBed.inject(DecisionsHttp).get("x");
  expect(pending()).toBe(1);
  TestBed.inject(HttpTestingController)
    .expectOne("/api/decisions/x")
    .flush(null, { status: 404, statusText: "Not found" });
  await expect(result).rejects.toMatchObject({ status: 404 });
  expect(pending()).toBe(0);
});

it("convierte niveles de ida y vuelta", async () => {
  const row = sampleDecision("decision-1", { urgencia: "NIVEL_4" });
  expect(mapDecision(row).urgencia).toBe(4);
  expect(
    feedbackBody({
      esCorrecta: false,
      empleadoId: "a",
      urgenciaCorrecta: 4,
      categoriaCorrecta: "VENTAS",
      motivoCodigo: "DUPLICADO",
      motivo: null,
    }),
  ).toMatchObject({ urgenciaCorrecta: "NIVEL_4" });
});

it("requiere descripción en OTRO", () => {
  const form = feedbackForm();
  form.patchValue({
    esCorrecta: false,
    empleadoId: "a",
    categoriaCorrecta: "VENTAS",
    motivoCodigo: "OTRO",
  });
  expect(form.invalid).toBe(true);
  form.patchValue({ motivo: "Cambio" });
  expect(form.valid).toBe(true);
});

it("detecta errores GraphQL con HTTP 200", async () => {
  const result = TestBed.inject(GraphQL).list(15);
  const req = TestBed.inject(HttpTestingController).expectOne("/graphql");
  expect(req.request.body.variables).toEqual({ limit: 15 });
  req.flush({ errors: [{ message: "Error de consulta" }] });
  await expect(result).rejects.toThrow("Error de consulta");
});
