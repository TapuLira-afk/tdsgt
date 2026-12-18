import { Component, input } from "@angular/core";
import {
  LucideDynamicIcon,
  LucideLayoutDashboard,
  LucideTicket,
  LucideHistory,
  LucideLayers,
  LucideSettings,
  LucideArrowUpRight,
  LucideSearch,
  LucideMoon,
  LucideSun,
  LucidePlus,
  LucideRefreshCw,
  LucideChevronRight,
  LucideChevronLeft,
  LucideCircleCheck,
  LucideClock3,
  LucideCircleAlert,
  LucideArrowRight,
  LucidePanelLeft,
  LucideX,
  LucideTrash2,
  LucidePencil,
  LucideArrowLeft,
  LucideBrainCircuit,
  LucideSparkles,
  LucideChartColumn,
  LucideDatabase,
  LucideCalendarDays,
  LucideZap,
  LucideCheck,
  LucideFilter,
  LucideMenu,
  LucideInbox,
  LucideFileText,
  LucideTags,
} from "@lucide/angular";
const icons = {
  LayoutDashboard: LucideLayoutDashboard.icon,
  Ticket: LucideTicket.icon,
  History: LucideHistory.icon,
  Layers: LucideLayers.icon,
  Settings: LucideSettings.icon,
  ArrowUpRight: LucideArrowUpRight.icon,
  Search: LucideSearch.icon,
  Moon: LucideMoon.icon,
  Sun: LucideSun.icon,
  Plus: LucidePlus.icon,
  RefreshCw: LucideRefreshCw.icon,
  ChevronRight: LucideChevronRight.icon,
  ChevronLeft: LucideChevronLeft.icon,
  CircleCheck: LucideCircleCheck.icon,
  Clock3: LucideClock3.icon,
  CircleAlert: LucideCircleAlert.icon,
  ArrowRight: LucideArrowRight.icon,
  PanelLeft: LucidePanelLeft.icon,
  X: LucideX.icon,
  Trash2: LucideTrash2.icon,
  Pencil: LucidePencil.icon,
  ArrowLeft: LucideArrowLeft.icon,
  BrainCircuit: LucideBrainCircuit.icon,
  Sparkles: LucideSparkles.icon,
  ChartColumn: LucideChartColumn.icon,
  Database: LucideDatabase.icon,
  CalendarDays: LucideCalendarDays.icon,
  Zap: LucideZap.icon,
  Check: LucideCheck.icon,
  Filter: LucideFilter.icon,
  Menu: LucideMenu.icon,
  Inbox: LucideInbox.icon,
  FileText: LucideFileText.icon,
  Tags: LucideTags.icon,
};
export type IconName = keyof typeof icons;
@Component({
  selector: "app-icon",
  imports: [LucideDynamicIcon],
  template: `<svg
    [lucideIcon]="icons[name()]"
    [size]="size()"
    [strokeWidth]="1.8"
    aria-hidden="true"
  ></svg>`,
})
export class Icon {
  readonly icons = icons;
  name = input.required<IconName>();
  size = input(18);
}
