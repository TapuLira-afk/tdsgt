import { Injectable, inject } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { firstValueFrom as read } from "rxjs";
import type {
  DecisionAnalysis,
  DecisionDeletion,
  DecisionReader,
  DecisionFeedback,
  DecisionStats,
} from "../../../domain/ports/contracts";
import type {
  Analysis,
  Feedback,
  Stats,
} from "../../../domain/models/entities";
import { api } from "../../config/settings";
import { mapDecision, DecisionDto } from "../mappers/decision";
import { mapReceipt, ReceiptDto, feedbackBody } from "../mappers/feedback";
const url = api + "/api/decisions";
@Injectable({ providedIn: "root" })
export class DecisionsHttp
  implements DecisionReader, DecisionDeletion, DecisionAnalysis
{
  private http = inject(HttpClient);
  async list(limit: number) {
    return (
      await read(this.http.get<DecisionDto[]>(url, { params: { limit } }))
    ).map(mapDecision);
  }
  async get(id: string) {
    return mapDecision(
      await read(
        this.http.get<DecisionDto>(`${url}/${encodeURIComponent(id)}`),
      ),
    );
  }
  async analyze(input: Analysis) {
    return mapDecision(
      await read(this.http.post<DecisionDto>(url + "/analizar", input)),
    );
  }
  async remove(id: string) {
    await read(this.http.delete<void>(`${url}/${encodeURIComponent(id)}`));
  }
}
@Injectable({ providedIn: "root" })
export class StatsHttp implements DecisionStats {
  private http = inject(HttpClient);
  stats() {
    return read(this.http.get<Stats>(url + "/stats"));
  }
}
@Injectable({ providedIn: "root" })
export class FeedbackHttp implements DecisionFeedback {
  private http = inject(HttpClient);
  async feedback(id: string, input: Feedback) {
    return mapReceipt(
      await read(
        this.http.post<ReceiptDto>(
          `${url}/${encodeURIComponent(id)}/feedback`,
          feedbackBody(input),
        ),
      ),
    );
  }
}
