export interface AdminApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

export interface AdminCustomer {
  id: number;
  fullName: string;
  email: string;
  phone: string;
  role: string;
  active: boolean;
  createdAt: string;
}

export interface AdminCustomerUpdate {
  fullName: string;
  email: string;
  phone: string;
}

export type CustomerStatusFilter =
  | 'ALL'
  | 'ACTIVE'
  | 'INACTIVE';

export type CustomerSortOption =
  | 'NAME_ASC'
  | 'NAME_DESC'
  | 'NEWEST'
  | 'OLDEST';