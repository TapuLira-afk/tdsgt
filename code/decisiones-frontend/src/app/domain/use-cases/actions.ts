import type {
  Decision,
  Analysis,
  Stats,
  Feedback,
  Receipt,
} from "../models/entities";
import type {
  DecisionReader,
  DecisionAnalysis,
  DecisionDeletion,
  DecisionStats,
  DecisionFeedback,
} from "../ports/contracts";
export class GetDecisions {
  constructor(private readonly port: DecisionReader) {}
  execute(limit: number): Promise<Decision[]> {
    return this.port.list(limit);
  }
}
export class GetDecisionById {
  constructor(private readonly port: DecisionReader) {}
  execute(id: string): Promise<Decision> {
    return this.port.get(id);
  }
}
export class AnalyzeTicket {
  constructor(private readonly port: DecisionAnalysis) {}
  execute(input: Analysis): Promise<Decision> {
    return this.port.analyze(input);
  }
}
export class DeleteDecision {
  constructor(private readonly port: DecisionDeletion) {}
  execute(id: string): Promise<void> {
    return this.port.remove(id);
  }
}
export class GetDecisionStats {
  constructor(private readonly port: DecisionStats) {}
  execute(): Promise<Stats> {
    return this.port.stats();
  }
}
export class SubmitDecisionFeedback {
  constructor(private readonly port: DecisionFeedback) {}
  execute(id: string, input: Feedback): Promise<Receipt> {
    return this.port.feedback(id, input);
  }
}
