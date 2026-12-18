import { it, expect } from "vitest";
import * as actions from "./domain/use-cases/actions";
import type {
  Decision,
  Analysis,
  Feedback,
  Receipt,
  Stats,
} from "./domain/models/entities";
import { DomainError } from "./domain/models/entities";
import type {
  DecisionReader,
  DecisionAnalysis,
  DecisionDeletion,
  DecisionStats,
  DecisionFeedback,
} from "./domain/ports/contracts";

/** Puerto en memoria mínimo para probar el flujo de casos de uso. */
class InMemoryDecisions
  implements
    DecisionReader,
    DecisionAnalysis,
    DecisionDeletion,
    DecisionStats,
    DecisionFeedback
{
  private rows: Decision[] = [];
  private receipts = new Map<string, Feedback>();
  async list(limit: number) {
    return this.rows.slice(0, limit);
  }
  async get(id: string) {
    const row = this.rows.find((x) => x.id === id);
    if (!row) throw new DomainError("Decisión no encontrada.", 404);
    return row;
  }
  async analyze(input: Analysis) {
    const row: Decision = {
      id: crypto.randomUUID(),
      ticketId: input.ticketId,
      codigo: `MANUAL-${input.ticketId}`,
      contexto: input.texto,
      categoria: /factura|pago/i.test(input.texto) ? "FACTURACION" : "SOPORTE",
      urgencia: 3,
      probabilidad: 0.86,
      fechaDecision: new Date(),
      eventType: "TICKET_CLASIFICADO",
      version: 1,
    };
    this.rows.unshift(row);
    return row;
  }
  async remove(id: string) {
    await this.get(id);
    this.rows = this.rows.filter((x) => x.id !== id);
  }
  async stats(): Promise<Stats> {
    const porCategoria: Stats["porCategoria"] = {
      SOPORTE: 0,
      VENTAS: 0,
      FACTURACION: 0,
      INFORMATICA: 0,
    };
    for (const row of this.rows) porCategoria[row.categoria]++;
    return { total: this.rows.length, porCategoria };
  }
  async feedback(eventId: string, input: Feedback): Promise<Receipt> {
    await this.get(eventId);
    this.receipts.set(eventId, input);
    return {
      id: crypto.randomUUID(),
      eventId,
      empleadoId: input.empleadoId,
      esCorrecta: input.esCorrecta,
      fechaFeedback: new Date(),
    };
  }
}

it("analiza, revisa y elimina con un puerto en memoria", async () => {
  const repo = new InMemoryDecisions();
  const row = await new actions.AnalyzeTicket(repo).execute({
    ticketId: 5,
    texto: "Factura",
  });
  const stats = await new actions.GetDecisionStats(repo).execute();
  expect(await new actions.GetDecisions(repo).execute(1)).toEqual([row]);
  expect(await new actions.GetDecisionById(repo).execute(row.id)).toEqual(row);
  expect(
    (
      await new actions.SubmitDecisionFeedback(repo).execute(row.id, {
        esCorrecta: true,
        empleadoId: "a",
      })
    ).eventId,
  ).toBe(row.id);
  await new actions.DeleteDecision(repo).execute(row.id);
  expect((await repo.stats()).total).toBe(stats.total - 1);
});
