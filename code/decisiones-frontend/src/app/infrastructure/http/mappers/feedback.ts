import type { Feedback, Receipt } from "../../../domain/models/entities";
export interface ReceiptDto extends Omit<Receipt, "fechaFeedback"> {
  fechaFeedback: string;
}
export const mapReceipt = (dto: ReceiptDto): Receipt => ({
  id: dto.id,
  eventId: dto.eventId,
  esCorrecta: dto.esCorrecta,
  empleadoId: dto.empleadoId,
  fechaFeedback: new Date(dto.fechaFeedback),
});
export const feedbackBody = (input: Feedback) =>
  input.esCorrecta
    ? { esCorrecta: true, empleadoId: input.empleadoId }
    : {
        ...input,
        urgenciaCorrecta: input.urgenciaCorrecta
          ? `NIVEL_${input.urgenciaCorrecta}`
          : null,
      };
