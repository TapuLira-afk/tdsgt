import type {
  Decision,
  Analysis,
  Stats,
  Feedback,
  Receipt,
} from "../models/entities";
export interface DecisionReader {
  list(limit: number): Promise<Decision[]>;
  get(id: string): Promise<Decision>;
}
export interface DecisionAnalysis {
  analyze(input: Analysis): Promise<Decision>;
}
export interface DecisionDeletion {
  remove(id: string): Promise<void>;
}
export interface DecisionStats {
  stats(): Promise<Stats>;
}
export interface DecisionFeedback {
  feedback(id: string, input: Feedback): Promise<Receipt>;
}
