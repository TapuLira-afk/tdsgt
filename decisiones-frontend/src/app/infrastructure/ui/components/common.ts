import { Component, input, output } from "@angular/core";
import { RouterLink } from "@angular/router";
import { Icon } from "./icon";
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
      ><a class="primary" routerLink="/analizar"
        ><app-icon name="Sparkles" />Analizar texto</a
      >
    </div>
  </div>`,
})
export class Heading {
  title = input.required<string>();
  subtitle = input("");
  busy = input(false);
  refresh = output<void>();
}
@Component({
  selector: "app-notice",
  template: `@if (error()) {
      <p class="error" role="alert">{{ error() }}</p>
    } @else if (busy()) {
      <p class="busy" role="status">Cargando…</p>
    }`,
})
export class Notice {
  error = input("");
  busy = input(false);
}
@Component({
  template: `<h1>Acceso restringido</h1>
    <p>Necesitas una sesión válida para continuar.</p>`,
})
export class Denied {}
