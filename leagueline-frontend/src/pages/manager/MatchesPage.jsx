import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Calendar, Upload } from 'lucide-react';
import { getMyMatches } from '../../services/leagueService.js';
import { Empty, PageHeader, Spinner, fmtDate } from '../../components/ui.jsx';

const STATUS_STYLE = {
  SCHEDULED: 'border-volt/40 bg-volt/15 text-volt',
  AWAITING_VERIFICATION: 'border-amber-500/40 bg-amber-500/15 text-amber-300',
  COMPLETED: 'border-emerald-500/40 bg-emerald-500/15 text-emerald-300',
  CANCELLED: 'border-red-500/40 bg-red-500/15 text-red-300',
};

export default function MatchesPage() {
  const { data: matches = [], isLoading } = useQuery({
    queryKey: ['my-matches'],
    queryFn: getMyMatches,
  });

  return (
    <div className="space-y-6">
      <PageHeader title="Match center" />

      {isLoading ? (
        <Spinner />
      ) : matches.length === 0 ? (
        <div className="panel">
          <Empty
            title="No matches scheduled yet"
            hint="Once your team registration is approved and the organizer schedules a series, your fixtures will appear here."
          />
        </div>
      ) : (
        <div className="space-y-3">
          {matches.map((m) => (
            <div key={m.id} className="panel flex flex-wrap items-center justify-between gap-4 p-5">
              <div className="space-y-1.5">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="rounded bg-ink-800 px-2 py-0.5 text-xs font-semibold text-volt">
                    {m.format}
                  </span>
                  <span className={`rounded border px-2 py-0.5 text-xs font-semibold ${STATUS_STYLE[m.status] || ''}`}>
                    {m.status.replace('_', ' ')}
                  </span>
                  <span className="text-xs text-slate-400">
                    {m.leagueName} · {m.leagueGame}
                  </span>
                </div>

                <h3 className="text-lg font-bold text-white">
                  {m.home} <span className="text-xs text-slate-400">[{m.homeTag}]</span>
                  {m.status === 'COMPLETED' ? (
                    <span className="mx-2 text-volt">{m.homeScore} - {m.awayScore}</span>
                  ) : (
                    <span className="mx-2 text-slate-500">vs</span>
                  )}
                  {m.away} <span className="text-xs text-slate-400">[{m.awayTag}]</span>
                </h3>

                <p className="flex items-center gap-1.5 text-xs text-slate-400">
                  <Calendar className="h-3.5 w-3.5 text-volt" />
                  {fmtDate(m.at)}
                </p>
              </div>

              {(m.status === 'SCHEDULED' || m.status === 'AWAITING_VERIFICATION') && (
                <Link to="/manager/proof" className="btn-primary text-xs">
                  <Upload className="h-3.5 w-3.5" /> Submit proof
                </Link>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}