import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Search,
  ShieldCheck,
  Clock,
  Sparkles,
  CheckCircle2,
  Star,
  ArrowRight,
  Car,
  Truck,
  Crown,
  Bike,
  Zap,
  Bus,
} from 'lucide-react';
import { vehicleApi } from '@/services/endpoints';
import { VehicleCard } from '@/components/vehicles/VehicleCard';
import { Skeleton } from '@/components/common/ui';
import { toLocalDateTimeInput } from '@/utils/format';

const CAT_ICONS: Record<string, React.ComponentType<{ className?: string }>> = {
  car: Car,
  'car-front': Car,
  truck: Truck,
  crown: Crown,
  bike: Bike,
  zap: Zap,
  bus: Bus,
};

export function HomePage() {
  const navigate = useNavigate();
  const now = new Date();
  const pickupDefault = new Date(now.getTime() + 2 * 3600_000);
  const returnDefault = new Date(now.getTime() + 26 * 3600_000);

  const [locationId, setLocationId] = useState('');
  const [pickup, setPickup] = useState(toLocalDateTimeInput(pickupDefault));
  const [returnDt, setReturnDt] = useState(toLocalDateTimeInput(returnDefault));

  const { data: categories = [] } = useQuery({ queryKey: ['categories'], queryFn: () => vehicleApi.categories() });
  const { data: locations = [] } = useQuery({ queryKey: ['locations'], queryFn: () => vehicleApi.locations() });
  const { data: featured = [], isLoading } = useQuery({ queryKey: ['featured-vehicles'], queryFn: vehicleApi.featured });

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const qs = new URLSearchParams();
    if (locationId) qs.set('locationId', locationId);
    if (pickup) qs.set('pickupDateTime', pickup);
    if (returnDt) qs.set('returnDateTime', returnDt);
    navigate(`/vehicles?${qs.toString()}`);
  };

  return (
    <div>
      {/* Hero Section */}
      <section className="relative overflow-hidden bg-gradient-to-br from-navy-950 via-navy-900 to-navy-700 text-white">
        <div
          className="absolute inset-0 opacity-20 bg-cover bg-center"
          style={{
            backgroundImage:
              "url('https://images.unsplash.com/photo-1492144534655-ae79c964c9d7?auto=format&fit=crop&w=1800&q=80')",
          }}
        />
        <div className="relative mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
          <div className="max-w-2xl">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white/10 px-3 py-1 text-xs font-semibold text-blue-100 backdrop-blur">
              <Sparkles className="h-3.5 w-3.5" /> Zero Hidden Charges · Instant Confirmation
            </span>
            <h1 className="mt-5 text-4xl font-extrabold tracking-tight sm:text-5xl lg:text-6xl leading-tight">
              Drive Your Journey with <span className="text-blue-200">RentWheels</span>
            </h1>
            <p className="mt-5 text-base sm:text-lg text-steel-200">
              Rent verified hatchbacks, sedans, SUVs, luxury cars, motorcycles, and electric scooters across major hubs with transparent pricing and seamless digital checkout.
            </p>
          </div>

          {/* Search Form */}
          <form
            onSubmit={handleSearch}
            className="mt-10 grid gap-4 rounded-2xl bg-white p-4 text-slate-900 shadow-2xl sm:p-5 md:grid-cols-4"
          >
            <div>
              <label className="rw-label">Pickup Location</label>
              <select
                value={locationId}
                onChange={(e) => setLocationId(e.target.value)}
                className="rw-input"
              >
                <option value="">All Hubs & Cities</option>
                {locations.map((loc) => (
                  <option key={loc.id} value={loc.id}>
                    {loc.city} — {loc.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="rw-label">Pickup Date & Time</label>
              <input type="datetime-local" value={pickup} onChange={(e) => setPickup(e.target.value)} className="rw-input" required />
            </div>
            <div>
              <label className="rw-label">Return Date & Time</label>
              <input type="datetime-local" value={returnDt} onChange={(e) => setReturnDt(e.target.value)} className="rw-input" required />
            </div>
            <div className="flex items-end">
              <button type="submit" className="rw-btn-primary w-full py-3">
                <Search className="h-4 w-4" /> Find Available Vehicles
              </button>
            </div>
          </form>
        </div>
      </section>

      {/* Popular Categories */}
      <section className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="flex items-end justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold text-navy-900">Popular Vehicle Categories</h2>
            <p className="mt-1 text-sm text-steel-500">Pick the right ride for every commute, road trip, or weekend escape.</p>
          </div>
          <Link to="/vehicles" className="hidden text-sm font-semibold text-navy-900 hover:underline sm:inline-flex items-center gap-1">
            Explore all <ArrowRight className="h-4 w-4" />
          </Link>
        </div>

        <div className="mt-7 grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-7">
          {categories.map((cat) => {
            const Icon = CAT_ICONS[cat.icon || 'car'] || Car;
            return (
              <Link
                key={cat.id}
                to={`/vehicles?categoryId=${cat.id}`}
                className="rw-card group flex flex-col items-center p-5 text-center transition hover:border-navy-700 hover:shadow-md"
              >
                <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-xl bg-navy-50 text-navy-900 transition group-hover:bg-navy-900 group-hover:text-white">
                  <Icon className="h-6 w-6" />
                </div>
                <span className="text-sm font-bold text-navy-900">{cat.name}</span>
              </Link>
            );
          })}
        </div>
      </section>

      {/* Featured Vehicles */}
      <section className="bg-steel-100/70 py-14">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex items-end justify-between gap-4">
            <div>
              <h2 className="text-2xl font-bold text-navy-900">Featured Fleet</h2>
              <p className="mt-1 text-sm text-steel-500">Top-rated vehicles inspected and ready to roll today.</p>
            </div>
            <Link to="/vehicles" className="rw-btn-secondary py-2">
              View Full Fleet <ArrowRight className="h-4 w-4" />
            </Link>
          </div>

          <div className="mt-7 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {isLoading
              ? Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-80 w-full rounded-xl" />)
              : featured.slice(0, 8).map((v) => <VehicleCard key={v.id} vehicle={v} />)}
          </div>
        </div>
      </section>

      {/* How It Works */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="text-center">
          <h2 className="text-2xl font-bold text-navy-900 sm:text-3xl">How RentWheels Works</h2>
          <p className="mt-2 text-sm text-steel-500">From search to keys-in-hand in four effortless steps.</p>
        </div>
        <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {[
            { step: '01', title: 'Search & Filter', desc: 'Choose your pickup hub, dates, category, fuel, and transmission.' },
            { step: '02', title: 'Transparent Pricing', desc: 'Review live server-calculated totals, GST, deposit, and apply coupons.' },
            { step: '03', title: 'Secure Payment', desc: 'Pay safely via verified checkout and receive an instant PDF invoice.' },
            { step: '04', title: 'Inspect & Drive', desc: 'Quick staff verification at pickup, enjoy the trip, and return seamlessly.' },
          ].map((item) => (
            <div key={item.step} className="rw-card p-6">
              <span className="text-3xl font-black text-navy-100">{item.step}</span>
              <h3 className="mt-3 text-base font-bold text-navy-900">{item.title}</h3>
              <p className="mt-1.5 text-sm text-steel-500">{item.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Why Choose Us */}
      <section className="bg-navy-900 py-16 text-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-8 md:grid-cols-3">
            {[
              { icon: ShieldCheck, title: 'Verified & Insured Fleet', desc: 'Every vehicle undergoes preventive maintenance and pickup/return safety inspections.' },
              { icon: Clock, title: 'No Double Bookings', desc: 'Transaction-safe booking locks guarantee your reserved vehicle is waiting for you.' },
              { icon: CheckCircle2, title: 'Flexible Cancellation', desc: 'Free cancellation up to 48 hours before pickup with automated refund tracking.' },
            ].map((feat) => (
              <div key={feat.title} className="rounded-2xl border border-white/10 bg-white/5 p-6">
                <feat.icon className="h-8 w-8 text-emerald-400" />
                <h3 className="mt-4 text-lg font-bold">{feat.title}</h3>
                <p className="mt-2 text-sm text-steel-300">{feat.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Testimonials */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="text-center">
          <h2 className="text-2xl font-bold text-navy-900 sm:text-3xl">Loved by Thousands of Riders</h2>
          <p className="mt-2 text-sm text-steel-500">Real stories from RentWheels customers across India.</p>
        </div>
        <div className="mt-10 grid gap-6 md:grid-cols-3">
          {[
            { name: 'Priya Sharma', city: 'Bengaluru', text: 'Booked a Swift for a client visit in under 2 minutes. Transparent pricing and spotless car!' },
            { name: 'Rohan Verma', city: 'Mumbai', text: 'Took the BMW 3 Series for an anniversary weekend. Pickup inspection was crisp and professional.' },
            { name: 'Ananya Nair', city: 'Hyderabad', text: 'Rented the Royal Enfield Himalayan for a weekend ride. Zero paperwork drama and instant invoice PDF.' },
          ].map((t) => (
            <div key={t.name} className="rw-card p-6">
              <div className="flex gap-0.5 text-amber-500">
                {Array.from({ length: 5 }).map((_, i) => <Star key={i} className="h-4 w-4 fill-current" />)}
              </div>
              <p className="mt-3 text-sm text-steel-700 leading-relaxed">“{t.text}”</p>
              <div className="mt-4 pt-3 border-t border-steel-100">
                <p className="text-sm font-bold text-navy-900">{t.name}</p>
                <p className="text-xs text-steel-500">{t.city}</p>
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
