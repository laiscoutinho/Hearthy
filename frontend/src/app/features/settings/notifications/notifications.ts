import { apiRequest } from '../../../core/api/api';

export type NotificationChannel = 'IN_APP' | 'EMAIL';

/** Tipo de aviso → canal → ligado. Vem do backend com todos os tipos e canais. */
export type NotificationPreferences = Record<string, Record<NotificationChannel, boolean>>;

/** Preferências efetivas da pessoa. Valem para todos os grupos. */
export async function getNotificationPreferences(): Promise<NotificationPreferences> {
  const response = await apiRequest('GET', '/me/notification-preferences');
  return (await response.json()) as NotificationPreferences;
}

/** Substitui as preferências. Mande o mapa completo: tipos omitidos voltam ao padrão. */
export async function saveNotificationPreferences(preferences: NotificationPreferences): Promise<NotificationPreferences> {
  const response = await apiRequest('PUT', '/me/notification-preferences', preferences);
  return (await response.json()) as NotificationPreferences;
}
