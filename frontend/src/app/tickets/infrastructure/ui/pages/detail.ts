import { Component, inject } from "@angular/core";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { DatePipe, PercentPipe } from "@angular/common";
import { Notice } from "../../../../shared/ui/components/notice";
import { DetailStore } from "../state/detail.store";
import { HistoryStore } from "../state/detail.store";
import { ChangeView } from "./history";
import { ReactiveFormsModule, FormControl } from "@angular/forms";
@Component({
  providers: [DetailStore, HistoryStore],
  imports: [
    RouterLink,
    Notice,
    DatePipe,
    PercentPipe,
    ChangeView,
    ReactiveFormsModule,
  ],
  template: ` <a routerLink="/lista" class="link back">← Volver al listado</a>
    <app-notice [busy]="s.item.busy()" [error]="s.item.error()" />
    @if (s.item.data(); as x) {
      <div class="heading">
        <h1>{{ x.codigo }}</h1>
        <div class="actions">
          <button class="outline" (click)="load()">Actualizar</button>
          @if (x.estado !== "ELIMINADO") {
            <a class="primary" [routerLink]="['/', id, 'editar']">Editar</a
            ><button class="outline danger" (click)="confirm.showModal()">
              Eliminar
            </button>
          }
        </div>
      </div>
      <article class="card form">
        <h2>{{ x.titulo }}</h2>
        <p>{{ x.descripcion }}</p>
        <p>Estado: {{ x.estado }}</p>
        <p>
          Creado: {{ x.fechaCreacion | date: "medium" }} · Actualizado:
          {{ x.fechaActualizacion | date: "medium" }}
        </p>
        <p>
          Procesado: {{ (x.fechaProcesado | date: "medium") || "—" }} ·
          Decisión: {{ x.decisionId || "—" }}
        </p>
        <p>
          Categoría: {{ x.categoria || "—" }} · Urgencia:
          {{ x.urgencia || "—" }} · Confianza:
          {{ (x.probabilidad | percent) || "—" }}
        </p>
        <p>Versión: {{ x.version }}</p>
      </article>
      <article class="card form">
        <h2>Último cambio</h2>
        <app-notice [busy]="last.busy()" [error]="last.error()" />
        @if (last.data(); as change) {
          <app-change [change]="change" />
        } @else if (!last.busy() && !last.error()) {
          <p>Sin cambios</p>
        }
        <a class="link" [routerLink]="['/', id, 'historial']"
          >Ver historial completo →</a
        >
      </article>
      <dialog #confirm aria-label="Confirmar eliminación">
        <h2>¿Eliminar {{ x.codigo }}?</h2>
        <label
          >Usuario responsable<input
            [formControl]="user"
            placeholder="sistema" /></label
        ><app-notice [error]="s.deletion.error()" />
        <div class="actions">
          <button class="outline" (click)="confirm.close()">Cancelar</button
          ><button
            class="primary danger"
            [disabled]="s.deletion.busy()"
            (click)="remove()"
          >
            Eliminar
          </button>
        </div>
      </dialog>
    }`,
})
export class DetailPage {
  s = inject(DetailStore);
  private router = inject(Router);
  id = Number(inject(ActivatedRoute).snapshot.params["id"]);
  private history = inject(HistoryStore);
  last = this.history.last;
  user = new FormControl("", { nonNullable: true });
  constructor() {
    this.load();
  }
  load() {
    void this.s.load(this.id);
    void this.history.recent(this.id);
  }
  async remove() {
    if ((await this.s.delete(this.id, this.user.value)) !== null)
      await this.router.navigate(["/lista"]);
  }
}
