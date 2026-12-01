import { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Shield, Trash2, UserRound } from 'lucide-react';
import {
  addPlayer,
  getLeagues,
  getMyRegistrations,
  getMyRoster,
  getMyTeam,
  registerTeam,
  removePlayer,
} from '../../services/leagueService.js';
import { useImagePreview } from '../../hooks/useImagePreview.js';
import { ImagePicker, PageHeader, Spinner, Empty } from '../../components/ui.jsx';

const ROLES = [
  'Jungler',
  'Roamer',
  'Mid Lane',
  'Gold Lane',
  'EXP Lane',
  'Duelist',
  'Controller',
  'Sentinel',
  'Initiator',
  'Carry',
  'Support',
];

const STATUS_BADGE = {
  PENDING: 'border-amber-500/40 bg-amber-500/15 text-amber-300',
  APPROVED: 'border-emerald-500/40 bg-emerald-500/15 text-emerald-300',
  REJECTED: 'border-red-500/40 bg-red-500/15 text-red-300',
};

const extractError = (err, fallback) =>
  err?.response?.data?.message || err?.message || fallback;

function TeamForm({ existingTeam }) {
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [tag, setTag] = useState('');
  const [leagueId, setLeagueId] = useState('');
  const [logo, logoUrl, setLogo] = useImagePreview();

  useEffect(() => {
    if (existingTeam?.id) {
      setName(existingTeam.name || '');
      setTag(existingTeam.tag || '');
    }
  }, [existingTeam]);

  const { data: leagues } = useQuery({
    queryKey: ['leagues', 'All'],
    queryFn: () => getLeagues('All'),
  });
  const open = leagues?.filter((l) => l.status === 'REGISTRATION_OPEN') ?? [];

  const m = useMutation({
    mutationFn: registerTeam,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['myTeam'] });
      qc.invalidateQueries({ queryKey: ['myRegistrations'] });
      qc.invalidateQueries({ queryKey: ['roster'] });
      setLeagueId('');
      setLogo(null);
    },
  });

  return (
    <form
      className="panel space-y-4 p-5"
      onSubmit={(e) => {
        e.preventDefault();
        m.mutate({ name, tag, leagueId, logo });
      }}
    >
      <h2 className="text-lg font-semibold text-white">Team registration</h2>
      <div className="grid gap-4 sm:grid-cols-3">
        <div className="sm:col-span-2">
          <label className="label" htmlFor="tn">Team name</label>
          <input
            id="tn"
            className="input"
            placeholder="e.g., Wildcats Esports"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
        </div>
        <div>
          <label className="label" htmlFor="ttag">Unique tag</label>
          <input
            id="ttag"
            className="input uppercase"
            placeholder="e.g., WLD"
            maxLength={10}
            value={tag}
            onChange={(e) => setTag(e.target.value.toUpperCase().replace(/[^A-Z0-9]/g, ''))}
            required
          />
        </div>
      </div>

      <div>
        <label className="label" htmlFor="lg">League season</label>
        <select
          id="lg"
          className="input"
          value={leagueId}
          onChange={(e) => setLeagueId(e.target.value)}
          required
        >
          <option value="">Choose a league with open registration</option>
          {open.map((l) => (
            <option key={l.id} value={l.id}>
              {l.name} — {l.season} ({l.game})
            </option>
          ))}
        </select>
      </div>

      <ImagePicker
        label="Team logo"
        preview={logoUrl || existingTeam?.logo}
        onFile={setLogo}
      />

      <button className="btn-primary" disabled={m.isPending}>
        {m.isPending ? 'Submitting…' : 'Submit registration'}
      </button>

      {m.isSuccess && (
        <p className="text-sm text-emerald-300" role="status">
          Registration sent. The organizer will review it and email you once decided.
        </p>
      )}
      {m.isError && (
        <p className="text-sm text-red-300" role="alert">
          {extractError(m.error, 'Could not submit. Check the details and try again.')}
        </p>
      )}
    </form>
  );
}

function PlayerForm({ hasTeam }) {
  const qc = useQueryClient();
  const [f, setF] = useState({ ign: '', realName: '', role: ROLES[0] });
  const [photo, photoUrl, setPhoto] = useImagePreview();

  const m = useMutation({
    mutationFn: () => addPlayer({ ...f, photo }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['roster'] });
      qc.invalidateQueries({ queryKey: ['myRegistrations'] });
      setF({ ign: '', realName: '', role: ROLES[0] });
      setPhoto(null);
    },
  });

  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });

  return (
    <form
      className="panel space-y-4 p-5"
      onSubmit={(e) => {
        e.preventDefault();
        m.mutate();
      }}
    >
      <h2 className="text-lg font-semibold text-white">Add a player</h2>
      {!hasTeam && (
        <p className="rounded border border-amber-500/30 bg-amber-500/10 px-3 py-2 text-xs text-amber-300">
          Submit your team registration on the left first to unlock roster management.
        </p>
      )}
      <div className="grid gap-4 sm:grid-cols-2">
        <div>
          <label className="label" htmlFor="ign">In-game name</label>
          <input id="ign" className="input" value={f.ign} onChange={set('ign')} required disabled={!hasTeam} />
        </div>
        <div>
          <label className="label" htmlFor="rn">Real name</label>
          <input id="rn" className="input" value={f.realName} onChange={set('realName')} required disabled={!hasTeam} />
        </div>
      </div>
      <div>
        <label className="label" htmlFor="role">Role</label>
        <select id="role" className="input" value={f.role} onChange={set('role')} disabled={!hasTeam}>
          {ROLES.map((r) => (
            <option key={r}>{r}</option>
          ))}
        </select>
      </div>
      <ImagePicker label="Player photo" preview={photoUrl} onFile={setPhoto} round />
      <button className="btn-primary" disabled={!hasTeam || m.isPending}>
        {m.isPending ? 'Adding…' : 'Add to roster'}
      </button>
      {m.isError && (
        <p className="text-sm text-red-300" role="alert">
          {extractError(m.error, 'Could not add player.')}
        </p>
      )}
    </form>
  );
}

export default function RosterPage() {
  const qc = useQueryClient();
  const { data: myTeam } = useQuery({ queryKey: ['myTeam'], queryFn: getMyTeam });
  const { data: registrations } = useQuery({ queryKey: ['myRegistrations'], queryFn: getMyRegistrations });
  const { data: roster, isLoading } = useQuery({ queryKey: ['roster'], queryFn: getMyRoster });

  const del = useMutation({
    mutationFn: removePlayer,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['roster'] });
      qc.invalidateQueries({ queryKey: ['myRegistrations'] });
    },
  });

  const hasTeam = Boolean(myTeam?.id);

  return (
    <>
      <PageHeader title="Team & roster" />

      {hasTeam && (
        <div className="panel mb-6 flex flex-wrap items-center gap-4 p-4">
          <div className="flex h-14 w-14 items-center justify-center overflow-hidden rounded-lg border border-ink-700 bg-ink-800">
            {myTeam.logo ? (
              <img src={myTeam.logo} alt={myTeam.name} className="h-full w-full object-cover" />
            ) : (
              <Shield className="h-6 w-6 text-volt" />
            )}
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h2 className="text-lg font-bold text-white">{myTeam.name}</h2>
              <span className="rounded bg-volt/15 px-2 py-0.5 text-xs font-semibold text-volt">
                [{myTeam.tag}]
              </span>
            </div>
            <p className="text-xs text-slate-400">
              {roster?.length || 0} registered player(s) · {registrations?.length || 0} league application(s)
            </p>
          </div>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <TeamForm existingTeam={myTeam} />
        <PlayerForm hasTeam={hasTeam} />
      </div>

      {registrations?.length > 0 && (
        <div className="mt-8">
          <h2 className="mb-3 text-lg font-semibold text-white">League applications</h2>
          <div className="panel divide-y divide-ink-700">
            {registrations.map((reg) => (
              <div key={reg.id} className="flex flex-wrap items-center justify-between gap-3 p-4">
                <div>
                  <p className="font-medium text-white">
                    {reg.leagueName} <span className="text-xs text-slate-400">({reg.leagueSeason})</span>
                  </p>
                  <p className="text-xs text-slate-400">{reg.leagueGame}</p>
                  {reg.remarks && (
                    <p className="mt-1 text-xs text-slate-300">Organizer note: {reg.remarks}</p>
                  )}
                </div>
                <span className={`rounded border px-2.5 py-1 text-xs font-semibold ${STATUS_BADGE[reg.status] || ''}`}>
                  {reg.status}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}

      <h2 className="mb-3 mt-8 text-lg font-semibold text-white">Current roster</h2>
      {isLoading ? (
        <Spinner />
      ) : !roster?.length ? (
        <div className="panel">
          <Empty title="No players yet" hint="Add at least your starting lineup before the registration deadline." />
        </div>
      ) : (
        <ul className="panel divide-y divide-ink-700">
          {roster.map((p) => (
            <li key={p.id} className="flex items-center gap-3 p-3">
              <span className="flex h-10 w-10 items-center justify-center overflow-hidden rounded-full bg-ink-800 text-ink-500">
                {p.photo ? (
                  <img src={p.photo} alt={p.ign} className="h-full w-full object-cover" />
                ) : (
                  <UserRound className="h-4 w-4" />
                )}
              </span>
              <div className="flex-1">
                <p className="font-medium text-white">{p.ign}</p>
                <p className="text-sm text-ink-500">
                  {p.realName} · {p.role}
                </p>
              </div>
              <button
                className="btn-danger px-2 py-1"
                aria-label={`Remove ${p.ign}`}
                onClick={() => del.mutate(p.id)}
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}