import { inject, Injectable } from "@angular/core";
import { Task } from "../../../../shared/state/task";
import {
  Decision,
  Feedback,
  Receipt,
  Analysis,
} from "../../../domain/models/entities";
import {
  GetDecisionById,
  DeleteDecision,
  AnalyzeTicket,
  SubmitDecisionFeedback,
} from "../../../domain/use-cases/actions";
@Injectable()
export class DetailStore {
  private get = inject(GetDecisionById);
  private remove = inject(DeleteDecision);
  readonly item = new Task<Decision>();
  readonly deletion = new Task<void>();
  load(id: string) {
    return this.item.run(() => this.get.execute(id));
  }
  delete(id: string) {
    return this.deletion.run(() => this.remove.execute(id));
  }
}
@Injectable()
export class AnalysisStore {
  private analysis = inject(AnalyzeTicket);
  readonly result = new Task<Decision>();
  analyze(input: Analysis) {
    return this.result.run(() => this.analysis.execute(input));
  }
}
@Injectable()
export class FeedbackStore {
  private submit = inject(SubmitDecisionFeedback);
  readonly receipt = new Task<Receipt>();
  send(id: string, input: Feedback) {
    return this.receipt.run(() => this.submit.execute(id, input));
  }
}
