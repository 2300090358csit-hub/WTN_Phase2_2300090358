import React, { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Search, SlidersHorizontal, CarFront } from 'lucide-react';
import { bookingApi, vehicleApi } from '@/services/endpoints';
import { VehicleCard } from '@/components/vehicles/VehicleCard';
import { EmptyState, PageHeader, Skeleton } from '@/components/common/ui';

export function VehiclesPage() {
  const [params, setParams] = useSearchParams();
  const [search, setSearch] = useState(params.get('search') || '');
  const categoryId = params.get('categoryId') || '';
  const locationId = params.get('locationId') || '';
  const fuelType = params.get('fuelType') || '';
  const transmission = params.get('transmission') || '';
  const pickupDateTime = params.get('pickupDateTime') || '';
  const returnDateTime = params.get('returnDateTime') || '';
  const sortBy = params.get('sortBy') || 'createdAt';
  const sortDir = params.get('sortDir') || 'desc';
  const page = Number(params.get('page') || 0);

  const updateParam = (key: string, value: string) => {
    const next = new URLSearchParams(params);
    if (value) next.set(key, value);
    else next.delete(key);
    if (key !== 'page') next.set('page', '0');
    setParams(next);
  };

  const { data: categories = [] } = useQuery({ queryKey: ['categories'], queryFn: () => vehicleApi.categories() });
  const { data: locations = [] } = useQuery({ queryKey: ['locations'], queryFn: () => vehicleApi.locations() });

  const { data: bookedIds = [] } = useQuery({
    queryKey: ['booked-ids', pickupDateTime, returnDateTime],
    queryFn: () => bookingApi.bookedVehicleIds(pickupDateTime, returnDateTime),
    enabled: Boolean(pickupDateTime && returnDateTime && returnDateTime > pickupDateTime),
  });

  const { data: result, isLoading } = useQuery({
    queryKey: ['vehicles', categoryId, locationId, fuelType, transmission, params.get('search'), sortBy, sortDir, page],
    queryFn: () =>
      vehicleApi.search({
        categoryId: categoryId || undefined,
        locationId: locationId || undefined,
        fuelType: fuelType || undefined,
        transmission: transmission || undefined,
        search: params.get('search') || undefined,
        sortBy,
        sortDir,
        page,
        size: 12,
      }),
  });

  const visibleVehicles = useMemo(() => {
    const list = result?.content || [];
    if (!bookedIds.length) return list;
    return list.filter((v) => !bookedIds.includes(v.id));
  }, [result, bookedIds]);

  const carryQuery = useMemo(() => {
    const q = new URLSearchParams();
    if (pickupDateTime) q.set('pickupDateTime', pickupDateTime);
    if (returnDateTime) q.set('returnDateTime', returnDateTime);
    if (locationId) q.set('locationId', locationId);
    return q.toString();
  }, [pickupDateTime, returnDateTime, locationId]);

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <PageHeader
        title="Explore Our Fleet"
        subtitle="Browse active cars, SUVs, luxury sedans, motorcycles, and scooters."
      />

      {/* Filter Bar */}
      <div className="rw-card mb-8 p-4 sm:p-5">
        <div className="grid gap-4 md:grid-cols-6">
          <div className="md:col-span-2">
            <label className="rw-label">Search</label>
            <div className="relative">
              <Search className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && updateParam('search', search)}
                placeholder="Model, brand, or name..."
                className="rw-input pl-9"
              />
            </div>
          </div>
          <div>
            <label className="rw-label">Category</label>
            <select value={categoryId} onChange={(e) => updateParam('categoryId', e.target.value)} className="rw-input">
              <option value="">All Categories</option>
              {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </div>
          <div>
            <label className="rw-label">Location</label>
            <select value={locationId} onChange={(e) => updateParam('locationId', e.target.value)} className="rw-input">
              <option value="">All Locations</option>
              {locations.map((l) => <option key={l.id} value={l.id}>{l.city} — {l.name}</option>)}
            </select>
          </div>
          <div>
            <label className="rw-label">Fuel</label>
            <select value={fuelType} onChange={(e) => updateParam('fuelType', e.target.value)} className="rw-input">
              <option value="">Any Fuel</option>
              {['PETROL', 'DIESEL', 'ELECTRIC', 'HYBRID', 'CNG'].map((f) => <option key={f} value={f}>{f}</option>)}
            </select>
          </div>
          <div>
            <label className="rw-label">Transmission</label>
            <select value={transmission} onChange={(e) => updateParam('transmission', e.target.value)} className="rw-input">
              <option value="">Any</option>
              <option value="AUTOMATIC">Automatic</option>
              <option value="MANUAL">Manual</option>
            </select>
          </div>
        </div>

        <div className="mt-4 grid gap-4 border-t border-steel-100 pt-4 md:grid-cols-4">
          <div>
            <label className="rw-label">Pickup Date/Time</label>
            <input type="datetime-local" value={pickupDateTime} onChange={(e) => updateParam('pickupDateTime', e.target.value)} className="rw-input" />
          </div>
          <div>
            <label className="rw-label">Return Date/Time</label>
            <input type="datetime-local" value={returnDateTime} onChange={(e) => updateParam('returnDateTime', e.target.value)} className="rw-input" />
          </div>
          <div>
            <label className="rw-label">Sort By</label>
            <select
              value={`${sortBy}:${sortDir}`}
              onChange={(e) => {
                const [s, d] = e.target.value.split(':');
                const next = new URLSearchParams(params);
                next.set('sortBy', s);
                next.set('sortDir', d);
                setParams(next);
              }}
              className="rw-input"
            >
              <option value="createdAt:desc">Newest First</option>
              <option value="pricePerDay:asc">Price: Low to High</option>
              <option value="pricePerDay:desc">Price: High to Low</option>
              <option value="modelYear:desc">Model Year: Newest</option>
            </select>
          </div>
          <div className="flex items-end gap-2">
            <button onClick={() => updateParam('search', search)} className="rw-btn-primary flex-1">
              <SlidersHorizontal className="h-4 w-4" /> Apply
            </button>
            <button
              onClick={() => { setSearch(''); setParams(new URLSearchParams()); }}
              className="rw-btn-secondary"
            >
              Reset
            </button>
          </div>
        </div>
      </div>

      {pickupDateTime && returnDateTime && (
        <p className="mb-4 text-xs font-medium text-emerald-700 bg-emerald-50 border border-emerald-200 rounded-lg px-3 py-2 inline-block">
          Showing vehicles available for your selected window ({bookedIds.length} conflicting vehicle(s) hidden).
        </p>
      )}

      {isLoading ? (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, i) => <Skeleton key={i} className="h-80 w-full" />)}
        </div>
      ) : visibleVehicles.length === 0 ? (
        <EmptyState
          icon={CarFront}
          title="No vehicles match your filters"
          description="Try adjusting your dates, category, or location to view more available options."
          action={<button onClick={() => { setSearch(''); setParams(new URLSearchParams()); }} className="rw-btn-primary">Clear All Filters</button>}
        />
      ) : (
        <>
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {visibleVehicles.map((v) => (
              <VehicleCard key={v.id} vehicle={v} queryString={carryQuery} />
            ))}
          </div>

          {result && result.totalPages > 1 && (
            <div className="mt-8 flex items-center justify-center gap-3">
              <button
                disabled={page === 0}
                onClick={() => updateParam('page', String(page - 1))}
                className="rw-btn-secondary py-2"
              >
                Previous
              </button>
              <span className="text-sm font-medium text-steel-600">
                Page {page + 1} of {result.totalPages}
              </span>
              <button
                disabled={result.last}
                onClick={() => updateParam('page', String(page + 1))}
                className="rw-btn-secondary py-2"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
