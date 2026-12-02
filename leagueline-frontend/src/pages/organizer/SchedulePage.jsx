import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CalendarClock, Plus, Trash2, X } from 'lucide-react';
import {
  deleteMatch,
  getApprovedTeamsForLeague,
  getOrganizerLeagues,
  getOrganizerMatches,
  rescheduleMatch,
  scheduleMatch,
} from '../../services/leagueService.js';
import { Empty, PageHeader, Spinner, fmtDate } from '../../components/ui.jsx';

const FORMATS = ['BO1', 'BO3', 'BO5'];

const STATUS_STYLE = {
  SCHEDULED: 'border-volt/40 bg-volt/15 text-volt',
  AWAITING_VERIFICATION: 'border-amber-500/40 bg-amber-500/15 text-amber-300',
  COMPLETED: 'border-emerald-500/40 bg-emerald-500/15 text-emerald-300',
  CANCELLED: 'border-red-500/40 bg-red-500/15 text-red-300',
};

const toDateTimeLocal = (iso) => (iso ? String(iso).slice(0, 16) : '');

export default function SchedulePage() {
  const qc = useQueryClient();
  const [leagueFilter, setLeagueFilter] = useState('');
  const [form, setForm] = useState({
    leagueId: '',
    homeTeamId: '',
    awayTeamId: '',
    scheduledAt: '',
    seriesFormat: 'BO3',
  });
  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [rescheduleForm, setRescheduleForm] = useState({ scheduledAt: '', seriesFormat: 'BO3' });
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  const { data: leagues = [] } = useQuery({
    queryKey: ['organizerLeagues'],
    queryFn: () => getOrganizerLeagues('All'),
  });

  const { data: approvedTeams = [], isFetching: loadingTeams } = useQuery({
    queryKey: ['approvedTeams', form.leagueId],
    queryFn: () => getApprovedTeamsForLeague(form.leagueId),
    enabled: Boolean(form.leagueId),
  });

  const { data: matches = [], isLoading } = useQuery({
    queryKey: ['organizerMatches', leagueFilter],
    queryFn: () => getOrganizerMatches(leagueFilter),
  });

  const createMutation = useMutation({
    mutationFn: scheduleMatch,
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ['organizerMatches'] });
      setForm((prev) => ({ ...prev, homeTeamId: '', awayTeamId: '', scheduledAt: '' }));
      setFeedback({
        type: 'success',
        text: `Scheduled ${res.home} vs ${res.away} (${res.format}). Email notifications dispatched to both managers.`,
      });
    },
    onError: (err) => {
      setFeedback({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to schedule match.',
      });
    },
  });

  const rescheduleMutation = useMutation({
    mutationFn: ({ id, payload }) => rescheduleMatch(id, payload),
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ['organizerMatches'] });
      setRescheduleTarget(null);
      setFeedback({
        type: 'success',
        text: `Rescheduled ${res.home} vs ${res.away}. Updated email alerts dispatched to both managers.`,
      });
    },
    onError: (err) => {
      setFeedback({
        type: 'error',
        text: err?.response?.data?.message || 'Failed to reschedule match.',
      });
    },
  });

  const deleteMutation = useMutation({
    mutationFn: deleteMatch,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['organizerMatches'] });
      setFeedback({ type: 'success', text: 'Scheduled match deleted.' });
    },
    onError: (err) => {
      setFeedback({
        type: 'error',
        text: err?.response?.data?.message || 'Could not delete match.',
      });
    },
  });

  const handleLeagueSelect = (leagueId) => {
    const selected = leagues.find((l) => String(l.id) === String(leagueId));
    setForm({
      leagueId,
      homeTeamId: '',
      awayTeamId: '',
      scheduledAt: form.scheduledAt,
      seriesFormat: selected?.defaultSeriesFormat || 'BO3',
    });
  };

  const handleCreateSubmit = (e) => {
    e.preventDefault();
    setFeedback({ type: '', text: '' });
    if (form.homeTeamId === form.awayTeamId) {
      setFeedback({ type: 'error', text: 'Home team and away team must be different.' });
      return;
    }
    createMutation.mutate({
      leagueId: Number(form.leagueId),
      homeTeamId: Number(form.homeTeamId),
      awayTeamId: Number(form.awayTeamId),
      scheduledAt: form.scheduledAt,
      seriesFormat: form.seriesFormat,
    });
  };

  const openReschedule = (match) => {
    setFeedback({ type: '', text: '' });
    setRescheduleTarget(match);
    setRescheduleForm({
      scheduledAt: toDateTimeLocal(match.at),
      seriesFormat: match.format || 'BO3',
    });
  };

  const handleRescheduleSubmit = (e) => {
    e.preventDefault();
    rescheduleMutation.mutate({
      id: rescheduleTarget.id,
      payload: rescheduleForm,
    });
  };

  return (
    <div className="space-y-6">
      <PageHeader title="Match scheduler" />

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

      <form onSubmit={handleCreateSubmit} className="panel space-y-4 p-5">
        <h2 className="flex items-center gap-2 text-lg font-semibold text-white">
          <Plus className="h-4 w-4 text-volt" /> Schedule a match series
        </h2>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label className="label" htmlFor="sched-league">League</label>
            <select
              id="sched-league"
              className="input"
              value={form.leagueId}
              onChange={(e) => handleLeagueSelect(e.target.value)}
              required
            >
              <option value="">Select league</option>
              {leagues.map((l) => (
                <option key={l.id} value={l.id}>
                  {l.name} — {l.season}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="label" htmlFor="sched-home">Home team</label>
            <select
              id="sched-home"
              className="input"
              value={form.homeTeamId}
              onChange={(e) => setForm({ ...form, homeTeamId: e.target.value })}
              disabled={!form.leagueId || approvedTeams.length < 2}
              required
            >
              <option value="">{loadingTeams ? 'Loading teams...' : 'Select home team'}</option>
              {approvedTeams.map((t) => (
                <option key={t.id} value={t.id} disabled={String(t.id) === String(form.awayTeamId)}>
                  {t.name} [{t.tag}]
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="label" htmlFor="sched-away">Away team</label>
            <select
              id="sched-away"
              className="input"
              value={form.awayTeamId}
              onChange={(e) => setForm({ ...form, awayTeamId: e.target.value })}
              disabled={!form.leagueId || approvedTeams.length < 2}
              required
            >
              <option value="">{loadingTeams ? 'Loading teams...' : 'Select away team'}</option>
              {approvedTeams.map((t) => (
                <option key={t.id} value={t.id} disabled={String(t.id) === String(form.homeTeamId)}>
                  {t.name} [{t.tag}]
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="label" htmlFor="sched-time">Match date &amp; time</label>
            <input
              id="sched-time"
              type="datetime-local"
              className="input"
              value={form.scheduledAt}
              onChange={(e) => setForm({ ...form, scheduledAt: e.target.value })}
              required
            />
          </div>

          <div>
            <label className="label" htmlFor="sched-format">Series format</label>
            <select
              id="sched-format"
              className="input"
              value={form.seriesFormat}
              onChange={(e) => setForm({ ...form, seriesFormat: e.target.value })}
            >
              {FORMATS.map((fmt) => (
                <option key={fmt} value={fmt}>{fmt}</option>
              ))}
            </select>
          </div>

          <div className="flex items-end">
            <button
              type="submit"
              className="btn-primary w-full justify-center"
              disabled={createMutation.isPending || approvedTeams.length < 2}
            >
              {createMutation.isPending ? 'Scheduling…' : 'Schedule & notify managers'}
            </button>
          </div>
        </div>

        {form.leagueId && !loadingTeams && approvedTeams.length < 2 && (
          <p className="rounded border border-amber-500/30 bg-amber-500/10 px-3 py-2 text-xs text-amber-300">
            At least 2 approved teams are required in this league before you can schedule a match. Approve teams under Registrations first.
          </p>
        )}
      </form>

      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-semibold text-white">Scheduled fixtures</h2>
        <select
          aria-label="Filter matches by league"
          className="input w-auto text-sm"
          value={leagueFilter}
          onChange={(e) => setLeagueFilter(e.target.value)}
        >
          <option value="">All leagues</option>
          {leagues.map((l) => (
            <option key={l.id} value={l.id}>{l.name}</option>
          ))}
        </select>
      </div>

      {isLoading ? (
        <Spinner />
      ) : matches.length === 0 ? (
        <div className="panel">
          <Empty title="No matches scheduled yet" hint="Use the form above to create your first match series." />
        </div>
      ) : (
        <div className="space-y-3">
          {matches.map((m) => (
            <div key={m.id} className="panel p-4">
              <div className="flex flex-wrap items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="rounded bg-ink-800 px-2 py-0.5 text-xs font-semibold text-volt">
                      {m.format}
                    </span>
                    <span className={`rounded border px-2 py-0.5 text-xs font-semibold ${STATUS_STYLE[m.status] || ''}`}>
                      {m.status.replace('_', ' ')}
                    </span>
                    <span className="text-xs text-slate-400">{m.leagueName}</span>
                  </div>
                  <p className="text-base font-bold text-white">
                    {m.home} <span className="text-xs text-slate-400">[{m.homeTag}]</span>
                    {m.status === 'COMPLETED' ? (
                      <span className="mx-2 text-volt">{m.homeScore} - {m.awayScore}</span>
                    ) : (
                      <span className="mx-2 text-slate-500">vs</span>
                    )}
                    {m.away} <span className="text-xs text-slate-400">[{m.awayTag}]</span>
                  </p>
                  <p className="text-xs text-slate-400">{fmtDate(m.at)}</p>
                </div>

                {m.status !== 'COMPLETED' && (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => openReschedule(m)}
                      className="flex items-center gap-1.5 rounded-md border border-ink-700 px-3 py-1.5 text-xs font-medium text-slate-200 hover:border-volt hover:text-volt"
                    >
                      <CalendarClock className="h-3.5 w-3.5" /> Reschedule
                    </button>
                    {m.status === 'SCHEDULED' && (
                      <button
                        type="button"
                        onClick={() => {
                          if (window.confirm(`Delete ${m.home} vs ${m.away}?`)) {
                            deleteMutation.mutate(m.id);
                          }
                        }}
                        className="rounded-md border border-ink-700 p-1.5 text-slate-400 hover:border-red-500/40 hover:text-red-400"
                        title="Delete match"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    )}
                  </div>
                )}
              </div>

              {rescheduleTarget?.id === m.id && (
                <form
                  onSubmit={handleRescheduleSubmit}
                  className="mt-4 flex flex-wrap items-end gap-3 border-t border-ink-700 pt-4"
                >
                  <div>
                    <label className="label" htmlFor={`resched-time-${m.id}`}>New date &amp; time</label>
                    <input
                      id={`resched-time-${m.id}`}
                      type="datetime-local"
                      className="input text-sm"
                      value={rescheduleForm.scheduledAt}
                      onChange={(e) => setRescheduleForm({ ...rescheduleForm, scheduledAt: e.target.value })}
                      required
                    />
                  </div>
                  <div>
                    <label className="label" htmlFor={`resched-fmt-${m.id}`}>Format</label>
                    <select
                      id={`resched-fmt-${m.id}`}
                      className="input text-sm"
                      value={rescheduleForm.seriesFormat}
                      onChange={(e) => setRescheduleForm({ ...rescheduleForm, seriesFormat: e.target.value })}
                    >
                      {FORMATS.map((fmt) => (
                        <option key={fmt} value={fmt}>{fmt}</option>
                      ))}
                    </select>
                  </div>
                  <button type="submit" disabled={rescheduleMutation.isPending} className="btn-primary text-xs">
                    {rescheduleMutation.isPending ? 'Updating…' : 'Save & notify'}
                  </button>
                  <button
                    type="button"
                    onClick={() => setRescheduleTarget(null)}
                    className="rounded-md border border-ink-700 p-2 text-slate-400 hover:text-white"
                    aria-label="Cancel reschedule"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </form>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}