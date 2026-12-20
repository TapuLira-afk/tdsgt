import { bootstrapApplication } from "@angular/platform-browser";
import { config } from "./app/app.config";
import { App } from "./app/app";

bootstrapApplication(App, config).catch(console.error);
