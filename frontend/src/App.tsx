import {
  BrowserRouter,
  Navigate,
  Route,
  Routes,
  useParams,
} from "react-router-dom";

import { AuthProvider } from "./context/AuthContext";

import ProtectedRoute from "./components/ProtectedRoute";
import AppLayout from "./components/AppLayout";

import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import DashboardPage from "./pages/DashboardPage";
import TripDetailPage from "./pages/TripDetailPage";

function TripDetailRoute() {
  const { tripId } = useParams();

  return <TripDetailPage key={tripId} />;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route path="/register" element={<RegisterPage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route path="/trips" element={<DashboardPage />} />

              <Route path="/trips/:tripId" element={<TripDetailRoute />} />
            </Route>
          </Route>

          <Route path="/" element={<Navigate to="/trips" replace />} />

          <Route path="*" element={<Navigate to="/trips" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
