import type { Ticket, Change, TicketInput } from "../models/entities";
import type {
  TicketReader,
  TicketWriter,
  TicketHistory,
} from "../ports/contracts";
export class GetTickets {
  constructor(private readonly port: TicketReader) {}
  execute(): Promise<Ticket[]> {
    return this.port.list();
  }
}
export class GetTicketById {
  constructor(private readonly port: TicketReader) {}
  execute(id: number): Promise<Ticket> {
    return this.port.get(id);
  }
}
export class CreateTicket {
  constructor(private readonly port: TicketWriter) {}
  execute(input: TicketInput): Promise<Ticket> {
    return this.port.create(input);
  }
}
export class UpdateTicket {
  constructor(private readonly port: TicketWriter) {}
  execute(id: number, input: TicketInput): Promise<Ticket> {
    return this.port.update(id, input);
  }
}
export class DeleteTicket {
  constructor(private readonly port: TicketWriter) {}
  execute(id: number, usuario: string): Promise<void> {
    return this.port.remove(id, usuario);
  }
}
export class GetTicketHistory {
  constructor(private readonly port: TicketHistory) {}
  execute(id: number): Promise<Change[]> {
    return this.port.history(id);
  }
}
export class GetLastTicketChange {
  constructor(private readonly port: TicketHistory) {}
  execute(id: number): Promise<Change | null> {
    return this.port.latest(id);
  }
}
