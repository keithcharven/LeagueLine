import { Routes, Route } from 'react-router-dom';
import PublicLayout from './components/PublicLayout.jsx';
import DashboardLayout from './components/DashboardLayout.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import HubPage from './pages/HubPage.jsx';
import TeamProfilePage from './pages/TeamProfilePage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import RegisterPage from './pages/RegisterPage.jsx';
import ForgotPasswordPage from './pages/ForgotPasswordPage.jsx';
import ResetPasswordPage from './pages/ResetPasswordPage.jsx';
import ProfilePage from './pages/ProfilePage.jsx';
import UnauthorizedPage from './pages/UnauthorizedPage.jsx';
import NotFoundPage from './pages/NotFoundPage.jsx';
import ManagerDashboard from './pages/manager/ManagerDashboard.jsx';
import RosterPage from './pages/manager/RosterPage.jsx';
import ProofPage from './pages/manager/ProofPage.jsx';
import MatchesPage from './pages/manager/MatchesPage.jsx';
import OrganizerDashboard from './pages/organizer/OrganizerDashboard.jsx';
import LeaguesPage from './pages/organizer/LeaguesPage.jsx';
import RegistrationsPage from './pages/organizer/RegistrationsPage.jsx';
import SchedulePage from './pages/organizer/SchedulePage.jsx';
import VerificationPage from './pages/organizer/VerificationPage.jsx';
import FanDashboard from './pages/fan/FanDashboard.jsx';

export default function App() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<HubPage />} />
        <Route path="leagues/:leagueId" element={<HubPage />} />
        <Route path="teams/:teamId" element={<TeamProfilePage />} />
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="forgot-password" element={<ForgotPasswordPage />} />
        <Route path="reset-password" element={<ResetPasswordPage />} />
        <Route path="unauthorized" element={<UnauthorizedPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>

      <Route element={<ProtectedRoute roles={['ORGANIZER', 'TEAM_MANAGER', 'FAN']} />}>
        <Route path="profile" element={<DashboardLayout />}>
          <Route index element={<ProfilePage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute roles={['TEAM_MANAGER']} />}>
        <Route path="manager" element={<DashboardLayout />}>
          <Route index element={<ManagerDashboard />} />
          <Route path="roster" element={<RosterPage />} />
          <Route path="matches" element={<MatchesPage />} />
          <Route path="proof" element={<ProofPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute roles={['ORGANIZER']} />}>
        <Route path="organizer" element={<DashboardLayout />}>
          <Route index element={<OrganizerDashboard />} />
          <Route path="leagues" element={<LeaguesPage />} />
          <Route path="registrations" element={<RegistrationsPage />} />
          <Route path="schedule" element={<SchedulePage />} />
          <Route path="verification" element={<VerificationPage />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute roles={['FAN']} />}>
        <Route path="fan" element={<DashboardLayout />}>
          <Route index element={<FanDashboard />} />
        </Route>
      </Route>
    </Routes>
  );
}