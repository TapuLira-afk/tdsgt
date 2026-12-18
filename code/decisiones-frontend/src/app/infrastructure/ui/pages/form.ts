import { Component, inject } from "@angular/core";
import {
  ReactiveFormsModule,
  FormControl,
  FormGroup,
  Validators as V,
} from "@angular/forms";
import { RouterLink } from "@angular/router";
import { AnalysisStore } from "../state/detail.store";
import { Notice } from "../components/common";
import { PercentPipe } from "@angular/common";
import { mode } from "../../config/settings";
@Component({
  imports: [ReactiveFormsModule, RouterLink, Notice, PercentPipe],
  providers: [AnalysisStore],
  template: ` <a class="link back" routerLink="/lista">← Decisiones</a>
    <h1>Analizar texto</h1>
    <form class="card form" [formGroup]="form" (ngSubmit)="save()">
      <p>
        {{
          demo
            ? "Simulación local. No se enviarán datos a Laya."
            : "Se registrará una decisión con el motor Laya."
        }}
      </p>
      <label
        >ID del ticket<input
          formControlName="ticketId"
          type="number"
          required
          min="1"
          step="1"
      /></label>
      <label
        >Texto<textarea
          formControlName="texto"
          rows="6"
          maxlength="2000"
          required
        ></textarea
        >{{ form.controls.texto.value.length }} / 2000</label
      >
      @if (form.invalid && form.touched) {
        <p role="alert">
          Introduce un ID entero positivo y un texto de 3 a 2000 caracteres.
        </p>
      }
      <button class="primary" [disabled]="result.busy()">Analizar</button
      ><app-notice [busy]="result.busy()" [error]="result.error()" />
      @if (result.data(); as row) {
        <section role="status">
          <h2>{{ row.codigo }} · {{ row.categoria }}</h2>
          <p>
            Confianza: {{ row.probabilidad | percent }} · Urgencia:
            {{ row.urgencia }}
          </p>
          <a class="link" [routerLink]="['/', row.id, 'detalle']"
            >Revisar decisión →</a
          >
        </section>
      }
    </form>`,
})
export class FormPage {
  private store = inject(AnalysisStore);
  result = this.store.result;
  demo = mode === "demo";
  form = new FormGroup({
    ticketId: new FormControl<number | null>(null, [
      V.required,
      V.min(1),
      V.pattern(/^\d+$/),
    ]),
    texto: new FormControl("", {
      nonNullable: true,
      validators: [
        V.required,
        V.pattern(/\S/),
        V.minLength(3),
        V.maxLength(2000),
      ],
    }),
  });
  save() {
    this.form.markAllAsTouched();
    const { ticketId, texto } = this.form.getRawValue();
    if (this.form.valid && ticketId && !this.result.busy())
      void this.store.analyze({ ticketId, texto });
  }
}
