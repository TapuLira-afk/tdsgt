import type { Change } from "../../../domain/models/entities";
export interface ChangeDto extends Omit<Change, "fechaCambio"> {
  fechaCambio: string;
}
export const mapChange = (dto: ChangeDto): Change => ({
  ...dto,
  fechaCambio: new Date(dto.fechaCambio),
});
