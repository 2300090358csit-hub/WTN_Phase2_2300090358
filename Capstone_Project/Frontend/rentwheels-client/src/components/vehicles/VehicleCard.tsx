import React from 'react';
import { Link } from 'react-router-dom';
import { Fuel, Settings2, Users, MapPin, ArrowRight } from 'lucide-react';
import type { VehicleDto } from '@/types';
import { formatINR } from '@/utils/format';
import { StatusBadge } from '@/components/common/ui';

export function VehicleCard({ vehicle, queryString = '' }: { vehicle: VehicleDto; queryString?: string }) {
  const image =
    vehicle.images?.find((i) => i.isPrimary)?.imageUrl ||
    vehicle.images?.[0]?.imageUrl ||
    'https://images.unsplash.com/photo-1494976388531-d1058494cdd8?auto=format&fit=crop&w=1000&q=80';

  return (
    <Link
      to={`/vehicles/${vehicle.id}${queryString ? `?${queryString}` : ''}`}
      className="group rw-card flex flex-col overflow-hidden transition duration-200 hover:-translate-y-0.5 hover:shadow-lg"
    >
      <div className="relative h-48 w-full overflow-hidden bg-steel-100">
        <img
          src={image}
          alt={vehicle.name}
          className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
          loading="lazy"
        />
        <div className="absolute left-3 top-3 flex items-center gap-1.5">
          <span className="rounded-full bg-navy-900/85 px-2.5 py-0.5 text-xs font-semibold text-white backdrop-blur">
            {vehicle.category?.name}
          </span>
          {vehicle.featured && (
            <span className="rounded-full bg-amber-500 px-2.5 py-0.5 text-xs font-semibold text-white">Featured</span>
          )}
        </div>
        <div className="absolute right-3 top-3">
          <StatusBadge status={vehicle.status} className="bg-white/95 backdrop-blur" />
        </div>
      </div>

      <div className="flex flex-1 flex-col p-4">
        <div className="flex items-start justify-between gap-2">
          <div>
            <p className="text-xs font-medium text-steel-500">
              {vehicle.brand} · {vehicle.modelYear}
            </p>
            <h3 className="text-base font-bold text-navy-900 group-hover:text-navy-700">{vehicle.name}</h3>
          </div>
          <div className="text-right">
            <p className="text-lg font-extrabold text-navy-900">{formatINR(vehicle.pricePerDay)}</p>
            <p className="text-[11px] font-medium text-steel-500">per day</p>
          </div>
        </div>

        <div className="mt-3 grid grid-cols-3 gap-2 border-y border-steel-100 py-2.5 text-xs text-steel-600">
          <div className="flex items-center gap-1.5">
            <Fuel className="h-3.5 w-3.5 text-steel-400" />
            <span>{vehicle.fuelType}</span>
          </div>
          <div className="flex items-center gap-1.5">
            <Settings2 className="h-3.5 w-3.5 text-steel-400" />
            <span className="truncate">{vehicle.transmission}</span>
          </div>
          <div className="flex items-center gap-1.5">
            <Users className="h-3.5 w-3.5 text-steel-400" />
            <span>{vehicle.seatingCapacity} Seats</span>
          </div>
        </div>

        <div className="mt-3 flex items-center justify-between text-xs">
          <span className="flex items-center gap-1 text-steel-500 truncate">
            <MapPin className="h-3.5 w-3.5 shrink-0 text-navy-700" />
            {vehicle.location?.city} · {vehicle.location?.name}
          </span>
          <span className="ml-2 inline-flex shrink-0 items-center gap-1 font-semibold text-navy-900 group-hover:text-navy-700">
            View <ArrowRight className="h-3.5 w-3.5 transition group-hover:translate-x-0.5" />
          </span>
        </div>
      </div>
    </Link>
  );
}
