import { InjectionToken, inject, Provider } from "@angular/core";
import { Demo } from "../demo/repository";
import { mode } from "./settings";
import {
  DecisionsHttp,
  StatsHttp,
  FeedbackHttp,
} from "../http/repositories/rest";
import { GraphQL } from "../http/repositories/graphql";
import type {
  DecisionReader,
  DecisionAnalysis,
  DecisionDeletion,
  DecisionStats,
  DecisionFeedback,
} from "../../domain/ports/contracts";
import {
  GetDecisions,
  GetDecisionById,
  AnalyzeTicket,
  DeleteDecision,
  GetDecisionStats,
  SubmitDecisionFeedback,
} from "../../domain/use-cases/actions";
export const DecisionReaderToken = new InjectionToken<DecisionReader>(
  "DecisionReader",
);
export const DecisionAnalysisToken = new InjectionToken<DecisionAnalysis>(
  "DecisionAnalysis",
);
export const DecisionDeletionToken = new InjectionToken<DecisionDeletion>(
  "DecisionDeletion",
);
export const DecisionStatsToken = new InjectionToken<DecisionStats>(
  "DecisionStats",
);
export const DecisionFeedbackToken = new InjectionToken<DecisionFeedback>(
  "DecisionFeedback",
);
export const providers: Provider[] = [
  {
    provide: DecisionReaderToken,
    useFactory: () =>
      mode === "demo"
        ? inject(Demo)
        : mode === "graphql"
          ? inject(GraphQL)
          : inject(DecisionsHttp),
  },
  {
    provide: DecisionAnalysisToken,
    useFactory: () =>
      mode === "demo"
        ? inject(Demo)
        : mode === "graphql"
          ? inject(GraphQL)
          : inject(DecisionsHttp),
  },
  {
    provide: DecisionDeletionToken,
    useFactory: () => (mode === "demo" ? inject(Demo) : inject(DecisionsHttp)),
  },
  {
    provide: DecisionStatsToken,
    useFactory: () => (mode === "demo" ? inject(Demo) : inject(StatsHttp)),
  },
  {
    provide: DecisionFeedbackToken,
    useFactory: () => (mode === "demo" ? inject(Demo) : inject(FeedbackHttp)),
  },
  {
    provide: GetDecisions,
    useFactory: () => new GetDecisions(inject(DecisionReaderToken)),
  },
  {
    provide: GetDecisionById,
    useFactory: () => new GetDecisionById(inject(DecisionReaderToken)),
  },
  {
    provide: AnalyzeTicket,
    useFactory: () => new AnalyzeTicket(inject(DecisionAnalysisToken)),
  },
  {
    provide: DeleteDecision,
    useFactory: () => new DeleteDecision(inject(DecisionDeletionToken)),
  },
  {
    provide: GetDecisionStats,
    useFactory: () => new GetDecisionStats(inject(DecisionStatsToken)),
  },
  {
    provide: SubmitDecisionFeedback,
    useFactory: () => new SubmitDecisionFeedback(inject(DecisionFeedbackToken)),
  },
];
