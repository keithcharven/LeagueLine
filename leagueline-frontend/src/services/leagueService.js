import api from './api.js';

export const getLeagues = (game) =>
  api.get('/leagues', { params: { game: game && game !== 'All' ? game : undefined } }).then((r) => r.data);

export const getStandings = (id) => api.get(`/leagues/${id}/standings`).then((r) => r.data);
export const getMatches = (id) => api.get(`/leagues/${id}/matches`).then((r) => r.data);
export const getLeaderboard = (id) => api.get(`/leagues/${id}/leaderboard`).then((r) => r.data);
export const getTeam = (id) => api.get(`/teams/${id}`).then((r) => r.data);

export const getMyTeam = () => api.get('/manager/team').then((r) => r.data);
export const getMyRegistrations = () => api.get('/manager/team/registrations').then((r) => r.data);
export const getMyRoster = () => api.get('/manager/team/players').then((r) => r.data);
export const getMyMatches = () => api.get('/manager/matches').then((r) => r.data);

export const registerTeam = (form) => {
  const fd = new FormData();
  fd.append('name', form.name);
  fd.append('tag', form.tag);
  fd.append('leagueId', form.leagueId);
  if (form.logo) fd.append('logo', form.logo);
  return api
    .post('/manager/team', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    .then((r) => r.data);
};

export const addPlayer = (p) => {
  const fd = new FormData();
  ['ign', 'role', 'realName'].forEach((k) => fd.append(k, p[k]));
  if (p.photo) fd.append('photo', p.photo);
  return api
    .post('/manager/team/players', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    .then((r) => r.data);
};

export const removePlayer = (id) => api.delete(`/manager/team/players/${id}`).then((r) => r.data);

export const submitProof = ({ matchId, gameNo, screenshot, stats }) => {
  const fd = new FormData();
  fd.append('gameNo', gameNo);
  fd.append('screenshot', screenshot);
  fd.append('stats', JSON.stringify(stats));
  return api
    .post(`/manager/matches/${matchId}/proof`, fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    .then((r) => r.data);
};

export const getOrganizerLeagues = (game) =>
  api
    .get('/organizer/leagues', { params: { game: game && game !== 'All' ? game : undefined } })
    .then((r) => r.data);

export const createLeague = (payload) =>
  api.post('/organizer/leagues', payload).then((r) => r.data);

export const updateLeague = (id, payload) =>
  api.put(`/organizer/leagues/${id}`, payload).then((r) => r.data);

export const updateLeagueStatus = (id, status) =>
  api.patch(`/organizer/leagues/${id}/status`, { status }).then((r) => r.data);

export const deleteLeague = (id) =>
  api.delete(`/organizer/leagues/${id}`).then((r) => r.data);

export const getOrganizerRegistrations = (status) =>
  api
    .get('/organizer/registrations', { params: { status: status && status !== 'ALL' ? status : undefined } })
    .then((r) => r.data);

export const reviewRegistration = (id, payload) =>
  api.patch(`/organizer/registrations/${id}/review`, payload).then((r) => r.data);

export const getOrganizerMatches = (leagueId) =>
  api
    .get('/organizer/matches', { params: { leagueId: leagueId || undefined } })
    .then((r) => r.data);

export const getApprovedTeamsForLeague = (leagueId) =>
  api.get('/organizer/matches/approved-teams', { params: { leagueId } }).then((r) => r.data);

export const scheduleMatch = (payload) =>
  api.post('/organizer/matches', payload).then((r) => r.data);

export const rescheduleMatch = (id, payload) =>
  api.patch(`/organizer/matches/${id}/reschedule`, payload).then((r) => r.data);

export const deleteMatch = (id) =>
  api.delete(`/organizer/matches/${id}`).then((r) => r.data);

export const uploadImage = (file) => {
  const fd = new FormData();
  fd.append('file', file);
  return api
    .post('/uploads', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    .then((r) => r.data.url);
};

export const getPendingResults = () => api.get('/organizer/results/pending').then((r) => r.data);
export const publishResult = (id, payload) => api.post(`/organizer/results/${id}/publish`, payload).then((r) => r.data);