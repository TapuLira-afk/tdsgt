import { Component, inject } from "@angular/core";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { DatePipe, PercentPipe } from "@angular/common";
import { Notice } from "../../../../shared/ui/components/notice";
import { DetailStore } from "../state/detail.store";
import { FeedbackForm } from "../components/feedback";
@Component({
  providers: [DetailStore],
  imports: [RouterLink, Notice, DatePipe, PercentPipe, FeedbackForm],
  template: ` <a routerLink="/decisiones/lista" class="link back">← Volver al listado</a>
    <app-notice [busy]="s.item.busy()" [error]="s.item.error()" />
    @if (s.item.data(); as x) {
      <div class="heading">
        <h1>{{ x.codigo }}</h1>
        <div class="actions">
          <button class="outline" (click)="load()">Actualizar</button
          ><button class="outline danger" (click)="confirm.showModal()">
            Eliminar
          </button>
        </div>
      </div>
      <article class="card form">
        <h2>Ticket #{{ x.ticketId }}</h2>
        <p>{{ x.contexto }}</p>
        <p>Evento: {{ x.eventType }} · {{ x.id }}</p>
        <p>{{ x.fechaDecision | date: "medium" }}</p>
        <p>
          Categoría: {{ x.categoria || "—" }} · Urgencia:
          {{ x.urgencia || "—" }} · Confianza:
          {{ (x.probabilidad | percent) || "—" }}
        </p>
        <p>Versión: {{ x.version }}</p>
      </article>
      <app-feedback [id]="id" />
      <dialog #confirm aria-label="Confirmar eliminación">
        <h2>¿Eliminar {{ x.codigo }}?</h2>
        <p>Esta acción no se puede deshacer.</p>
        <app-notice [error]="s.deletion.error()" />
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
  id: string = inject(ActivatedRoute).snapshot.params["id"];
  constructor() {
    this.load();
  }
  load() {
    void this.s.load(this.id);
  }
  async remove() {
    if ((await this.s.delete(this.id)) !== null)
      await this.router.navigate(["/decisiones/lista"]);
  }
}
