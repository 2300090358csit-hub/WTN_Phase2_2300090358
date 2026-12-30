import React, { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { CarFront, LogOut, Menu, X, Home } from 'lucide-react';
import { useAuthStore } from '@/context/authStore';
import { authApi } from '@/services/endpoints';
import { cn } from '@/utils/format';

export interface NavItem {
  label: string;
  to: string;
  icon: React.ComponentType<{ className?: string }>;
  end?: boolean;
}

export function DashboardLayout({ title, navItems }: { title: string; navItems: NavItem[] }) {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const { user, refreshToken, clearSession } = useAuthStore();
  const navigate = useNavigate();

  const handleLogout = async () => {
    try {
      await authApi.logout(refreshToken);
    } catch {
      // ignore
    }
    navigate('/', { replace: true });
    clearSession();
  };

  return (
    <div className="flex min-h-screen bg-steel-100">
      {sidebarOpen && (
        <div
          className="fixed inset-0 z-30 bg-navy-950/50 lg:hidden"
          onClick={() => setSidebarOpen(false)}
        />
      )}

      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-40 flex w-64 flex-col bg-navy-900 text-steel-200 transition-transform duration-200 lg:static lg:translate-x-0',
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        )}
      >
        <div className="flex h-16 items-center justify-between border-b border-white/10 px-5">
          <Link to="/" className="flex items-center gap-2 text-white">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-white/15">
              <CarFront className="h-4 w-4" />
            </div>
            <div>
              <p className="text-sm font-extrabold leading-none">RentWheels</p>
              <p className="text-[10px] font-medium uppercase tracking-wider text-steel-300">{title}</p>
            </div>
          </Link>
          <button onClick={() => setSidebarOpen(false)} className="lg:hidden text-steel-300 hover:text-white">
            <X className="h-5 w-5" />
          </button>
        </div>

        <nav className="flex-1 space-y-1 overflow-y-auto px-3 py-4">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition',
                  isActive
                    ? 'bg-white text-navy-900 shadow-sm'
                    : 'text-steel-300 hover:bg-white/10 hover:text-white'
                )
              }
            >
              <item.icon className="h-4 w-4 shrink-0" />
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-white/10 p-4 space-y-2">
          <div className="rounded-lg bg-white/5 px-3 py-2">
            <p className="truncate text-sm font-semibold text-white">{user?.fullName}</p>
            <p className="truncate text-xs text-steel-300">{user?.email}</p>
          </div>
          <Link to="/" className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-steel-300 hover:bg-white/10 hover:text-white">
            <Home className="h-4 w-4" /> Back to Public Site
          </Link>
          <button
            onClick={handleLogout}
            className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-red-300 hover:bg-red-500/20 hover:text-white"
          >
            <LogOut className="h-4 w-4" /> Sign Out
          </button>
        </div>
      </aside>

      <div className="flex flex-1 flex-col min-w-0">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-steel-200 bg-white px-4 lg:px-8">
          <button onClick={() => setSidebarOpen(true)} className="rounded-lg p-2 text-navy-900 lg:hidden">
            <Menu className="h-5 w-5" />
          </button>
          <div className="text-sm font-medium text-steel-500 hidden lg:block">
            Signed in as <span className="font-semibold text-navy-900">{user?.role}</span>
          </div>
          <div className="flex items-center gap-3">
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-full bg-navy-900 text-xs font-bold text-white">
              {(user?.fullName || 'U').charAt(0).toUpperCase()}
            </span>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 overflow-x-hidden">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
