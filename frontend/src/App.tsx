import { Navigate, Route, Routes } from 'react-router-dom';
import { RequireAuth } from './auth/RequireAuth';
import { Layout } from './components/layout/Layout';
import { AccountPage } from './pages/AccountPage';
import { AdminPage } from './pages/AdminPage';
import { BookingPage } from './pages/BookingPage';
import { CheckoutPage } from './pages/CheckoutPage';
import { EventDetailsPage } from './pages/EventDetailsPage';
import { EventsPage } from './pages/EventsPage';
import { HomePage } from './pages/HomePage';
import { LoginPage } from './pages/LoginPage';
import { ManageEventPage } from './pages/ManageEventPage';
import { NotFoundPage } from './pages/NotFoundPage';
import { OrganizerPage } from './pages/OrganizerPage';
import { RegisterPage } from './pages/RegisterPage';
import { useAuth } from './auth/AuthContext';

/* The gateway lets only /api/v1/auth/** through without a token, so every data page needs a login. */
export function App() {
  const { isAuthenticated } = useAuth();
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<HomePage />} />
        <Route path="login" element={isAuthenticated ? <Navigate to="/" replace /> : <LoginPage />} />
        <Route path="register" element={isAuthenticated ? <Navigate to="/" replace /> : <RegisterPage />} />
        <Route path="events" element={<RequireAuth><EventsPage /></RequireAuth>} />
        <Route path="events/:id" element={<RequireAuth><EventDetailsPage /></RequireAuth>} />
        <Route path="checkout" element={<RequireAuth roles={['CUSTOMER', 'ADMIN']}><CheckoutPage /></RequireAuth>} />
        <Route path="bookings/:id" element={<RequireAuth roles={['CUSTOMER', 'ADMIN']}><BookingPage /></RequireAuth>} />
        <Route path="account" element={<RequireAuth roles={['CUSTOMER', 'ADMIN']}><AccountPage /></RequireAuth>} />
        <Route path="organizer" element={<RequireAuth roles={['ORGANIZER', 'ADMIN']}><OrganizerPage /></RequireAuth>} />
        <Route path="organizer/events/:id" element={<RequireAuth roles={['ORGANIZER', 'ADMIN']}><ManageEventPage /></RequireAuth>} />
        <Route path="admin" element={<RequireAuth roles={['ADMIN']}><AdminPage /></RequireAuth>} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
