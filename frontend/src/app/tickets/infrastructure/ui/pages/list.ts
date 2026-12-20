import { Component, inject, input } from "@angular/core";
import { ActivatedRoute } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { ListStore } from "../state/list.store";
import { groups, labels, priority } from "../../../../shared/domain/categories";
import { levels } from "../../../domain/models/entities";
import { Records } from "../components/records";
import { Heading } from "../../../../shared/ui/components/heading";
import { Notice } from "../../../../shared/ui/components/notice";
import { Icon } from "../../../../shared/ui/components/icon";
@Component({
  selector: "app-list",
  imports: [Records, Heading, Notice, Icon],
  template: ` <page-heading
      [title]="history() ? 'Historial de tickets' : 'Tickets'"
      [subtitle]="
        history()
          ? 'Selecciona un ticket para consultar sus cambios.'
          : 'Gestiona todas las solicitudes de soporte.'
      "
      (refresh)="s.refresh()"
      [busy]="s.query.busy()"
      [actionRoute]="'/nuevo'"
      [actionLabel]="'Nuevo ticket'"
      [actionIcon]="'Plus'"
    />
    <article class="card table-card">
      <div class="filters">
        <input
          type="search"
          #q
          placeholder="Buscar…"
          aria-label="Buscar en la lista"
          [value]="s.text()"
          (input)="s.text.set(q.value); s.page.set(1)"
        />
        <select
          #cat
          aria-label="Categoría"
          (change)="s.category.set(cat.value); s.page.set(1)"
        >
          <option value="" [selected]="!s.category()">Categorías</option>
          @for (g of groups; track g) {
            <option [value]="g" [selected]="s.category() === g">
              {{ labels[g] }}
            </option>
          }
        </select>
        <select
          #u
          aria-label="Urgencia"
          (change)="s.urgency.set(u.value); s.page.set(1)"
        >
          <option value="" [selected]="!s.urgency()">Urgencias</option>
          @for (n of levels; track n) {
            <option [value]="n" [selected]="s.urgency() === n.toString()">
              {{ priority[n] }}
            </option>
          }
        </select>
        <select
          #st
          aria-label="Estado"
          (change)="s.status.set(st.value); s.page.set(1)"
        >
          <option value="" [selected]="!s.status()">Estados</option>
          @for (status of s.statuses; track status) {
            <option [selected]="status === s.status()">{{ status }}</option>
          }
        </select>
        <select
          #sort
          aria-label="Orden"
          [value]="s.sort()"
          (change)="s.sort.set(sort.value); s.page.set(1)"
        >
          <option value="recent">Más recientes</option>
          <option value="oldest">Más antiguos</option>
          <option value="priority">Urgencia</option>
          <option value="code">Código</option>
        </select>
        <button class="link" (click)="s.reset()">Limpiar</button>
      </div>
      <app-notice [error]="s.query.error()" [busy]="s.query.busy()" />
      @if (s.query.data()) {
        <app-records [rows]="s.visible()" [history]="history()" />
        <div class="pager">
          {{ s.filtered().length }} resultados
          <span class="push">{{ s.page() }} de {{ s.pages() }}</span
          ><button
            class="square outline"
            aria-label="Anterior"
            (click)="s.page.set(s.page() - 1)"
            [disabled]="s.page() <= 1"
          >
            <app-icon name="ChevronLeft" /></button
          ><button
            class="square outline"
            aria-label="Siguiente"
            (click)="s.page.set(s.page() + 1)"
            [disabled]="s.page() >= s.pages()"
          >
            <app-icon name="ChevronRight" />
          </button>
        </div>
      }
    </article>`,
})
export class ListPage {
  s = inject(ListStore);
  groups = groups;
  labels = labels;
  levels = levels;
  priority = priority;
  history = input(false);
  constructor() {
    inject(ActivatedRoute)
      .queryParamMap.pipe(takeUntilDestroyed())
      .subscribe((params) => {
        this.s.reset();
        this.s.category.set(params.get("categoria") ?? "");
        this.s.text.set(params.get("q") ?? "");
      });
    void this.s.refresh();
  }
}
@Component({ imports: [ListPage], template: `<app-list [history]="true" />` })
export class HistoryList {}
