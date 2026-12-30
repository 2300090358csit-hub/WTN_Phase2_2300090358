import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { CarFront, Menu, X, LayoutDashboard, LogOut } from 'lucide-react';
import { useAuthStore } from '@/context/authStore';
import { authApi } from '@/services/endpoints';

export function Navbar() {
  const [open, setOpen] = useState(false);
  const { user, refreshToken, clearSession } = useAuthStore();
  const navigate = useNavigate();

  const dashboardPath =
    user?.role === 'ADMIN' ? '/admin' : user?.role === 'STAFF' ? '/staff' : '/customer';

  const handleLogout = async () => {
    try {
      await authApi.logout(refreshToken);
    } catch {
      // ignore
    }
    clearSession();
    navigate('/');
  };

  return (
    <header className="sticky top-0 z-40 border-b border-steel-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-navy-900 text-white shadow-sm">
            <CarFront className="h-5 w-5" />
          </div>
          <span className="text-xl font-extrabold tracking-tight text-navy-900">
            Rent<span className="text-steel-500">Wheels</span>
          </span>
        </Link>

        <nav className="hidden items-center gap-7 text-sm font-medium text-steel-700 md:flex">
          <Link to="/" className="hover:text-navy-900 transition">Home</Link>
          <Link to="/vehicles" className="hover:text-navy-900 transition">Fleet</Link>
          <Link to="/about" className="hover:text-navy-900 transition">About</Link>
          <Link to="/contact" className="hover:text-navy-900 transition">Contact</Link>
        </nav>

        <div className="hidden items-center gap-3 md:flex">
          {user ? (
            <>
              <Link to={dashboardPath} className="rw-btn-secondary py-2">
                <LayoutDashboard className="h-4 w-4" />
                {user.role === 'ADMIN' ? 'Admin Panel' : user.role === 'STAFF' ? 'Staff Panel' : 'Dashboard'}
              </Link>
              <button onClick={handleLogout} className="rw-btn-primary py-2">
                <LogOut className="h-4 w-4" /> Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="rw-btn-secondary py-2">Sign In</Link>
              <Link to="/register" className="rw-btn-primary py-2">Get Started</Link>
            </>
          )}
        </div>

        <button onClick={() => setOpen((o) => !o)} className="rounded-lg p-2 text-navy-900 md:hidden">
          {open ? <X className="h-6 w-6" /> : <Menu className="h-6 w-6" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-steel-200 bg-white px-4 py-4 md:hidden space-y-2">
          <Link to="/" onClick={() => setOpen(false)} className="block py-2 text-sm font-medium text-navy-900">Home</Link>
          <Link to="/vehicles" onClick={() => setOpen(false)} className="block py-2 text-sm font-medium text-navy-900">Fleet</Link>
          <Link to="/about" onClick={() => setOpen(false)} className="block py-2 text-sm font-medium text-navy-900">About</Link>
          <Link to="/contact" onClick={() => setOpen(false)} className="block py-2 text-sm font-medium text-navy-900">Contact</Link>
          <div className="pt-2 flex flex-col gap-2">
            {user ? (
              <>
                <Link to={dashboardPath} onClick={() => setOpen(false)} className="rw-btn-secondary">Dashboard</Link>
                <button onClick={handleLogout} className="rw-btn-primary">Logout</button>
              </>
            ) : (
              <>
                <Link to="/login" onClick={() => setOpen(false)} className="rw-btn-secondary">Sign In</Link>
                <Link to="/register" onClick={() => setOpen(false)} className="rw-btn-primary">Get Started</Link>
              </>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
