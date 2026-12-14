import { download, request } from './client';
import type {
  ExportFormat,
  LoadLevel,
  Maintenance,
  MaintenanceCompletedRequest,
  MaintenancePlanRequest,
  MaintenanceStatus,
  MaintenanceStatusRequest,
  MaintenanceUpdateRequest,
  MileageLog,
  Notification,
  NotificationType,
  Page,
  RiskLevel,
  ServiceState,
  User,
  UserCreateRequest,
  UserUpdateRequest,
  Vehicle,
  VehicleRequest,
  WearForecast,
} from './types';

export interface PageQuery {
  page?: number;
  size?: number;
  sort?: string;
}

export interface RegisterRequest {
  username: string;
  password: string;
  fullName?: string;
  email?: string;
}

export const authApi = {
  me: (token?: string) => request<User>('/api/auth/me', token !== undefined ? { token } : {}),
  register: (body: RegisterRequest) =>
    request<User>('/api/auth/register', { method: 'POST', body, token: null }),
  registrationStatus: () => request<{ enabled: boolean }>('/api/auth/registration', { token: null }),
};

export const vehiclesApi = {
  list: (q: PageQuery & { q?: string; state?: ServiceState; loadLevel?: LoadLevel }) =>
    request<Page<Vehicle>>('/api/vehicles', { query: { ...q } }),
  get: (id: number) => request<Vehicle>(`/api/vehicles/${id}`),
  create: (body: VehicleRequest) => request<Vehicle>('/api/vehicles', { method: 'POST', body }),
  update: (id: number, body: VehicleRequest) => request<Vehicle>(`/api/vehicles/${id}`, { method: 'PUT', body }),
  remove: (id: number) => request<void>(`/api/vehicles/${id}`, { method: 'DELETE' }),
  updateMileage: (id: number, mileage: number, note?: string) =>
    request<Vehicle>(`/api/vehicles/${id}/mileage`, { method: 'POST', body: { mileage, note } }),
  mileageHistory: (id: number, q: PageQuery = {}) =>
    request<Page<MileageLog>>(`/api/vehicles/${id}/mileage`, { query: { ...q } }),
  maintenanceHistory: (id: number, q: PageQuery = {}) =>
    request<Page<Maintenance>>(`/api/vehicles/${id}/maintenance`, { query: { ...q } }),
};

export const maintenanceApi = {
  list: (q: PageQuery & { vehicleId?: number; status?: MaintenanceStatus[]; from?: string; to?: string }) =>
    request<Page<Maintenance>>('/api/maintenance', { query: { ...q } }),
  upcoming: () => request<Vehicle[]>('/api/maintenance/upcoming'),
  get: (id: number) => request<Maintenance>(`/api/maintenance/${id}`),
  plan: (body: MaintenancePlanRequest) => request<Maintenance>('/api/maintenance', { method: 'POST', body }),
  completed: (body: MaintenanceCompletedRequest) =>
    request<Maintenance>('/api/maintenance/completed', { method: 'POST', body }),
  update: (id: number, body: MaintenanceUpdateRequest) =>
    request<Maintenance>(`/api/maintenance/${id}`, { method: 'PUT', body }),
  changeStatus: (id: number, body: MaintenanceStatusRequest) =>
    request<Maintenance>(`/api/maintenance/${id}/status`, { method: 'PATCH', body }),
  remove: (id: number) => request<void>(`/api/maintenance/${id}`, { method: 'DELETE' }),
};

export const notificationsApi = {
  list: (q: PageQuery & { unreadOnly?: boolean; activeOnly?: boolean; vehicleId?: number; type?: NotificationType }) =>
    request<Page<Notification>>('/api/notifications', { query: { ...q } }),
  counters: () => request<{ unread: number }>('/api/notifications/counters'),
  markRead: (id: number) => request<Notification>(`/api/notifications/${id}/read`, { method: 'POST' }),
  markAllRead: () => request<{ updated: number }>('/api/notifications/read-all', { method: 'POST' }),
};

export const forecastApi = {
  all: (minRisk?: RiskLevel) => request<WearForecast[]>('/api/forecast', { query: { minRisk } }),
  byVehicle: (id: number) => request<WearForecast>(`/api/forecast/vehicles/${id}`),
};

export const exportApi = {
  vehicles: (format: ExportFormat, state?: ServiceState) => download('/api/export/vehicles', { format, state }),
  maintenance: (
    format: ExportFormat,
    q: { vehicleId?: number; status?: MaintenanceStatus[]; from?: string; to?: string } = {},
  ) => download('/api/export/maintenance', { format, ...q }),
};

export const usersApi = {
  list: () => request<User[]>('/api/users'),
  create: (body: UserCreateRequest) => request<User>('/api/users', { method: 'POST', body }),
  update: (id: number, body: UserUpdateRequest) => request<User>(`/api/users/${id}`, { method: 'PUT', body }),
  remove: (id: number) => request<void>(`/api/users/${id}`, { method: 'DELETE' }),
};
