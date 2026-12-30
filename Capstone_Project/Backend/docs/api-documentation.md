# RentWheels — API Documentation

All API requests pass through **API Gateway**: `http://localhost:8080`.
Every response uses the standard envelope:
```json
{
  "success": true,
  "message": "Operation successful",
  "data": { ... },
  "timestamp": "2026-12-28T10:00:00Z"
}
```
Interactive OpenAPI / Swagger UI is served at `http://localhost:<service-port>/swagger-ui.html`.

---

## Auth Service (`/api/auth/**` → `:8081`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a new `CUSTOMER` account |
| POST | `/api/auth/login` | Public | Authenticate and issue JWT + refresh token |
| POST | `/api/auth/refresh` | Public | Rotate refresh token and issue new pair |
| POST | `/api/auth/logout` | Authenticated | Revoke active refresh token |
| POST | `/api/auth/forgot-password` | Public | Generate password reset token |
| POST | `/api/auth/reset-password` | Public | Complete password reset |
| GET | `/api/auth/me` | Authenticated | Current authenticated user info |
| GET | `/api/auth/users` | ADMIN | Paginated user listing |
| POST | `/api/auth/users/staff` | ADMIN | Create a `STAFF` or `ADMIN` account |
| PATCH | `/api/auth/users/{id}/status` | ADMIN | Activate/deactivate user |
| GET | `/api/auth/audit-logs` | ADMIN | View admin/security audit trail |

## User Service (`/api/users/**`, `/api/customers/**`, `/api/staff/**`, `/api/documents/**` → `:8082`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET/PUT | `/api/customers/me` | CUSTOMER/ADMIN/STAFF | Get or update own profile |
| GET | `/api/customers` | ADMIN/STAFF | List customer profiles |
| GET | `/api/customers/{userId}` | ADMIN/STAFF | Get customer profile by userId |
| GET/POST/PUT | `/api/staff` | ADMIN | Manage staff profiles |
| GET | `/api/staff/me` | STAFF | Current staff profile |
| POST | `/api/documents/upload` | Authenticated | Upload driving licence or ID (multipart) |
| GET | `/api/documents/me` | Authenticated | List own documents |
| GET | `/api/documents` | ADMIN/STAFF | List documents (filter by status) |
| PATCH | `/api/documents/{id}/verify` | ADMIN/STAFF | Verify or reject document |
| GET | `/api/documents/{id}/file` | Owner/ADMIN/STAFF | Download uploaded document file |

## Vehicle Service (`/api/vehicles/**`, `/api/categories/**`, `/api/locations/**` → `:8083`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/vehicles` | Public | Search/filter/paginate vehicles |
| GET | `/api/vehicles/featured` | Public | Featured active vehicles |
| GET | `/api/vehicles/{id}` | Public | Vehicle details + images |
| POST/PUT/DELETE | `/api/vehicles[/{id}]` | ADMIN | Create/update/deactivate vehicle |
| PATCH | `/api/vehicles/{id}/status` | ADMIN/STAFF | Update vehicle status |
| POST | `/api/vehicles/{id}/images` | ADMIN | Add image URL or upload multipart file |
| GET | `/api/categories` | Public | List vehicle categories |
| POST/PUT/DELETE | `/api/categories[/{id}]` | ADMIN | Manage categories |
| GET | `/api/locations` | Public | List pickup locations |
| POST/PUT/DELETE | `/api/locations[/{id}]` | ADMIN | Manage locations |

## Booking Service (`/api/bookings/**`, `/api/coupons/**`, `/api/pricing/**` → `:8084`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/pricing/estimate` | Public | Server-side price breakdown estimate |
| GET | `/api/bookings/available-vehicles` | Public | Vehicle IDs available in `[pickup, return)` |
| POST | `/api/bookings` | CUSTOMER/ADMIN | Create booking with pessimistic lock |
| GET | `/api/bookings/me` | CUSTOMER | Customer's own bookings |
| GET | `/api/bookings` | ADMIN | All bookings (filter/paginate) |
| GET | `/api/bookings/staff/assigned` | STAFF/ADMIN | Assigned bookings |
| GET | `/api/bookings/staff/today` | STAFF/ADMIN | Today's pickups and returns |
| GET | `/api/bookings/{id}` | Owner/ADMIN/STAFF | Booking details + status history |
| POST | `/api/bookings/{id}/cancel` | Owner/ADMIN | Cancel eligible booking with fee calc |
| PATCH | `/api/bookings/{id}/approve` | ADMIN | Approve booking |
| PATCH | `/api/bookings/{id}/reject` | ADMIN | Reject booking |
| PATCH | `/api/bookings/{id}/assign-staff` | ADMIN | Assign staff member |
| PATCH | `/api/bookings/{id}/status` | STAFF/ADMIN | Transition status (pickup/return/complete) |
| PATCH | `/api/bookings/{id}/charges` | STAFF/ADMIN | Apply late/extra-km/fuel/damage charges |
| GET/POST/PUT/DELETE | `/api/coupons[/{id}]` | ADMIN | Coupon CRUD (GET `/validate/{code}` public) |
| GET/POST/PUT/DELETE | `/api/pricing/rules[/{id}]` | ADMIN | Seasonal demand pricing rules |

## Payment Service (`/api/payments/**`, `/api/refunds/**`, `/api/invoices/**` → `:8085`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/payments/orders` | CUSTOMER/ADMIN | Create payment order (idempotent) |
| POST | `/api/payments/verify` | CUSTOMER/ADMIN | Verify HMAC signature & capture payment |
| POST | `/api/payments/{id}/fail` | CUSTOMER/ADMIN | Mark failed payment attempt |
| GET | `/api/payments/me` | CUSTOMER | Customer payment history |
| GET | `/api/payments` | ADMIN | All payments |
| POST | `/api/refunds` | ADMIN | Issue refund for a succeeded payment |
| GET | `/api/refunds` | ADMIN | List all refunds |
| GET | `/api/invoices/booking/{bookingId}` | Owner/ADMIN | Invoice JSON details |
| GET | `/api/invoices/booking/{bookingId}/pdf` | Owner/ADMIN | Download OpenPDF invoice |

## Notification Service (`/api/notifications/**` → `:8086`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/notifications/me` | Authenticated | Current user's notifications |
| GET | `/api/notifications/me/unread-count` | Authenticated | Unread badge count |
| PATCH | `/api/notifications/{id}/read` | Owner | Mark notification read |
| PATCH | `/api/notifications/me/read-all` | Authenticated | Mark all read |

## Review Service (`/api/reviews/**` → `:8087`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/reviews/vehicle/{vehicleId}` | Public | Published reviews + rating summary |
| GET | `/api/reviews/me` | CUSTOMER | Own reviews |
| POST | `/api/reviews` | CUSTOMER | Submit review |
| GET | `/api/reviews` | ADMIN | All reviews for moderation |
| PATCH | `/api/reviews/{id}/moderate` | ADMIN | Publish/hide/flag + admin reply |
| DELETE | `/api/reviews/{id}` | Owner/ADMIN | Delete review |

## Maintenance Service (`/api/maintenance/**`, `/api/inspections/**` → `:8088`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET/POST/PUT | `/api/maintenance[/{id}]` | ADMIN/STAFF | Track maintenance records |
| PATCH | `/api/maintenance/{id}/status` | ADMIN/STAFF | Update maintenance status |
| GET/POST | `/api/inspections` | STAFF/ADMIN | Create/list pickup & return inspections |
| GET | `/api/inspections/booking/{bookingId}` | Owner/ADMIN/STAFF | Inspections for a booking |

## Reporting Service (`/api/reports/**` → `:8089`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/reports/dashboard` | ADMIN | Consolidated KPIs, monthly revenue & status counts |
| GET | `/api/reports/revenue` | ADMIN | Revenue breakdown over date range |
| GET | `/api/reports/utilization` | ADMIN | Fleet utilization report |
| GET | `/api/reports/export/bookings.csv` | ADMIN | Download bookings CSV report |
| GET | `/api/reports/export/revenue.csv` | ADMIN | Download revenue CSV report |
| GET | `/api/reports/export/summary.pdf` | ADMIN | Download executive PDF summary report |
