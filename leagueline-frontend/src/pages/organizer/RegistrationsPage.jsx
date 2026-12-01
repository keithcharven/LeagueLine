import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, Shield, Users, XCircle } from 'lucide-react';
import { getOrganizerRegistrations, reviewRegistration } from '../../services/leagueService.js';
import { Empty, PageHeader, Spinner } from '../../components/ui.jsx';

const FILTERS = ['PENDING', 'APPROVED', 'REJECTED', 'ALL'];

const STATUS_BADGE = {
  PENDING: 'border-amber-500/40 bg-amber-500/15 text-amber-300',
  APPROVED: 'border-emerald-500/40 bg-emerald-500/15 text-emerald-300',
  REJECTED: 'border-red-500/40 bg-red-500/15 text-red-300',
};

export default function RegistrationsPage() {
  const qc = useQueryClient();
  const [filter, setFilter] = useState('PENDING');
  const [remarksMap, setRemarksMap] = useState({});
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  const { data: registrations = [], isLoading } = useQuery({
    queryKey: ['organizerRegistrations', filter],
    queryFn: () => getOrganizerRegistrations(filter),
  });

  const decision = useMutation({
    mutationFn: ({ id, status, remarks }) => reviewRegistration(id, { status, remarks }),
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ['organizerRegistrations'] });
      qc.invalidateQueries({ queryKey: ['leagues'] });
      setFeedback({
        type: 'success',
        text: `${res.teamName} [${res.teamTag}] has been ${res.status.toLowerCase()}. Email notification dispatched.`,
      });
    },
    onError: (err) => {
      setFeedback({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to update registration status.',
      });
    },
  });

  const handleDecision = (regId, status) => {
    setFeedback({ type: '', text: '' });
    decision.mutate({
      id: regId,
      status,
      remarks: remarksMap[regId] || '',
    });
  };

  return (
    <div className="space-y-6">
      <PageHeader title="Team registrations" />

      {feedback.text && (
        <div
          className={`rounded-md border px-4 py-3 text-sm ${
            feedback.type === 'error'
              ? 'border-red-500/40 bg-red-500/10 text-red-300'
              : 'border-emerald-500/40 bg-emerald-500/10 text-emerald-300'
          }`}
        >
          {feedback.text}
        </div>
      )}

      <div className="flex flex-wrap gap-2">
        {FILTERS.map((f) => (
          <button
            key={f}
            type="button"
            onClick={() => setFilter(f)}
            className={`rounded-md border px-3 py-1.5 text-xs font-medium transition ${
              filter === f
                ? 'border-volt bg-volt/15 text-volt'
                : 'border-ink-700 bg-ink-900 text-slate-300 hover:bg-ink-800'
            }`}
          >
            {f}
          </button>
        ))}
      </div>

      {isLoading ? (
        <Spinner />
      ) : registrations.length === 0 ? (
        <div className="panel">
          <Empty
            title={`No ${filter.toLowerCase()} applications`}
            hint="Team applications submitted by managers will appear here for review."
          />
        </div>
      ) : (
        <div className="space-y-4">
          {registrations.map((reg) => (
            <div key={reg.id} className="panel space-y-4 p-5">
              <div className="flex flex-wrap items-start justify-between gap-4">
                <div className="flex items-center gap-4">
                  <div className="flex h-14 w-14 items-center justify-center overflow-hidden rounded-lg border border-ink-700 bg-ink-800">
                    {reg.teamLogo ? (
                      <img src={reg.teamLogo} alt={reg.teamName} className="h-full w-full object-cover" />
                    ) : (
                      <Shield className="h-6 w-6 text-volt" />
                    )}
                  </div>
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-lg font-bold text-white">{reg.teamName}</h3>
                      <span className="rounded bg-volt/15 px-2 py-0.5 text-xs font-semibold text-volt">
                        [{reg.teamTag}]
                      </span>
                      <span className={`rounded border px-2 py-0.5 text-xs font-semibold ${STATUS_BADGE[reg.status] || ''}`}>
                        {reg.status}
                      </span>
                    </div>
                    <p className="mt-0.5 text-sm text-slate-300">
                      {reg.leagueName} — {reg.leagueSeason} ({reg.leagueGame})
                    </p>
                    <p className="text-xs text-slate-400">
                      Manager: {reg.managerName} ({reg.managerEmail}) · {reg.playerCount} player(s)
                    </p>
                  </div>
                </div>
              </div>

              {reg.players?.length > 0 && (
                <div className="rounded-md border border-ink-700 bg-ink-900/60 p-3">
                  <p className="mb-2 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-slate-400">
                    <Users className="h-3.5 w-3.5 text-volt" /> Submitted Roster
                  </p>
                  <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
                    {reg.players.map((p) => (
                      <div key={p.id} className="flex items-center gap-2 text-xs text-slate-200">
                        <span className="font-semibold text-white">{p.ign}</span>
                        <span className="text-slate-400">({p.role})</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div className="flex flex-col gap-3 border-t border-ink-700 pt-4 sm:flex-row sm:items-center">
                <input
                  type="text"
                  className="input flex-1 text-sm"
                  placeholder="Optional organizer remarks (included in email notification)..."
                  value={remarksMap[reg.id] ?? reg.remarks ?? ''}
                  onChange={(e) => setRemarksMap((prev) => ({ ...prev, [reg.id]: e.target.value }))}
                />
                <div className="flex gap-2">
                  <button
                    type="button"
                    disabled={decision.isPending}
                    onClick={() => handleDecision(reg.id, 'APPROVED')}
                    className="flex items-center gap-1.5 rounded-md border border-emerald-500/40 bg-emerald-500/15 px-3 py-2 text-xs font-semibold text-emerald-300 hover:bg-emerald-500/25"
                  >
                    <CheckCircle2 className="h-4 w-4" /> Approve
                  </button>
                  <button
                    type="button"
                    disabled={decision.isPending}
                    onClick={() => handleDecision(reg.id, 'REJECTED')}
                    className="flex items-center gap-1.5 rounded-md border border-red-500/40 bg-red-500/15 px-3 py-2 text-xs font-semibold text-red-300 hover:bg-red-500/25"
                  >
                    <XCircle className="h-4 w-4" /> Reject
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}