import { Injectable } from "@angular/core";
import {
  DomainError,
  Category,
  levels,
  Decision,
  Feedback,
  Analysis,
} from "../../domain/models/entities";
import type {
  DecisionReader,
  DecisionAnalysis,
  DecisionDeletion,
  DecisionFeedback,
  DecisionStats,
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
      return {
        id: `00000000-0000-4000-8000-${String(id).padStart(12, "0")}`,
        ticketId: id,
        codigo,
        contexto: titulo,
        categoria,
        urgencia,
        probabilidad,
        fechaDecision: date,
        eventType: "TICKET_CLASIFICADO",
        version: 1,
      };
    }),
  );
}
@Injectable({ providedIn: "root" })
export class Demo
  implements
    DecisionReader,
    DecisionDeletion,
    DecisionAnalysis,
    DecisionStats,
    DecisionFeedback
{
  private rows: Decision[] = seed();
  private receipts = new Map<string, Feedback>();
  async list(limit: number) {
    return this.rows.slice(0, limit);
  }
  async get(id: string) {
    const row = this.rows.find((x) => x.id === id);
    if (!row) throw new DomainError("Decisión no encontrada.", 404);
    return row;
  }
  async analyze({ ticketId, texto }: Analysis) {
    const row: Decision = {
      id: crypto.randomUUID(),
      ticketId,
      codigo: `MANUAL-${ticketId}`,
      contexto: texto,
      categoria: /factura|pago/i.test(texto)
        ? "FACTURACION"
        : /venta|precio/i.test(texto)
          ? "VENTAS"
          : /red|vpn/i.test(texto)
            ? "INFORMATICA"
            : "SOPORTE",
      urgencia: 3,
      probabilidad: 0.86,
      fechaDecision: new Date(),
      eventType: "TICKET_CLASIFICADO",
      version: 1,
    };
    this.rows.unshift(row);
    return row;
  }
  async remove(id: string) {
    await this.get(id);
    this.rows = this.rows.filter((x) => x.id !== id);
  }
  async stats() {
    const porCategoria = {
      SOPORTE: 0,
      VENTAS: 0,
      FACTURACION: 0,
      INFORMATICA: 0,
    };
    for (const row of this.rows) porCategoria[row.categoria]++;
    return { total: this.rows.length, porCategoria };
  }
  async feedback(eventId: string, input: Feedback) {
    await this.get(eventId);
    this.receipts.set(eventId, input);
    return {
      id: crypto.randomUUID(),
      eventId,
      empleadoId: input.empleadoId,
      esCorrecta: input.esCorrecta,
      fechaFeedback: new Date(),
    };
  }
}
