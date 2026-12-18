import { inject, Injectable } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { firstValueFrom } from "rxjs";
import type {
  DecisionReader,
  DecisionAnalysis,
} from "../../../domain/ports/contracts";
import { Analysis, DomainError } from "../../../domain/models/entities";
import { mapDecision, DecisionDto } from "../mappers/decision";
import { api } from "../../config/settings";
const fields =
  "{id ticketId codigo eventType categoria urgencia probabilidad fechaDecision contexto version}";
@Injectable({ providedIn: "root" })
export class GraphQL implements DecisionReader, DecisionAnalysis {
  private http = inject(HttpClient);
  private async request<T>(query: string, variables: object) {
    const response = await firstValueFrom(
      this.http.post<{ data: T | null; errors?: { message: string }[] }>(
        api + "/graphql",
        { query, variables },
      ),
    );
    if (response.errors?.length || !response.data)
      throw new DomainError(
        response.errors?.[0]?.message || "Respuesta GraphQL sin datos.",
      );
    return response.data;
  }
  async get(eventId: string) {
    const { decision } = await this.request<{ decision: DecisionDto | null }>(
      `query($eventId: ID!){decision(eventId:$eventId)${fields}}`,
      { eventId },
    );
    if (!decision) throw new DomainError("Decisión no encontrada.", 404);
    return mapDecision(decision);
  }
  async list(limit: number) {
    return (
      await this.request<{ decisiones: DecisionDto[] }>(
        `query($limit:Int){decisiones(limit:$limit)${fields}}`,
        { limit },
      )
    ).decisiones.map(mapDecision);
  }
  async analyze(input: Analysis) {
    return mapDecision(
      (
        await this.request<{ analizar: DecisionDto }>(
          `mutation($ticketId:Long!,$texto:String!){analizar(ticketId:$ticketId,texto:$texto)${fields}}`,
          input,
        )
      ).analizar,
    );
  }
}
