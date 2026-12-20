import { ApplicationConfig, LOCALE_ID } from "@angular/core";
import { registerLocaleData } from "@angular/common";
import es from "@angular/common/locales/es";
import {
  provideRouter,
  withComponentInputBinding,
  withInMemoryScrolling,
} from "@angular/router";
import {
  provideHttpClient,
  withFetch,
  withInterceptors,
} from "@angular/common/http";
import { routes } from "./app.routes";
import { loading, errors, auth } from "./shared/http/interceptors/http";

registerLocaleData(es);

export const config: ApplicationConfig = {
  providers: [
    { provide: LOCALE_ID, useValue: "es" },
    provideHttpClient(withFetch(), withInterceptors([loading, errors, auth])),
    provideRouter(
      routes,
      withComponentInputBinding(),
      withInMemoryScrolling({ scrollPositionRestoration: "top" }),
    ),
  ],
};
