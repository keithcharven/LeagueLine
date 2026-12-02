import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { getMyMatches, getMyRoster, submitProof } from '../../services/leagueService.js';
import { useImagePreview } from '../../hooks/useImagePreview.js';
import { Empty, ImagePicker, PageHeader, Spinner, fmtDate } from '../../components/ui.jsx';

export default function ProofPage() {
  const qc = useQueryClient();
  const { data: matches = [], isLoading } = useQuery({ queryKey: ['my-matches'], queryFn: getMyMatches });
  const { data: roster = [] } = useQuery({ queryKey: ['roster'], queryFn: getMyRoster });
  const [matchId, setMatchId] = useState('');
  const [gameNo, setGameNo] = useState(1);
  const [shot, shotUrl, setShot] = useImagePreview();
  const [stats, setStats] = useState({});

  const reportableMatches = matches.filter((x) => x.status !== 'COMPLETED' && x.status !== 'CANCELLED');
  const selectedMatch = reportableMatches.find((x) => String(x.id) === String(matchId));
  const maxGames = selectedMatch?.format === 'BO1' ? 1 : selectedMatch?.format === 'BO5' ? 5 : 3;

  const m = useMutation({
    mutationFn: () =>
      submitProof({
        matchId,
        gameNo,
        screenshot: shot,
        stats: roster.map((p) => ({ playerId: p.id, ...(stats[p.id] || {}) })),
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['my-matches'] });
      setShot(null);
    },
  });

  const setStat = (id, k, v) =>
    setStats({ ...stats, [id]: { ...stats[id], [k]: v === '' ? undefined : Number(v) } });

  if (isLoading) return <Spinner />;

  return (
    <>
      <PageHeader title="Submit result proof" />
      {!reportableMatches.length ? (
        <div className="panel">
          <Empty title="No matches to report" hint="Scheduled matches show here once the organizer creates them." />
        </div>
      ) : (
        <form className="panel space-y-5 p-5" onSubmit={(e) => { e.preventDefault(); m.mutate(); }}>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label" htmlFor="mt">Match</label>
              <select
                id="mt"
                className="input"
                value={matchId}
                onChange={(e) => {
                  setMatchId(e.target.value);
                  setGameNo(1);
                }}
                required
              >
                <option value="">Choose a match</option>
                {reportableMatches.map((x) => (
                  <option key={x.id} value={x.id}>
                    {x.home} vs {x.away} ({x.format}) · {fmtDate(x.at)}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label" htmlFor="gn">Game in the series</label>
              <select id="gn" className="input" value={gameNo} onChange={(e) => setGameNo(Number(e.target.value))}>
                {Array.from({ length: maxGames }, (_, i) => i + 1).map((n) => (
                  <option key={n} value={n}>Game {n}</option>
                ))}
              </select>
            </div>
          </div>

          <div>
            <ImagePicker label="Result screenshot" preview={shotUrl} onFile={setShot} />
            {shotUrl && (
              <img src={shotUrl} alt="Screenshot preview" className="mt-3 max-h-64 rounded-md border border-ink-700" />
            )}
          </div>

          {roster.length > 0 && (
            <fieldset>
              <legend className="label">Player K/D/A (optional)</legend>
              <div className="space-y-2">
                {roster.map((p) => (
                  <div key={p.id} className="flex items-center gap-2">
                    <span className="w-28 truncate text-sm text-white">{p.ign}</span>
                    {['k', 'd', 'a'].map((k) => (
                      <input
                        key={k}
                        type="number"
                        min="0"
                        aria-label={`${p.ign} ${k.toUpperCase()}`}
                        placeholder={k.toUpperCase()}
                        className="input w-20"
                        onChange={(e) => setStat(p.id, k, e.target.value)}
                      />
                    ))}
                  </div>
                ))}
              </div>
            </fieldset>
          )}

          <button className="btn-primary" disabled={m.isPending || !shot || !matchId}>
            {m.isPending ? 'Uploading…' : 'Send proof to organizer'}
          </button>

          {m.isSuccess && (
            <p className="text-sm text-emerald-300" role="status">
              Proof sent. You will get an email once the organizer verifies and publishes the result.
            </p>
          )}
          {m.isError && (
            <p className="text-sm text-red-300" role="alert">
              {m.error?.response?.data?.message || 'Upload failed. Check the image and try again.'}
            </p>
          )}
        </form>
      )}
    </>
  );
}