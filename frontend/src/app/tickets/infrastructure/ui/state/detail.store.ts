import { inject, Injectable } from "@angular/core";
import { Task } from "../../../../shared/state/task";
import { Ticket, TicketInput, Change } from "../../../domain/models/entities";
import {
  GetTicketById,
  GetTicketHistory,
  GetLastTicketChange,
  CreateTicket,
  UpdateTicket,
  DeleteTicket,
} from "../../../domain/use-cases/actions";
@Injectable()
export class DetailStore {
  private get = inject(GetTicketById);
  private remove = inject(DeleteTicket);
  readonly item = new Task<Ticket>();
  readonly deletion = new Task<void>();
  load(id: number) {
    return this.item.run(() => this.get.execute(id));
  }
  delete(id: number, user: string) {
    return this.deletion.run(() =>
      this.remove.execute(id, user.trim() || "sistema"),
    );
  }
}
@Injectable()
export class EditStore {
  private create = inject(CreateTicket);
  private update = inject(UpdateTicket);
  readonly saving = new Task<Ticket>();
  save(id: number, input: TicketInput) {
    return this.saving.run(() =>
      id ? this.update.execute(id, input) : this.create.execute(input),
    );
  }
}
@Injectable()
export class HistoryStore {
  private history = inject(GetTicketHistory);
  private latest = inject(GetLastTicketChange);
  readonly changes = new Task<Change[]>();
  readonly last = new Task<Change | null>();
  load(id: number) {
    return this.changes.run(() => this.history.execute(id));
  }
  recent(id: number) {
    return this.last.run(() => this.latest.execute(id));
  }
}
