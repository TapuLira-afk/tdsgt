import { InjectionToken, inject, Provider } from "@angular/core";
import { Demo } from "../demo/repository";
import { mode } from "./settings";
import { TicketsHttp, HistoryHttp } from "../http/repositories/rest";
import type {
  TicketReader,
  TicketWriter,
  TicketHistory,
} from "../../domain/ports/contracts";
import {
  GetTickets,
  GetTicketById,
  CreateTicket,
  UpdateTicket,
  DeleteTicket,
  GetTicketHistory,
  GetLastTicketChange,
} from "../../domain/use-cases/actions";
export const TicketReaderToken = new InjectionToken<TicketReader>(
  "TicketReader",
);
export const TicketWriterToken = new InjectionToken<TicketWriter>(
  "TicketWriter",
);
export const TicketHistoryToken = new InjectionToken<TicketHistory>(
  "TicketHistory",
);
export const providers: Provider[] = [
  {
    provide: TicketReaderToken,
    useFactory: () => (mode === "demo" ? inject(Demo) : inject(TicketsHttp)),
  },
  {
    provide: TicketWriterToken,
    useFactory: () => (mode === "demo" ? inject(Demo) : inject(TicketsHttp)),
  },
  {
    provide: TicketHistoryToken,
    useFactory: () => (mode === "demo" ? inject(Demo) : inject(HistoryHttp)),
  },
  {
    provide: GetTickets,
    useFactory: () => new GetTickets(inject(TicketReaderToken)),
  },
  {
    provide: GetTicketById,
    useFactory: () => new GetTicketById(inject(TicketReaderToken)),
  },
  {
    provide: CreateTicket,
    useFactory: () => new CreateTicket(inject(TicketWriterToken)),
  },
  {
    provide: UpdateTicket,
    useFactory: () => new UpdateTicket(inject(TicketWriterToken)),
  },
  {
    provide: DeleteTicket,
    useFactory: () => new DeleteTicket(inject(TicketWriterToken)),
  },
  {
    provide: GetTicketHistory,
    useFactory: () => new GetTicketHistory(inject(TicketHistoryToken)),
  },
  {
    provide: GetLastTicketChange,
    useFactory: () => new GetLastTicketChange(inject(TicketHistoryToken)),
  },
];
