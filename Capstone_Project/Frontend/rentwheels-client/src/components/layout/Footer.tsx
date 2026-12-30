import React from 'react';
import { Link } from 'react-router-dom';
import { CarFront, Mail, Phone, MapPin } from 'lucide-react';

export function Footer() {
  return (
    <footer className="bg-navy-950 text-steel-300">
      <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="grid gap-8 md:grid-cols-4">
          <div>
            <div className="flex items-center gap-2 text-white">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-white/10">
                <CarFront className="h-4 w-4" />
              </div>
              <span className="text-lg font-bold">RentWheels</span>
            </div>
            <p className="mt-3 text-sm text-steel-400">
              Enterprise-grade self-drive car, SUV, bike, and scooter rentals with transparent pricing and instant booking confirmation.
            </p>
          </div>
          <div>
            <h4 className="text-xs font-bold uppercase tracking-wider text-white">Platform</h4>
            <ul className="mt-3 space-y-2 text-sm">
              <li><Link to="/vehicles" className="hover:text-white transition">Browse Fleet</Link></li>
              <li><Link to="/about" className="hover:text-white transition">About Us</Link></li>
              <li><Link to="/contact" className="hover:text-white transition">Contact Support</Link></li>
              <li><Link to="/register" className="hover:text-white transition">Create Account</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="text-xs font-bold uppercase tracking-wider text-white">Legal</h4>
            <ul className="mt-3 space-y-2 text-sm">
              <li><Link to="/terms" className="hover:text-white transition">Terms & Conditions</Link></li>
              <li><Link to="/privacy" className="hover:text-white transition">Privacy Policy</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="text-xs font-bold uppercase tracking-wider text-white">Contact</h4>
            <ul className="mt-3 space-y-2 text-sm text-steel-400">
              <li className="flex items-center gap-2"><Phone className="h-4 w-4" /> +91 80 4123 0000</li>
              <li className="flex items-center gap-2"><Mail className="h-4 w-4" /> support@rentwheels.com</li>
              <li className="flex items-center gap-2"><MapPin className="h-4 w-4" /> Indiranagar, Bengaluru</li>
            </ul>
          </div>
        </div>
        <div className="mt-10 border-t border-white/10 pt-6 text-center text-xs text-steel-500">
          © {new Date().getFullYear()} RentWheels Vehicle Rental Management System. All rights reserved.
        </div>
      </div>
    </footer>
  );
}
