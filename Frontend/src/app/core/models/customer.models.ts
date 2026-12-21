
/**
 * Customer address request/response fields
 * based on the backend customer address DTO.
 */
export interface CustomerAddress {
  id?: number | string;

  addressLine1: string;
  addressLine2?: string;

  city: string;
  state: string;
  pincode: string;
  country: string;

  addressType: string;
  defaultAddress: boolean;

  active?: boolean;
  createdAt?: string;
  updatedAt?: string;
}

/**
 * Customer profile fields returned by the backend
 * UserResponse.
 */
export interface CustomerProfileDetails {
  id?: number | string;

  firstName: string;
  lastName: string;
  email: string;
  mobileNumber?: string;

  profilePictureUrl?: string;
  role?: string;
  active?: boolean;
}

/**
 * Login history fields.
 *
 * Optional fields allow the UI to handle the
 * fields returned by the backend without
 * assuming additional properties.
 */
export interface CustomerLoginHistory {
  id?: number | string;
  timestamp?: string;
  loginTime?: string;
  ipAddress?: string;
  device?: string;
  userAgent?: string;
  status?: string;
}

/**
 * Generic customer order summary.
 *
 * Confirm the exact order response DTO before
 * mapping backend order data into this interface.
 */
export interface CustomerOrderSummary {
  id?: number | string;
  orderId?: number | string;
  orderNumber?: string;
  date?: string;
  orderDate?: string;
  totalAmount?: number;
  status?: string;
}

/**
 * Favourite food item.
 *
 * Keep fields optional until the exact
 * favourite-food response DTO is mapped.
 */
export interface FavoriteDish {
  id?: number | string;
  foodId?: number | string;
  name?: string;
  category?: string;
  price?: number;
  imageUrl?: string;
}

/**
 * Support ticket summary.
 *
 * Exact backend ticket fields must be checked
 * before adding additional properties.
 */
export interface SupportTicket {
  id?: number | string;
  subject?: string;
  message?: string;
  status?: string;
  createdAt?: string;
}

/**
 * Generic API response wrapper.
 */
export interface CustomerApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
}
