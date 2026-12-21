export type VehicleType = 'BIKE' | 'SCOOTER' | 'ELECTRIC_BIKE' | 'BICYCLE' | 'MINI_VAN';
export interface DeliveryProfile {
  id: number; partnerCode: string; fullName: string; email: string; phone: string;
  vehicleType: VehicleType; vehicleNumber: string; assignedZone: string | null;
  availableForOrders: boolean; dutyStatus: string; active: boolean;
  averageRating: number | null; totalRatingsCount: number;
  completedDeliveriesCount: number; totalEarnings: number; pendingPayoutBalance: number;
}
export interface DeliveryAssignment {
  id: number; deliveryCode: string; referenceOrderId: number; customerName: string;
  orderItemsSummary: string; pickupAddress: string; dropAddress: string; status: string;
  cashOnDelivery: boolean; codAmountToCollect: number; assignedAt: string; deliveredAt: string | null;
}
export interface DeliveryEarnings {
  todayEarnings: number; todayDeliveriesCount: number; lifetimeEarnings: number;
  pendingPayoutBalance: number; totalCompletedDeliveries: number;
}
export interface DeliveryRatings {
  averageRating: number; totalRatingsCount: number;
  recentReviews: { assignmentId: number; customerName: string; rating: number; feedback: string; deliveredAt: string }[];
}
