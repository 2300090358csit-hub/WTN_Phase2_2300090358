import React, { useState } from 'react';
import { ShieldCheck, Users, Globe, Mail, Phone, MapPin } from 'lucide-react';
import { useToast } from '@/components/common/ui';

export function AboutPage() {
  return (
    <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8 space-y-10">
      <div className="text-center">
        <h1 className="text-3xl sm:text-4xl font-extrabold text-navy-900">About RentWheels</h1>
        <p className="mt-3 text-base text-steel-600 max-w-2xl mx-auto">
          RentWheels reimagines personal and corporate mobility with an independently scalable microservices platform delivering instant bookings, verified fleets, and effortless fleet operations.
        </p>
      </div>
      <div className="grid gap-6 md:grid-cols-3">
        {[
          { icon: ShieldCheck, title: 'Safety First', desc: 'Every pickup and return passes a digital staff inspection covering fuel, odometer, and body condition.' },
          { icon: Users, title: 'Built for Every Role', desc: 'Dedicated workspaces tailored for Customers, Fleet Administrators, and Hub Operations Staff.' },
          { icon: Globe, title: 'Multi-City Presence', desc: 'Seamless pickup and drop-off across Bengaluru, Mumbai, New Delhi, Hyderabad, and Pune.' },
        ].map((item) => (
          <div key={item.title} className="rw-card p-6">
            <item.icon className="h-8 w-8 text-navy-700" />
            <h3 className="mt-4 text-lg font-bold text-navy-900">{item.title}</h3>
            <p className="mt-2 text-sm text-steel-600">{item.desc}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export function ContactPage() {
  const { toast } = useToast();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [message, setMessage] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    toast('Thank you! Our support team will get back to you within 2 business hours.');
    setName(''); setEmail(''); setMessage('');
  };

  return (
    <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6 lg:px-8">
      <div className="grid gap-8 md:grid-cols-2">
        <div className="space-y-4">
          <h1 className="text-3xl font-extrabold text-navy-900">Contact RentWheels</h1>
          <p className="text-sm text-steel-600">Have a question about corporate rentals, long-term leases, or a booking? Reach our 24/7 fleet desk.</p>
          <div className="rw-card p-5 space-y-3 text-sm text-steel-700">
            <p className="flex items-center gap-3"><Phone className="h-4 w-4 text-navy-700" /> +91 80 4123 0000</p>
            <p className="flex items-center gap-3"><Mail className="h-4 w-4 text-navy-700" /> support@rentwheels.com</p>
            <p className="flex items-center gap-3"><MapPin className="h-4 w-4 text-navy-700" /> 100 Feet Road, Indiranagar, Bengaluru 560038</p>
          </div>
        </div>
        <form onSubmit={handleSubmit} className="rw-card p-6 space-y-4">
          <div><label className="rw-label">Full Name</label><input value={name} onChange={(e) => setName(e.target.value)} required className="rw-input" /></div>
          <div><label className="rw-label">Email</label><input value={email} onChange={(e) => setEmail(e.target.value)} type="email" required className="rw-input" /></div>
          <div><label className="rw-label">Message</label><textarea value={message} onChange={(e) => setMessage(e.target.value)} rows={4} required className="rw-input" /></div>
          <button className="rw-btn-primary w-full">Send Message</button>
        </form>
      </div>
    </div>
  );
}

export function TermsPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-14 sm:px-6 lg:px-8">
      <div className="rw-card p-8 space-y-4 text-sm text-steel-700 leading-relaxed">
        <h1 className="text-3xl font-extrabold text-navy-900">Terms & Conditions</h1>
        <p><strong>1. Eligibility:</strong> Renters must hold a valid, verified driving licence uploaded to their RentWheels profile prior to vehicle pickup.</p>
        <p><strong>2. Pricing & Security Deposit:</strong> Rental totals include base hourly/daily rates, applicable seasonal multipliers, GST, and a refundable security deposit calculated strictly on the server.</p>
        <p><strong>3. Cancellation Policy:</strong> Cancellations made 48+ hours prior to pickup are free; 24–48 hours incur a 10% fee; under 24 hours incur a 25% fee on the rental subtotal.</p>
        <p><strong>4. Inspections & Damages:</strong> Vehicles are inspected at pickup and return. Extra kilometres, fuel shortages, late returns, or new damages are itemized and settled post return.</p>
      </div>
    </div>
  );
}

export function PrivacyPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-14 sm:px-6 lg:px-8">
      <div className="rw-card p-8 space-y-4 text-sm text-steel-700 leading-relaxed">
        <h1 className="text-3xl font-extrabold text-navy-900">Privacy Policy</h1>
        <p><strong>1. Data Protection:</strong> Passwords are hashed using BCrypt and never stored in plaintext. API access is protected by short-lived JWT tokens with rotating refresh tokens.</p>
        <p><strong>2. Documents:</strong> Uploaded driving licences and IDs are access-controlled so only the document owner and authorized RentWheels staff/administrators can view them.</p>
        <p><strong>3. Payments:</strong> All payment transactions are verified via cryptographic HMAC-SHA256 signatures. RentWheels never stores raw card numbers or CVV codes.</p>
      </div>
    </div>
  );
}
