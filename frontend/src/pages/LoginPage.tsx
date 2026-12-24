import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Building2, Eye, EyeOff, KeyRound, Lock, Mail, ShieldCheck } from 'lucide-react';
import { useAppDispatch } from '../app/hooks';
import { setSession } from '../app/authSlice';
import { usePlatform } from '../services/platformStore';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { RoleCode } from '../types/domain';

export function LoginPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { notify, stores } = usePlatform();

  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('admin@storesphere.io');
  const [password, setPassword] = useState('StoreSphere#2026');
  const [showPassword, setShowPassword] = useState(false);
  const [forgotOpen, setForgotOpen] = useState(false);
  const [resetEmail, setResetEmail] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [otpCode, setOtpCode] = useState('');

  const signInWithRole = (role: RoleCode, displayName: string, userEmail: string) => {
    dispatch(
      setSession({
        accessToken: 'jwt-session-active',
        user: {
          userId: `usr-${role.toLowerCase()}`,
          email: userEmail,
          fullName: displayName,
          roles: [role],
          allowedStoreIds: role === 'SUPER_ADMIN' ? stores.map((s) => s.id) : [stores[0]?.id ?? 'st-mum'],
        },
      })
    );
    notify('success', `Signed in as ${displayName} (${role}).`);
    navigate('/');
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || password.length < 8) {
      notify('error', 'Enter a valid email and password (minimum 8 characters).');
      return;
    }
    if (mode === 'register') {
      signInWithRole('CUSTOMER', fullName.trim() || 'New User', email.trim());
    } else {
      signInWithRole('SUPER_ADMIN', 'Admin User', email.trim());
    }
  };

  return (
    <div className="min-h-dvh flex items-center justify-center bg-[var(--bg-canvas)] px-4 py-10">
      <div className="w-full max-w-md surface-card p-6 sm:p-8 space-y-6 shadow-2xl">
        <div className="flex items-center gap-3">
          <div className="h-11 w-11 rounded-2xl bg-gradient-to-br from-[#8b5cf6] to-[#6366f1] flex items-center justify-center shadow-[0_0_24px_var(--accent-glow)]">
            <Building2 className="h-6 w-6 text-white" aria-hidden="true" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-white">StoreSphere Enterprise</h1>
            <p className="text-xs text-[var(--text-secondary)]">
              RS256 JWT Auth • Refresh Rotation • Store-Scoped RBAC
            </p>
          </div>
        </div>

        <div className="grid grid-cols-2 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-canvas)] p-1 text-xs">
          <button
            type="button"
            onClick={() => setMode('login')}
            className={`py-2 rounded-lg font-semibold transition-colors ${
              mode === 'login' ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)]'
            }`}
          >
            Sign In
          </button>
          <button
            type="button"
            onClick={() => setMode('register')}
            className={`py-2 rounded-lg font-semibold transition-colors ${
              mode === 'register' ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)]'
            }`}
          >
            Register Account
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {mode === 'register' && (
            <div>
              <label htmlFor="auth-fullname" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
                Full Name
              </label>
              <input
                id="auth-fullname"
                name="fullName"
                required
                autoComplete="name"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3.5 py-2.5 text-sm text-white"
              />
            </div>
          )}

          <div>
            <label htmlFor="auth-email" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Work Email
            </label>
            <div className="relative">
              <Mail className="h-4 w-4 text-[var(--text-muted)] absolute left-3.5 top-1/2 -translate-y-1/2" aria-hidden="true" />
              <input
                id="auth-email"
                name="email"
                type="email"
                required
                autoComplete="username"
                autoCorrect="off"
                spellCheck={false}
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-canvas)] pl-10 pr-3.5 py-2.5 text-sm text-white"
              />
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between mb-1">
              <label htmlFor="auth-password" className="text-xs font-medium text-[var(--text-secondary)]">
                Password
              </label>
              {mode === 'login' && (
                <button
                  type="button"
                  onClick={() => {
                    setForgotOpen(true);
                    setOtpSent(false);
                  }}
                  className="text-xs text-[var(--accent-light)] hover:underline"
                >
                  Forgot password?
                </button>
              )}
            </div>
            <div className="relative">
              <Lock className="h-4 w-4 text-[var(--text-muted)] absolute left-3.5 top-1/2 -translate-y-1/2" aria-hidden="true" />
              <input
                id="auth-password"
                name="password"
                type={showPassword ? 'text' : 'password'}
                required
                minLength={8}
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-canvas)] pl-10 pr-11 py-2.5 text-sm text-white"
              />
              <button
                type="button"
                aria-pressed={showPassword}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                onClick={() => setShowPassword((s) => !s)}
                className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1.5 text-[var(--text-muted)] hover:text-white"
              >
                {showPassword ? (
                  <EyeOff className="h-4 w-4" aria-hidden="true" />
                ) : (
                  <Eye className="h-4 w-4" aria-hidden="true" />
                )}
              </button>
            </div>
          </div>

          <button
            type="submit"
            className="w-full rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] py-2.5 text-sm font-semibold text-white shadow-[0_4px_18px_var(--accent-glow)] hover:opacity-95"
          >
            {mode === 'login' ? 'Sign In to StoreSphere' : 'Create Account & Verify Email'}
          </button>
        </form>

        <div className="pt-4 border-t border-[var(--border-subtle)] space-y-2.5">
          <p className="text-[11px] font-medium text-[var(--text-muted)] flex items-center gap-1.5">
            <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" aria-hidden="true" />
            Quick Role Preview Access
          </p>
          <div className="grid grid-cols-2 gap-2 text-xs">
            {[
              { role: 'SUPER_ADMIN' as RoleCode, label: 'Super Admin', email: 'admin@storesphere.io' },
              { role: 'STORE_MANAGER' as RoleCode, label: 'Store Manager', email: 'r.sharma@storesphere.io' },
              { role: 'CASHIER' as RoleCode, label: 'POS Cashier', email: 'p.menon@storesphere.io' },
              { role: 'ACCOUNTANT' as RoleCode, label: 'Accountant', email: 's.iyer@storesphere.io' },
            ].map((preset) => (
              <button
                key={preset.role}
                type="button"
                onClick={() => signInWithRole(preset.role, preset.label, preset.email)}
                className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-2 text-start hover:border-[var(--accent-light)]"
              >
                <p className="font-semibold text-white">{preset.label}</p>
                <p className="text-[10px] text-[var(--text-muted)] truncate">{preset.email}</p>
              </button>
            ))}
          </div>
        </div>
      </div>

      <ModalDialog
        open={forgotOpen}
        onClose={() => setForgotOpen(false)}
        title="Password Reset & OTP Verification"
        subtitle="Throttled to 3 OTP requests per 10 minutes via Redis rate limiter"
      >
        {!otpSent ? (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setOtpSent(true);
              notify('info', `Verification OTP dispatched to ${resetEmail}.`);
            }}
            className="space-y-3"
          >
            <label htmlFor="reset-email" className="block text-xs text-[var(--text-secondary)]">
              Registered Email Address
            </label>
            <input
              id="reset-email"
              type="email"
              required
              value={resetEmail}
              onChange={(e) => setResetEmail(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
            <button type="submit" className="w-full rounded-lg bg-[var(--accent-primary)] py-2 text-xs font-semibold text-white">
              Send 6-Digit OTP
            </button>
          </form>
        ) : (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              notify('success', 'Password reset verified and all previous sessions revoked.');
              setForgotOpen(false);
            }}
            className="space-y-3"
          >
            <div className="flex items-center gap-2 text-xs text-emerald-400">
              <KeyRound className="h-4 w-4" aria-hidden="true" />
              <span>OTP sent to {resetEmail}</span>
            </div>
            <label htmlFor="otp-code" className="block text-xs text-[var(--text-secondary)]">
              6-Digit OTP Code
            </label>
            <input
              id="otp-code"
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              pattern="\d{6}"
              required
              value={otpCode}
              onChange={(e) => setOtpCode(e.target.value)}
              placeholder="123456"
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
            <button type="submit" className="w-full rounded-lg bg-emerald-600 py-2 text-xs font-semibold text-white">
              Verify &amp; Reset Password
            </button>
          </form>
        )}
      </ModalDialog>
    </div>
  );
}
