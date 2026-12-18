import type { Ticket, Change, TicketInput } from "../models/entities";
export interface TicketReader {
  list(): Promise<Ticket[]>;
  get(id: number): Promise<Ticket>;
}
export interface TicketWriter {
  create(input: TicketInput): Promise<Ticket>;
  update(id: number, input: TicketInput): Promise<Ticket>;
  remove(id: number, usuario: string): Promise<void>;
}
export interface TicketHistory {
  history(id: number): Promise<Change[]>;
  latest(id: number): Promise<Change | null>;
}
