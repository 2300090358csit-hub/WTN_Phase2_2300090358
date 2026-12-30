import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  CalendarCheck, CarFront, CreditCard, FileText, Bell, Star, User, Download, Upload, XCircle, CheckCheck,
} from 'lucide-react';
import {
  bookingApi, notificationApi, paymentApi, reviewApi, userApi,
} from '@/services/endpoints';
import {
  EmptyState, Modal, PageHeader, StatCard, StatusBadge, useToast,
} from '@/components/common/ui';
import { extractErrorMessage, formatDateTime, formatINR } from '@/utils/format';
import type { BookingDto } from '@/types';

export function CustomerOverview() {
  const { data: bookings } = useQuery({ queryKey: ['my-bookings'], queryFn: () => bookingApi.myBookings(0, 50) });
  const { data: payments } = useQuery({ queryKey: ['my-payments'], queryFn: () => paymentApi.myPayments(0, 50) });
  const { data: docs = [] } = useQuery({ queryKey: ['my-docs'], queryFn: userApi.myDocuments });
  const { data: unread } = useQuery({ queryKey: ['notif-unread'], queryFn: notificationApi.unreadCount });

  const list = bookings?.content || [];
  const activeCount = list.filter((b) => ['CONFIRMED', 'PICKUP_READY', 'ACTIVE'].includes(b.status)).length;
  const totalSpent = (payments?.content || [])
    .filter((p) => p.status === 'SUCCEEDED')
    .reduce((sum, p) => sum + Number(p.amount), 0);

  return (
    <div>
      <PageHeader
        title="Customer Dashboard"
        subtitle="Manage your bookings, driving licence verification, payments, and invoices."
        action={<Link to="/vehicles" className="rw-btn-primary"><CarFront className="h-4 w-4" /> Browse Vehicles</Link>}
      />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Total Bookings" value={bookings?.totalElements ?? 0} icon={CalendarCheck} />
        <StatCard label="Active / Upcoming" value={activeCount} icon={CarFront} accent="green" />
        <StatCard label="Total Paid" value={formatINR(totalSpent)} icon={CreditCard} />
        <StatCard label="Unread Alerts" value={unread?.unreadCount ?? 0} icon={Bell} accent="amber" />
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-2">
        <div className="rw-card p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-bold text-navy-900">Recent Bookings</h2>
            <Link to="/customer/bookings" className="text-xs font-semibold text-navy-700 hover:underline">View all</Link>
          </div>
          {list.length === 0 ? (
            <p className="text-sm text-steel-500">No bookings yet. Book your first vehicle today!</p>
          ) : (
            <div className="space-y-3">
              {list.slice(0, 5).map((b) => (
                <div key={b.id} className="flex items-center justify-between rounded-lg border border-steel-100 p-3">
                  <div>
                    <p className="text-sm font-bold text-navy-900">{b.vehicleName}</p>
                    <p className="text-xs text-steel-500">{b.bookingCode} · {formatDateTime(b.pickupDateTime)}</p>
                  </div>
                  <div className="text-right">
                    <StatusBadge status={b.status} />
                    <p className="mt-1 text-xs font-bold text-navy-900">{formatINR(b.totalAmount)}</p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rw-card p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-bold text-navy-900">Verification Status</h2>
            <Link to="/customer/documents" className="text-xs font-semibold text-navy-700 hover:underline">Manage docs</Link>
          </div>
          {docs.length === 0 ? (
            <div className="rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
              Please upload your driving licence in <strong>My Documents</strong> before picking up a vehicle.
            </div>
          ) : (
            <div className="space-y-2.5">
              {docs.slice(0, 4).map((d) => (
                <div key={d.id} className="flex items-center justify-between rounded-lg border border-steel-100 p-3">
                  <div>
                    <p className="text-sm font-semibold text-navy-900">{d.documentType.replace(/_/g, ' ')}</p>
                    <p className="text-xs text-steel-500">{d.fileName}</p>
                  </div>
                  <StatusBadge status={d.verificationStatus} />
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export function CustomerBookingsPage({ activeOnly = false }: { activeOnly?: boolean }) {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [reviewBooking, setReviewBooking] = useState<BookingDto | null>(null);
  const [rating, setRating] = useState(5);
  const [reviewTitle, setReviewTitle] = useState('');
  const [reviewComment, setReviewComment] = useState('');

  const { data } = useQuery({ queryKey: ['my-bookings'], queryFn: () => bookingApi.myBookings(0, 50) });
  const bookings = (data?.content || []).filter((b) =>
    activeOnly ? ['CONFIRMED', 'PICKUP_READY', 'ACTIVE'].includes(b.status) : true
  );

  const cancelMut = useMutation({
    mutationFn: (id: number) => bookingApi.cancel(id, 'Cancelled by customer from dashboard'),
    onSuccess: () => { toast('Booking cancelled.'); qc.invalidateQueries({ queryKey: ['my-bookings'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const payMut = useMutation({
    mutationFn: async (booking: BookingDto) => {
      const order = await paymentApi.createOrder(booking.id, 'UPI', `PAY-${booking.id}`);
      return paymentApi.verify({
        orderId: order.providerOrderId,
        paymentId: `pay_mock_${order.paymentId}`,
        signature: order.mockSignatureHint || '',
        paymentMethod: 'UPI',
      });
    },
    onSuccess: () => {
      toast('Payment completed! Booking confirmed.');
      qc.invalidateQueries({ queryKey: ['my-bookings'] });
      qc.invalidateQueries({ queryKey: ['my-payments'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const reviewMut = useMutation({
    mutationFn: () =>
      reviewApi.create({
        bookingId: reviewBooking!.id,
        vehicleId: reviewBooking!.vehicleId,
        rating,
        title: reviewTitle,
        comment: reviewComment,
      }),
    onSuccess: () => {
      toast('Review submitted! Thank you.');
      setReviewBooking(null);
      setReviewTitle(''); setReviewComment('');
      qc.invalidateQueries({ queryKey: ['my-reviews'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader
        title={activeOnly ? 'Active & Upcoming Rentals' : 'My Bookings'}
        subtitle="Track status, complete pending payments, download PDF invoices, or leave reviews."
      />
      {bookings.length === 0 ? (
        <EmptyState
          icon={CalendarCheck}
          title="No bookings found"
          description="Once you reserve a vehicle, it will appear here with invoice and tracking details."
          action={<Link to="/vehicles" className="rw-btn-primary">Browse Fleet</Link>}
        />
      ) : (
        <div className="space-y-4">
          {bookings.map((b) => (
            <div key={b.id} className="rw-card p-5 flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="text-xs font-bold text-steel-500">{b.bookingCode}</span>
                  <StatusBadge status={b.status} />
                </div>
                <h3 className="mt-1 text-lg font-bold text-navy-900">{b.vehicleName} <span className="text-xs font-normal text-steel-500">({b.vehicleRegistration})</span></h3>
                <p className="mt-1 text-xs text-steel-600">
                  {formatDateTime(b.pickupDateTime)} → {formatDateTime(b.returnDateTime)}
                </p>
                {b.cancellationFee > 0 && (
                  <p className="mt-1 text-xs text-red-600">Cancellation Fee: {formatINR(b.cancellationFee)}</p>
                )}
              </div>

              <div className="flex flex-col items-start gap-2 md:items-end">
                <p className="text-xl font-extrabold text-navy-900">{formatINR(b.finalSettlementAmount || b.totalAmount)}</p>
                <div className="flex flex-wrap gap-2">
                  {b.status === 'AWAITING_PAYMENT' && (
                    <button onClick={() => payMut.mutate(b)} disabled={payMut.isPending} className="rw-btn-primary py-1.5 text-xs">
                      <CreditCard className="h-3.5 w-3.5" /> Pay Now
                    </button>
                  )}
                  {['CONFIRMED', 'PICKUP_READY', 'ACTIVE', 'COMPLETED'].includes(b.status) && (
                    <button
                      onClick={() => paymentApi.downloadInvoicePdf(b.id).catch((e) => toast(extractErrorMessage(e), 'error'))}
                      className="rw-btn-secondary py-1.5 text-xs"
                    >
                      <Download className="h-3.5 w-3.5" /> Invoice PDF
                    </button>
                  )}
                  {b.status === 'COMPLETED' && (
                    <button onClick={() => setReviewBooking(b)} className="rw-btn-secondary py-1.5 text-xs">
                      <Star className="h-3.5 w-3.5" /> Rate Ride
                    </button>
                  )}
                  {['PENDING', 'AWAITING_PAYMENT', 'CONFIRMED', 'PICKUP_READY'].includes(b.status) && (
                    <button
                      onClick={() => cancelMut.mutate(b.id)}
                      disabled={cancelMut.isPending}
                      className="rw-btn-danger py-1.5 text-xs"
                    >
                      <XCircle className="h-3.5 w-3.5" /> Cancel
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      <Modal open={Boolean(reviewBooking)} title={`Review ${reviewBooking?.vehicleName || ''}`} onClose={() => setReviewBooking(null)}>
        <div className="space-y-4">
          <div>
            <label className="rw-label">Rating</label>
            <div className="flex gap-2">
              {[1, 2, 3, 4, 5].map((n) => (
                <button
                  key={n}
                  type="button"
                  onClick={() => setRating(n)}
                  className={`h-10 w-10 rounded-lg border font-bold ${rating >= n ? 'border-amber-500 bg-amber-50 text-amber-600' : 'border-steel-300 text-steel-400'}`}
                >
                  ★
                </button>
              ))}
            </div>
          </div>
          <div><label className="rw-label">Title</label><input value={reviewTitle} onChange={(e) => setReviewTitle(e.target.value)} className="rw-input" placeholder="Great weekend drive" /></div>
          <div><label className="rw-label">Comment</label><textarea value={reviewComment} onChange={(e) => setReviewComment(e.target.value)} rows={3} className="rw-input" placeholder="Share your experience..." /></div>
          <button onClick={() => reviewMut.mutate()} disabled={reviewMut.isPending} className="rw-btn-primary w-full">Submit Review</button>
        </div>
      </Modal>
    </div>
  );
}

export function CustomerPaymentsPage() {
  const { data } = useQuery({ queryKey: ['my-payments'], queryFn: () => paymentApi.myPayments(0, 50) });
  const rows = data?.content || [];
  return (
    <div>
      <PageHeader title="Payment History" subtitle="All transactions and refundable deposits." />
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Reference</th><th className="p-4">Booking</th><th className="p-4">Method</th><th className="p-4">Amount</th><th className="p-4">Status</th><th className="p-4">Date</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {rows.length === 0 ? (
              <tr><td colSpan={6} className="p-8 text-center text-steel-500">No payments recorded yet.</td></tr>
            ) : rows.map((p) => (
              <tr key={p.id}>
                <td className="p-4 font-semibold text-navy-900">{p.paymentReference}</td>
                <td className="p-4">{p.bookingCode}</td>
                <td className="p-4">{p.paymentMethod || '—'}</td>
                <td className="p-4 font-bold">{formatINR(p.amount)}</td>
                <td className="p-4"><StatusBadge status={p.status} /></td>
                <td className="p-4 text-xs text-steel-500">{formatDateTime(p.paidAt || p.createdAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function CustomerReviewsPage() {
  const { data = [] } = useQuery({ queryKey: ['my-reviews'], queryFn: reviewApi.myReviews });
  return (
    <div>
      <PageHeader title="My Reviews" subtitle="Feedback you have shared for completed rides." />
      {data.length === 0 ? (
        <EmptyState icon={Star} title="No reviews yet" description="Complete a trip to submit your first review." />
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {data.map((r) => (
            <div key={r.id} className="rw-card p-5">
              <div className="flex justify-between">
                <span className="text-amber-500 font-bold">{'★'.repeat(r.rating)}</span>
                <StatusBadge status={r.status} />
              </div>
              <h3 className="mt-2 font-bold text-navy-900">{r.title || 'Vehicle Review'}</h3>
              <p className="mt-1 text-sm text-steel-600">{r.comment}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function CustomerDocumentsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [docType, setDocType] = useState('DRIVING_LICENCE_FRONT');
  const [docNumber, setDocNumber] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const { data: docs = [] } = useQuery({ queryKey: ['my-docs'], queryFn: userApi.myDocuments });

  const uploadMut = useMutation({
    mutationFn: () => userApi.uploadDocument(docType, docNumber, file!),
    onSuccess: () => {
      toast('Document uploaded for verification.');
      setFile(null); setDocNumber('');
      qc.invalidateQueries({ queryKey: ['my-docs'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader title="My Documents" subtitle="Upload your driving licence and government ID for quick pickup verification." />
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rw-card p-5 space-y-4">
          <h3 className="text-base font-bold text-navy-900">Upload New Document</h3>
          <div>
            <label className="rw-label">Document Type</label>
            <select value={docType} onChange={(e) => setDocType(e.target.value)} className="rw-input">
              <option value="DRIVING_LICENCE_FRONT">Driving Licence (Front)</option>
              <option value="DRIVING_LICENCE_BACK">Driving Licence (Back)</option>
              <option value="GOVERNMENT_ID">Government ID (Aadhaar/Passport)</option>
              <option value="ADDRESS_PROOF">Address Proof</option>
            </select>
          </div>
          <div>
            <label className="rw-label">Document Number</label>
            <input value={docNumber} onChange={(e) => setDocNumber(e.target.value)} placeholder="KA01-2020-0012345" className="rw-input" />
          </div>
          <div>
            <label className="rw-label">File (JPEG, PNG, WEBP, PDF · Max 5MB)</label>
            <input type="file" accept="image/*,.pdf" onChange={(e) => setFile(e.target.files?.[0] || null)} className="rw-input" />
          </div>
          <button onClick={() => uploadMut.mutate()} disabled={!file || uploadMut.isPending} className="rw-btn-primary w-full">
            <Upload className="h-4 w-4" /> {uploadMut.isPending ? 'Uploading...' : 'Upload Document'}
          </button>
        </div>

        <div className="lg:col-span-2 rw-card p-5">
          <h3 className="text-base font-bold text-navy-900 mb-4">Uploaded Documents</h3>
          {docs.length === 0 ? (
            <p className="text-sm text-steel-500">No documents uploaded yet.</p>
          ) : (
            <div className="space-y-3">
              {docs.map((d) => (
                <div key={d.id} className="flex items-center justify-between rounded-lg border border-steel-200 p-3">
                  <div className="flex items-center gap-3">
                    <FileText className="h-5 w-5 text-navy-700" />
                    <div>
                      <p className="text-sm font-bold text-navy-900">{d.documentType.replace(/_/g, ' ')}</p>
                      <p className="text-xs text-steel-500">{d.fileName} · {d.documentNumber || 'No number'}</p>
                      {d.rejectionReason && <p className="text-xs text-red-600 mt-0.5">Reason: {d.rejectionReason}</p>}
                    </div>
                  </div>
                  <StatusBadge status={d.verificationStatus} />
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export function CustomerNotificationsPage() {
  const qc = useQueryClient();
  const { data } = useQuery({ queryKey: ['my-notifs'], queryFn: () => notificationApi.mine(0, 40) });
  const list = data?.content || [];

  const readOne = useMutation({
    mutationFn: (id: number) => notificationApi.markRead(id),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['my-notifs'] }); qc.invalidateQueries({ queryKey: ['notif-unread'] }); },
  });
  const readAll = useMutation({
    mutationFn: () => notificationApi.markAllRead(),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['my-notifs'] }); qc.invalidateQueries({ queryKey: ['notif-unread'] }); },
  });

  return (
    <div>
      <PageHeader
        title="Notifications"
        subtitle="Booking confirmations, payment alerts, and document verification updates."
        action={
          <button onClick={() => readAll.mutate()} className="rw-btn-secondary py-2 text-xs">
            <CheckCheck className="h-4 w-4" /> Mark All Read
          </button>
        }
      />
      {list.length === 0 ? (
        <EmptyState icon={Bell} title="All caught up!" description="You have no notifications right now." />
      ) : (
        <div className="space-y-3">
          {list.map((n) => (
            <div
              key={n.id}
              className={`rw-card p-4 flex items-start justify-between gap-4 ${n.read ? 'opacity-75' : 'border-navy-300 bg-navy-50/40'}`}
            >
              <div>
                <p className="text-sm font-bold text-navy-900">{n.title}</p>
                <p className="mt-0.5 text-sm text-steel-600">{n.message}</p>
                <p className="mt-1 text-[11px] text-steel-400">{formatDateTime(n.createdAt)}</p>
              </div>
              {!n.read && (
                <button onClick={() => readOne.mutate(n.id)} className="text-xs font-semibold text-navy-700 hover:underline shrink-0">
                  Mark read
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function CustomerProfilePage() {
  const { toast } = useToast();
  const { data: profile, refetch } = useQuery({ queryKey: ['my-profile'], queryFn: userApi.getMyProfile });
  const [form, setForm] = useState<Record<string, string>>({});

  const val = (k: string, fallback = '') => form[k] ?? ((profile as unknown as Record<string, string>)?.[k] || fallback);

  const saveMut = useMutation({
    mutationFn: () =>
      userApi.updateMyProfile({
        fullName: val('fullName'),
        phone: val('phone'),
        address: val('address'),
        city: val('city'),
        state: val('state'),
        postalCode: val('postalCode'),
        licenceNumber: val('licenceNumber'),
        licenceExpiry: val('licenceExpiry') || undefined,
        emergencyContactName: val('emergencyContactName'),
        emergencyContactPhone: val('emergencyContactPhone'),
      }),
    onSuccess: () => { toast('Profile saved successfully.'); refetch(); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader title="Profile Settings" subtitle="Update your personal details and driving licence info." />
      <div className="rw-card max-w-3xl p-6 space-y-5">
        <div className="flex items-center justify-between border-b border-steel-100 pb-4">
          <div className="flex items-center gap-3">
            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-navy-900 text-white"><User className="h-6 w-6" /></div>
            <div>
              <p className="font-bold text-navy-900">{profile?.fullName}</p>
              <p className="text-xs text-steel-500">{profile?.email}</p>
            </div>
          </div>
          {profile && <StatusBadge status={profile.verificationStatus} />}
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          {[
            ['fullName', 'Full Name'],
            ['phone', 'Phone'],
            ['address', 'Address'],
            ['city', 'City'],
            ['state', 'State'],
            ['postalCode', 'Postal Code'],
            ['licenceNumber', 'Driving Licence Number'],
            ['licenceExpiry', 'Licence Expiry (YYYY-MM-DD)'],
            ['emergencyContactName', 'Emergency Contact Name'],
            ['emergencyContactPhone', 'Emergency Contact Phone'],
          ].map(([key, label]) => (
            <div key={key}>
              <label className="rw-label">{label}</label>
              <input
                type={key === 'licenceExpiry' ? 'date' : 'text'}
                value={val(key)}
                onChange={(e) => setForm((f) => ({ ...f, [key]: e.target.value }))}
                className="rw-input"
              />
            </div>
          ))}
        </div>

        <button onClick={() => saveMut.mutate()} disabled={saveMut.isPending} className="rw-btn-primary">
          {saveMut.isPending ? 'Saving...' : 'Save Profile Changes'}
        </button>
      </div>
    </div>
  );
}
