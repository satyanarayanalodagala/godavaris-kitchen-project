export interface AdminDeliveryPartner {
  id: number;
  fullName: string;
  email: string;
  phone: string | null;
  role: string;
  active: boolean;
  createdAt: string | null;
}
export interface DeliveryPartnerUpdate {
  fullName: string;
  email: string;
  phone: string;
}
export interface DeliveryPartnerCreate extends DeliveryPartnerUpdate {
  password: string;
}
export interface DeliveryPartnerResponse<T> {
  success: boolean;
  message: string;
  data: T;
}
