import { Component, inject, input } from "@angular/core";
import { DatePipe } from "@angular/common";
import { ActivatedRoute, RouterLink } from "@angular/router";
import { Change } from "../../../domain/models/entities";
import { HistoryStore } from "../state/detail.store";
import { Notice } from "../../../../shared/ui/components/notice";
@Component({
  selector: "app-change",
  imports: [DatePipe],
  template: `@let x = change();
    <div class="change">
      <b>{{ x.fechaCambio | date: "d MMM y · HH:mm:ss" }} · {{ x.origen }}</b>
      <p>Estado: {{ x.estadoAnterior || "—" }} → {{ x.estadoNuevo }}</p>
      <p>
        Categoría: {{ x.categoriaAnterior || "—" }} →
        {{ x.categoriaNueva || "—" }}
      </p>
      <p>
        Urgencia: {{ x.urgenciaAnterior || "—" }} → {{ x.urgenciaNueva || "—" }}
      </p>
    </div>`,
})
export class ChangeView {
  change = input.required<Change>();
}
@Component({
  providers: [HistoryStore],
  imports: [Notice, ChangeView, RouterLink],
  template: `<a class="link back" [routerLink]="['/', id, 'detalle']"
      >← Ver ticket</a
    >
    <h1>Historial del ticket #{{ id }}</h1>
    <article class="card form">
      <app-notice [busy]="task.busy()" [error]="task.error()" />
      @if (task.data(); as rows) {
        @for (row of rows; track row.id) {
          <app-change [change]="row" />
        } @empty {
          <p>No hay cambios registrados.</p>
        }
      }
    </article>`,
})
export class HistoryPage {
  id = Number(inject(ActivatedRoute).snapshot.params["id"]);
  private store = inject(HistoryStore);
  task = this.store.changes;
  constructor() {
    void this.store.load(this.id);
  }
}
