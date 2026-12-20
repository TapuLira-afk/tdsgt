import {
  Component,
  computed,
  inject,
  signal,
  HostListener,
  ElementRef,
  viewChild,
} from "@angular/core";
import { toSignal } from "@angular/core/rxjs-interop";
import {
  NavigationEnd,
  Router,
  RouterOutlet,
  RouterLink,
  RouterLinkActive,
} from "@angular/router";
import { filter, map } from "rxjs";
import { Icon } from "./shared/ui/components/icon";
import { groups, labels, colors } from "./shared/domain/categories";
import { pending } from "./shared/http/interceptors/http";
import { mode, modes, modeKey } from "./decisiones/infrastructure/config/settings";
@Component({
  selector: "app-root",
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icon],
  templateUrl: "./app.html",
})
export class App {
  readonly groups = groups;
  readonly labels = labels;
  readonly colors = colors;
  readonly router = inject(Router);
  // `router.url` no es un signal en Angular 22: un `computed` que solo lo lea
  // nunca se recalcula tras navegar (verificado con spec temporal, Task 6).
  // Cada navegación exitosa se puentea a una señal para que `section` siga la
  // URL real (commitTransition ocurre antes de NavigationEnd).
  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );
  readonly section = computed(() =>
    this.currentUrl().startsWith("/decisiones") ? "decisiones" : "tickets",
  );
  readonly pending = pending;
  readonly mode = mode;
  readonly options = Object.entries(modes);
  readonly dark = signal(false);
  readonly open = signal(false);
  readonly compact = signal(false);
  readonly search = viewChild.required<ElementRef<HTMLInputElement>>("search");
  switchMode(next: string) {
    sessionStorage.setItem(modeKey, next);
    location.assign("/decisiones");
  }
  toggle() {
    if (matchMedia("(max-width: 850px)").matches) this.open.update((v) => !v);
    else this.compact.update((v) => !v);
  }
  @HostListener("document:keydown", ["$event"]) shortcut(event: KeyboardEvent) {
    if (event.key === "Escape") this.open.set(false);
    if ((event.ctrlKey || event.metaKey) && event.key === "k") {
      event.preventDefault();
      this.search().nativeElement.focus();
    }
  }
  find(value: string) {
    this.search().nativeElement.value = "";
    void this.router.navigate(
      [this.section() === "decisiones" ? "/decisiones/lista" : "/lista"],
      { queryParams: { q: value.trim() || null } },
    );
  }
  focusMain() {
    this.open.set(false);
    document.querySelector("main")?.focus();
  }
}
