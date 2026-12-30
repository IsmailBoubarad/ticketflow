import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { authInterceptor, provideAuth, withAppInitializerAuthCheck } from 'angular-auth-oidc-client';
import { APP } from './app.settings';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter([]),
    // Ajoute le jeton, mais uniquement aux appels vers secureRoutes (la gateway)
    provideHttpClient(withInterceptors([authInterceptor()])),
    provideAuth(
      {
        config: {
          authority: APP.issuer,
          clientId: 'ticketflow-web',
          redirectUrl: window.location.origin,
          postLogoutRedirectUri: window.location.origin,
          responseType: 'code', // Authorization Code + PKCE
          scope: 'openid profile',
          silentRenew: true,
          useRefreshToken: true,
          ignoreNonceAfterRefresh: true,
          secureRoutes: [APP.gateway],
        },
      },
      withAppInitializerAuthCheck(),
    ),
  ],
};
