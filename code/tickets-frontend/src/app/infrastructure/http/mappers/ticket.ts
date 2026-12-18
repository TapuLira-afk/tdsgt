import type { Ticket, TicketInput } from "../../../domain/models/entities";
export interface TicketDto extends Omit<
  Ticket,
  "fechaCreacion" | "fechaActualizacion" | "fechaProcesado"
> {
  fechaCreacion: string;
  fechaActualizacion: string;
  fechaProcesado: string | null;
}
export const mapTicket = (dto: TicketDto): Ticket => ({
  ...dto,
  fechaCreacion: new Date(dto.fechaCreacion),
  fechaActualizacion: new Date(dto.fechaActualizacion),
  fechaProcesado: dto.fechaProcesado ? new Date(dto.fechaProcesado) : null,
});
export const ticketBody = ({ titulo, descripcion, urgencia }: TicketInput) => ({
  titulo,
  descripcion,
  urgencia,
});
