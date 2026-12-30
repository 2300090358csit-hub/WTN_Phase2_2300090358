import { describe, it, expect } from 'vitest';
import { render } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { VehicleCard } from './VehicleCard';
import type { VehicleDto } from '@/types';

const sampleVehicle: VehicleDto = {
  id: 1,
  name: 'Maruti Swift ZXi+',
  brand: 'Maruti Suzuki',
  model: 'Swift',
  registrationNumber: 'KA-01-RW-1001',
  category: { id: 1, name: 'Hatchback', slug: 'hatchback', active: true },
  location: { id: 1, name: 'Indiranagar Hub', city: 'Bengaluru', state: 'Karnataka', address: '100 Ft Rd', active: true },
  fuelType: 'PETROL',
  transmission: 'AUTOMATIC',
  seatingCapacity: 5,
  modelYear: 2024,
  pricePerHour: 149,
  pricePerDay: 1499,
  securityDeposit: 3000,
  mileageLimitPerDay: 250,
  extraKmCharge: 9,
  odometerKm: 12000,
  status: 'AVAILABLE',
  featured: true,
  images: [],
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
};

describe('VehicleCard', () => {
  it('renders vehicle name, category, and daily pricing', () => {
    const { getByText } = render(
      <MemoryRouter>
        <VehicleCard vehicle={sampleVehicle} />
      </MemoryRouter>
    );
    expect(getByText('Maruti Swift ZXi+')).toBeTruthy();
    expect(getByText('Hatchback')).toBeTruthy();
    expect(getByText('5 Seats')).toBeTruthy();
    expect(getByText('AVAILABLE')).toBeTruthy();
  });
});
