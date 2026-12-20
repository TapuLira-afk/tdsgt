import { InjectionToken, inject, Provider } from "@angular/core";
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
import { ListStore } from "../ui/state/list.store";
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
    useFactory: () => inject(TicketsHttp),
  },
  {
    provide: TicketWriterToken,
    useFactory: () => inject(TicketsHttp),
  },
  {
    provide: TicketHistoryToken,
    useFactory: () => inject(HistoryHttp),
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
  ListStore,
];
