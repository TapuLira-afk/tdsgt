import { Component, inject, input } from "@angular/core";
import {
  ReactiveFormsModule,
  FormControl,
  FormGroup,
  Validators as V,
} from "@angular/forms";
import {
  categories,
  Category,
  Reason,
  reasons,
  Level,
  levels,
} from "../../../domain/models/entities";
import { FeedbackStore } from "../state/detail.store";
import { Notice } from "../../../../shared/ui/components/notice";
export function feedbackForm() {
  const fields = {
    empleadoId: new FormControl("", {
      nonNullable: true,
      validators: [V.required, V.pattern(/\S/)],
    }),
    esCorrecta: new FormControl(true, { nonNullable: true }),
    categoriaCorrecta: new FormControl<Category | null>(null),
    urgenciaCorrecta: new FormControl<Level | null>(null),
    motivoCodigo: new FormControl<Reason | null>(null),
    motivo: new FormControl("", {
      nonNullable: true,
      validators: [V.maxLength(500)],
    }),
  };
  return new FormGroup(fields, {
    validators: () => {
      const { esCorrecta, categoriaCorrecta, motivoCodigo, motivo } = fields;
      return esCorrecta.value ||
        (categoriaCorrecta.value &&
          motivoCodigo.value &&
          (motivoCodigo.value !== "OTRO" || motivo.value.trim()))
        ? null
        : { correction: true };
    },
  });
}
@Component({
  selector: "app-feedback",
  imports: [ReactiveFormsModule, Notice],
  providers: [FeedbackStore],
  template: `<form class="card form" [formGroup]="form" (ngSubmit)="send()">
    <h2>Validación humana</h2>
    <label
      >ID del empleado<input formControlName="empleadoId" required
    /></label>
    <label
      >Evaluación<select formControlName="esCorrecta">
        <option [ngValue]="true">Confirmar clasificación</option>
        <option [ngValue]="false">Corregir clasificación</option>
      </select></label
    >
    @if (!form.controls.esCorrecta.value) {
      <label
        >Categoría correcta<select formControlName="categoriaCorrecta" required>
          <option [ngValue]="null">Seleccionar</option>
          @for (c of categories; track c) {
            <option>{{ c }}</option>
          }
        </select></label
      >
      <label
        >Urgencia correcta<select formControlName="urgenciaCorrecta">
          <option [ngValue]="null">Sin cambios</option>
          @for (n of levels; track n) {
            <option [ngValue]="n">{{ n }}</option>
          }
        </select></label
      >
      <label
        >Motivo<select formControlName="motivoCodigo" required>
          <option [ngValue]="null">Seleccionar</option>
          @for (r of reasons; track r) {
            <option [value]="r">{{ r.replaceAll("_", " ") }}</option>
          }
        </select></label
      >
      <label
        >Descripción del motivo<textarea
          formControlName="motivo"
          maxlength="500"
          [required]="form.controls.motivoCodigo.value === 'OTRO'"
        ></textarea>
      </label>
    }
    @if (form.invalid && form.touched) {
      <p role="alert">
        Completa los campos obligatorios. Si eliges OTRO, describe el motivo.
      </p>
    }
    <button class="primary" [disabled]="receipt.busy()">
      Enviar evaluación</button
    ><app-notice [error]="receipt.error()" />
    @if (receipt.data(); as saved) {
      <p role="status">
        {{ saved.esCorrecta ? "Confirmación" : "Corrección" }} registrada ·
        {{ saved.id }}
      </p>
    }
  </form>`,
})
export class FeedbackForm {
  id = input.required<string>();
  form = feedbackForm();
  categories = categories;
  levels = levels;
  reasons = reasons;
  private store = inject(FeedbackStore);
  receipt = this.store.receipt;
  send() {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.receipt.busy()) return;
    const {
      esCorrecta,
      empleadoId,
      categoriaCorrecta,
      urgenciaCorrecta,
      motivoCodigo,
      motivo,
    } = this.form.getRawValue();
    if (esCorrecta) void this.store.send(this.id(), { esCorrecta, empleadoId });
    else if (categoriaCorrecta && motivoCodigo)
      void this.store.send(this.id(), {
        esCorrecta,
        empleadoId,
        categoriaCorrecta,
        urgenciaCorrecta,
        motivoCodigo,
        motivo: motivo || null,
      });
  }
}
