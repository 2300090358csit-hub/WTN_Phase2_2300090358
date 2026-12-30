import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ClipboardCheck, ArrowDownToLine, ArrowUpFromLine, ShieldCheck, Wrench } from 'lucide-react';
import { bookingApi, maintenanceApi } from '@/services/endpoints';
import { PageHeader, StatCard, StatusBadge, useToast } from '@/components/common/ui';
import { extractErrorMessage, formatDateTime } from '@/utils/format';

export function StaffOverviewPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data: today } = useQuery({ queryKey: ['staff-today'], queryFn: bookingApi.staffToday });
  const { data: assigned } = useQuery({ queryKey: ['staff-assigned'], queryFn: () => bookingApi.staffAssigned(0, 30) });

  const statusMut = useMutation({
    mutationFn: ({ id, status }: { id: number; status: string }) =>
      bookingApi.updateStatus(id, status, `Updated by staff to ${status}`),
    onSuccess: () => {
      toast('Booking status updated.');
      qc.invalidateQueries({ queryKey: ['staff-today'] });
      qc.invalidateQueries({ queryKey: ['staff-assigned'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  const pickups = today?.pickups || [];
  const returns = today?.returns || [];

  return (
    <div>
      <PageHeader title="Staff Operations Desk" subtitle="Manage today's pickups, returns, and assigned rentals." />
      <div className="grid gap-4 sm:grid-cols-3 mb-6">
        <StatCard label="Today's Pickups" value={pickups.length} icon={ArrowUpFromLine} accent="navy" />
        <StatCard label="Today's Returns" value={returns.length} icon={ArrowDownToLine} accent="amber" />
        <StatCard label="Assigned Bookings" value={assigned?.totalElements ?? 0} icon={ClipboardCheck} accent="green" />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rw-card p-5">
          <h2 className="text-base font-bold text-navy-900 mb-3">Today's Pickups</h2>
          {pickups.length === 0 ? <p className="text-sm text-steel-500">No pickups scheduled for today.</p> : (
            <div className="space-y-3">
              {pickups.map((b) => (
                <div key={b.id} className="rounded-lg border border-steel-200 p-3 flex items-center justify-between gap-2">
                  <div>
                    <p className="font-bold text-navy-900">{b.vehicleName}</p>
                    <p className="text-xs text-steel-500">{b.bookingCode} · {b.customerName} · {formatDateTime(b.pickupDateTime)}</p>
                  </div>
                  <button onClick={() => statusMut.mutate({ id: b.id, status: 'ACTIVE' })} className="rw-btn-primary py-1.5 text-xs">
                    Hand Over
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rw-card p-5">
          <h2 className="text-base font-bold text-navy-900 mb-3">Today's Returns</h2>
          {returns.length === 0 ? <p className="text-sm text-steel-500">No returns due today.</p> : (
            <div className="space-y-3">
              {returns.map((b) => (
                <div key={b.id} className="rounded-lg border border-steel-200 p-3 flex items-center justify-between gap-2">
                  <div>
                    <p className="font-bold text-navy-900">{b.vehicleName}</p>
                    <p className="text-xs text-steel-500">{b.bookingCode} · {b.customerName} · {formatDateTime(b.returnDateTime)}</p>
                  </div>
                  <button onClick={() => statusMut.mutate({ id: b.id, status: 'COMPLETED' })} className="rw-btn-secondary py-1.5 text-xs text-emerald-700">
                    Complete Return
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export function StaffInspectionPage() {
  const qc = useQueryClient();
  const { toast } = useToast();
  const { data: inspections = [] } = useQuery({ queryKey: ['inspections'], queryFn: maintenanceApi.inspections });
  const [form, setForm] = useState({
    bookingId: 1, vehicleId: 1, inspectionType: 'PICKUP', odometerReading: 10000,
    fuelLevelPercent: 100, exteriorCondition: 'GOOD', interiorCondition: 'GOOD',
    hasDamage: false, damageDescription: '', estimatedDamageCost: 0, extraKmCount: 0, notes: '',
  });

  const submitMut = useMutation({
    mutationFn: () =>
      maintenanceApi.createInspection({
        ...form,
        inspectionType: form.inspectionType as 'PICKUP' | 'RETURN',
      }),
    onSuccess: () => {
      toast('Inspection recorded! Damage tickets auto-sync to maintenance.');
      qc.invalidateQueries({ queryKey: ['inspections'] });
    },
    onError: (e) => toast(extractErrorMessage(e), 'error'),
  });

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <div className="rw-card p-6 space-y-4">
        <h2 className="text-lg font-bold text-navy-900 flex items-center gap-2"><ShieldCheck className="h-5 w-5 text-navy-700" /> Record Vehicle Inspection</h2>
        <div className="grid gap-3 sm:grid-cols-2">
          <div><label className="rw-label">Booking ID</label><input type="number" value={form.bookingId} onChange={(e) => setForm({ ...form, bookingId: Number(e.target.value) })} className="rw-input" /></div>
          <div><label className="rw-label">Vehicle ID</label><input type="number" value={form.vehicleId} onChange={(e) => setForm({ ...form, vehicleId: Number(e.target.value) })} className="rw-input" /></div>
          <div>
            <label className="rw-label">Inspection Type</label>
            <select value={form.inspectionType} onChange={(e) => setForm({ ...form, inspectionType: e.target.value })} className="rw-input">
              <option value="PICKUP">Pickup Inspection</option>
              <option value="RETURN">Return Inspection</option>
            </select>
          </div>
          <div><label className="rw-label">Odometer (km)</label><input type="number" value={form.odometerReading} onChange={(e) => setForm({ ...form, odometerReading: Number(e.target.value) })} className="rw-input" /></div>
          <div><label className="rw-label">Fuel Level (%)</label><input type="number" min={0} max={100} value={form.fuelLevelPercent} onChange={(e) => setForm({ ...form, fuelLevelPercent: Number(e.target.value) })} className="rw-input" /></div>
          <div><label className="rw-label">Extra KM Driven</label><input type="number" value={form.extraKmCount} onChange={(e) => setForm({ ...form, extraKmCount: Number(e.target.value) })} className="rw-input" /></div>
        </div>
        <label className="flex items-center gap-2 text-sm font-medium text-navy-900">
          <input type="checkbox" checked={form.hasDamage} onChange={(e) => setForm({ ...form, hasDamage: e.target.checked })} />
          Report vehicle damage (auto-creates maintenance ticket)
        </label>
        {form.hasDamage && (
          <div className="grid gap-3 sm:grid-cols-2">
            <div><label className="rw-label">Damage Description</label><input value={form.damageDescription} onChange={(e) => setForm({ ...form, damageDescription: e.target.value })} className="rw-input" /></div>
            <div><label className="rw-label">Estimated Repair Cost (₹)</label><input type="number" value={form.estimatedDamageCost} onChange={(e) => setForm({ ...form, estimatedDamageCost: Number(e.target.value) })} className="rw-input" /></div>
          </div>
        )}
        <div><label className="rw-label">Notes</label><textarea value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} rows={2} className="rw-input" /></div>
        <button onClick={() => submitMut.mutate()} disabled={submitMut.isPending} className="rw-btn-primary w-full">Submit Inspection</button>
      </div>

      <div className="rw-card p-6">
        <h2 className="text-lg font-bold text-navy-900 mb-4 flex items-center gap-2"><Wrench className="h-5 w-5 text-navy-700" /> Recent Inspections</h2>
        <div className="space-y-3">
          {inspections.length === 0 ? <p className="text-sm text-steel-500">No inspections logged yet.</p> : inspections.map((i) => (
            <div key={i.id} className="rounded-lg border border-steel-200 p-3 text-sm">
              <div className="flex justify-between">
                <span className="font-bold text-navy-900">Booking #{i.bookingId} · Vehicle #{i.vehicleId}</span>
                <StatusBadge status={i.hasDamage ? 'FLAGGED' : 'VERIFIED'} />
              </div>
              <p className="text-xs text-steel-500 mt-1">{i.inspectionType} · {i.odometerReading} km · Fuel {i.fuelLevelPercent}%</p>
              {i.damageDescription && <p className="text-xs text-red-600 mt-1">Damage: {i.damageDescription}</p>}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
