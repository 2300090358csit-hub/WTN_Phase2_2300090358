export type UserRole = 'CUSTOMER' | 'ADMIN' | 'STAFF';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserDto {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  role: UserRole;
  active: boolean;
  emailVerified: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserDto;
}

export interface CategoryDto {
  id: number;
  name: string;
  slug: string;
  description?: string;
  icon?: string;
  active: boolean;
}

export interface LocationDto {
  id: number;
  name: string;
  city: string;
  state: string;
  address: string;
  postalCode?: string;
  phone?: string;
  openingHours?: string;
  active: boolean;
}

export interface VehicleImageDto {
  id: number;
  imageUrl: string;
  altText?: string;
  isPrimary: boolean;
  displayOrder: number;
}

export type VehicleStatus = 'AVAILABLE' | 'RESERVED' | 'RENTED' | 'UNDER_MAINTENANCE' | 'INACTIVE';

export interface VehicleDto {
  id: number;
  name: string;
  brand: string;
  model: string;
  registrationNumber: string;
  category: CategoryDto;
  location: LocationDto;
  fuelType: string;
  transmission: string;
  seatingCapacity: number;
  modelYear: number;
  description?: string;
  pricePerHour: number;
  pricePerDay: number;
  securityDeposit: number;
  mileageLimitPerDay: number;
  extraKmCharge: number;
  odometerKm: number;
  status: VehicleStatus;
  featured: boolean;
  images: VehicleImageDto[];
  createdAt: string;
  updatedAt: string;
}

export interface PriceBreakdownDto {
  durationHours: number;
  billableDays: number;
  billableExtraHours: number;
  baseAmount: number;
  seasonalMultiplier: number;
  seasonalAdjustment: number;
  couponCode?: string;
  discountAmount: number;
  taxableAmount: number;
  taxRate: number;
  taxAmount: number;
  securityDeposit: number;
  totalAmount: number;
}

export type BookingStatus =
  | 'PENDING'
  | 'AWAITING_PAYMENT'
  | 'CONFIRMED'
  | 'PICKUP_READY'
  | 'ACTIVE'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REJECTED'
  | 'EXPIRED';

export interface BookingStatusHistoryDto {
  id: number;
  previousStatus?: string;
  newStatus: string;
  changedById?: number;
  changedByRole?: string;
  reason?: string;
  createdAt: string;
}

export interface BookingDto {
  id: number;
  bookingCode: string;
  customerId: number;
  customerName: string;
  customerEmail: string;
  vehicleId: number;
  vehicleName: string;
  vehicleRegistration: string;
  pickupLocationId: number;
  returnLocationId: number;
  pickupDateTime: string;
  returnDateTime: string;
  actualPickupTime?: string;
  actualReturnTime?: string;
  assignedStaffId?: number;
  status: BookingStatus;
  baseAmount: number;
  seasonalAdjustment: number;
  couponCode?: string;
  discountAmount: number;
  taxAmount: number;
  securityDeposit: number;
  lateFee: number;
  extraKmCharge: number;
  fuelCharge: number;
  damageCharge: number;
  cancellationFee: number;
  totalAmount: number;
  finalSettlementAmount: number;
  notes?: string;
  cancellationReason?: string;
  expiresAt?: string;
  statusHistory: BookingStatusHistoryDto[];
  createdAt: string;
}

export interface PaymentOrderResponse {
  paymentId: number;
  paymentReference: string;
  bookingId: number;
  bookingCode: string;
  provider: string;
  providerKeyId: string;
  providerOrderId: string;
  amount: number;
  currency: string;
  status: string;
  mockSignatureHint?: string;
}

export interface PaymentDto {
  id: number;
  paymentReference: string;
  bookingId: number;
  bookingCode: string;
  customerId: number;
  customerName?: string;
  provider: string;
  providerOrderId: string;
  providerPaymentId?: string;
  amount: number;
  currency: string;
  paymentMethod?: string;
  status: string;
  failureReason?: string;
  paidAt?: string;
  createdAt: string;
}

export interface RefundDto {
  id: number;
  refundReference: string;
  paymentId: number;
  bookingId: number;
  customerId: number;
  amount: number;
  reason?: string;
  status: string;
  processedAt?: string;
}

export interface CustomerProfileDto {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  phone?: string;
  dateOfBirth?: string;
  address?: string;
  city?: string;
  state?: string;
  postalCode?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
  licenceNumber?: string;
  licenceExpiry?: string;
  verificationStatus: string;
  avatarUrl?: string;
}

export interface StaffProfileDto {
  id: number;
  userId: number;
  employeeCode: string;
  fullName: string;
  email: string;
  phone?: string;
  assignedLocationId?: number;
  department?: string;
  designation?: string;
  active: boolean;
}

export interface DocumentDto {
  id: number;
  userId: number;
  documentType: string;
  documentNumber?: string;
  fileName: string;
  contentType?: string;
  fileSize: number;
  verificationStatus: string;
  rejectionReason?: string;
  createdAt: string;
}

export interface CouponDto {
  id: number;
  code: string;
  description?: string;
  discountType: 'PERCENTAGE' | 'FIXED';
  discountValue: number;
  minOrderAmount: number;
  maxDiscountAmount?: number;
  validFrom: string;
  validTo: string;
  usageLimit: number;
  usedCount: number;
  active: boolean;
}

export interface PricingRuleDto {
  id: number;
  name: string;
  categoryId?: number;
  startDate: string;
  endDate: string;
  multiplier: number;
  weekendOnly: boolean;
  active: boolean;
}

export interface ReviewDto {
  id: number;
  bookingId: number;
  vehicleId: number;
  customerId: number;
  customerName: string;
  rating: number;
  title?: string;
  comment?: string;
  status: string;
  adminReply?: string;
  createdAt: string;
}

export interface MaintenanceRecordDto {
  id: number;
  vehicleId: number;
  vehicleName?: string;
  maintenanceType: string;
  title: string;
  description?: string;
  cost: number;
  serviceDate: string;
  nextServiceDate?: string;
  vendorName?: string;
  status: string;
}

export interface InspectionDto {
  id: number;
  bookingId: number;
  vehicleId: number;
  inspectionType: 'PICKUP' | 'RETURN';
  inspectorName?: string;
  odometerReading: number;
  fuelLevelPercent: number;
  exteriorCondition: string;
  interiorCondition: string;
  hasDamage: boolean;
  damageDescription?: string;
  estimatedDamageCost: number;
  extraKmCount: number;
  notes?: string;
  inspectedAt: string;
}

export interface NotificationDto {
  id: number;
  userId?: number;
  eventType: string;
  title: string;
  message: string;
  referenceType?: string;
  referenceId?: string;
  read: boolean;
  createdAt: string;
}
