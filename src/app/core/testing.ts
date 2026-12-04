import { LoginResponse, Role } from './models';

/** Session de test, à ne pas utiliser dans l'application. */
export function fakeSession(role: Role, expiresInMs = 60_000): LoginResponse {
  return {
    token: 'jeton-de-test',
    expiresAt: new Date(Date.now() + expiresInMs).toISOString(),
    user: {
      id: 1,
      email: 'test@eduadmin.test',
      fullName: 'Compte Test',
      role,
      enabled: true,
      studentCode: null,
    },
  };
}
