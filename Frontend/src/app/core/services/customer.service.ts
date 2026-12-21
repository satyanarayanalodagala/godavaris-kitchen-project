import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';

export type MenuSortOption =
  | 'default'
  | 'price/asc'
  | 'price/desc'
  | 'rating/desc'
  | 'rating/asc';

@Injectable({
  providedIn: 'root'
})
export class CustomerService {

  private readonly baseUrl = environment.apiBaseUrl;

  private readonly menuUrl = `${this.baseUrl}/api/menu`;
  private readonly cartUrl = `${this.baseUrl}/api/cart`;
  private readonly reservationUrl =
    `${this.baseUrl}/api/customer/reservations`;

  constructor(private readonly http: HttpClient) {}

  // ==========================================
  // COMMON API RESPONSE HANDLER
  // ==========================================

  private unwrap<T>(request: Observable<any>): Observable<T> {
    return request.pipe(
      map(response => {
        if (
          response &&
          typeof response === 'object' &&
          'data' in response
        ) {
          return response.data as T;
        }

        return response as T;
      })
    );
  }

  private unsupported<T>(operation: string): Observable<T> {
    return throwError(
      () => new Error(
        `${operation} is not connected to a verified backend endpoint.`
      )
    );
  }

  // ==========================================
  // CUSTOMER DASHBOARD
  // ==========================================

  getDashboard(): Observable<any> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/dashboard`
      )
    );
  }

  // ==========================================
  // MENU / EXPLORE MENU / SEARCH
  // ==========================================

  getExploreMenu(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        `${this.menuUrl}/explore`
      )
    );
  }

  getAllMenuItems(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(this.menuUrl)
    );
  }

  getAvailableMenuItems(category?: string): Observable<any[]> {
    const url = category
      ? `${this.menuUrl}/available/category/${encodeURIComponent(category)}`
      : `${this.menuUrl}/available`;

    return this.unwrap(this.http.get<any>(url));
  }

  getMenuItemsByCategory(category: string): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        `${this.menuUrl}/category/${encodeURIComponent(category)}`
      )
    );
  }

  getVegetarianMenuItems(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(`${this.menuUrl}/vegetarian`)
    );
  }

  getNonVegetarianMenuItems(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(`${this.menuUrl}/non-vegetarian`)
    );
  }

  getFeaturedMenu(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        `${this.menuUrl}/featured`
      )
    );
  }

  getPopularMenu(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        `${this.menuUrl}/popular`
      )
    );
  }

  getRecommendedMenuItems(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(`${this.menuUrl}/recommended`)
    );
  }

  getSeasonalMenuItems(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(`${this.menuUrl}/seasonal`)
    );
  }

  getScheduledMenuItems(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(`${this.menuUrl}/scheduled`)
    );
  }

  getSignatureMenuItems(availableOnly = false): Observable<any[]> {
    const url = availableOnly
      ? `${this.menuUrl}/signature/available`
      : `${this.menuUrl}/signature`;

    return this.unwrap(this.http.get<any>(url));
  }

  getMenuSorted(sort: Exclude<MenuSortOption, 'default'>): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(`${this.menuUrl}/sort/${sort}`)
    );
  }

  getMenuCategories(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        `${this.baseUrl}/api/menu-categories`
      )
    );
  }

  searchMenu(name: string): Observable<any[]> {
    const params = new HttpParams().set('name', name.trim());

    return this.unwrap(
      this.http.get<any>(
        `${this.menuUrl}/search`,
        { params }
      )
    );
  }

  getMenuItem(id: number | string): Observable<any> {
    return this.unwrap(
      this.http.get<any>(
        `${this.menuUrl}/${id}`
      )
    );
  }

  // ==========================================
  // CUSTOMER CART
  // ==========================================

  getCart(): Observable<any> {
    return this.unwrap(
      this.http.get<any>(this.cartUrl)
    );
  }

  addToCart(
    menuItemId: number | string,
    quantity: number = 1
  ): Observable<any> {
    return this.unwrap(
      this.http.post<any>(
        `${this.cartUrl}/add`,
        {
          menuItemId: Number(menuItemId),
          quantity
        }
      )
    );
  }

  updateCartQuantity(
    menuItemId: number | string,
    quantity: number
  ): Observable<any> {
    return this.unwrap(
      this.http.put<any>(
        `${this.cartUrl}/update-quantity`,
        {
          menuItemId: Number(menuItemId),
          quantity
        }
      )
    );
  }

  removeCartItem(menuItemId: number | string): Observable<any> {
    const params = new HttpParams().set(
      'menuItemId',
      String(menuItemId)
    );

    return this.unwrap(
      this.http.delete<any>(
        `${this.cartUrl}/remove`,
        { params }
      )
    );
  }

  getCartSummary(): Observable<any> {
    return this.unwrap(
      this.http.get<any>(
        `${this.cartUrl}/summary`
      )
    );
  }

  clearCart(): Observable<any> {
    return this.unwrap(
      this.http.delete<any>(
        `${this.cartUrl}/clear`
      )
    );
  }

  applyCartCoupon(code: string): Observable<any> {
    const params = new HttpParams().set('code', code);

    return this.unwrap(
      this.http.put<any>(
        `${this.cartUrl}/apply-coupon`,
        {},
        { params }
      )
    );
  }

  removeCartCoupon(): Observable<any> {
    return this.unwrap(
      this.http.delete<any>(
        `${this.cartUrl}/remove-coupon`
      )
    );
  }

  updateCartInstructions(payload: {
    cookingInstructions?: string;
    deliveryInstructions?: string;
  }): Observable<any> {
    return this.unwrap(
      this.http.put<any>(
        `${this.cartUrl}/instructions`,
        payload
      )
    );
  }

  checkout(payload: {
    deliveryAddress: string;
    contactPhone: string;
    paymentMethod: string;
  }): Observable<any> {
    return this.unwrap(
      this.http.post<any>(
        `${this.cartUrl}/checkout`,
        payload
      )
    );
  }

  // ==========================================
  // CUSTOMER RESERVATIONS
  // ==========================================

  getReservations(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        this.reservationUrl
      )
    );
  }

  getReservationHistory(): Observable<any[]> {
    return this.unwrap(
      this.http.get<any>(
        `${this.reservationUrl}/history`
      )
    );
  }

  createReservation(payload: {
    reservationDate: string;
    numberOfGuests: number;
    specialRequest?: string;
  }): Observable<any> {
    return this.unwrap(
      this.http.post<any>(
        this.reservationUrl,
        payload
      )
    );
  }

  getReservation(id: number | string): Observable<any> {
    return this.unwrap(
      this.http.get<any>(
        `${this.reservationUrl}/${id}`
      )
    );
  }

  updateReservation(
    id: number | string,
    payload: {
      reservationDate: string;
      numberOfGuests: number;
      specialRequest?: string;
    }
  ): Observable<any> {
    return this.unwrap(
      this.http.put<any>(
        `${this.reservationUrl}/${id}`,
        payload
      )
    );
  }

  cancelReservation(id: number | string): Observable<any> {
    return this.unwrap(
      this.http.delete<any>(
        `${this.reservationUrl}/${id}`
      )
    );
  }

  // ==========================================
  // CUSTOMER PROFILE
  // ==========================================

  getProfile(): Observable<any> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/profile`
      )
    );
  }

  updateProfile(payload: {
    firstName: string;
    lastName: string;
    mobileNumber: string;
  }): Observable<any> {
    return this.unwrap(
      this.http.put(
        `${this.baseUrl}/api/customer/profile`,
        payload
      )
    );
  }

  // ==========================================
  // CUSTOMER ADDRESSES
  // ==========================================

  getAddresses(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/addresses`
      )
    );
  }

  addAddress(payload: {
    addressLine1: string;
    addressLine2?: string;
    city: string;
    state: string;
    pincode: string;
    country?: string;
    addressType?: string;
    defaultAddress?: boolean;
  }): Observable<any> {
    return this.unwrap(
      this.http.post(
        `${this.baseUrl}/api/customer/addresses`,
        payload
      )
    );
  }

  updateAddress(
    id: number | string,
    payload: {
      addressLine1: string;
      addressLine2?: string;
      city: string;
      state: string;
      pincode: string;
      country?: string;
      addressType?: string;
      defaultAddress?: boolean;
    }
  ): Observable<any> {
    return this.unwrap(
      this.http.put(
        `${this.baseUrl}/api/customer/addresses/${id}`,
        payload
      )
    );
  }

  setDefaultAddress(id: number | string): Observable<any> {
    return this.unwrap(
      this.http.patch(
        `${this.baseUrl}/api/customer/addresses/${id}/default`,
        {}
      )
    );
  }

  deleteAddress(id: number | string): Observable<any> {
    return this.unwrap(
      this.http.delete(
        `${this.baseUrl}/api/customer/addresses/${id}`
      )
    );
  }

  // ==========================================
  // CUSTOMER WISHLIST
  // ==========================================

  getWishlist(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/wishlist`
      )
    );
  }

  addToWishlist(menuId: number | string): Observable<any> {
    return this.unwrap(
      this.http.post(
        `${this.baseUrl}/api/customer/wishlist`,
        { menuId }
      )
    );
  }

  removeFromWishlist(wishlistId: number | string): Observable<any> {
    return this.unwrap(
      this.http.delete(
        `${this.baseUrl}/api/customer/wishlist/${wishlistId}`
      )
    );
  }

  // ==========================================
  // FAVOURITE FOODS
  // ==========================================

  getFavouriteFoods(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/favourite-foods`
      )
    );
  }

  addFavouriteFood(menuId: number | string): Observable<any> {
    return this.unwrap(
      this.http.post(
        `${this.baseUrl}/api/customer/favourite-foods`,
        { menuId }
      )
    );
  }

  removeFavouriteFood(
    favouriteFoodId: number | string
  ): Observable<any> {
    return this.unwrap(
      this.http.delete(
        `${this.baseUrl}/api/customer/favourite-foods/${favouriteFoodId}`
      )
    );
  }

  // ==========================================
  // LOYALTY
  // ==========================================

  getLoyaltyProfile(): Observable<any> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/loyalty/profile`
      )
    );
  }

  redeemLoyaltyPoints(points: number): Observable<any> {
    return this.unsupported(
      'Redeeming loyalty points'
    );
  }

  // ==========================================
  // WALLET
  // ==========================================

  getWalletLedger(): Observable<any[]> {
    return this.unsupported(
      'Wallet transaction history'
    );
  }

  topUpWallet(amount: number): Observable<any> {
    return this.unsupported(
      'Wallet top-up'
    );
  }

  // ==========================================
  // REFERRALS
  // ==========================================

  getReferralSummary(): Observable<any> {
    return this.unsupported(
      'Referral summary'
    );
  }

  // ==========================================
  // CUSTOMER ACTIVITY
  // ==========================================

  getActivityTimeline(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/activity-timeline`
      )
    );
  }

  // ==========================================
  // CUSTOMER ORDERS
  // ==========================================

  getOrderHistory(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/orders`
      )
    );
  }

  reorder(orderId: number | string): Observable<any> {
    return this.unsupported(
      'Reordering an existing order'
    );
  }

  // ==========================================
  // PAYMENTS
  // ==========================================

  getPaymentHistory(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/payments/history`
      )
    );
  }

  // ==========================================
  // INVOICES
  // ==========================================

  getInvoiceHistory(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/invoices/history`
      )
    );
  }

  // ==========================================
  // NOTIFICATION PREFERENCES
  // ==========================================

  getNotificationPreferences(): Observable<any> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/notification-preferences`
      )
    );
  }

  updateNotificationPreferences(payload: any): Observable<any> {
    return this.unwrap(
      this.http.put(
        `${this.baseUrl}/api/customer/notification-preferences`,
        payload
      )
    );
  }

  // ==========================================
  // SAVED CUSTOMER PREFERENCES
  // ==========================================

  getSavedPreferences(): Observable<any> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/customer/saved-preferences`
      )
    );
  }

  createSavedPreferences(payload: {
    preferenceType: string;
    preferenceValue: string;
  }): Observable<any> {
    return this.unwrap(
      this.http.post(
        `${this.baseUrl}/api/customer/saved-preferences`,
        payload
      )
    );
  }

  updateSavedPreferences(payload: {
    preferenceType: string;
    preferenceValue: string;
  }): Observable<any> {
    return this.unwrap(
      this.http.put(
        `${this.baseUrl}/api/customer/saved-preferences`,
        payload
      )
    );
  }

  deleteSavedPreferences(): Observable<any> {
    return this.unwrap(
      this.http.delete(
        `${this.baseUrl}/api/customer/saved-preferences`
      )
    );
  }

  // ==========================================
  // CUSTOMER SUPPORT
  // ==========================================

  getSupportTickets(): Observable<any[]> {
    return this.unwrap(
      this.http.get(
        `${this.baseUrl}/api/support/tickets/my`
      )
    );
  }

  createSupportTicket(payload: {
    subject: string;
    description: string;
    category?: string;
    priority?: string;
    orderId?: number;
    whatsappUpdatesEnabled?: boolean;
    emailUpdatesEnabled?: boolean;
  }): Observable<any> {
    return this.unwrap(
      this.http.post(
        `${this.baseUrl}/api/support/tickets`,
        payload
      )
    );
  }

  // ==========================================
  // ADMIN CUSTOMER MANAGEMENT
  // ==========================================

  getCustomersForAdmin(): Observable<any[]> {
    return this.unsupported(
      'Admin customer directory'
    );
  }

  updateCustomerStatus(
    customerId: number | string,
    status: 'ACTIVE' | 'BLOCKED'
  ): Observable<any> {
    return this.unsupported(
      'Updating customer status from this service'
    );
  }

  // ==========================================
  // ACCOUNT DEACTIVATION
  // ==========================================

  deactivateAccount(reason: string): Observable<any> {
    return this.unwrap(
      this.http.post(
        `${this.baseUrl}/api/customer/account/deactivate`,
        { reason }
      )
    );
  }

  getReservationSlots(date:string, guestCount:number): Observable<any[]> {
    return this.unwrap(this.http.get(`${this.baseUrl}/api/reserve-table/time-slots`,{params:new HttpParams().set('date',date).set('guestCount',String(guestCount))}));
  }
  getDiningReservations(customerId:number):Observable<any[]> {
    return this.unwrap(this.http.get(`${this.baseUrl}/api/reserve-table/customer/${customerId}`));
  }
  getDiningOrders(customerId:number):Observable<any[]> {
    return this.unwrap(this.http.get(`${this.baseUrl}/api/dine-in-orders/customer/${customerId}`));
  }
  submitDiningFeedback(orderId:number,payload:{foodRating:number;serviceRating:number;feedbackComment:string}):Observable<any> {
    return this.unwrap(this.http.post(`${this.baseUrl}/api/dine-in-orders/${orderId}/feedback`, payload));
  }
  createFoodPreOrder(payload:{reservationId:number;items:{menuItemId:number;quantity:number}[]}):Observable<any> {
    return this.unwrap(this.http.post(`${this.baseUrl}/api/dine-in-orders/pre-order`,payload));
  }
  getMyReviews():Observable<any> {
    return this.unwrap(this.http.get(`${this.baseUrl}/api/reviews/restaurant/my-reviews`,{params:new HttpParams().set('size','100').set('sort','createdAt,desc')}));
  }
  saveRestaurantReview(payload:{rating:number;comments:string},reviewId:number|null):Observable<any> {
    const url=`${this.baseUrl}/api/reviews/restaurant`;
    return this.unwrap(reviewId ? this.http.put(`${url}/${reviewId}`,payload) : this.http.post(url,payload));
  }
}