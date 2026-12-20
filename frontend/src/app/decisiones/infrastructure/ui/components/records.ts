import { Component, input } from "@angular/core";
import { DatePipe, PercentPipe } from "@angular/common";
import { RouterLink } from "@angular/router";
import { Row, dateOf, titleOf } from "../state/list.store";
import {
  labels,
  colors,
  priority,
} from "../../../../shared/domain/categories";
import { Icon } from "../../../../shared/ui/components/icon";
@Component({
  selector: "app-records",
  imports: [Icon, RouterLink, DatePipe, PercentPipe],
  template: ` @if (rows().length) {
      <div class="scroll">
        <table>
          <thead>
            <tr>
              <th>Código</th>
              <th>Contexto</th>
              <th>Categoría</th>
              <th>Urgencia</th>
              <th>Confianza</th>
              <th>Fecha</th>
              <th aria-label="Abrir"></th>
            </tr>
          </thead>
          <tbody>
            @for (row of rows(); track row.id) {
              @let path = history() ? ["/", row.id, "historial"] : ["/decisiones", row.id, "detalle"];
              <tr>
                <td>
                  <a class="code" [routerLink]="path">{{ row.codigo }}</a>
                </td>
                <td>
                  <a class="subject" [routerLink]="path" [title]="title(row)">{{
                    title(row)
                  }}</a>
                </td>
                <td>
                  @if (row.categoria; as cat) {
                    <i class="dot" [style.background]="colors[cat]"></i
                    >{{ labels[cat] }}
                  } @else {
                    Sin clasificar
                  }
                </td>
                <td>
                  <span [class]="'level u' + row.urgencia"
                    ><i></i><i></i><i></i></span
                  >{{ priority[row.urgencia || 0] }}
                </td>
                <td>
                  <span class="badge PROCESADO">{{
                    row.probabilidad | percent
                  }}</span>
                </td>
                <td>{{ date(row) | date: "d MMM, HH:mm" }}</td>
                <td>
                  <a
                    [routerLink]="path"
                    [attr.aria-label]="'Abrir ' + row.codigo"
                    ><app-icon name="ChevronRight" [size]="16"
                  /></a>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    } @else {
      <div class="empty">
        <app-icon name="Inbox" [size]="30" />No hay registros para mostrar.
      </div>
    }`,
})
export class Records {
  rows = input.required<Row[]>();
  history = input(false);
  date = dateOf;
  title = titleOf;
  labels = labels;
  colors = colors;
  priority = priority;
}
