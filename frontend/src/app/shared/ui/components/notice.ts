import { Component, input } from "@angular/core";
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

