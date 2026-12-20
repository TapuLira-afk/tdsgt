import { Component, inject } from "@angular/core";
import {
  ReactiveFormsModule,
  FormControl,
  FormGroup,
  Validators as V,
} from "@angular/forms";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { Level, levels } from "../../../domain/models/entities";
import { DetailStore, EditStore } from "../state/detail.store";
import { priority } from "../../../../shared/domain/categories";
import { Notice } from "../../../../shared/ui/components/notice";
@Component({
  imports: [ReactiveFormsModule, RouterLink, Notice],
  providers: [DetailStore, EditStore],
  template: ` <a class="link back" routerLink="/lista">← Tickets</a>
    <h1>{{ id ? "Editar ticket" : "Nuevo ticket" }}</h1>
    <app-notice [error]="detail.item.error()" [busy]="detail.item.busy()" />
    @if (!id || detail.item.data()) {
      <form class="card form" [formGroup]="form" (ngSubmit)="save()">
        <label
          >Título<input
            formControlName="titulo"
            maxlength="200"
            placeholder="Describe brevemente tu solicitud"
            required
        /></label>
        <label
          >Descripción<textarea
            formControlName="descripcion"
            rows="7"
            maxlength="4000"
            required
            placeholder="Añade los detalles que ayuden al equipo de soporte"
          ></textarea>
        </label>
        <label
          >Urgencia<select formControlName="urgencia">
            <option [ngValue]="null">Sin especificar</option>
            @for (n of levels; track n) {
              <option [ngValue]="n">{{ n }} · {{ priority[n] }}</option>
            }
          </select></label
        >
        @if (form.invalid && form.touched) {
          <p role="alert">
            Completa el título y la descripción sin dejar campos en blanco.
          </p>
        }
        <app-notice [error]="editor.saving.error()" />
        <div class="actions">
          <a class="outline" routerLink="/lista">Cancelar</a
          ><button class="primary" [disabled]="editor.saving.busy()">
            {{ id ? "Guardar cambios" : "Crear ticket" }}
          </button>
        </div>
      </form>
    }`,
})
export class FormPage {
  readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get("id"));
  readonly detail = inject(DetailStore);
  readonly editor = inject(EditStore);
  private router = inject(Router);
  levels = levels;
  priority = priority;
  readonly form = new FormGroup({
    titulo: new FormControl("", {
      nonNullable: true,
      validators: [V.required, V.pattern(/\S/), V.maxLength(200)],
    }),
    descripcion: new FormControl("", {
      nonNullable: true,
      validators: [V.required, V.pattern(/\S/), V.maxLength(4000)],
    }),
    urgencia: new FormControl<Level | null>(3, [V.min(1), V.max(5)]),
  });
  constructor() {
    if (this.id)
      void this.detail.load(this.id).then((row) => {
        if (row) this.form.patchValue(row);
      });
  }
  async save() {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.editor.saving.busy()) return;
    const row = await this.editor.save(this.id, this.form.getRawValue());
    if (row) await this.router.navigate(["/", row.id, "detalle"]);
  }
}
