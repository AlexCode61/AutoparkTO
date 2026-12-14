import type { LoadLevel, MaintenanceStatus, RiskLevel, ServiceState } from './types';

export const STATE_LABEL: Record<ServiceState, string> = {
  OK: 'Прекрасно',
  UPCOMING: 'Внимание',
  OVERDUE: 'Ремонт',
};

export const STATE_LONG: Record<ServiceState, string> = {
  OK: 'В норме',
  UPCOMING: 'Скоро ТО',
  OVERDUE: 'Требуется ремонт',
};

export const STATE_COLOR: Record<ServiceState, string> = {
  OK: '#3cc94a',
  UPCOMING: '#d6c21d',
  OVERDUE: '#e03c3c',
};

export const LOAD_LABEL: Record<LoadLevel, string> = {
  LIGHT: 'Лёгкая',
  NORMAL: 'Нормальная',
  HEAVY: 'Тяжёлая',
  SEVERE: 'Экстремальная',
};

export const STATUS_LABEL: Record<MaintenanceStatus, string> = {
  PLANNED: 'Запланировано',
  IN_PROGRESS: 'Выполняется',
  DONE: 'Выполнено',
  CANCELLED: 'Отменено',
};

export const RISK_LABEL: Record<RiskLevel, string> = {
  LOW: 'Низкий',
  MEDIUM: 'Средний',
  HIGH: 'Высокий',
  CRITICAL: 'Критический',
};

export const RISK_COLOR: Record<RiskLevel, string> = {
  LOW: '#3cc94a',
  MEDIUM: '#d6c21d',
  HIGH: '#f08a24',
  CRITICAL: '#e03c3c',
};

export const ROLE_LABEL = { ADMIN: 'Администратор', DISPATCHER: 'Диспетчер' } as const;
