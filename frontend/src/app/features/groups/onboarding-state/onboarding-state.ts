import { apiRequest } from '../../../core/api/api';
import { GroupSummary } from '../groups/groups';

/** Finalidade escolhida no primeiro acesso: define o modelo do primeiro grupo. */
export type OnboardingPurpose = 'COUPLE' | 'FRIENDS';

interface OnboardingState {
  completed: boolean;
  purpose: OnboardingPurpose | null;
}

export interface GroupTemplate {
  id: string;
  kind: OnboardingPurpose;
  name: string;
  defaultTone: string;
  calendarEnabledByDefault: boolean;
}

export async function getOnboarding(): Promise<OnboardingState> {
  return (await (await apiRequest('GET', '/me/onboarding')).json()) as OnboardingState;
}

export async function answerOnboarding(purpose: OnboardingPurpose): Promise<OnboardingState> {
  return (await (await apiRequest('PUT', '/me/onboarding', { purpose })).json()) as OnboardingState;
}

/** Conclui o passo a passo. Com `createFirstGroup: false` a pessoa pula a criação do grupo. */
export async function completeOnboarding(
  options: { createFirstGroup: boolean; groupName?: string },
): Promise<{ onboarding: OnboardingState; group: GroupSummary | null }> {
  const body = options.createFirstGroup
    ? { createFirstGroup: true, groupName: options.groupName?.trim() || undefined }
    : { createFirstGroup: false };
  return (await (await apiRequest('POST', '/me/onboarding/complete', body)).json()) as {
    onboarding: OnboardingState;
    group: GroupSummary | null;
  };
}

export async function listTemplates(): Promise<GroupTemplate[]> {
  return ((await (await apiRequest('GET', '/group-templates')).json()) as { data: GroupTemplate[] }).data;
}
