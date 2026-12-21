export interface AdminManager {
  id: number;
  fullName: string;
  email: string;
  phone: string;
  role: string;
  active: boolean;
  createdAt: string;
}

export interface AdminManagerResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

export interface CreateManagerRequest {
  fullName: string;
  email: string;
  phone: string;
  password: string;
}

export interface UpdateManagerRequest {
  fullName: string;
  email: string;
  phone: string;
}

export type ManagerStatusFilter =
  | 'ALL'
  | 'ACTIVE'
  | 'INACTIVE';

export type ManagerSortOption =
  | 'NAME_ASC'
  | 'NAME_DESC'
  | 'NEWEST'
  | 'OLDEST';