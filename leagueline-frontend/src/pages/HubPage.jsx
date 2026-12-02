import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Shield } from 'lucide-react';
import { getLeaderboard, getLeagues, getMatches, getStandings } from '../services/leagueService.js';
import { Badge, Empty, Spinner, fmtDate } from '../components/ui.jsx';

const GAMES = ['Mobile Legends: Bang Bang', 'Valorant', 'Dota 2'];
const TABS = ['Standings', 'Schedule', 'Leaderboards'];

function Standings({ id }) {
  const { data, isLoading } = useQuery({ queryKey: ['standings', id], queryFn: () => getStandings(id) });
  if (isLoading) return <Spinner />;
  if (!data?.length) return <Empty title="No standings yet" hint="Standings appear once teams are approved and results are published." />;

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[560px] text-left text-sm">
        <thead className="text-ink-500">
          <tr>
            <th className="p-3">Rank</th>
            <th>Team</th>
            <th>Played</th>
            <th>W-L</th>
            <th>Series pts</th>
            <th>Win rate</th>
          </tr>
        </thead>
        <tbody>
          {data.map((r, i) => (
            <tr key={r.teamId} className="border-t border-ink-700">
              <td className={`p-3 font-display text-lg ${i === 0 ? 'text-volt' : ''}`}>{r.rank ?? i + 1}</td>
              <td>
                <Link to={`/teams/${r.teamId}`} className="flex items-center gap-3 font-medium text-white hover:text-volt">
                  <span className="flex h-8 w-8 items-center justify-center overflow-hidden rounded bg-ink-800">
                    {r.logo ? (
                      <img src={r.logo} alt={r.team} className="h-full w-full object-cover" />
                    ) : (
                      <Shield className="h-4 w-4 text-volt" />
                    )}
                  </span>
                  <span>
                    {r.team} {r.tag && <span className="text-xs text-ink-500">[{r.tag}]</span>}
                  </span>
                </Link>
              </td>
              <td>{r.played}</td>
              <td>{r.wins}-{r.losses}</td>
              <td className="font-semibold text-white">{r.points}</td>
              <td>{Number(r.winRate || 0).toFixed(1)}%</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Schedule({ id }) {
  const { data, isLoading } = useQuery({ queryKey: ['matches', id], queryFn: () => getMatches(id) });
  if (isLoading) return <Spinner />;
  const items = data || [];
  const upcoming = items.filter((m) => m.status === 'SCHEDULED' || m.status === 'AWAITING_VERIFICATION');
  const completed = items.filter((m) => m.status === 'COMPLETED');

  const Section = ({ title, list }) => (
    <section className="mb-6">
      <h3 className="mb-2 text-base font-semibold text-white">{title}</h3>
      {list.length === 0 ? (
        <p className="text-sm text-ink-500">Nothing here yet.</p>
      ) : (
        <ul className="divide-y divide-ink-700 rounded-md border border-ink-700">
          {list.map((m) => (
            <li key={m.id} className="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
              <span className="font-medium text-white">
                {m.home} {m.homeTag && <span className="text-xs text-ink-500">[{m.homeTag}]</span>}{' '}
                <span className="text-ink-500">vs</span>{' '}
                {m.away} {m.awayTag && <span className="text-xs text-ink-500">[{m.awayTag}]</span>}
              </span>
              <span className="flex items-center gap-3 text-ink-500">
                {m.status === 'COMPLETED' && m.homeScore != null && m.awayScore != null && (
                  <span className="font-display text-base font-semibold text-volt">
                    {m.homeScore} - {m.awayScore}
                  </span>
                )}
                {m.status === 'AWAITING_VERIFICATION' && (
                  <span className="rounded border border-amber-500/40 bg-amber-500/15 px-2 py-0.5 text-xs text-amber-300">
                    Verifying
                  </span>
                )}
                <span>{m.format} · {fmtDate(m.at)}</span>
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );

  return (
    <>
      <Section title="Upcoming & Active" list={upcoming} />
      <Section title="Completed" list={completed} />
    </>
  );
}

function Leaderboards({ id }) {
  const { data, isLoading } = useQuery({ queryKey: ['leaderboard', id], queryFn: () => getLeaderboard(id) });
  if (isLoading) return <Spinner />;
  if (!data?.length) {
    return <Empty title="No player stats yet" hint="Player K/D/A leaderboards update once match results are verified." />;
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[560px] text-left text-sm">
        <thead className="text-ink-500">
          <tr>
            <th className="p-3">#</th>
            <th>Player</th>
            <th>Team</th>
            <th>Matches</th>
            <th>K</th>
            <th>D</th>
            <th>A</th>
            <th>KDA</th>
          </tr>
        </thead>
        <tbody>
          {data.map((p, i) => (
            <tr key={p.playerId} className="border-t border-ink-700">
              <td className={`p-3 font-display ${i === 0 ? 'text-volt' : ''}`}>{p.rank ?? i + 1}</td>
              <td className="font-medium text-white">
                {p.ign} <span className="text-xs text-ink-500">{p.role}</span>
              </td>
              <td>
                <Link to={`/teams/${p.teamId}`} className="hover:text-volt">
                  {p.team} {p.teamTag && <span className="text-xs text-ink-500">[{p.teamTag}]</span>}
                </Link>
              </td>
              <td>{p.gamesPlayed}</td>
              <td>{p.kills}</td>
              <td>{p.deaths}</td>
              <td>{p.assists}</td>
              <td className="font-semibold text-volt">{Number(p.kda || 0).toFixed(2)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default function HubPage() {
  const { leagueId } = useParams();
  const navigate = useNavigate();
  const [game, setGame] = useState('All');
  const [tab, setTab] = useState('Standings');
  const { data: leagues, isLoading, isError } = useQuery({ queryKey: ['leagues', game], queryFn: () => getLeagues(game) });
  const selected = leagues?.find((l) => String(l.id) === leagueId) || leagues?.[0];

  useEffect(() => {
    if (!leagueId && selected) navigate(`/leagues/${selected.id}`, { replace: true });
  }, [leagueId, selected, navigate]);

  return (
    <>
      <section className="mb-8">
        <h1 className="max-w-2xl text-4xl font-bold leading-tight md:text-5xl">Every match, every score, in one place.</h1>
        <p className="mt-3 max-w-xl text-slate-400">Follow community and school esports leagues. Check standings, see when your team plays, and find the top players.</p>
        <div className="mt-5 flex flex-wrap gap-2" role="group" aria-label="Filter by game">
          {['All', ...GAMES].map((g) => (
            <button
              key={g}
              onClick={() => { setGame(g); navigate('/'); }}
              aria-pressed={game === g}
              className={`rounded-full border px-4 py-1.5 text-sm ${
                game === g ? 'border-volt bg-volt/10 text-volt' : 'border-ink-700 text-slate-300 hover:bg-ink-800'
              }`}
            >
              {g}
            </button>
          ))}
        </div>
      </section>

      {isLoading ? (
        <Spinner />
      ) : isError ? (
        <div className="panel p-6 text-sm text-amber-300">
          Unable to connect to the LeagueLine backend API. Make sure the Spring Boot server is running on port 8080.
        </div>
      ) : !leagues?.length ? (
        <Empty title={`No ${game} leagues yet`} hint="Try another game." />
      ) : (
        <div className="grid gap-6 lg:grid-cols-[280px_1fr]">
          <ul className="space-y-2">
            {leagues.map((l) => (
              <li key={l.id}>
                <Link to={`/leagues/${l.id}`} className={`panel block p-4 ${selected?.id === l.id ? 'border-volt' : 'hover:bg-ink-800'}`}>
                  <p className="font-display font-semibold text-white">{l.name}</p>
                  <p className="mt-1 text-sm text-ink-500">{l.game} · {l.teams} teams</p>
                  <div className="mt-2"><Badge status={l.status} /></div>
                </Link>
              </li>
            ))}
          </ul>

          <section className="panel min-w-0 overflow-hidden">
            {selected?.bannerUrl && (
              <img
                src={selected.bannerUrl}
                alt={selected.name}
                className="h-40 w-full border-b border-ink-700 object-cover"
              />
            )}
            <div className="flex gap-1 border-b border-ink-700 px-2" role="tablist">
              {TABS.map((t) => (
                <button
                  key={t}
                  role="tab"
                  aria-selected={tab === t}
                  onClick={() => setTab(t)}
                  className={`border-b-2 px-4 py-3 text-sm font-medium ${
                    tab === t ? 'border-volt text-volt' : 'border-transparent text-slate-400 hover:text-white'
                  }`}
                >
                  {t}
                </button>
              ))}
            </div>
            <div className="p-2 sm:p-4">
              {selected && tab === 'Standings' && <Standings id={selected.id} />}
              {selected && tab === 'Schedule' && <Schedule id={selected.id} />}
              {selected && tab === 'Leaderboards' && <Leaderboards id={selected.id} />}
            </div>
          </section>
        </div>
      )}
    </>
  );
}