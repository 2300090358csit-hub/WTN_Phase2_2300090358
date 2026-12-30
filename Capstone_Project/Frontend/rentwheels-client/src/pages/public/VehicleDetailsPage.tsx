import React, { useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Fuel, Settings2, Users, Calendar, MapPin, ShieldCheck, Tag, Star, ArrowLeft, CreditCard, CheckCircle2,
} from 'lucide-react';
import { bookingApi, paymentApi, reviewApi, vehicleApi } from '@/services/endpoints';
import { useAuthStore } from '@/context/authStore';
import { Modal, Skeleton, StatusBadge, useToast } from '@/components/common/ui';
import { extractErrorMessage, formatDateTime, formatINR, toLocalDateTimeInput } from '@/utils/format';
import type { BookingDto, PaymentOrderResponse } from '@/types';

export function VehicleDetailsPage() {
  const { id } = useParams();
  const vehicleId = Number(id);
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const { user } = useAuthStore();
  const { toast } = useToast();

  const defaultPickup = new Date(Date.now() + 2 * 3600_000);
  const defaultReturn = new Date(Date.now() + 26 * 3600_000);

  const [pickupLocationId, setPickupLocationId] = useState(params.get('locationId') || '');
  const [returnLocationId, setReturnLocationId] = useState(params.get('locationId') || '');
  const [pickupDateTime, setPickupDateTime] = useState(params.get('pickupDateTime') || toLocalDateTimeInput(defaultPickup));
  const [returnDateTime, setReturnDateTime] = useState(params.get('returnDateTime') || toLocalDateTimeInput(defaultReturn));
  const [couponCode, setCouponCode] = useState('');
  const [appliedCoupon, setAppliedCoupon] = useState('');
  const [notes, setNotes] = useState('');

  const [checkoutBooking, setCheckoutBooking] = useState<BookingDto | null>(null);
  const [paymentOrder, setPaymentOrder] = useState<PaymentOrderResponse | null>(null);
  const [paymentMethod, setPaymentMethod] = useState('UPI');

  const { data: vehicle, isLoading } = useQuery({
    queryKey: ['vehicle', vehicleId],
    queryFn: () => vehicleApi.getById(vehicleId),
    enabled: Number.isFinite(vehicleId),
  });

  const { data: locations = [] } = useQuery({ queryKey: ['locations'], queryFn: () => vehicleApi.locations() });
  const { data: reviewData } = useQuery({
    queryKey: ['vehicle-reviews', vehicleId],
    queryFn: () => reviewApi.forVehicle(vehicleId),
    enabled: Number.isFinite(vehicleId),
  });

  const effectivePickupLoc = pickupLocationId || String(vehicle?.location?.id || '');
  const effectiveReturnLoc = returnLocationId || String(vehicle?.location?.id || '');

  const { data: price, error: priceError } = useQuery({
    queryKey: ['price-estimate', vehicleId, pickupDateTime, returnDateTime, appliedCoupon],
    queryFn: () =>
      bookingApi.estimate({
        vehicleId,
        pickupDateTime,
        returnDateTime,
        couponCode: appliedCoupon || undefined,
      }),
    enabled: Boolean(vehicle && pickupDateTime && returnDateTime && returnDateTime > pickupDateTime),
    retry: false,
  });

  const createBookingMutation = useMutation({
    mutationFn: () =>
      bookingApi.create({
        vehicleId,
        pickupLocationId: Number(effectivePickupLoc),
        returnLocationId: Number(effectiveReturnLoc),
        pickupDateTime,
        returnDateTime,
        couponCode: appliedCoupon || undefined,
        notes: notes || undefined,
      }),
    onSuccess: async (booking) => {
      setCheckoutBooking(booking);
      try {
        const order = await paymentApi.createOrder(booking.id, paymentMethod, `BOOK-${booking.id}`);
        setPaymentOrder(order);
        toast('Booking reserved! Complete payment to confirm.');
      } catch (err) {
        toast(extractErrorMessage(err), 'error');
      }
    },
    onError: (err) => toast(extractErrorMessage(err), 'error'),
  });

  const payMutation = useMutation({
    mutationFn: async () => {
      if (!paymentOrder) throw new Error('Payment order missing');
      const paymentId = `pay_mock_${paymentOrder.paymentId}`;
      const signature = paymentOrder.mockSignatureHint || '';
      return paymentApi.verify({
        orderId: paymentOrder.providerOrderId,
        paymentId,
        signature,
        paymentMethod,
      });
    },
    onSuccess: () => {
      toast('Payment succeeded! Booking confirmed.');
      setCheckoutBooking(null);
      setPaymentOrder(null);
      qc.invalidateQueries({ queryKey: ['my-bookings'] });
      navigate('/customer/bookings');
    },
    onError: (err) => toast(extractErrorMessage(err), 'error'),
  });

  const handleBookClick = () => {
    if (!user) {
      toast('Please sign in to book a vehicle.', 'error');
      navigate('/login', { state: { from: `/vehicles/${vehicleId}` } });
      return;
    }
    createBookingMutation.mutate();
  };

  if (isLoading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-10">
        <Skeleton className="h-96 w-full" />
      </div>
    );
  }
  if (!vehicle) return <div className="mx-auto max-w-4xl px-4 py-16 text-center text-steel-500">Vehicle not found.</div>;

  const mainImage =
    vehicle.images?.find((i) => i.isPrimary)?.imageUrl ||
    vehicle.images?.[0]?.imageUrl ||
    'https://images.unsplash.com/photo-1494976388531-d1058494cdd8?auto=format&fit=crop&w=1000&q=80';

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <button onClick={() => navigate(-1)} className="mb-5 inline-flex items-center gap-1.5 text-sm font-semibold text-steel-600 hover:text-navy-900">
        <ArrowLeft className="h-4 w-4" /> Back to fleet
      </button>

      <div className="grid gap-8 lg:grid-cols-3">
        {/* Left: Images, Specs & Reviews */}
        <div className="lg:col-span-2 space-y-6">
          <div className="rw-card overflow-hidden">
            <div className="relative h-72 sm:h-96 bg-steel-100">
              <img src={mainImage} alt={vehicle.name} className="h-full w-full object-cover" />
              <div className="absolute left-4 top-4 flex gap-2">
                <span className="rounded-full bg-navy-900/90 px-3 py-1 text-xs font-semibold text-white">{vehicle.category.name}</span>
                <StatusBadge status={vehicle.status} className="bg-white/95" />
              </div>
            </div>
            <div className="p-6">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-wide text-steel-500">
                    {vehicle.brand} · {vehicle.model} · {vehicle.modelYear}
                  </p>
                  <h1 className="mt-1 text-2xl sm:text-3xl font-extrabold text-navy-900">{vehicle.name}</h1>
                  <p className="mt-1 flex items-center gap-1.5 text-sm text-steel-500">
                    <MapPin className="h-4 w-4 text-navy-700" /> {vehicle.location.name}, {vehicle.location.city} ({vehicle.registrationNumber})
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-2xl font-extrabold text-navy-900">{formatINR(vehicle.pricePerDay)}<span className="text-sm font-medium text-steel-500"> / day</span></p>
                  <p className="text-xs text-steel-500">{formatINR(vehicle.pricePerHour)} / hour</p>
                </div>
              </div>

              <p className="mt-4 text-sm leading-relaxed text-steel-600">{vehicle.description}</p>

              <div className="mt-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
                {[
                  { icon: Fuel, label: 'Fuel Type', value: vehicle.fuelType },
                  { icon: Settings2, label: 'Transmission', value: vehicle.transmission },
                  { icon: Users, label: 'Capacity', value: `${vehicle.seatingCapacity} Seats` },
                  { icon: ShieldCheck, label: 'Mileage Limit', value: `${vehicle.mileageLimitPerDay} km/day` },
                ].map((s) => (
                  <div key={s.label} className="rounded-xl border border-steel-200 bg-steel-50 p-3">
                    <s.icon className="h-4 w-4 text-navy-700" />
                    <p className="mt-1.5 text-[11px] font-semibold uppercase text-steel-500">{s.label}</p>
                    <p className="text-sm font-bold text-navy-900">{s.value}</p>
                  </div>
                ))}
              </div>
              <div className="mt-4 flex flex-wrap gap-6 text-xs text-steel-500">
                <span>Refundable Deposit: <strong className="text-navy-900">{formatINR(vehicle.securityDeposit)}</strong></span>
                <span>Extra KM Charge: <strong className="text-navy-900">{formatINR(vehicle.extraKmCharge)}/km</strong></span>
                <span>Odometer: <strong className="text-navy-900">{vehicle.odometerKm.toLocaleString()} km</strong></span>
              </div>
            </div>
          </div>

          {/* Reviews */}
          <div className="rw-card p-6">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-navy-900">Customer Reviews</h2>
              <div className="flex items-center gap-1.5 text-sm font-bold text-navy-900">
                <Star className="h-4 w-4 fill-amber-500 text-amber-500" />
                {reviewData?.averageRating || 'New'} <span className="font-normal text-steel-500">({reviewData?.totalReviews || 0})</span>
              </div>
            </div>
            <div className="mt-4 space-y-4">
              {(!reviewData || reviewData.reviews.length === 0) ? (
                <p className="text-sm text-steel-500">No reviews yet. Be the first to review this vehicle after your trip!</p>
              ) : (
                reviewData.reviews.map((r) => (
                  <div key={r.id} className="border-t border-steel-100 pt-4 first:border-0 first:pt-0">
                    <div className="flex items-center justify-between">
                      <span className="text-sm font-bold text-navy-900">{r.customerName}</span>
                      <span className="text-xs text-amber-500">{'★'.repeat(r.rating)}</span>
                    </div>
                    {r.title && <p className="mt-1 text-sm font-semibold text-slate-800">{r.title}</p>}
                    <p className="mt-1 text-sm text-steel-600">{r.comment}</p>
                    {r.adminReply && (
                      <p className="mt-2 rounded-lg bg-navy-50 px-3 py-2 text-xs text-navy-800">
                        <strong>RentWheels Reply:</strong> {r.adminReply}
                      </p>
                    )}
                  </div>
                ))
              )}
            </div>
          </div>
        </div>

        {/* Right: Booking Card */}
        <div>
          <div className="rw-card sticky top-24 p-6 space-y-4">
            <h2 className="flex items-center gap-2 text-lg font-bold text-navy-900">
              <Calendar className="h-5 w-5 text-navy-700" /> Reserve This Vehicle
            </h2>

            <div>
              <label className="rw-label">Pickup Location</label>
              <select value={effectivePickupLoc} onChange={(e) => setPickupLocationId(e.target.value)} className="rw-input">
                {locations.map((l) => <option key={l.id} value={l.id}>{l.city} — {l.name}</option>)}
              </select>
            </div>
            <div>
              <label className="rw-label">Return Location</label>
              <select value={effectiveReturnLoc} onChange={(e) => setReturnLocationId(e.target.value)} className="rw-input">
                {locations.map((l) => <option key={l.id} value={l.id}>{l.city} — {l.name}</option>)}
              </select>
            </div>
            <div>
              <label className="rw-label">Pickup Date & Time</label>
              <input type="datetime-local" value={pickupDateTime} onChange={(e) => setPickupDateTime(e.target.value)} className="rw-input" />
            </div>
            <div>
              <label className="rw-label">Return Date & Time</label>
              <input type="datetime-local" value={returnDateTime} onChange={(e) => setReturnDateTime(e.target.value)} className="rw-input" />
            </div>

            <div>
              <label className="rw-label">Promo Coupon</label>
              <div className="flex gap-2">
                <input
                  value={couponCode}
                  onChange={(e) => setCouponCode(e.target.value.toUpperCase())}
                  placeholder="WELCOME10"
                  className="rw-input uppercase"
                />
                <button
                  type="button"
                  onClick={() => setAppliedCoupon(couponCode.trim())}
                  className="rw-btn-secondary shrink-0"
                >
                  <Tag className="h-4 w-4" /> Apply
                </button>
              </div>
              <p className="mt-1 text-[11px] text-steel-500">Try: WELCOME10, WEEKEND15, or FLAT500</p>
            </div>

            <div>
              <label className="rw-label">Notes (Optional)</label>
              <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Child seat, airport terminal gate..." className="rw-input" />
            </div>

            {priceError && (
              <div className="rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
                {extractErrorMessage(priceError)}
              </div>
            )}

            {price && (
              <div className="rounded-xl border border-steel-200 bg-steel-50 p-4 space-y-2 text-sm">
                <div className="flex justify-between text-steel-600">
                  <span>Duration</span>
                  <span className="font-medium text-navy-900">{price.billableDays}d {price.billableExtraHours}h</span>
                </div>
                <div className="flex justify-between text-steel-600">
                  <span>Base Rental</span>
                  <span>{formatINR(price.baseAmount)}</span>
                </div>
                {Number(price.seasonalAdjustment) > 0 && (
                  <div className="flex justify-between text-steel-600">
                    <span>Peak Demand ({price.seasonalMultiplier}x)</span>
                    <span>+{formatINR(price.seasonalAdjustment)}</span>
                  </div>
                )}
                {Number(price.discountAmount) > 0 && (
                  <div className="flex justify-between text-emerald-700 font-medium">
                    <span>Coupon ({price.couponCode})</span>
                    <span>-{formatINR(price.discountAmount)}</span>
                  </div>
                )}
                <div className="flex justify-between text-steel-600">
                  <span>GST ({Math.round(Number(price.taxRate) * 100)}%)</span>
                  <span>{formatINR(price.taxAmount)}</span>
                </div>
                <div className="flex justify-between text-steel-600">
                  <span>Security Deposit (Refundable)</span>
                  <span>{formatINR(price.securityDeposit)}</span>
                </div>
                <div className="border-t border-steel-200 pt-2 flex justify-between text-base font-extrabold text-navy-900">
                  <span>Total Payable</span>
                  <span>{formatINR(price.totalAmount)}</span>
                </div>
              </div>
            )}

            <button
              onClick={handleBookClick}
              disabled={createBookingMutation.isPending || Boolean(priceError) || vehicle.status === 'INACTIVE' || vehicle.status === 'UNDER_MAINTENANCE'}
              className="rw-btn-primary w-full py-3"
            >
              {createBookingMutation.isPending ? 'Locking vehicle...' : 'Proceed to Booking & Payment'}
            </button>
          </div>
        </div>
      </div>

      {/* Checkout Modal */}
      <Modal
        open={Boolean(checkoutBooking)}
        title={`Complete Payment — ${checkoutBooking?.bookingCode || ''}`}
        onClose={() => {
          setCheckoutBooking(null);
          setPaymentOrder(null);
          navigate('/customer/bookings');
        }}
      >
        {checkoutBooking && (
          <div className="space-y-5">
            <div className="rounded-xl bg-navy-50 p-4 text-sm text-navy-900">
              <p className="font-bold">{checkoutBooking.vehicleName}</p>
              <p className="text-xs text-steel-600 mt-1">
                {formatDateTime(checkoutBooking.pickupDateTime)} → {formatDateTime(checkoutBooking.returnDateTime)}
              </p>
              <p className="mt-3 text-2xl font-extrabold">{formatINR(checkoutBooking.totalAmount)}</p>
              <p className="text-[11px] text-steel-500">Order Ref: {paymentOrder?.providerOrderId || 'Initializing...'}</p>
            </div>

            <div>
              <label className="rw-label">Select Payment Method</label>
              <div className="grid grid-cols-3 gap-2">
                {['UPI', 'CARD', 'NETBANKING'].map((m) => (
                  <button
                    key={m}
                    type="button"
                    onClick={() => setPaymentMethod(m)}
                    className={`rounded-lg border px-3 py-2.5 text-sm font-semibold transition ${
                      paymentMethod === m
                        ? 'border-navy-900 bg-navy-900 text-white'
                        : 'border-steel-300 text-steel-700 hover:bg-steel-50'
                    }`}
                  >
                    {m}
                  </button>
                ))}
              </div>
            </div>

            <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-800 flex items-center gap-2">
              <CheckCircle2 className="h-4 w-4 shrink-0" />
              <span>Test/Mock Gateway enabled — server verifies HMAC-SHA256 signature and generates your PDF invoice instantly.</span>
            </div>

            <div className="flex gap-3">
              <button
                onClick={() => payMutation.mutate()}
                disabled={!paymentOrder || payMutation.isPending}
                className="rw-btn-primary flex-1 py-3"
              >
                <CreditCard className="h-4 w-4" />
                {payMutation.isPending ? 'Verifying Signature...' : `Pay ${formatINR(checkoutBooking.totalAmount)}`}
              </button>
              <button
                onClick={() => {
                  setCheckoutBooking(null);
                  setPaymentOrder(null);
                  navigate('/customer/bookings');
                }}
                className="rw-btn-secondary"
              >
                Pay Later
              </button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
