import React, { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { CarFront, Lock, Mail, User, Phone } from 'lucide-react';
import { authApi } from '@/services/endpoints';
import { useAuthStore } from '@/context/authStore';
import { useToast } from '@/components/common/ui';
import { extractErrorMessage } from '@/utils/format';

const loginSchema = z.object({
  email: z.string().email('Enter a valid email'),
  password: z.string().min(1, 'Password is required'),
});

const registerSchema = z.object({
  fullName: z.string().min(2, 'Full name is required'),
  email: z.string().email('Enter a valid email'),
  phone: z.string().optional(),
  password: z.string().min(8, 'Password must be at least 8 characters'),
});

export function LoginPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { setSession } = useAuthStore();
  const { toast } = useToast();
  const [submitting, setSubmitting] = useState(false);

  const { register, handleSubmit, setValue, formState: { errors } } = useForm<z.infer<typeof loginSchema>>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (values: z.infer<typeof loginSchema>) => {
    setSubmitting(true);
    try {
      const auth = await authApi.login(values);
      setSession(auth);
      toast(`Welcome back, ${auth.user.fullName}!`);
      const from = (location.state as { from?: string })?.from;
      const roleHome =
        auth.user.role === 'ADMIN' ? '/admin' : auth.user.role === 'STAFF' ? '/staff' : '/customer';
      const isMismatchedDashboard =
        (from?.startsWith('/customer') && auth.user.role !== 'CUSTOMER') ||
        (from?.startsWith('/staff') && auth.user.role !== 'STAFF') ||
        (from?.startsWith('/admin') && auth.user.role !== 'ADMIN');
      if (from && !isMismatchedDashboard) navigate(from, { replace: true });
      else navigate(roleHome, { replace: true });
    } catch (err) {
      toast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-[calc(100vh-4rem)] items-center justify-center bg-steel-100 px-4 py-12">
      <div className="rw-card w-full max-w-md p-8">
        <div className="mb-6 text-center">
          <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-navy-900 text-white">
            <CarFront className="h-6 w-6" />
          </div>
          <h1 className="text-2xl font-bold text-navy-900">Sign in to RentWheels</h1>
          <p className="mt-1 text-sm text-steel-500">Access your bookings, fleet panel, or staff workspace</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="rw-label">Email Address</label>
            <div className="relative">
              <Mail className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input {...register('email')} type="email" placeholder="you@example.com" className="rw-input pl-9" />
            </div>
            {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
          </div>
          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label className="rw-label mb-0">Password</label>
              <Link to="/forgot-password" className="text-xs font-semibold text-navy-700 hover:underline">Forgot?</Link>
            </div>
            <div className="relative">
              <Lock className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input {...register('password')} type="password" placeholder="••••••••" className="rw-input pl-9" />
            </div>
            {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
          </div>

          <button type="submit" disabled={submitting} className="rw-btn-primary w-full py-3">
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="mt-6 rounded-xl bg-steel-50 border border-steel-200 p-3">
          <p className="text-[11px] font-bold uppercase tracking-wider text-steel-500 mb-2">Demo Accounts (Quick Fill)</p>
          <div className="grid grid-cols-3 gap-2">
            {[
              { label: 'Customer', email: 'customer@rentwheels.com', pass: 'Customer@12345' },
              { label: 'Admin', email: 'admin@rentwheels.com', pass: 'Admin@12345' },
              { label: 'Staff', email: 'staff@rentwheels.com', pass: 'Staff@12345' },
            ].map((d) => (
              <button
                key={d.label}
                type="button"
                onClick={() => { setValue('email', d.email); setValue('password', d.pass); }}
                className="rounded-lg border border-steel-300 bg-white py-1.5 text-xs font-semibold text-navy-900 hover:bg-navy-50"
              >
                {d.label}
              </button>
            ))}
          </div>
        </div>

        <p className="mt-5 text-center text-sm text-steel-500">
          Don't have an account? <Link to="/register" className="font-semibold text-navy-900 hover:underline">Register</Link>
        </p>
      </div>
    </div>
  );
}

export function RegisterPage() {
  const navigate = useNavigate();
  const { setSession } = useAuthStore();
  const { toast } = useToast();
  const [submitting, setSubmitting] = useState(false);

  const { register, handleSubmit, formState: { errors } } = useForm<z.infer<typeof registerSchema>>({
    resolver: zodResolver(registerSchema),
  });

  const onSubmit = async (values: z.infer<typeof registerSchema>) => {
    setSubmitting(true);
    try {
      const auth = await authApi.register(values);
      setSession(auth);
      toast('Account created! Welcome to RentWheels.');
      navigate('/customer', { replace: true });
    } catch (err) {
      toast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-[calc(100vh-4rem)] items-center justify-center bg-steel-100 px-4 py-12">
      <div className="rw-card w-full max-w-md p-8">
        <div className="mb-6 text-center">
          <div className="mx-auto mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-navy-900 text-white">
            <CarFront className="h-6 w-6" />
          </div>
          <h1 className="text-2xl font-bold text-navy-900">Create Customer Account</h1>
          <p className="mt-1 text-sm text-steel-500">Start booking verified vehicles in minutes</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="rw-label">Full Name</label>
            <div className="relative">
              <User className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input {...register('fullName')} placeholder="Aarav Mehta" className="rw-input pl-9" />
            </div>
            {errors.fullName && <p className="mt-1 text-xs text-red-600">{errors.fullName.message}</p>}
          </div>
          <div>
            <label className="rw-label">Email Address</label>
            <div className="relative">
              <Mail className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input {...register('email')} type="email" placeholder="aarav@example.com" className="rw-input pl-9" />
            </div>
            {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
          </div>
          <div>
            <label className="rw-label">Phone Number</label>
            <div className="relative">
              <Phone className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input {...register('phone')} placeholder="+91 98765 43210" className="rw-input pl-9" />
            </div>
          </div>
          <div>
            <label className="rw-label">Password</label>
            <div className="relative">
              <Lock className="absolute left-3 top-3 h-4 w-4 text-steel-400" />
              <input {...register('password')} type="password" placeholder="Min. 8 characters" className="rw-input pl-9" />
            </div>
            {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
          </div>

          <button type="submit" disabled={submitting} className="rw-btn-primary w-full py-3">
            {submitting ? 'Creating account...' : 'Create Account'}
          </button>
        </form>

        <p className="mt-5 text-center text-sm text-steel-500">
          Already registered? <Link to="/login" className="font-semibold text-navy-900 hover:underline">Sign In</Link>
        </p>
      </div>
    </div>
  );
}

export function ForgotPasswordPage() {
  const { toast } = useToast();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [step, setStep] = useState<'request' | 'reset'>('request');

  const requestReset = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const res = await authApi.forgotPassword(email);
      toast(res.message);
      if (res.resetToken) setToken(res.resetToken);
      setStep('reset');
    } catch (err) {
      toast(extractErrorMessage(err), 'error');
    }
  };

  const confirmReset = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await authApi.resetPassword({ token, newPassword });
      toast('Password updated! Please log in.');
      navigate('/login');
    } catch (err) {
      toast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <div className="flex min-h-[calc(100vh-4rem)] items-center justify-center bg-steel-100 px-4 py-12">
      <div className="rw-card w-full max-w-md p-8">
        <h1 className="text-2xl font-bold text-navy-900">Reset Password</h1>
        <p className="mt-1 text-sm text-steel-500">
          {step === 'request' ? 'Enter your email to generate a password reset token.' : 'Enter your token and new password.'}
        </p>
        {step === 'request' ? (
          <form onSubmit={requestReset} className="mt-6 space-y-4">
            <div>
              <label className="rw-label">Email Address</label>
              <input value={email} onChange={(e) => setEmail(e.target.value)} type="email" required className="rw-input" />
            </div>
            <button className="rw-btn-primary w-full py-3">Send Reset Token</button>
          </form>
        ) : (
          <form onSubmit={confirmReset} className="mt-6 space-y-4">
            <div>
              <label className="rw-label">Reset Token</label>
              <input value={token} onChange={(e) => setToken(e.target.value)} required className="rw-input" />
            </div>
            <div>
              <label className="rw-label">New Password</label>
              <input value={newPassword} onChange={(e) => setNewPassword(e.target.value)} type="password" minLength={8} required className="rw-input" />
            </div>
            <button className="rw-btn-primary w-full py-3">Update Password</button>
          </form>
        )}
      </div>
    </div>
  );
}
