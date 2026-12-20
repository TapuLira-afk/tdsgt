import type { Category, Level } from "../../../shared/domain/categories";
export {
  categories,
  levels,
  categoryNames,
} from "../../../shared/domain/categories";
export type { Category, Level };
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
export { DomainError } from "../../../shared/domain/errors";
