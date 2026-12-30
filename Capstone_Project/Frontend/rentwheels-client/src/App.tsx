import React from 'react';
import { BrowserRouter, Navigate, Route, Routes, Outlet } from 'react-router-dom';
import {
  LayoutDashboard, CarFront, CalendarCheck, CreditCard, FileText, Bell, Star, User,
  Users, UserCog, Tag, Wrench, BarChart3, MapPin, ClipboardCheck, ShieldCheck, Radio,
} from 'lucide-react';
import { Navbar } from '@/components/layout/Navbar';
import { Footer } from '@/components/layout/Footer';
import { DashboardLayout, type NavItem } from '@/components/layout/DashboardLayout';
import { ProtectedRoute } from '@/routes/ProtectedRoute';
import { ToastProvider } from '@/components/common/ui';

import { HomePage } from '@/pages/public/HomePage';
import { VehiclesPage } from '@/pages/public/VehiclesPage';
import { VehicleDetailsPage } from '@/pages/public/VehicleDetailsPage';
import { LoginPage, RegisterPage, ForgotPasswordPage } from '@/pages/public/AuthPages';
import { AboutPage, ContactPage, TermsPage, PrivacyPage } from '@/pages/public/StaticPages';

import {
  CustomerOverview, CustomerBookingsPage, CustomerPaymentsPage,
  CustomerReviewsPage, CustomerDocumentsPage, CustomerNotificationsPage, CustomerProfilePage,
} from '@/pages/customer/CustomerDashboard';

import {
  AdminOverview, AdminVehiclesPage, AdminBookingsPage, AdminDocumentsPage,
  AdminPaymentsPage, AdminUsersPage, AdminCouponsPage, AdminMaintenancePage,
  AdminReviewsPage, AdminCategoriesLocationsPage,
} from '@/pages/admin/AdminDashboard';
import { KafkaDashboardPage } from '@/pages/admin/KafkaDashboardPage';

import { StaffOverviewPage, StaffInspectionPage } from '@/pages/staff/StaffDashboard';

function PublicLayout() {
  return (
    <div className="flex min-h-screen flex-col">
      <Navbar />
      <main className="flex-1">
        <Outlet />
      </main>
      <Footer />
    </div>
  );
}

const CUSTOMER_NAV: NavItem[] = [
  { label: 'Overview', to: '/customer', icon: LayoutDashboard, end: true },
  { label: 'Browse Vehicles', to: '/vehicles', icon: CarFront },
  { label: 'My Bookings', to: '/customer/bookings', icon: CalendarCheck },
  { label: 'Active Rentals', to: '/customer/active', icon: CarFront },
  { label: 'Payments', to: '/customer/payments', icon: CreditCard },
  { label: 'My Reviews', to: '/customer/reviews', icon: Star },
  { label: 'My Documents', to: '/customer/documents', icon: FileText },
  { label: 'Notifications', to: '/customer/notifications', icon: Bell },
  { label: 'Profile Settings', to: '/customer/profile', icon: User },
];

const ADMIN_NAV: NavItem[] = [
  { label: 'Analytics', to: '/admin', icon: BarChart3, end: true },
  { label: 'Vehicles', to: '/admin/vehicles', icon: CarFront },
  { label: 'Categories & Hubs', to: '/admin/catalog', icon: MapPin },
  { label: 'Bookings', to: '/admin/bookings', icon: CalendarCheck },
  { label: 'Customers', to: '/admin/customers', icon: Users },
  { label: 'Staff', to: '/admin/staff', icon: UserCog },
  { label: 'Documents', to: '/admin/documents', icon: FileText },
  { label: 'Payments & Refunds', to: '/admin/payments', icon: CreditCard },
  { label: 'Coupons', to: '/admin/coupons', icon: Tag },
  { label: 'Maintenance', to: '/admin/maintenance', icon: Wrench },
  { label: 'Reviews', to: '/admin/reviews', icon: Star },
  { label: 'Kafka Monitor', to: '/admin/kafka', icon: Radio },
];

const STAFF_NAV: NavItem[] = [
  { label: 'Today Operations', to: '/staff', icon: ClipboardCheck, end: true },
  { label: 'Inspections', to: '/staff/inspections', icon: ShieldCheck },
  { label: 'Verify Documents', to: '/staff/documents', icon: FileText },
  { label: 'Maintenance', to: '/staff/maintenance', icon: Wrench },
];

export default function App() {
  return (
    <ToastProvider>
      <BrowserRouter>
        <Routes>
          {/* Public Website */}
          <Route element={<PublicLayout />}>
            <Route path="/" element={<HomePage />} />
            <Route path="/vehicles" element={<VehiclesPage />} />
            <Route path="/vehicles/:id" element={<VehicleDetailsPage />} />
            <Route path="/about" element={<AboutPage />} />
            <Route path="/contact" element={<ContactPage />} />
            <Route path="/terms" element={<TermsPage />} />
            <Route path="/privacy" element={<PrivacyPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          </Route>

          {/* Customer Dashboard */}
          <Route
            path="/customer"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER', 'ADMIN']}>
                <DashboardLayout title="Customer Portal" navItems={CUSTOMER_NAV} />
              </ProtectedRoute>
            }
          >
            <Route index element={<CustomerOverview />} />
            <Route path="bookings" element={<CustomerBookingsPage />} />
            <Route path="active" element={<CustomerBookingsPage activeOnly />} />
            <Route path="payments" element={<CustomerPaymentsPage />} />
            <Route path="reviews" element={<CustomerReviewsPage />} />
            <Route path="documents" element={<CustomerDocumentsPage />} />
            <Route path="notifications" element={<CustomerNotificationsPage />} />
            <Route path="profile" element={<CustomerProfilePage />} />
          </Route>

          {/* Admin Dashboard */}
          <Route
            path="/admin"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <DashboardLayout title="Admin Console" navItems={ADMIN_NAV} />
              </ProtectedRoute>
            }
          >
            <Route index element={<AdminOverview />} />
            <Route path="vehicles" element={<AdminVehiclesPage />} />
            <Route path="catalog" element={<AdminCategoriesLocationsPage />} />
            <Route path="bookings" element={<AdminBookingsPage />} />
            <Route path="customers" element={<AdminUsersPage roleFilter="CUSTOMER" />} />
            <Route path="staff" element={<AdminUsersPage roleFilter="STAFF" />} />
            <Route path="documents" element={<AdminDocumentsPage />} />
            <Route path="payments" element={<AdminPaymentsPage />} />
            <Route path="coupons" element={<AdminCouponsPage />} />
            <Route path="maintenance" element={<AdminMaintenancePage />} />
            <Route path="reviews" element={<AdminReviewsPage />} />
            <Route path="kafka" element={<KafkaDashboardPage />} />
          </Route>

          {/* Staff Dashboard */}
          <Route
            path="/staff"
            element={
              <ProtectedRoute allowedRoles={['STAFF', 'ADMIN']}>
                <DashboardLayout title="Staff Desk" navItems={STAFF_NAV} />
              </ProtectedRoute>
            }
          >
            <Route index element={<StaffOverviewPage />} />
            <Route path="inspections" element={<StaffInspectionPage />} />
            <Route path="documents" element={<AdminDocumentsPage />} />
            <Route path="maintenance" element={<AdminMaintenancePage />} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </ToastProvider>
  );
}
