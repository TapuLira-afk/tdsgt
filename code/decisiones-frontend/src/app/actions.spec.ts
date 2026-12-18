import { it, expect } from "vitest";
import * as actions from "./domain/use-cases/actions";
import { Demo } from "./infrastructure/demo/repository";
it("analiza, revisa y elimina con un puerto en memoria", async () => {
  const repo = new Demo();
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
