import { Component, inject, signal } from "@angular/core";
import { DatePipe, PercentPipe } from "@angular/common";
import { RouterLink } from "@angular/router";
import { Metrics } from "../state/metrics";
import { Heading, Notice } from "../components/common";
import { Icon } from "../components/icon";
import { Records } from "../components/records";
@Component({
  imports: [RouterLink, Heading, Notice, DatePipe, PercentPipe, Icon, Records],
  providers: [Metrics],
  templateUrl: "./dashboard.html",
})
export class Dashboard {
  readonly m = inject(Metrics);
  readonly store = this.m.store;
  readonly hover = signal<number | null>(null);
  constructor() {
    void this.store.refresh();
  }
}
