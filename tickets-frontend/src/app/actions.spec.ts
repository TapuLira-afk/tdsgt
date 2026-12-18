import { it, expect } from "vitest";
import * as actions from "./domain/use-cases/actions";
import type {
  Ticket,
  TicketInput,
  Change,
} from "./domain/models/entities";
import { DomainError } from "./domain/models/entities";
import type {
  TicketReader,
  TicketWriter,
  TicketHistory,
} from "./domain/ports/contracts";

/** Puerto en memoria mínimo para probar el flujo de casos de uso. */
class InMemoryTickets implements TicketReader, TicketWriter, TicketHistory {
  private rows: Ticket[] = [];
  private changes = new Map<number, Change[]>();
  async list() {
    return [...this.rows];
  }
  async get(id: number) {
    const row = this.rows.find((x) => x.id === id);
    if (!row) throw new DomainError("Ticket no encontrado.", 404);
    return row;
  }
  async create(input: TicketInput) {
    const id = (this.rows[0]?.id ?? 0) + 1;
    const now = new Date();
    const row: Ticket = {
      ...input,
      id,
      codigo: `TCK-${id}`,
      categoria: null,
      estado: "PENDIENTE",
      probabilidad: null,
      decisionId: null,
      fechaCreacion: now,
      fechaActualizacion: now,
      fechaProcesado: null,
      version: 0,
    };
    this.rows.unshift(row);
    this.record(row);
    return row;
  }
  async update(id: number, input: TicketInput) {
    const prev = await this.get(id);
    const row = {
      ...prev,
      ...input,
      version: prev.version + 1,
      fechaActualizacion: new Date(),
    };
    this.rows = this.rows.map((x) => (x.id === id ? row : x));
    this.record(row, prev);
    return row;
  }
  async remove(id: number) {
    const prev = await this.get(id);
    const row = {
      ...prev,
      estado: "ELIMINADO" as const,
      fechaActualizacion: new Date(),
    };
    this.rows = this.rows.map((x) => (x.id === id ? row : x));
    this.record(row, prev);
  }
  async history(id: number) {
    await this.get(id);
    return [...(this.changes.get(id) ?? [])];
  }
  async latest(id: number) {
    const list = await this.history(id);
    return list.at(-1) ?? null;
  }
  private record(row: Ticket, prev?: Ticket) {
    const changes = this.changes.get(row.id) ?? [];
    changes.push({
      id: changes.length + 1,
      estadoAnterior: prev?.estado ?? null,
      estadoNuevo: row.estado,
      categoriaAnterior: prev?.categoria ?? null,
      categoriaNueva: row.categoria,
      urgenciaAnterior: prev?.urgencia ?? null,
      urgenciaNueva: row.urgencia,
      origen: prev ? "MANUAL" : "SISTEMA",
      fechaCambio: row.fechaActualizacion,
    });
    this.changes.set(row.id, changes);
  }
}

it("crea, lee, edita y elimina con un puerto en memoria", async () => {
  const repo = new InMemoryTickets();
  const input = {
    titulo: "Prueba",
    descripcion: "Descripción",
    urgencia: null,
  };
  const row = await new actions.CreateTicket(repo).execute(input);
  expect((await new actions.GetTickets(repo).execute())[0]).toEqual(row);
  expect(await new actions.GetTicketById(repo).execute(row.id)).toEqual(row);
  await new actions.UpdateTicket(repo).execute(row.id, {
    ...input,
    urgencia: 4,
  });
  expect(
    (await new actions.GetTicketHistory(repo).execute(row.id)).at(-1)
      ?.urgenciaNueva,
  ).toBe(4);
  await new actions.DeleteTicket(repo).execute(row.id, "operador");
  expect(
    (await new actions.GetLastTicketChange(repo).execute(row.id))?.estadoNuevo,
  ).toBe("ELIMINADO");
});
