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
