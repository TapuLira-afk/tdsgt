import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { firstValueFrom as read } from "rxjs";
import type {
  TicketReader,
  TicketWriter,
  TicketHistory,
} from "../../../domain/ports/contracts";
import type { TicketInput } from "../../../domain/models/entities";
import { api } from "../../../../shared/config/settings";
import { mapTicket, ticketBody, TicketDto } from "../mappers/ticket";
import { mapChange, ChangeDto } from "../mappers/history";
const url = api + "/api/tickets";
@Injectable({ providedIn: "root" })
export class TicketsHttp implements TicketReader, TicketWriter {
  private http = inject(HttpClient);
  async list() {
    return (await read(this.http.get<TicketDto[]>(url))).map(mapTicket);
  }
  async get(id: number) {
    return mapTicket(await read(this.http.get<TicketDto>(`${url}/${id}`)));
  }
  async create(input: TicketInput) {
    return mapTicket(
      await read(this.http.post<TicketDto>(url, ticketBody(input))),
    );
  }
  async update(id: number, input: TicketInput) {
    return mapTicket(
      await read(this.http.put<TicketDto>(`${url}/${id}`, ticketBody(input))),
    );
  }
  async remove(id: number, usuario: string) {
    await read(this.http.delete<void>(`${url}/${id}`, { params: { usuario } }));
  }
}
@Injectable({ providedIn: "root" })
export class HistoryHttp implements TicketHistory {
  private http = inject(HttpClient);
  async history(id: number) {
    return (
      await read(this.http.get<ChangeDto[]>(`${url}/${id}/historial`))
    ).map(mapChange);
  }
  async latest(id: number) {
    const dto = await read(
      this.http.get<ChangeDto | null>(`${url}/${id}/historial/ultimo`),
    );
    return dto ? mapChange(dto) : null;
  }
}
