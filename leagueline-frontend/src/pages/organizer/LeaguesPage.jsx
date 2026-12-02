import { useEffect, useState } from 'react';
import { Calendar, Edit2, ImagePlus, Plus, Trash2, Trophy, Users, X } from 'lucide-react';
import {
  createLeague,
  deleteLeague,
  getOrganizerLeagues,
  updateLeague,
  updateLeagueStatus,
  uploadImage,
} from '../../services/leagueService.js';
import { getErrorMessage } from '../../services/api.js';

const GAMES = ['Mobile Legends: Bang Bang', 'Valorant', 'Dota 2'];
const FORMATS = ['BO1', 'BO3', 'BO5'];
const STATUS_OPTIONS = [
  { value: 'REGISTRATION_OPEN', label: 'Registration Open', badge: 'bg-volt/15 text-volt border-volt/30' },
  { value: 'ONGOING', label: 'Ongoing', badge: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30' },
  { value: 'COMPLETED', label: 'Completed', badge: 'bg-slate-500/15 text-slate-300 border-slate-500/30' },
];

const EMPTY_FORM = {
  name: '',
  game: 'Mobile Legends: Bang Bang',
  season: '',
  description: '',
  defaultSeriesFormat: 'BO3',
  startDate: '',
  endDate: '',
  bannerUrl: '',
};

export default function LeaguesPage() {
  const [leagues, setLeagues] = useState([]);
  const [gameFilter, setGameFilter] = useState('All');
  const [loading, setLoading] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadLeagues = async (selectedGame = gameFilter) => {
    setLoading(true);
    setError('');
    try {
      const data = await getOrganizerLeagues(selectedGame);
      setLeagues(data);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load leagues.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLeagues(gameFilter);
  }, [gameFilter]);

  const openCreateForm = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setError('');
    setSuccess('');
    setShowForm(true);
  };

  const openEditForm = (league) => {
    setEditingId(league.id);
    setForm({
      name: league.name || '',
      game: league.game || 'Mobile Legends: Bang Bang',
      season: league.season || '',
      description: league.description || '',
      defaultSeriesFormat: league.defaultSeriesFormat || 'BO3',
      startDate: league.startDate || '',
      endDate: league.endDate || '',
      bannerUrl: league.bannerUrl || '',
    });
    setError('');
    setSuccess('');
    setShowForm(true);
  };

  const handleBannerUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    setError('');
    try {
      const url = await uploadImage(file);
      setForm((prev) => ({ ...prev, bannerUrl: url }));
    } catch (err) {
      setError(getErrorMessage(err, 'Banner upload failed.'));
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!form.name.trim() || !form.season.trim() || !form.startDate || !form.endDate) {
      setError('Please fill in the league title, season, start date, and end date.');
      return;
    }

    if (form.endDate < form.startDate) {
      setError('End date cannot be earlier than start date.');
      return;
    }

    setSaving(true);
    try {
      if (editingId) {
        await updateLeague(editingId, form);
        setSuccess('League updated successfully.');
      } else {
        await createLeague(form);
        setSuccess('League created and opened for registration.');
      }
      setShowForm(false);
      setEditingId(null);
      setForm(EMPTY_FORM);
      await loadLeagues(gameFilter);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not save league.'));
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (leagueId, newStatus) => {
    setError('');
    setSuccess('');
    try {
      const updated = await updateLeagueStatus(leagueId, newStatus);
      setLeagues((prev) => prev.map((l) => (l.id === leagueId ? updated : l)));
      setSuccess(`League status updated to ${newStatus.replace('_', ' ')}.`);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to update league status.'));
    }
  };

  const handleDelete = async (league) => {
    if (!window.confirm(`Delete "${league.name}"? This cannot be undone.`)) return;
    setError('');
    setSuccess('');
    try {
      await deleteLeague(league.id);
      setLeagues((prev) => prev.filter((l) => l.id !== league.id));
      setSuccess('League deleted.');
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to delete league.'));
    }
  };

  const getStatusStyle = (status) =>
    STATUS_OPTIONS.find((s) => s.value === status)?.badge || 'bg-ink-800 text-slate-300 border-ink-700';

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-white">Leagues & Seasons</h1>
          <p className="mt-1 text-sm text-slate-400">
            Create tournaments across supported games, upload banners, and control season status.
          </p>
        </div>
        <button type="button" onClick={openCreateForm} className="btn-primary">
          <Plus className="h-4 w-4" /> Create League
        </button>
      </div>

      {error && (
        <div className="rounded-md border border-red-500/40 bg-red-500/10 px-4 py-3 text-sm text-red-300">
          {error}
        </div>
      )}
      {success && (
        <div className="rounded-md border border-emerald-500/40 bg-emerald-500/10 px-4 py-3 text-sm text-emerald-300">
          {success}
        </div>
      )}

      {showForm && (
        <div className="panel p-6">
          <div className="mb-4 flex items-center justify-between border-b border-ink-700 pb-3">
            <h2 className="text-lg font-semibold text-white">
              {editingId ? 'Edit League' : 'Create New League'}
            </h2>
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="text-slate-400 hover:text-white"
              aria-label="Close form"
            >
              <X className="h-5 w-5" />
            </button>
          </div>

          <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="label" htmlFor="league-name">League Title</label>
              <input
                id="league-name"
                type="text"
                className="input"
                placeholder="e.g., CIT-U Wildcats Esports Cup"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                required
              />
            </div>

            <div>
              <label className="label" htmlFor="league-game">Game Category</label>
              <select
                id="league-game"
                className="input"
                value={form.game}
                onChange={(e) => setForm({ ...form, game: e.target.value })}
              >
                {GAMES.map((g) => (
                  <option key={g} value={g}>{g}</option>
                ))}
              </select>
            </div>

            <div>
              <label className="label" htmlFor="league-season">Season Name</label>
              <input
                id="league-season"
                type="text"
                className="input"
                placeholder="e.g., Season 1 – 2026"
                value={form.season}
                onChange={(e) => setForm({ ...form, season: e.target.value })}
                required
              />
            </div>

            <div>
              <label className="label" htmlFor="league-start">Start Date</label>
              <input
                id="league-start"
                type="date"
                className="input"
                value={form.startDate}
                onChange={(e) => setForm({ ...form, startDate: e.target.value })}
                required
              />
            </div>

            <div>
              <label className="label" htmlFor="league-end">End Date</label>
              <input
                id="league-end"
                type="date"
                className="input"
                value={form.endDate}
                onChange={(e) => setForm({ ...form, endDate: e.target.value })}
                required
              />
            </div>

            <div>
              <label className="label" htmlFor="league-format">Default Series Format</label>
              <select
                id="league-format"
                className="input"
                value={form.defaultSeriesFormat}
                onChange={(e) => setForm({ ...form, defaultSeriesFormat: e.target.value })}
              >
                {FORMATS.map((fmt) => (
                  <option key={fmt} value={fmt}>{fmt}</option>
                ))}
              </select>
            </div>

            <div>
              <label className="label" htmlFor="league-banner">Banner Artwork (Optional)</label>
              <div className="flex gap-2">
                <input
                  id="league-banner"
                  type="url"
                  className="input flex-1"
                  placeholder="Paste image URL or upload"
                  value={form.bannerUrl}
                  onChange={(e) => setForm({ ...form, bannerUrl: e.target.value })}
                />
                <label className="flex cursor-pointer items-center gap-1.5 rounded-md border border-ink-700 bg-ink-800 px-3 py-2 text-xs font-medium text-slate-200 hover:border-volt">
                  <ImagePlus className="h-4 w-4 text-volt" />
                  {uploading ? 'Uploading...' : 'Upload'}
                  <input
                    type="file"
                    accept="image/png,image/jpeg,image/webp"
                    onChange={handleBannerUpload}
                    className="hidden"
                    disabled={uploading}
                  />
                </label>
              </div>
            </div>

            {form.bannerUrl && (
              <div className="sm:col-span-2">
                <img
                  src={form.bannerUrl}
                  alt="League banner preview"
                  className="h-32 w-full rounded-md border border-ink-700 object-cover"
                />
              </div>
            )}

            <div className="sm:col-span-2">
              <label className="label" htmlFor="league-desc">Description</label>
              <textarea
                id="league-desc"
                rows={3}
                className="input"
                placeholder="Tournament rules, eligibility, or prize pool overview..."
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
              />
            </div>

            <div className="flex justify-end gap-3 sm:col-span-2">
              <button
                type="button"
                onClick={() => setShowForm(false)}
                className="rounded-md border border-ink-700 px-4 py-2 text-sm text-slate-300 hover:bg-ink-800"
              >
                Cancel
              </button>
              <button type="submit" disabled={saving || uploading} className="btn-primary">
                {saving ? 'Saving...' : editingId ? 'Save Changes' : 'Create League'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="flex flex-wrap gap-2">
        {['All', ...GAMES].map((g) => (
          <button
            key={g}
            type="button"
            onClick={() => setGameFilter(g)}
            className={`rounded-md border px-3 py-1.5 text-xs font-medium transition ${
              gameFilter === g
                ? 'border-volt bg-volt/15 text-volt'
                : 'border-ink-700 bg-ink-900 text-slate-300 hover:bg-ink-800'
            }`}
          >
            {g}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="panel p-8 text-center text-sm text-slate-400">Loading leagues...</div>
      ) : leagues.length === 0 ? (
        <div className="panel p-8 text-center">
          <Trophy className="mx-auto mb-2 h-8 w-8 text-ink-500" />
          <p className="text-sm text-slate-300">No leagues found for this filter.</p>
          <p className="mt-1 text-xs text-slate-400">Click &quot;Create League&quot; to launch your first season.</p>
        </div>
      ) : (
        <div className="grid gap-4">
          {leagues.map((league) => (
            <div key={league.id} className="panel overflow-hidden">
              {league.bannerUrl && (
                <img
                  src={league.bannerUrl}
                  alt={league.name}
                  className="h-36 w-full border-b border-ink-700 object-cover"
                />
              )}
              <div className="flex flex-col justify-between gap-4 p-5 sm:flex-row sm:items-center">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="rounded bg-ink-800 px-2 py-0.5 text-xs font-semibold text-volt">
                      {league.game}
                    </span>
                    <span className={`rounded border px-2 py-0.5 text-xs font-semibold ${getStatusStyle(league.status)}`}>
                      {league.status.replace('_', ' ')}
                    </span>
                    <span className="text-xs text-slate-400">{league.defaultSeriesFormat || 'BO3'}</span>
                  </div>
                  <h3 className="text-lg font-bold text-white">{league.name}</h3>
                  <p className="text-sm text-slate-400">{league.season}</p>
                  {league.description && (
                    <p className="text-xs text-slate-400">{league.description}</p>
                  )}
                  <div className="flex flex-wrap items-center gap-4 pt-1 text-xs text-slate-400">
                    <span className="flex items-center gap-1">
                      <Calendar className="h-3.5 w-3.5 text-volt" />
                      {league.startDate && league.endDate
                        ? `${league.startDate} to ${league.endDate}`
                        : 'Dates not set'}
                    </span>
                    <span className="flex items-center gap-1">
                      <Users className="h-3.5 w-3.5 text-volt" />
                      {league.teams} approved teams
                    </span>
                  </div>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <select
                    aria-label="Update league status"
                    value={league.status}
                    onChange={(e) => handleStatusChange(league.id, e.target.value)}
                    className="input w-auto py-1.5 text-xs"
                  >
                    {STATUS_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>{opt.label}</option>
                    ))}
                  </select>
                  <button
                    type="button"
                    onClick={() => openEditForm(league)}
                    className="rounded-md border border-ink-700 p-2 text-slate-300 hover:border-volt hover:text-volt"
                    title="Edit league"
                  >
                    <Edit2 className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(league)}
                    className="rounded-md border border-ink-700 p-2 text-slate-300 hover:border-red-500/50 hover:text-red-400"
                    title="Delete league"
                  >
                    <Trash2 className="h-4 w-4" />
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