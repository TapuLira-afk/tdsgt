import { computed, inject, Injectable, signal } from "@angular/core";
import { ListStore, Row, dateOf, groups, colors, labels } from "./list.store";
import type { IconName } from "../components/icon";
export function curve(values: number[], max = Math.max(...values, 1)) {
  const dx = 600 / Math.max(values.length - 1, 1);
  const y = values.map((v) => 160 - (160 * v) / max);
  return y.reduce(
    (path, v, i) =>
      i
        ? `${path} C${(i - 0.55) * dx},${y[i - 1]} ${(i - 0.45) * dx},${v} ${i * dx},${v}`
        : `M0,${v}`,
    "",
  );
}
@Injectable()
export class Metrics {
  readonly store = inject(ListStore);
  readonly range = signal(14);
  readonly distribution = computed(() => {
    let start = 0;
    const items = groups.map((key) => ({
      key,
      label: labels[key],
      color: colors[key],
      count: this.store.stats.data()?.porCategoria[key] ?? 0,
    }));
    const total = items.reduce((sum, item) => sum + item.count, 0);
    const stops = items
      .filter((x) => x.count)
      .map((item) => {
        const prev = start;
        start += (item.count / total) * 100;
        return `${item.color} ${prev}% ${start - 0.4}%, var(--panel) ${start - 0.4}% ${start}%`;
      });
    return {
      items,
      total,
      fill: total ? `conic-gradient(${stops.join(",")})` : "var(--border)",
    };
  });
  readonly days = computed(() => {
    const now = new Date();
    const buckets = Array.from({ length: this.range() }, (_, i) => {
      const day = new Date(now);
      day.setDate(day.getDate() + i - this.range() + 1);
      return { date: day, rows: [] as Row[] };
    });
    const map = new Map(buckets.map((b) => [b.date.toDateString(), b.rows]));
    for (const r of this.store.rows())
      map.get(dateOf(r).toDateString())?.push(r);
    return buckets;
  });
  readonly cards = computed(() => {
    const rows = this.store.rows();
    function card(
      label: string,
      icon: IconName,
      color: string,
      measure: (list: Row[]) => number,
      days: { rows: Row[] }[],
      suffix = "",
      total = measure(rows),
    ) {
      const series = days.map((d) => measure(d.rows));
      return {
        label,
        icon,
        color,
        value: total + suffix,
        line: curve(series),
        series,
      };
    }
    const days = this.days();
    return [
      card(
        "Total de decisiones",
        "BrainCircuit",
        "var(--accent)",
        (xs) => xs.length,
        days,
        "",
        this.store.stats.data()?.total ?? 0,
      ),
      card(
        "Alta confianza",
        "CircleCheck",
        "#11ad80",
        (xs) => xs.filter((x) => x.probabilidad >= 0.9).length,
        days,
      ),
      card(
        "Confianza media",
        "ChartColumn",
        "#f59b19",
        (xs) =>
          Math.round(
            (100 * xs.reduce((n, x) => n + x.probabilidad, 0)) /
              (xs.length || 1),
          ),
        days,
        "%",
      ),
      card(
        "Urgentes",
        "CircleAlert",
        "#ee5a68",
        (xs) => xs.filter((x) => x.urgencia >= 4).length,
        days,
      ),
    ];
  });
  readonly plot = computed(() => {
    const [first, second] = this.cards();
    const max = Math.max(4, Math.ceil(Math.max(...first.series) / 4 / 5) * 20);
    return {
      max,
      ticks: [max, max * 0.75, max * 0.5, max * 0.25, 0],
      line: curve(first.series, max),
      secondary: curve(second.series, max),
    };
  });
  readonly tickDays = computed(() =>
    this.days().filter((_, i) => i % Math.ceil(this.range() / 7) === 0),
  );
}
