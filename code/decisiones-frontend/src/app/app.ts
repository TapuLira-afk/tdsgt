import {
  Component,
  inject,
  signal,
  HostListener,
  ElementRef,
  viewChild,
} from "@angular/core";
import {
  Router,
  RouterOutlet,
  RouterLink,
  RouterLinkActive,
} from "@angular/router";
import { Icon } from "./infrastructure/ui/components/icon";
import {
  ListStore,
  groups,
  labels,
  colors,
} from "./infrastructure/ui/state/list.store";
import { pending } from "./infrastructure/http/interceptors/http";
import { mode, modes, modeKey } from "./infrastructure/config/settings";
@Component({
  selector: "app-root",
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icon],
  templateUrl: "./app.html",
})
export class App {
  readonly groups = groups;
  readonly labels = labels;
  readonly colors = colors;
  readonly store = inject(ListStore);
  readonly router = inject(Router);
  readonly pending = pending;
  readonly mode = mode;
  readonly options = Object.entries(modes);
  readonly dark = signal(false);
  readonly open = signal(false);
  readonly compact = signal(false);
  readonly search = viewChild.required<ElementRef<HTMLInputElement>>("search");
  switchMode(next: string) {
    sessionStorage.setItem(modeKey, next);
    location.assign(document.baseURI);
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
    this.store.reset();
    this.search().nativeElement.value = "";
    void this.router.navigate(["/lista"], {
      queryParams: { q: value.trim() || null },
    });
  }
  focusMain() {
    this.open.set(false);
    document.querySelector("main")?.focus();
  }
}
