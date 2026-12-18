export const categories = [
  "SOPORTE",
  "VENTAS",
  "FACTURACION",
  "INFORMATICA",
] as const;
export type Category = (typeof categories)[number];
export type Level = 1 | 2 | 3 | 4 | 5;
export const levels: Level[] = [1, 2, 3, 4, 5];
export const categoryNames: Record<Category, string> = {
  SOPORTE: "Soporte",
  VENTAS: "Ventas",
  FACTURACION: "Facturación",
  INFORMATICA: "Informática",
};
export class DomainError extends Error {
  constructor(
    message: string,
    readonly status = 0,
  ) {
    super(message);
  }
}
export const statuses = [
  "PENDIENTE",
  "PROCESADO",
  "ERROR",
  "ELIMINADO",
] as const;
export type Status = (typeof statuses)[number];
export interface TicketInput {
  titulo: string;
  descripcion: string;
  urgencia: Level | null;
}
export interface Ticket extends TicketInput {
  id: number;
  codigo: string;
  categoria: Category | null;
  probabilidad: number | null;
  estado: Status;
  decisionId: string | null;
  fechaCreacion: Date;
  fechaActualizacion: Date;
  fechaProcesado: Date | null;
  version: number;
}
export interface Change {
  id: number;
  estadoAnterior: Status | null;
  estadoNuevo: Status;
  categoriaAnterior: Category | null;
  categoriaNueva: Category | null;
  urgenciaAnterior: Level | null;
  urgenciaNueva: Level | null;
  origen: "SISTEMA" | "MANUAL";
  fechaCambio: Date;
}
