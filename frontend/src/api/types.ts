// Типы соответствуют DTO бэкенда (см. Swagger /v3/api-docs)

export type Role = 'ADMIN' | 'DISPATCHER';
export type ServiceState = 'OK' | 'UPCOMING' | 'OVERDUE';
export type LoadLevel = 'LIGHT' | 'NORMAL' | 'HEAVY' | 'SEVERE';
export type MaintenanceStatus = 'PLANNED' | 'IN_PROGRESS' | 'DONE' | 'CANCELLED';
export type MaintenanceSource = 'AUTO' | 'MANUAL';
export type NotificationType = 'UPCOMING' | 'OVERDUE';
export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type ExportFormat = 'XLSX' | 'CSV';

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiErrorBody {
  timestamp?: string;
  status: number;
  error?: string;
  message?: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

export interface User {
  id: number;
  username: string;
  fullName: string | null;
  email: string | null;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface UserCreateRequest {
  username: string;
  password: string;
  fullName?: string;
  email?: string;
  role: Role;
}

export interface UserUpdateRequest {
  fullName?: string | null;
  email?: string | null;
  role: Role;
  enabled: boolean;
  password?: string | null;
}

export interface Vehicle {
  id: number;
  plateNumber: string;
  brand: string;
  model: string;
  vin: string | null;
  manufactureYear: number | null;
  commissioningDate: string | null;
  currentMileage: number;
  lastServiceDate: string | null;
  lastServiceMileage: number;
  serviceIntervalKm: number | null;
  serviceIntervalDays: number | null;
  loadLevel: LoadLevel;
  serviceState: ServiceState;
  nextServiceMileage: number | null;
  nextServiceDate: string | null;
  remainingKm: number | null;
  remainingDays: number | null;
  serviceStateReason: string;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface VehicleRequest {
  plateNumber: string;
  brand: string;
  model: string;
  vin?: string | null;
  manufactureYear?: number | null;
  commissioningDate?: string | null;
  currentMileage: number;
  lastServiceDate?: string | null;
  lastServiceMileage?: number | null;
  serviceIntervalKm?: number | null;
  serviceIntervalDays?: number | null;
  loadLevel?: LoadLevel;
}

export interface MileageLog {
  id: number;
  mileage: number;
  recordedAt: string;
  recordedBy: string | null;
  note: string | null;
}

export interface Maintenance {
  id: number;
  vehicleId: number;
  vehiclePlateNumber: string;
  vehicleName: string;
  status: MaintenanceStatus;
  source: MaintenanceSource;
  dueDate: string | null;
  dueMileage: number | null;
  startedAt: string | null;
  completedDate: string | null;
  completedMileage: number | null;
  workDescription: string | null;
  comment: string | null;
  createdBy: string | null;
  completedBy: string | null;
  version: number;
  createdAt: string;
  updatedAt: string;
}

export interface MaintenancePlanRequest {
  vehicleId: number;
  dueDate?: string | null;
  dueMileage?: number | null;
  workDescription?: string | null;
  comment?: string | null;
}

export interface MaintenanceUpdateRequest {
  dueDate?: string | null;
  dueMileage?: number | null;
  workDescription?: string | null;
  comment?: string | null;
}

export interface MaintenanceStatusRequest {
  status: MaintenanceStatus;
  completedDate?: string | null;
  completedMileage?: number | null;
  workDescription?: string | null;
  comment?: string | null;
}

export interface MaintenanceCompletedRequest {
  vehicleId: number;
  completedDate?: string | null;
  completedMileage?: number | null;
  workDescription?: string | null;
  comment?: string | null;
}

export interface Notification {
  id: number;
  vehicleId: number;
  vehiclePlateNumber: string;
  maintenanceId: number | null;
  type: NotificationType;
  message: string;
  read: boolean;
  resolved: boolean;
  emailSent: boolean;
  createdAt: string;
  resolvedAt: string | null;
}

export interface WearForecast {
  vehicleId: number;
  plateNumber: string;
  vehicleName: string;
  loadLevel: LoadLevel;
  loadCoefficient: number;
  avgDailyKm: number;
  effectiveDailyKm: number;
  avgDailySource: 'MILEAGE_LOG' | 'SINCE_LAST_SERVICE' | 'NO_DATA';
  kmSinceService: number;
  effectiveKmSinceService: number;
  daysSinceService: number;
  mileageWearPercent: number | null;
  timeWearPercent: number | null;
  wearPercent: number;
  riskLevel: RiskLevel;
  predictedServiceDate: string | null;
  daysUntilService: number | null;
  predictedMileageAtService: number | null;
  regulatoryState: ServiceState;
  regulatoryServiceDate: string | null;
  regulatoryServiceMileage: number | null;
  recommendation: string;
}

export interface LiveEvent<T = unknown> {
  type: string;
  action: string;
  payload: T;
  timestamp: string;
}
