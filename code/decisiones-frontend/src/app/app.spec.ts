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
import { DecisionsHttp } from "./infrastructure/http/repositories/rest";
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
  const result = TestBed.inject(DecisionsHttp).get("x");
  expect(pending()).toBe(1);
  TestBed.inject(HttpTestingController)
    .expectOne("/api/decisions/x")
    .flush(null, { status: 404, statusText: "Not found" });
  await expect(result).rejects.toMatchObject({ status: 404 });
  expect(pending()).toBe(0);
});
import { mapDecision } from "./infrastructure/http/mappers/decision";
import { feedbackBody } from "./infrastructure/http/mappers/feedback";
import { feedbackForm } from "./infrastructure/ui/components/feedback";
import { GraphQL } from "./infrastructure/http/repositories/graphql";
it("convierte niveles de ida y vuelta", async () => {
  const [row] = await new Demo().list(1);
  expect(
    mapDecision({
      ...row,
      fechaDecision: row.fechaDecision.toISOString(),
      urgencia: "NIVEL_4",
    }).urgencia,
  ).toBe(4);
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
