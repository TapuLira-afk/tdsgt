import { Component, input, output } from "@angular/core";
import { RouterLink } from "@angular/router";
import { Icon } from "./icon";
import type { IconName } from "./icon";
@Component({
  selector: "page-heading",
  imports: [Icon, RouterLink],
  template: `<div class="heading">
    <div>
      <h1>{{ title() }}</h1>
      <p>{{ subtitle() }}</p>
    </div>
    <div class="actions">
      <button
        class="square outline"
        aria-label="Actualizar"
        title="Actualizar"
        (click)="refresh.emit()"
        [disabled]="busy()"
      >
        <app-icon name="RefreshCw" [size]="16" /></button
      >@if (actionRoute(); as route) {
        <a class="primary" [routerLink]="route"
          >@if (actionIcon(); as icon) {
            <app-icon [name]="icon" />
          }{{ actionLabel() }}</a
        >
      }
    </div>
  </div>`,
})
export class Heading {
  title = input.required<string>();
  subtitle = input("");
  busy = input(false);
  refresh = output<void>();
  actionRoute = input<string>();
  actionLabel = input("");
  actionIcon = input<IconName>();
}
