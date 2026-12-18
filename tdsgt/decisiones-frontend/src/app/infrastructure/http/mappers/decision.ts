import {
  Decision,
  Level,
  DomainError,
  levels,
} from "../../../domain/models/entities";
export interface DecisionDto extends Omit<
  Decision,
  "urgencia" | "fechaDecision"
> {
  urgencia: `NIVEL_${Level}`;
  fechaDecision: string;
}
export function mapDecision(dto: DecisionDto): Decision {
  const urgencia = levels.find((n) => dto.urgencia === `NIVEL_${n}`);
  if (!urgencia) throw new DomainError("Urgencia no reconocida.");
  return { ...dto, urgencia, fechaDecision: new Date(dto.fechaDecision) };
}
