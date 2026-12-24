import { useState } from 'react';
import { Bell, CheckCheck, Megaphone } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ModalDialog } from '../components/ui/ModalDialog';

export function NotificationsPage() {
  const { notifications, markNotificationRead, markAllNotificationsRead, broadcastAnnouncement } = usePlatform();
  const [filter, setFilter] = useState<'ALL' | 'UNREAD'>('ALL');
  const [modalOpen, setModalOpen] = useState(false);
  const [title, setTitle] = useState('');
  const [message, setMessage] = useState('');

  const items = filter === 'UNREAD' ? notifications.filter((n) => !n.read) : notifications;

  const handleBroadcast = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !message.trim()) return;
    broadcastAnnouncement(title.trim(), message.trim());
    setTitle('');
    setMessage('');
    setModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Real-Time Alerts & Notifications"
        subtitle="Kafka + WebSocket STOMP live updates for low stock, orders, payments, POs & store announcements"
        actions={
          <>
            <button
              type="button"
              onClick={markAllNotificationsRead}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-3.5 py-2 text-xs font-medium text-white hover:border-[var(--border-strong)]"
            >
              <CheckCheck className="h-4 w-4 text-emerald-400" aria-hidden="true" />
              <span>Mark All Read</span>
            </button>
            <button
              type="button"
              onClick={() => setModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
            >
              <Megaphone className="h-4 w-4" aria-hidden="true" />
              <span>Broadcast Announcement</span>
            </button>
          </>
        }
      />

      <div className="inline-flex rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-1 text-xs">
        <button
          type="button"
          onClick={() => setFilter('ALL')}
          className={`px-3.5 py-1.5 rounded-lg font-medium ${filter === 'ALL' ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)]'}`}
        >
          All ({notifications.length})
        </button>
        <button
          type="button"
          onClick={() => setFilter('UNREAD')}
          className={`px-3.5 py-1.5 rounded-lg font-medium ${filter === 'UNREAD' ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)]'}`}
        >
          Unread ({notifications.filter((n) => !n.read).length})
        </button>
      </div>

      <section aria-label="Notifications Feed" className="surface-card divide-y divide-[var(--border-subtle)]">
        {items.map((n) => (
          <div key={n.id} className={`p-4 flex flex-wrap items-start justify-between gap-3 ${!n.read ? 'bg-[#7c3aed]/5' : ''}`}>
            <div className="flex items-start gap-3">
              <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
                <Bell className="h-4 w-4" aria-hidden="true" />
              </div>
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <p className="text-sm font-semibold text-white">{n.title}</p>
                  <StatusBadge status={n.severity} />
                  {!n.read && (
                    <span className="rounded-full bg-[#7c3aed] px-2 py-0.5 text-[10px] font-semibold text-white">
                      NEW
                    </span>
                  )}
                </div>
                <p className="text-xs text-[var(--text-secondary)] mt-1">{n.message}</p>
                <p className="text-[11px] text-[var(--text-muted)] mt-1">
                  {n.category} • {n.timestamp}
                </p>
              </div>
            </div>
            {!n.read && (
              <button
                type="button"
                onClick={() => markNotificationRead(n.id)}
                className="rounded-lg border border-[var(--border-subtle)] px-2.5 py-1 text-xs text-[var(--text-secondary)] hover:text-white"
              >
                Mark Read
              </button>
            )}
          </div>
        ))}
      </section>

      <ModalDialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Broadcast Store Announcement"
        subtitle="Publishes immediately to /topic/stores/*/announcements via WebSocket STOMP"
        footer={
          <>
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="notif-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Send Broadcast</button>
          </>
        }
      >
        <form id="notif-form" onSubmit={handleBroadcast} className="space-y-3">
          <div>
            <label htmlFor="ntf-title" className="block text-xs text-[var(--text-secondary)] mb-1">Announcement Title *</label>
            <input id="ntf-title" required value={title} onChange={(e) => setTitle(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="ntf-msg" className="block text-xs text-[var(--text-secondary)] mb-1">Message *</label>
            <textarea id="ntf-msg" required rows={3} value={message} onChange={(e) => setMessage(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
