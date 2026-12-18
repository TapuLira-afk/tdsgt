import { computed, inject, Injectable, signal } from "@angular/core";
import { Task } from "./task";
import {
  GetDecisions,
  GetDecisionStats,
} from "../../../domain/use-cases/actions";
import {
  Category,
  categoryNames,
  Decision,
  Stats,
} from "../../../domain/models/entities";
export type Row = Decision;
export const dateOf = (row: Row) => row.fechaDecision;
export const titleOf = (row: Row) => row.contexto;
export const colors: Record<Category, string> = {
  SOPORTE: "#6957ed",
  FACTURACION: "#37bfa8",
  INFORMATICA: "#599afa",
  VENTAS: "#ffb454",
};
export const groups: Category[] = [
  "SOPORTE",
  "FACTURACION",
  "INFORMATICA",
  "VENTAS",
];
export const labels = categoryNames;
export const priority = [
  "Sin nivel",
  "Muy baja",
  "Baja",
  "Media",
  "Alta",
  "Crítica",
];
@Injectable({ providedIn: "root" })
export class ListStore {
  private list = inject(GetDecisions);
  readonly query = new Task<Row[]>();
  readonly rows = computed(() =>
    [...(this.query.data() ?? [])].sort((a, b) => +dateOf(b) - +dateOf(a)),
  );
  readonly limit = signal(50);
  private totals = inject(GetDecisionStats);
  readonly stats = new Task<Stats>();
  refresh() {
    return Promise.all([
      this.query.run(() => this.list.execute(this.limit())),
      this.stats.run(() => this.totals.execute()),
    ]);
  }
  readonly text = signal("");
  readonly category = signal("");
  readonly status = signal("");
  readonly urgency = signal("");
  readonly sort = signal("recent");
  readonly page = signal(1);
  readonly filtered = computed(() => {
    const q = this.text().trim().toLowerCase();
    const rows = this.rows().filter(
      (r) =>
        (!this.category() || this.category() === r.categoria) &&
        (!this.urgency() || Number(this.urgency()) === r.urgencia) &&
        `${r.codigo} ${r.id} ${r.ticketId} ${r.contexto}`
          .toLowerCase()
          .includes(q),
    );
    switch (this.sort()) {
      case "priority":
        return rows.sort((a, b) => (b.urgencia ?? 0) - (a.urgencia ?? 0));
      case "code":
        return rows.sort((a, b) =>
          a.codigo.localeCompare(b.codigo, "es", { numeric: true }),
        );
      case "oldest":
        return rows.reverse();
      default:
        return rows;
    }
  });
  readonly pages = computed(() =>
    Math.max(1, Math.ceil(this.filtered().length / 10)),
  );
  readonly visible = computed(() =>
    this.filtered().slice((this.page() - 1) * 10, this.page() * 10),
  );
  reset() {
    this.text.set("");
    this.category.set("");
    this.status.set("");
    this.urgency.set("");
    this.sort.set("recent");
    this.page.set(1);
  }
}
