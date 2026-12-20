import { InjectionToken, inject, Provider } from "@angular/core";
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
import { ListStore } from "../ui/state/list.store";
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
      mode === "graphql" ? inject(GraphQL) : inject(DecisionsHttp),
  },
  {
    provide: DecisionAnalysisToken,
    useFactory: () =>
      mode === "graphql" ? inject(GraphQL) : inject(DecisionsHttp),
  },
  {
    provide: DecisionDeletionToken,
    useFactory: () => inject(DecisionsHttp),
  },
  {
    provide: DecisionStatsToken,
    useFactory: () => inject(StatsHttp),
  },
  {
    provide: DecisionFeedbackToken,
    useFactory: () => inject(FeedbackHttp),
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
  ListStore,
];
