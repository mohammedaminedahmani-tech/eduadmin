// Structures des données échangées avec l'API Spring Boot

export type Role = 'ADMIN' | 'SCOLARITE' | 'COMPTABLE' | 'ETUDIANT';

export interface User {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  enabled: boolean;
  studentCode: string | null;
}

export interface LoginResponse {
  token: string;
  expiresAt: string;
  user: User;
}

/** Une page de résultats. La première page porte le numéro 0. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/** Format unique des erreurs de l'API. */
export interface ApiError {
  status: number;
  message: string;
  fields?: Record<string, string>;
}

export interface Student {
  id: string;
  code: string;
  firstName: string;
  lastName: string;
  email: string | null;
  phone: string | null;
  birthDate: string | null;
  programCode: string | null;
}

export type StudentRequest = Omit<Student, 'id' | 'programCode'>;

export interface Program {
  id: number;
  code: string;
  name: string;
  description: string | null;
  capacity: number;
  annualFees: number;
  active: boolean;
  enrolledCount: number;
  remainingSeats: number;
}

export type ProgramRequest = Omit<Program, 'id' | 'enrolledCount' | 'remainingSeats'>;

export interface AcademicYear {
  id: number;
  label: string;
  startDate: string;
  endDate: string;
  enrollmentOpen: boolean;
}

export type AcademicYearRequest = Omit<AcademicYear, 'id'>;

/** Sans mot de passe, celui du compte existant ne change pas. */
export interface UserRequest {
  email: string;
  fullName: string;
  role: Role;
  password: string | null;
  studentCode: string | null;
}

export type EnrollmentStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'PAID';

export interface Enrollment {
  id: number;
  studentCode: string;
  studentName: string;
  programCode: string;
  programName: string;
  academicYear: string;
  status: EnrollmentStatus;
  totalFees: number;
  paidAmount: number;
  remainingAmount: number;
  requestedAt: string;
  decidedAt: string | null;
  decidedBy: string | null;
  rejectionReason: string | null;
}

/** Une ligne de l'historique d'un dossier. */
export interface HistoryEntry {
  id: number;
  action: string;
  author: string;
  details: string | null;
  createdAt: string;
}

export type PaymentStatus = 'CREATED' | 'VALIDATED' | 'REJECTED';
export type PaymentType = 'CASH' | 'CHECK' | 'TRANSFER' | 'DEPOSIT';

export interface Payment {
  id: number;
  date: string;
  amount: number;
  type: PaymentType;
  status: PaymentStatus;
  rejectionReason: string | null;
  hasFile: boolean;
  processedAt: string | null;
  processedBy: string | null;
  enrollmentId: number;
  studentCode: string;
  studentName: string;
  programCode: string;
  academicYear: string;
}

export interface PaymentRequest {
  file: File;
  date: string;
  amount: number;
  type: PaymentType;
  enrollmentId: number;
}

export interface Indicator {
  label: string;
  value: number;
  unit: string | null;
}

export interface ChartData {
  title: string;
  type: 'BAR' | 'DOUGHNUT';
  unit: string | null;
  points: { label: string; value: number }[];
}

export interface Dashboard {
  academicYear: string;
  indicators: Indicator[];
  charts: ChartData[];
}

export interface AppNotification {
  id: number;
  message: string;
  createdAt: string;
  read: boolean;
}

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Administrateur',
  SCOLARITE: 'Scolarité',
  COMPTABLE: 'Comptable',
  ETUDIANT: 'Étudiant',
};

export const ENROLLMENT_STATUS_LABELS: Record<EnrollmentStatus, string> = {
  PENDING: 'En attente',
  APPROVED: 'Acceptée',
  REJECTED: 'Refusée',
  PAID: 'Soldée',
};

export const PAYMENT_STATUS_LABELS: Record<PaymentStatus, string> = {
  CREATED: 'À vérifier',
  VALIDATED: 'Validé',
  REJECTED: 'Refusé',
};

export const PAYMENT_TYPE_LABELS: Record<PaymentType, string> = {
  CASH: 'Espèces',
  CHECK: 'Chèque',
  TRANSFER: 'Virement',
  DEPOSIT: 'Versement',
};

export const ACTION_LABELS: Record<string, string> = {
  ENROLLMENT_REQUESTED: "Demande d'inscription envoyée",
  ENROLLMENT_APPROVED: 'Inscription acceptée',
  ENROLLMENT_REJECTED: 'Inscription refusée',
  ENROLLMENT_PAID: 'Dossier soldé',
  PAYMENT_SUBMITTED: 'Paiement déposé',
  PAYMENT_VALIDATED: 'Paiement validé',
  PAYMENT_REJECTED: 'Paiement refusé',
};

/** Transforme des libellés en choix pour une liste déroulante. */
export function toOptions<K extends string>(labels: Record<K, string>) {
  return Object.entries<string>(labels).map(([value, label]) => ({ value: value as K, label }));
}
