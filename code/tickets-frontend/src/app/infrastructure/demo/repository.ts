import { Injectable } from "@angular/core";
import {
  DomainError,
  Category,
  levels,
  Ticket,
  TicketInput,
  Change,
} from "../../domain/models/entities";
import type {
  TicketReader,
  TicketWriter,
  TicketHistory,
} from "../../domain/ports/contracts";
const samples: [string, Category][] = [
  ["Error al iniciar sesión en el portal", "SOPORTE"],
  ["Solicitud de factura electrónica", "FACTURACION"],
  ["Acceso a la red VPN corporativa", "INFORMATICA"],
  ["Consulta sobre planes empresariales", "VENTAS"],
  ["Restablecer contraseña de usuario", "SOPORTE"],
  ["Pago duplicado en la suscripción", "FACTURACION"],
  ["Fallo de sincronización de correo", "INFORMATICA"],
  ["Cambio de dirección de envío", "SOPORTE"],
  ["Ampliación de licencias del equipo", "VENTAS"],
  ["No se muestran las notificaciones", "SOPORTE"],
  ["Configuración de cuenta de empresa", "SOPORTE"],
  ["Revisión del último cobro", "FACTURACION"],
];
function seed() {
  let index = 0;
  const now = Date.now();
  return [
    32, 47, 38, 53, 45, 28, 34, 57, 42, 30, 46, 35, 21, 28, 39, 30, 19, 26, 38,
    23, 31, 22, 43, 27, 21, 15, 19, 33, 27, 29,
  ].flatMap((count, day) =>
    Array.from({ length: count }, (_, offset) => {
      const i = index++;
      const [titulo, categoria] = samples[i % samples.length];
      const date = new Date(now);
      date.setDate(date.getDate() - day);
      if (day) date.setHours(23 - Math.floor((offset / count) * 23), 0);
      else date.setTime(now - (5 + offset * 17) * 60000);
      const id = 1284 - i;
      const codigo = `TCK-${id}`;
      const urgencia = levels[[3, 2, 4, 1, 2, 0, 3][i % 7]];
      const probabilidad = (76 + ((i * 17 + 18) % 24)) / 100;
      const estado: Ticket["estado"] =
        i % 17 === 2 ? "ERROR" : i % 5 === 0 ? "PENDIENTE" : "PROCESADO";
      return {
        id,
        codigo,
        titulo,
        descripcion: `${titulo}. Necesito ayuda con esta incidencia en mi cuenta.`,
        categoria,
        urgencia,
        estado,
        probabilidad: estado === "PROCESADO" ? probabilidad : null,
        decisionId: null,
        fechaCreacion: date,
        fechaActualizacion: date,
        fechaProcesado: estado === "PROCESADO" ? date : null,
        version: 1,
      };
    }),
  );
}
@Injectable({ providedIn: "root" })
export class Demo implements TicketReader, TicketWriter, TicketHistory {
  private rows: Ticket[] = seed();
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
    const id = this.rows[0].id + 1;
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
  private async change(id: number, patch: Partial<Ticket>) {
    const prev = await this.get(id);
    await this.history(id);
    const row = {
      ...prev,
      ...patch,
      version: prev.version + 1,
      fechaActualizacion: new Date(),
    };
    this.rows[this.rows.indexOf(prev)] = row;
    this.record(row, prev);
    return row;
  }
  update(id: number, input: TicketInput) {
    return this.change(id, input);
  }
  async remove(id: number, _usuario: string) {
    await this.change(id, { estado: "ELIMINADO" });
  }
  async history(id: number) {
    if (!this.changes.has(id)) this.record(await this.get(id));
    return this.changes.get(id) ?? [];
  }
  async latest(id: number) {
    return (await this.history(id)).at(-1) ?? null;
  }
}
