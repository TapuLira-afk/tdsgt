import { it, expect } from "vitest";
import * as actions from "./domain/use-cases/actions";
import { Demo } from "./infrastructure/demo/repository";
it("crea, lee, edita y elimina con un puerto en memoria", async () => {
  const repo = new Demo();
  const input = {
    titulo: "Prueba",
    descripcion: "Descripción",
    urgencia: null,
  };
  const row = await new actions.CreateTicket(repo).execute(input);
  expect((await new actions.GetTickets(repo).execute())[0]).toEqual(row);
  expect(await new actions.GetTicketById(repo).execute(row.id)).toEqual(row);
  await new actions.UpdateTicket(repo).execute(row.id, {
    ...input,
    urgencia: 4,
  });
  expect(
    (await new actions.GetTicketHistory(repo).execute(row.id)).at(-1)
      ?.urgenciaNueva,
  ).toBe(4);
  await new actions.DeleteTicket(repo).execute(row.id, "operador");
  expect(
    (await new actions.GetLastTicketChange(repo).execute(row.id))?.estadoNuevo,
  ).toBe("ELIMINADO");
});
