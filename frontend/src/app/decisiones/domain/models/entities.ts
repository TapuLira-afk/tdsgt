import type { Category, Level } from "../../../shared/domain/categories";
export {
  categories,
  levels,
  categoryNames,
} from "../../../shared/domain/categories";
export type { Category, Level };
export interface Decision {
  id: string;
  ticketId: number;
  eventType: string;
  codigo: string;
  categoria: Category;
  urgencia: Level;
  probabilidad: number;
  fechaDecision: Date;
  contexto: string;
  version: number;
}
export interface Analysis {
  ticketId: number;
  texto: string;
}
export interface Stats {
  total: number;
  porCategoria: Record<Category, number>;
}
export const reasons = [
  "NO_ES_MI_DEPARTAMENTO",
  "FALTA_INFORMACION",
  "DUPLICADO",
  "MAL_CLASIFICADO_POR_TEXTO",
  "URGENCIA_INCORRECTA",
  "OTRO",
] as const;
export type Reason = (typeof reasons)[number];
export type Feedback = { empleadoId: string } & (
  | { esCorrecta: true }
  | {
      esCorrecta: false;
      categoriaCorrecta: Category;
      urgenciaCorrecta: Level | null;
      motivoCodigo: Reason;
      motivo: string | null;
    }
);
export interface Receipt {
  id: string;
  eventId: string;
  esCorrecta: boolean;
  empleadoId: string;
  fechaFeedback: Date;
}
export { DomainError } from "../../../shared/domain/errors";
