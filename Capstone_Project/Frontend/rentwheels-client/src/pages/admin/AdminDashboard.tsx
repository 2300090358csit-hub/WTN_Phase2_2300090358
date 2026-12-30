import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, PieChart, Pie, Cell, CartesianGrid,
} from 'recharts';
import {
  Users, CarFront, CalendarCheck, IndianRupee, Download, Plus, CheckCircle, XCircle, Wrench, Trash2,
} from 'lucide-react';
import {
  authApi, bookingApi, maintenanceApi, paymentApi, reportApi, reviewApi, userApi, vehicleApi,
} from '@/services/endpoints';
import { Modal, PageHeader, StatCard, StatusBadge, useToast } from '@/components/common/ui';
import { extractErrorMessage, formatDateTime, formatINR } from '@/utils/format';

const CHART_COLORS = ['#0f1f3d', '#16a34a', '#2563eb', '#d97706', '#dc2626', '#64748b'];

export function AdminOverview() {
  const { toast } = useToast();
  const { data: report } = useQuery({ queryKey: ['admin-dashboard'], queryFn: reportApi.dashboard });
  const { data: bookings } = useQuery({ queryKey: ['admin-bookings'], queryFn: () => bookingApi.allBookings(undefined, 0, 10) });

  const fleet = (report?.fleet || {}) as Record<string, number>;
  const bk = (report?.bookings || {}) as Record<string, number>;
  const rev = (report?.revenue || {}) as Record<string, number>;
  const users = (report?.users || {}) as Record<string, number>;

  const fleetChart = [
    { name: 'Available', value: Number(fleet.availableVehicles || 0) },
    { name: 'Reserved', value: Number(fleet.reservedVehicles || 0) },
    { name: 'Rented', value: Number(fleet.rentedVehicles || 0) },
    { name: 'Maintenance', value: Number(fleet.maintenanceVehicles || 0) },
  ];

  const bookingChart = [
    { name: 'Awaiting', count: Number(bk.AWAITING_PAYMENT || 0) },
    { name: 'Confirmed', count: Number(bk.CONFIRMED || 0) },
    { name: 'Active', count: Number(bk.ACTIVE || 0) },
    { name: 'Completed', count: Number(bk.COMPLETED || 0) },
    { name: 'Cancelled', count: Number(bk.CANCELLED || 0) },
  ];

  return (
    <div>
      <PageHeader
        title="Admin Analytics & Overview"
        subtitle="Real-time metrics across vehicles, bookings, revenue, and fleet health."
        action={
          <>
            <button onClick={() => reportApi.downloadExport('/reports/export/bookings.csv', 'rentwheels-bookings.csv', 'text/csv').catch((e) => toast(extractErrorMessage(e), 'error'))} className="rw-btn-secondary py-2 text-xs">
              <Download className="h-3.5 w-3.5" /> Bookings CSV
            </button>
            <button onClick={() => reportApi.downloadExport('/reports/export/revenue.csv', 'rentwheels-revenue.csv', 'text/csv').catch((e) => toast(extractErrorMessage(e), 'error'))} className="rw-btn-secondary py-2 text-xs">
              <Download className="h-3.5 w-3.5" /> Revenue CSV
            </button>
            <button onClick={() => reportApi.downloadExport('/reports/export/summary.pdf', 'rentwheels-executive-report.pdf', 'application/pdf').catch((e) => toast(extractErrorMessage(e), 'error'))} className="rw-btn-primary py-2 text-xs">
              <Download className="h-3.5 w-3.5" /> Executive PDF
            </button>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Net Revenue" value={formatINR(rev.netRevenue)} subtext={`Gross: ${formatINR(rev.grossRevenue)}`} icon={IndianRupee} accent="green" />
        <StatCard label="Total Bookings" value={bk.totalBookings ?? 0} subtext={`Active: ${bk.ACTIVE ?? 0}`} icon={CalendarCheck} />
        <StatCard label="Active Fleet" value={fleet.totalVehicles ?? 0} subtext={`Available: ${fleet.availableVehicles ?? 0}`} icon={CarFront} accent="navy" />
        <StatCard label="Total Users" value={users.totalUsers ?? 0} subtext={`Customers: ${users.totalCustomers ?? 0}`} icon={Users} accent="amber" />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <div className="rw-card p-5">
          <h3 className="text-base font-bold text-navy-900 mb-4">Bookings by Status</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={bookingChart}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="name" tick={{ fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                <Tooltip />
                <Bar dataKey="count" fill="#0f1f3d" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rw-card p-5">
          <h3 className="text-base font-bold text-navy-900 mb-4">Fleet Status Distribution</h3>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={fleetChart} dataKey="value" nameKey="name" cx="50%" cy="50%" innerRadius={55} outerRadius={85} paddingAngle={3}>
                  {fleetChart.map((_, i) => <Cell key={i} fill={CHART_COLORS[i % CHART_COLORS.length]} />)}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="mt-6 rw-card p-5 overflow-x-auto">
        <h3 className="text-base font-bold text-navy-900 mb-4">Recent Bookings</h3>
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 text-xs font-bold uppercase text-steel-500">
            <tr><th className="py-2.5 pr-4">Code</th><th className="py-2.5 pr-4">Customer</th><th className="py-2.5 pr-4">Vehicle</th><th className="py-2.5 pr-4">Total</th><th className="py-2.5">Status</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(bookings?.content || []).slice(0, 6).map((b) => (
              <tr key={b.id}>
                <td className="py-3 pr-4 font-semibold text-navy-900">{b.bookingCode}</td>
                <td className="py-3 pr-4">{b.customerName}</td>
                <td className="py-3 pr-4">{b.vehicleName}</td>
                <td className="py-3 pr-4 font-semibold">{formatINR(b.totalAmount)}</td>
                <td className="py-3"><StatusBadge status={b.status} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminVehiclesPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [open, setOpen] = useState(false);
  const { data } = useQuery({ queryKey: ['admin-vehicles'], queryFn: () => vehicleApi.search({ includeInactive: true, size: 100 }) });
  const { data: categories = [] } = useQuery({ queryKey: ['categories'], queryFn: () => vehicleApi.categories(true) });
  const { data: locations = [] } = useQuery({ queryKey: ['locations'], queryFn: () => vehicleApi.locations(true) });

  const [form, setForm] = useState({
    name: '', brand: '', model: '', registrationNumber: '', categoryId: '', locationId: '',
    fuelType: 'PETROL', transmission: 'AUTOMATIC', seatingCapacity: 5, modelYear: 2024,
    pricePerHour: 199, pricePerDay: 1999, securityDeposit: 4000, mileageLimitPerDay: 250,
    extraKmCharge: 12, odometerKm: 0, description: '', imageUrl: '', featured: false,
  });

  const createMut = useMutation({
    mutationFn: () =>
      vehicleApi.create({
        ...form,
        categoryId: Number(form.categoryId || categories[0]?.id),
        locationId: Number(form.locationId || locations[0]?.id),
        imageUrls: form.imageUrl ? [form.imageUrl] : [],
      }),
    onSuccess: () => {
      toast('Vehicle added to fleet.');
      setOpen(false);
      qc.invalidateQueries({ queryKey: ['admin-vehicles'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const statusMut = useMutation({
    mutationFn: ({ id, status }: { id: number; status: string }) => vehicleApi.updateStatus(id, status),
    onSuccess: () => { toast('Status updated.'); qc.invalidateQueries({ queryKey: ['admin-vehicles'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader
        title="Vehicle Management"
        subtitle="Add, monitor status, and manage your rental fleet."
        action={<button onClick={() => setOpen(true)} className="rw-btn-primary"><Plus className="h-4 w-4" /> Add Vehicle</button>}
      />
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Vehicle</th><th className="p-4">Reg No.</th><th className="p-4">Category</th><th className="p-4">Location</th><th className="p-4">Rate/Day</th><th className="p-4">Status</th><th className="p-4">Change Status</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(data?.content || []).map((v) => (
              <tr key={v.id}>
                <td className="p-4 font-bold text-navy-900">{v.name}</td>
                <td className="p-4 text-xs">{v.registrationNumber}</td>
                <td className="p-4">{v.category.name}</td>
                <td className="p-4">{v.location.city}</td>
                <td className="p-4 font-semibold">{formatINR(v.pricePerDay)}</td>
                <td className="p-4"><StatusBadge status={v.status} /></td>
                <td className="p-4">
                  <select
                    value={v.status}
                    onChange={(e) => statusMut.mutate({ id: v.id, status: e.target.value })}
                    className="rounded-md border border-steel-300 px-2 py-1 text-xs"
                  >
                    {['AVAILABLE', 'RESERVED', 'RENTED', 'UNDER_MAINTENANCE', 'INACTIVE'].map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={open} title="Add New Vehicle" onClose={() => setOpen(false)} maxWidth="max-w-2xl">
        <div className="grid gap-3 sm:grid-cols-2">
          <div><label className="rw-label">Display Name</label><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} className="rw-input" /></div>
          <div><label className="rw-label">Registration No.</label><input value={form.registrationNumber} onChange={(e) => setForm({ ...form, registrationNumber: e.target.value })} className="rw-input" /></div>
          <div><label className="rw-label">Brand</label><input value={form.brand} onChange={(e) => setForm({ ...form, brand: e.target.value })} className="rw-input" /></div>
          <div><label className="rw-label">Model</label><input value={form.model} onChange={(e) => setForm({ ...form, model: e.target.value })} className="rw-input" /></div>
          <div>
            <label className="rw-label">Category</label>
            <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} className="rw-input">
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          <div>
            <label className="rw-label">Location</label>
            <select value={form.locationId} onChange={(e) => setForm({ ...form, locationId: e.target.value })} className="rw-input">
              {locations.map((l) => <option key={l.id} value={l.id}>{l.city} — {l.name}</option>)}
            </select>
          </div>
          <div><label className="rw-label">Price/Hour (₹)</label><input type="number" value={form.pricePerHour} onChange={(e) => setForm({ ...form, pricePerHour: Number(e.target.value) })} className="rw-input" /></div>
          <div><label className="rw-label">Price/Day (₹)</label><input type="number" value={form.pricePerDay} onChange={(e) => setForm({ ...form, pricePerDay: Number(e.target.value) })} className="rw-input" /></div>
          <div><label className="rw-label">Security Deposit (₹)</label><input type="number" value={form.securityDeposit} onChange={(e) => setForm({ ...form, securityDeposit: Number(e.target.value) })} className="rw-input" /></div>
          <div><label className="rw-label">Seats</label><input type="number" value={form.seatingCapacity} onChange={(e) => setForm({ ...form, seatingCapacity: Number(e.target.value) })} className="rw-input" /></div>
          <div className="sm:col-span-2"><label className="rw-label">Image URL</label><input value={form.imageUrl} onChange={(e) => setForm({ ...form, imageUrl: e.target.value })} placeholder="https://..." className="rw-input" /></div>
          <div className="sm:col-span-2"><label className="rw-label">Description</label><textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={2} className="rw-input" /></div>
        </div>
        <button onClick={() => createMut.mutate()} disabled={createMut.isPending} className="rw-btn-primary w-full mt-5">Save Vehicle</button>
      </Modal>
    </div>
  );
}

export function AdminBookingsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [filter, setFilter] = useState('');
  const { data } = useQuery({ queryKey: ['admin-bookings', filter], queryFn: () => bookingApi.allBookings(filter || undefined, 0, 50) });

  const approveMut = useMutation({
    mutationFn: (id: number) => bookingApi.approve(id),
    onSuccess: () => { toast('Booking marked pickup ready.'); qc.invalidateQueries({ queryKey: ['admin-bookings'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });
  const rejectMut = useMutation({
    mutationFn: (id: number) => bookingApi.reject(id, 'Rejected by administrator'),
    onSuccess: () => { toast('Booking rejected.'); qc.invalidateQueries({ queryKey: ['admin-bookings'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader
        title="Booking Management"
        subtitle="Approve, reject, and inspect every booking across the platform."
        action={
          <select value={filter} onChange={(e) => setFilter(e.target.value)} className="rw-input w-48 py-2">
            <option value="">All Statuses</option>
            {['AWAITING_PAYMENT', 'CONFIRMED', 'PICKUP_READY', 'ACTIVE', 'COMPLETED', 'CANCELLED', 'REJECTED'].map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
        }
      />
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Code</th><th className="p-4">Customer</th><th className="p-4">Vehicle</th><th className="p-4">Window</th><th className="p-4">Total</th><th className="p-4">Status</th><th className="p-4">Actions</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(data?.content || []).map((b) => (
              <tr key={b.id}>
                <td className="p-4 font-bold text-navy-900">{b.bookingCode}</td>
                <td className="p-4">{b.customerName}<p className="text-xs text-steel-500">{b.customerEmail}</p></td>
                <td className="p-4">{b.vehicleName}</td>
                <td className="p-4 text-xs text-steel-600">{formatDateTime(b.pickupDateTime)}<br />{formatDateTime(b.returnDateTime)}</td>
                <td className="p-4 font-semibold">{formatINR(b.finalSettlementAmount || b.totalAmount)}</td>
                <td className="p-4"><StatusBadge status={b.status} /></td>
                <td className="p-4 flex gap-1.5">
                  {b.status === 'CONFIRMED' && (
                    <button onClick={() => approveMut.mutate(b.id)} className="rw-btn-secondary py-1 px-2 text-xs text-emerald-700"><CheckCircle className="h-3.5 w-3.5" /></button>
                  )}
                  {['AWAITING_PAYMENT', 'CONFIRMED'].includes(b.status) && (
                    <button onClick={() => rejectMut.mutate(b.id)} className="rw-btn-danger py-1 px-2 text-xs"><XCircle className="h-3.5 w-3.5" /></button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminDocumentsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data } = useQuery({ queryKey: ['admin-docs'], queryFn: () => userApi.listDocuments(undefined, 0, 50) });

  const verifyMut = useMutation({
    mutationFn: ({ id, status }: { id: number; status: 'VERIFIED' | 'REJECTED' }) =>
      userApi.verifyDocument(id, status, status === 'REJECTED' ? 'Document unclear or expired' : undefined),
    onSuccess: () => { toast('Document status updated.'); qc.invalidateQueries({ queryKey: ['admin-docs'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader title="Document Verification" subtitle="Verify customer driving licences and identity proofs." />
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">User ID</th><th className="p-4">Type</th><th className="p-4">Number</th><th className="p-4">File</th><th className="p-4">Status</th><th className="p-4">Action</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(data?.content || []).map((d) => (
              <tr key={d.id}>
                <td className="p-4 font-semibold">#{d.userId}</td>
                <td className="p-4">{d.documentType.replace(/_/g, ' ')}</td>
                <td className="p-4">{d.documentNumber || '—'}</td>
                <td className="p-4 text-xs">{d.fileName}</td>
                <td className="p-4"><StatusBadge status={d.verificationStatus} /></td>
                <td className="p-4 flex gap-2">
                  <button onClick={() => verifyMut.mutate({ id: d.id, status: 'VERIFIED' })} className="rw-btn-secondary py-1 px-2.5 text-xs text-emerald-700">Verify</button>
                  <button onClick={() => verifyMut.mutate({ id: d.id, status: 'REJECTED' })} className="rw-btn-danger py-1 px-2.5 text-xs">Reject</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminPaymentsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data } = useQuery({ queryKey: ['admin-payments'], queryFn: () => paymentApi.allPayments(0, 50) });
  const { data: refunds = [] } = useQuery({ queryKey: ['admin-refunds'], queryFn: paymentApi.refunds });

  const refundMut = useMutation({
    mutationFn: ({ id, amount }: { id: number; amount: number }) =>
      paymentApi.issueRefund({ paymentId: id, amount, reason: 'Admin issued refund' }),
    onSuccess: () => {
      toast('Refund processed.');
      qc.invalidateQueries({ queryKey: ['admin-payments'] });
      qc.invalidateQueries({ queryKey: ['admin-refunds'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Payments & Refunds" subtitle="Monitor captured revenue and process refunds." />
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Payment Ref</th><th className="p-4">Booking</th><th className="p-4">Customer</th><th className="p-4">Amount</th><th className="p-4">Status</th><th className="p-4">Refund</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(data?.content || []).map((p) => (
              <tr key={p.id}>
                <td className="p-4 font-bold text-navy-900">{p.paymentReference}</td>
                <td className="p-4">{p.bookingCode}</td>
                <td className="p-4">{p.customerName || `#${p.customerId}`}</td>
                <td className="p-4 font-semibold">{formatINR(p.amount)}</td>
                <td className="p-4"><StatusBadge status={p.status} /></td>
                <td className="p-4">
                  {p.status === 'SUCCEEDED' && (
                    <button onClick={() => refundMut.mutate({ id: p.id, amount: Number(p.amount) })} className="rw-btn-secondary py-1 px-2.5 text-xs">
                      Issue Refund
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {refunds.length > 0 && (
        <div className="rw-card p-5">
          <h3 className="text-base font-bold text-navy-900 mb-3">Processed Refunds ({refunds.length})</h3>
          <div className="space-y-2 text-sm">
            {refunds.map((r) => (
              <div key={r.id} className="flex justify-between rounded-lg border border-steel-100 p-3">
                <span><strong>{r.refundReference}</strong> · Payment #{r.paymentId} — {r.reason}</span>
                <span className="font-bold text-navy-900">{formatINR(r.amount)}</span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

export function AdminUsersPage({ roleFilter = 'CUSTOMER' }: { roleFilter?: 'CUSTOMER' | 'STAFF' }) {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [open, setOpen] = useState(false);
  const [staffForm, setStaffForm] = useState({ fullName: '', email: '', phone: '', password: '', role: 'STAFF' });
  const { data } = useQuery({ queryKey: ['admin-users', roleFilter], queryFn: () => authApi.listUsers(roleFilter, 0, 50) });

  const toggleMut = useMutation({
    mutationFn: ({ id, active }: { id: number; active: boolean }) => authApi.updateUserStatus(id, active),
    onSuccess: () => { toast('User status updated.'); qc.invalidateQueries({ queryKey: ['admin-users'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const createStaffMut = useMutation({
    mutationFn: () => authApi.createStaff(staffForm),
    onSuccess: () => {
      toast('Staff account created.');
      setOpen(false);
      qc.invalidateQueries({ queryKey: ['admin-users'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div>
      <PageHeader
        title={roleFilter === 'STAFF' ? 'Staff Management' : 'Customer Management'}
        subtitle={`Manage ${roleFilter.toLowerCase()} accounts and access status.`}
        action={roleFilter === 'STAFF' && <button onClick={() => setOpen(true)} className="rw-btn-primary"><Plus className="h-4 w-4" /> Add Staff</button>}
      />
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Name</th><th className="p-4">Email</th><th className="p-4">Phone</th><th className="p-4">Role</th><th className="p-4">Status</th><th className="p-4">Action</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {(data?.content || []).map((u) => (
              <tr key={u.id}>
                <td className="p-4 font-bold text-navy-900">{u.fullName}</td>
                <td className="p-4">{u.email}</td>
                <td className="p-4">{u.phone || '—'}</td>
                <td className="p-4"><StatusBadge status={u.role} /></td>
                <td className="p-4"><StatusBadge status={u.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                <td className="p-4">
                  <button onClick={() => toggleMut.mutate({ id: u.id, active: !u.active })} className="rw-btn-secondary py-1 px-2.5 text-xs">
                    {u.active ? 'Deactivate' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Modal open={open} title="Create Staff Account" onClose={() => setOpen(false)}>
        <div className="space-y-3">
          <div><label className="rw-label">Full Name</label><input value={staffForm.fullName} onChange={(e) => setStaffForm({ ...staffForm, fullName: e.target.value })} className="rw-input" /></div>
          <div><label className="rw-label">Email</label><input value={staffForm.email} onChange={(e) => setStaffForm({ ...staffForm, email: e.target.value })} className="rw-input" /></div>
          <div><label className="rw-label">Phone</label><input value={staffForm.phone} onChange={(e) => setStaffForm({ ...staffForm, phone: e.target.value })} className="rw-input" /></div>
          <div><label className="rw-label">Temporary Password</label><input type="password" value={staffForm.password} onChange={(e) => setStaffForm({ ...staffForm, password: e.target.value })} className="rw-input" /></div>
          <button onClick={() => createStaffMut.mutate()} className="rw-btn-primary w-full">Create Staff</button>
        </div>
      </Modal>
    </div>
  );
}

export function AdminCouponsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const [form, setForm] = useState({ code: '', description: '', discountType: 'PERCENTAGE', discountValue: 10, minOrderAmount: 500, maxDiscountAmount: 1000 });
  const { data: coupons = [] } = useQuery({ queryKey: ['admin-coupons'], queryFn: bookingApi.coupons });

  const createMut = useMutation({
    mutationFn: () =>
      bookingApi.createCoupon({
        ...form,
        discountType: form.discountType as 'PERCENTAGE' | 'FIXED',
        validFrom: new Date().toISOString().slice(0, 19),
        validTo: new Date(Date.now() + 90 * 86400_000).toISOString().slice(0, 19),
        usageLimit: 500,
        active: true,
      }),
    onSuccess: () => { toast('Coupon created.'); qc.invalidateQueries({ queryKey: ['admin-coupons'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const delMut = useMutation({
    mutationFn: (id: number) => bookingApi.deleteCoupon(id),
    onSuccess: () => { toast('Coupon deleted.'); qc.invalidateQueries({ queryKey: ['admin-coupons'] }); },
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Coupons & Promotions" subtitle="Create promotional discount codes validated strictly on the backend." />
      <div className="rw-card p-5 grid gap-3 sm:grid-cols-6">
        <input value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value.toUpperCase() })} placeholder="CODE" className="rw-input uppercase" />
        <select value={form.discountType} onChange={(e) => setForm({ ...form, discountType: e.target.value })} className="rw-input">
          <option value="PERCENTAGE">Percent</option><option value="FIXED">Fixed ₹</option>
        </select>
        <input type="number" value={form.discountValue} onChange={(e) => setForm({ ...form, discountValue: Number(e.target.value) })} placeholder="Value" className="rw-input" />
        <input type="number" value={form.minOrderAmount} onChange={(e) => setForm({ ...form, minOrderAmount: Number(e.target.value) })} placeholder="Min ₹" className="rw-input" />
        <input value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Description" className="rw-input" />
        <button onClick={() => createMut.mutate()} className="rw-btn-primary"><Plus className="h-4 w-4" /> Add</button>
      </div>
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Code</th><th className="p-4">Discount</th><th className="p-4">Min Order</th><th className="p-4">Used</th><th className="p-4">Action</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {coupons.map((c) => (
              <tr key={c.id}>
                <td className="p-4 font-bold text-navy-900">{c.code}</td>
                <td className="p-4">{c.discountType === 'PERCENTAGE' ? `${c.discountValue}%` : formatINR(c.discountValue)}</td>
                <td className="p-4">{formatINR(c.minOrderAmount)}</td>
                <td className="p-4">{c.usedCount} / {c.usageLimit}</td>
                <td className="p-4"><button onClick={() => delMut.mutate(c.id)} className="text-red-600 hover:underline"><Trash2 className="h-4 w-4" /></button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminMaintenancePage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data: records = [] } = useQuery({ queryKey: ['maintenance'], queryFn: () => maintenanceApi.list() });
  const [form, setForm] = useState({ vehicleId: 1, title: '', maintenanceType: 'ROUTINE_SERVICE', cost: 1500, serviceDate: new Date().toISOString().slice(0, 10) });

  const addMut = useMutation({
    mutationFn: () => maintenanceApi.create({ ...form, status: 'IN_PROGRESS' }),
    onSuccess: () => { toast('Maintenance ticket created.'); qc.invalidateQueries({ queryKey: ['maintenance'] }); },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const doneMut = useMutation({
    mutationFn: (id: number) => maintenanceApi.updateStatus(id, 'COMPLETED'),
    onSuccess: () => { toast('Marked complete.'); qc.invalidateQueries({ queryKey: ['maintenance'] }); },
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Maintenance Tracking" subtitle="Schedule servicing, track costs, and sync vehicle availability automatically." />
      <div className="rw-card p-5 grid gap-3 sm:grid-cols-6">
        <input type="number" value={form.vehicleId} onChange={(e) => setForm({ ...form, vehicleId: Number(e.target.value) })} placeholder="Vehicle ID" className="rw-input" />
        <input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} placeholder="Service title" className="rw-input sm:col-span-2" />
        <input type="number" value={form.cost} onChange={(e) => setForm({ ...form, cost: Number(e.target.value) })} placeholder="Cost ₹" className="rw-input" />
        <input type="date" value={form.serviceDate} onChange={(e) => setForm({ ...form, serviceDate: e.target.value })} className="rw-input" />
        <button onClick={() => addMut.mutate()} className="rw-btn-primary"><Wrench className="h-4 w-4" /> Log</button>
      </div>
      <div className="rw-card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-steel-200 bg-steel-50 text-xs font-bold uppercase text-steel-500">
            <tr><th className="p-4">Vehicle</th><th className="p-4">Type</th><th className="p-4">Title</th><th className="p-4">Cost</th><th className="p-4">Status</th><th className="p-4">Action</th></tr>
          </thead>
          <tbody className="divide-y divide-steel-100">
            {records.map((r) => (
              <tr key={r.id}>
                <td className="p-4 font-semibold">#{r.vehicleId} {r.vehicleName || ''}</td>
                <td className="p-4">{r.maintenanceType}</td>
                <td className="p-4">{r.title}</td>
                <td className="p-4 font-semibold">{formatINR(r.cost)}</td>
                <td className="p-4"><StatusBadge status={r.status} /></td>
                <td className="p-4">
                  {r.status !== 'COMPLETED' && (
                    <button onClick={() => doneMut.mutate(r.id)} className="rw-btn-secondary py-1 px-2.5 text-xs text-emerald-700">Complete</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AdminReviewsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data } = useQuery({ queryKey: ['admin-reviews'], queryFn: () => reviewApi.all(0, 50) });

  const modMut = useMutation({
    mutationFn: ({ id, status }: { id: number; status: string }) => reviewApi.moderate(id, status),
    onSuccess: () => { toast('Review updated.'); qc.invalidateQueries({ queryKey: ['admin-reviews'] }); },
  });

  return (
    <div>
      <PageHeader title="Review Moderation" subtitle="Approve, flag, or hide customer vehicle reviews." />
      <div className="space-y-3">
        {(data?.content || []).map((r) => (
          <div key={r.id} className="rw-card p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
            <div>
              <p className="text-sm font-bold text-navy-900">{r.customerName} <span className="text-amber-500 ml-2">{'★'.repeat(r.rating)}</span></p>
              <p className="text-sm text-steel-700 mt-1">{r.title} — {r.comment}</p>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <StatusBadge status={r.status} />
              <button onClick={() => modMut.mutate({ id: r.id, status: 'PUBLISHED' })} className="rw-btn-secondary py-1 px-2.5 text-xs">Publish</button>
              <button onClick={() => modMut.mutate({ id: r.id, status: 'HIDDEN' })} className="rw-btn-danger py-1 px-2.5 text-xs">Hide</button>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function AdminCategoriesLocationsPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data: categories = [] } = useQuery({ queryKey: ['categories'], queryFn: () => vehicleApi.categories(true) });
  const { data: locations = [] } = useQuery({ queryKey: ['locations'], queryFn: () => vehicleApi.locations(true) });
  const [catName, setCatName] = useState('');
  const [loc, setLoc] = useState({ name: '', city: '', state: '', address: '' });

  const addCat = useMutation({
    mutationFn: () => vehicleApi.createCategory({ name: catName }),
    onSuccess: () => { toast('Category added.'); setCatName(''); qc.invalidateQueries({ queryKey: ['categories'] }); },
  });
  const addLoc = useMutation({
    mutationFn: () => vehicleApi.createLocation(loc),
    onSuccess: () => { toast('Location added.'); setLoc({ name: '', city: '', state: '', address: '' }); qc.invalidateQueries({ queryKey: ['locations'] }); },
  });

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <div className="rw-card p-5 space-y-4">
        <h2 className="text-lg font-bold text-navy-900">Vehicle Categories</h2>
        <div className="flex gap-2">
          <input value={catName} onChange={(e) => setCatName(e.target.value)} placeholder="New category name" className="rw-input" />
          <button onClick={() => addCat.mutate()} disabled={!catName} className="rw-btn-primary">Add</button>
        </div>
        <div className="space-y-2">
          {categories.map((c) => (
            <div key={c.id} className="flex justify-between rounded-lg border border-steel-100 px-3 py-2 text-sm">
              <span className="font-semibold text-navy-900">{c.name}</span>
              <span className="text-steel-500 text-xs">{c.slug}</span>
            </div>
          ))}
        </div>
      </div>

      <div className="rw-card p-5 space-y-4">
        <h2 className="text-lg font-bold text-navy-900">Pickup Locations</h2>
        <div className="grid gap-2 sm:grid-cols-2">
          <input value={loc.name} onChange={(e) => setLoc({ ...loc, name: e.target.value })} placeholder="Hub name" className="rw-input" />
          <input value={loc.city} onChange={(e) => setLoc({ ...loc, city: e.target.value })} placeholder="City" className="rw-input" />
          <input value={loc.state} onChange={(e) => setLoc({ ...loc, state: e.target.value })} placeholder="State" className="rw-input" />
          <input value={loc.address} onChange={(e) => setLoc({ ...loc, address: e.target.value })} placeholder="Address" className="rw-input" />
        </div>
        <button onClick={() => addLoc.mutate()} disabled={!loc.name || !loc.city} className="rw-btn-primary w-full">Add Location</button>
        <div className="space-y-2">
          {locations.map((l) => (
            <div key={l.id} className="rounded-lg border border-steel-100 px-3 py-2 text-sm">
              <p className="font-semibold text-navy-900">{l.city} — {l.name}</p>
              <p className="text-xs text-steel-500">{l.address}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
