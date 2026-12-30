import { api } from './api';
import type {
  ApiResponse,
  AuthResponse,
  BookingDto,
  CategoryDto,
  CouponDto,
  CustomerProfileDto,
  DocumentDto,
  InspectionDto,
  LocationDto,
  MaintenanceRecordDto,
  NotificationDto,
  PageResponse,
  PaymentDto,
  PaymentOrderResponse,
  PriceBreakdownDto,
  PricingRuleDto,
  RefundDto,
  ReviewDto,
  StaffProfileDto,
  UserDto,
  VehicleDto,
} from '@/types';

const unwrap = async <T>(p: Promise<{ data: ApiResponse<T> }>): Promise<T> => {
  const res = await p;
  return res.data.data;
};

export const authApi = {
  register: (payload: { fullName: string; email: string; phone?: string; password: string }) =>
    unwrap<AuthResponse>(api.post('/auth/register', payload)),
  login: (payload: { email: string; password: string }) =>
    unwrap<AuthResponse>(api.post('/auth/login', payload)),
  logout: (refreshToken?: string | null) =>
    unwrap<void>(api.post('/auth/logout', { refreshToken })),
  forgotPassword: (email: string) =>
    unwrap<{ message: string; resetToken?: string }>(api.post('/auth/forgot-password', { email })),
  resetPassword: (payload: { token: string; newPassword: string }) =>
    unwrap<void>(api.post('/auth/reset-password', payload)),
  me: () => unwrap<UserDto>(api.get('/auth/me')),
  listUsers: (role?: string, page = 0, size = 30) =>
    unwrap<PageResponse<UserDto>>(api.get('/auth/users', { params: { role, page, size } })),
  createStaff: (payload: { fullName: string; email: string; phone?: string; password: string; role: string }) =>
    unwrap<UserDto>(api.post('/auth/users/staff', payload)),
  updateUserStatus: (id: number, active: boolean) =>
    unwrap<UserDto>(api.patch(`/auth/users/${id}/status`, { active })),
};

export const userApi = {
  getMyProfile: () => unwrap<CustomerProfileDto>(api.get('/customers/me')),
  updateMyProfile: (payload: Partial<CustomerProfileDto>) =>
    unwrap<CustomerProfileDto>(api.put('/customers/me', payload)),
  listCustomers: (page = 0, size = 50) =>
    unwrap<PageResponse<CustomerProfileDto>>(api.get('/customers', { params: { page, size } })),
  listStaff: (page = 0, size = 50) =>
    unwrap<PageResponse<StaffProfileDto>>(api.get('/staff', { params: { page, size } })),
  upsertStaff: (payload: Partial<StaffProfileDto> & { userId: number; employeeCode: string; fullName: string; email: string }) =>
    unwrap<StaffProfileDto>(api.post('/staff', payload)),
  uploadDocument: (documentType: string, documentNumber: string, file: File) => {
    const fd = new FormData();
    fd.append('documentType', documentType);
    if (documentNumber) fd.append('documentNumber', documentNumber);
    fd.append('file', file);
    return unwrap<DocumentDto>(
      api.post('/documents/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    );
  },
  myDocuments: () => unwrap<DocumentDto[]>(api.get('/documents/me')),
  listDocuments: (status?: string, page = 0, size = 50) =>
    unwrap<PageResponse<DocumentDto>>(api.get('/documents', { params: { status, page, size } })),
  verifyDocument: (id: number, status: 'VERIFIED' | 'REJECTED', rejectionReason?: string) =>
    unwrap<DocumentDto>(api.patch(`/documents/${id}/verify`, { status, rejectionReason })),
};

export const vehicleApi = {
  search: (params: Record<string, string | number | boolean | undefined>) =>
    unwrap<PageResponse<VehicleDto>>(api.get('/vehicles', { params })),
  featured: () => unwrap<VehicleDto[]>(api.get('/vehicles/featured')),
  getById: (id: number) => unwrap<VehicleDto>(api.get(`/vehicles/${id}`)),
  create: (payload: Record<string, unknown>) => unwrap<VehicleDto>(api.post('/vehicles', payload)),
  update: (id: number, payload: Record<string, unknown>) =>
    unwrap<VehicleDto>(api.put(`/vehicles/${id}`, payload)),
  updateStatus: (id: number, status: string, odometerKm?: number) =>
    unwrap<VehicleDto>(api.patch(`/vehicles/${id}/status`, { status, odometerKm })),
  deactivate: (id: number) => unwrap<void>(api.delete(`/vehicles/${id}`)),
  categories: (includeInactive = false) =>
    unwrap<CategoryDto[]>(api.get('/categories', { params: { includeInactive } })),
  createCategory: (payload: { name: string; description?: string; icon?: string; active?: boolean }) =>
    unwrap<CategoryDto>(api.post('/categories', payload)),
  updateCategory: (id: number, payload: { name: string; description?: string; icon?: string; active?: boolean }) =>
    unwrap<CategoryDto>(api.put(`/categories/${id}`, payload)),
  locations: (includeInactive = false) =>
    unwrap<LocationDto[]>(api.get('/locations', { params: { includeInactive } })),
  createLocation: (payload: Partial<LocationDto>) => unwrap<LocationDto>(api.post('/locations', payload)),
  updateLocation: (id: number, payload: Partial<LocationDto>) =>
    unwrap<LocationDto>(api.put(`/locations/${id}`, payload)),
};

export const bookingApi = {
  estimate: (payload: { vehicleId: number; pickupDateTime: string; returnDateTime: string; couponCode?: string }) =>
    unwrap<PriceBreakdownDto>(api.post('/pricing/estimate', payload)),
  bookedVehicleIds: (pickupDateTime: string, returnDateTime: string) =>
    unwrap<number[]>(api.get('/bookings/available-vehicles', { params: { pickupDateTime, returnDateTime } })),
  create: (payload: {
    vehicleId: number;
    pickupLocationId: number;
    returnLocationId: number;
    pickupDateTime: string;
    returnDateTime: string;
    couponCode?: string;
    notes?: string;
  }) => unwrap<BookingDto>(api.post('/bookings', payload)),
  myBookings: (page = 0, size = 30) =>
    unwrap<PageResponse<BookingDto>>(api.get('/bookings/me', { params: { page, size } })),
  allBookings: (status?: string, page = 0, size = 50) =>
    unwrap<PageResponse<BookingDto>>(api.get('/bookings', { params: { status, page, size } })),
  staffAssigned: (page = 0, size = 50) =>
    unwrap<PageResponse<BookingDto>>(api.get('/bookings/staff/assigned', { params: { page, size } })),
  staffToday: () => unwrap<{ pickups: BookingDto[]; returns: BookingDto[] }>(api.get('/bookings/staff/today')),
  getById: (id: number) => unwrap<BookingDto>(api.get(`/bookings/${id}`)),
  cancel: (id: number, reason?: string) => unwrap<BookingDto>(api.post(`/bookings/${id}/cancel`, { reason })),
  approve: (id: number) => unwrap<BookingDto>(api.patch(`/bookings/${id}/approve`)),
  reject: (id: number, reason?: string) => unwrap<BookingDto>(api.patch(`/bookings/${id}/reject`, { reason })),
  assignStaff: (id: number, staffId: number) =>
    unwrap<BookingDto>(api.patch(`/bookings/${id}/assign-staff`, { staffId })),
  updateStatus: (id: number, status: string, reason?: string) =>
    unwrap<BookingDto>(api.patch(`/bookings/${id}/status`, { status, reason })),
  applyCharges: (
    id: number,
    payload: { lateFee?: number; extraKmCharge?: number; fuelCharge?: number; damageCharge?: number; notes?: string }
  ) => unwrap<BookingDto>(api.patch(`/bookings/${id}/charges`, payload)),
  coupons: () => unwrap<CouponDto[]>(api.get('/coupons')),
  validateCoupon: (code: string, orderAmount: number) =>
    unwrap<CouponDto>(api.get(`/coupons/validate/${encodeURIComponent(code)}`, { params: { orderAmount } })),
  createCoupon: (payload: Partial<CouponDto>) => unwrap<CouponDto>(api.post('/coupons', payload)),
  updateCoupon: (id: number, payload: Partial<CouponDto>) => unwrap<CouponDto>(api.put(`/coupons/${id}`, payload)),
  deleteCoupon: (id: number) => unwrap<void>(api.delete(`/coupons/${id}`)),
  rules: () => unwrap<PricingRuleDto[]>(api.get('/pricing/rules')),
  createRule: (payload: Partial<PricingRuleDto>) => unwrap<PricingRuleDto>(api.post('/pricing/rules', payload)),
  deleteRule: (id: number) => unwrap<void>(api.delete(`/pricing/rules/${id}`)),
};

export const paymentApi = {
  createOrder: (bookingId: number, paymentMethod = 'CARD', idempotencyKey?: string) =>
    unwrap<PaymentOrderResponse>(
      api.post(
        '/payments/orders',
        { bookingId, paymentMethod },
        idempotencyKey ? { headers: { 'Idempotency-Key': idempotencyKey } } : undefined
      )
    ),
  verify: (payload: { orderId: string; paymentId: string; signature: string; paymentMethod?: string }) =>
    unwrap<PaymentDto>(api.post('/payments/verify', payload)),
  fail: (id: number, reason?: string) => unwrap<PaymentDto>(api.post(`/payments/${id}/fail`, { reason })),
  myPayments: (page = 0, size = 30) =>
    unwrap<PageResponse<PaymentDto>>(api.get('/payments/me', { params: { page, size } })),
  allPayments: (page = 0, size = 50) =>
    unwrap<PageResponse<PaymentDto>>(api.get('/payments', { params: { page, size } })),
  refunds: () => unwrap<RefundDto[]>(api.get('/refunds')),
  issueRefund: (payload: { paymentId: number; amount: number; reason?: string }) =>
    unwrap<RefundDto>(api.post('/refunds', payload)),
  downloadInvoicePdf: async (bookingId: number) => {
    const res = await api.get(`/invoices/booking/${bookingId}/pdf`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([res.data], { type: 'application/pdf' }));
    const a = document.createElement('a');
    a.href = url;
    a.download = `RentWheels-Invoice-${bookingId}.pdf`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
  },
};

export const reviewApi = {
  forVehicle: (vehicleId: number) =>
    unwrap<{ averageRating: number; totalReviews: number; reviews: ReviewDto[] }>(
      api.get(`/reviews/vehicle/${vehicleId}`)
    ),
  myReviews: () => unwrap<ReviewDto[]>(api.get('/reviews/me')),
  create: (payload: { bookingId: number; vehicleId: number; rating: number; title?: string; comment?: string }) =>
    unwrap<ReviewDto>(api.post('/reviews', payload)),
  all: (page = 0, size = 50) => unwrap<PageResponse<ReviewDto>>(api.get('/reviews', { params: { page, size } })),
  moderate: (id: number, status: string, adminReply?: string) =>
    unwrap<ReviewDto>(api.patch(`/reviews/${id}/moderate`, { status, adminReply })),
  remove: (id: number) => unwrap<void>(api.delete(`/reviews/${id}`)),
};

export const notificationApi = {
  mine: (page = 0, size = 30) =>
    unwrap<PageResponse<NotificationDto>>(api.get('/notifications/me', { params: { page, size } })),
  unreadCount: () => unwrap<{ unreadCount: number }>(api.get('/notifications/me/unread-count')),
  markRead: (id: number) => unwrap<NotificationDto>(api.patch(`/notifications/${id}/read`)),
  markAllRead: () => unwrap<{ updated: number }>(api.patch('/notifications/me/read-all')),
};

export const maintenanceApi = {
  list: (vehicleId?: number) =>
    unwrap<MaintenanceRecordDto[]>(api.get('/maintenance', { params: vehicleId ? { vehicleId } : undefined })),
  create: (payload: Partial<MaintenanceRecordDto>) =>
    unwrap<MaintenanceRecordDto>(api.post('/maintenance', payload)),
  updateStatus: (id: number, status: string) =>
    unwrap<MaintenanceRecordDto>(api.patch(`/maintenance/${id}/status`, { status })),
  inspections: () => unwrap<InspectionDto[]>(api.get('/inspections')),
  createInspection: (payload: Partial<InspectionDto>) =>
    unwrap<InspectionDto>(api.post('/inspections', payload)),
};

export const reportApi = {
  dashboard: () => unwrap<Record<string, Record<string, number | string>>>(api.get('/reports/dashboard')),
  utilization: () => unwrap<Record<string, number>>(api.get('/reports/utilization')),
  downloadExport: async (path: string, filename: string, mime: string) => {
    const res = await api.get(path, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([res.data], { type: mime }));
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
  },
};

export interface KafkaTopicInfo {
  name: string;
  producer: string;
  partitionKey: string;
  consumerGroups: string[];
  description: string;
  partitions: number;
  replicationFactor: number;
  status: string;
  eventCount: number;
}

export interface KafkaConsumerGroupInfo {
  groupId: string;
  state: string;
  members: number;
  subscribedTopics: string[];
}

export interface KafkaOverviewDto {
  brokerConnected: boolean;
  bootstrapServers: string;
  clusterId?: string;
  brokerCount: number;
  brokerError?: string;
  totalEventsConsumed: number;
  topics: KafkaTopicInfo[];
  consumerGroups: KafkaConsumerGroupInfo[];
  eventsByType: Record<string, number>;
  eventsByTopic: Record<string, number>;
  checkedAt: string;
}

export interface KafkaEventDto {
  id: number;
  topic: string;
  eventType: string;
  title: string;
  message: string;
  userId?: number;
  recipientEmail?: string;
  referenceType?: string;
  referenceId?: string;
  emailSent: boolean;
  createdAt: string;
}

export interface KafkaPublishAckDto {
  topic: string;
  partition: number;
  offset: number;
  key: string;
  payload: Record<string, unknown>;
}

export const kafkaApi = {
  overview: () => unwrap<KafkaOverviewDto>(api.get('/notifications/kafka/overview')),
  events: (eventType?: string) =>
    unwrap<KafkaEventDto[]>(
      api.get('/notifications/kafka/events', { params: eventType ? { eventType } : undefined })
    ),
  publishTestEvent: (payload: {
    topic: string;
    eventType: string;
    title: string;
    message: string;
    userId?: number;
    recipientEmail?: string;
  }) => unwrap<KafkaPublishAckDto>(api.post('/notifications/kafka/test-event', payload)),
};
