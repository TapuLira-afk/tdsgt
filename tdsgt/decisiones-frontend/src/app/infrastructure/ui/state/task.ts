import { signal } from "@angular/core";
import { DomainError } from "../../../domain/models/entities";
// Cada consulta publica únicamente el último resultado solicitado.
export class Task<T> {
  private sequence = 0;
  readonly error = signal("");
  readonly busy = signal(false);
  readonly data = signal<T | null>(null);
  async run(action: () => Promise<T>) {
    const request = ++this.sequence;
    this.busy.set(true);
    this.error.set("");
    this.data.set(null);
    try {
      const value = await action();
      if (request === this.sequence) {
        this.data.set(value);
        return value;
      }
    } catch (e) {
      if (request === this.sequence)
        this.error.set(
          e instanceof DomainError
            ? e.message
            : "No se pudo completar la operación.",
        );
    } finally {
      if (request === this.sequence) this.busy.set(false);
    }
    return null;
  }
}
