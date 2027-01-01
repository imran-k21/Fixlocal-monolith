import { useState } from "react";
import { BrowserRouter, Routes, Route, Navigate, Outlet } from "react-router-dom";
import Home from "../pages/Home";
import Login from "../pages/Login";
import ForgotPassword from "../pages/ForgotPassword";
import ResetPassword from "../pages/ResetPassword";
import Register from "../pages/Register";
import SearchResults from "../pages/SearchResults";
import WorkerProfile from "../pages/WorkerProfile";
import Terms from "../pages/Terms";
import Privacy from "../pages/Privacy";
import UserDashboard from "../pages/dashboard/UserDashboard";
import CurrentBooking from "../pages/dashboard/CurrentBooking";
import BookingHistory from "../pages/dashboard/BookingHistory";
import TradespersonDashboard from "../pages/dashboard/TradespersonDashboard";
import TradespersonCurrentBooking from "../pages/dashboard/TradespersonCurrentBooking";
import TradespersonHistory from "../pages/dashboard/TradespersonHistory";
import TradespersonRatings from "../pages/dashboard/TradespersonRatings";
import TradespersonDisputes from "../pages/dashboard/TradespersonDisputes";
import AdminDashboard from "../pages/dashboard/AdminDashboard";
import Disputes from "../pages/dashboard/Disputes";
import MyDisputes from "../pages/dashboard/MyDisputes";
import Profile from "../pages/Profile";
import { useAuth } from "../context/AuthContext";
import Navbar from "../components/Navbar";
import Sidebar from "../components/Sidebar";
import Footer from "../components/Footer";

function Shell({ children }) {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  return (
    <div className="min-h-screen bg-slate-50">
      <Navbar onToggleSidebar={() => setSidebarOpen((open) => !open)} />
      <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />
      <div className="pt-4 px-4 pb-10">{children}</div>
      <Footer />
    </div>
  );
}

function ProtectedRoute({ allowedRoles, children }) {
  const { isReady, isAuthenticated, user } = useAuth();
  if (!isReady) return <div className="min-h-[50vh] grid place-items-center">Restoring your session…</div>;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user?.role)) return <Navigate to="/" replace />;
  return children;
}

function PublicLayout() {
  return <Shell><Outlet /></Shell>;
}

function AppRoutes() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<PublicLayout />}>
          <Route path="/" element={<Home />} />
          <Route path="/login" element={<Login />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />
          <Route path="/register" element={<Register />} />
          <Route path="/search" element={<SearchResults />} />
          <Route path="/worker/:id" element={<WorkerProfile />} />
          <Route path="/terms" element={<Terms />} />
          <Route path="/privacy" element={<Privacy />} />
        </Route>
        <Route path="/profile" element={<Shell><ProtectedRoute><Profile /></ProtectedRoute></Shell>} />
        <Route path="/dashboard" element={<Shell><ProtectedRoute allowedRoles={["USER"]}><UserDashboard /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/current" element={<Shell><ProtectedRoute allowedRoles={["USER"]}><CurrentBooking /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/history" element={<Shell><ProtectedRoute allowedRoles={["USER"]}><BookingHistory /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/disputes/mine" element={<Shell><ProtectedRoute allowedRoles={["USER"]}><MyDisputes /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/tradesperson" element={<Shell><ProtectedRoute allowedRoles={["TRADESPERSON"]}><TradespersonDashboard /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/tradesperson/current" element={<Shell><ProtectedRoute allowedRoles={["TRADESPERSON"]}><TradespersonCurrentBooking /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/tradesperson/history" element={<Shell><ProtectedRoute allowedRoles={["TRADESPERSON"]}><TradespersonHistory /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/tradesperson/ratings" element={<Shell><ProtectedRoute allowedRoles={["TRADESPERSON"]}><TradespersonRatings /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/tradesperson/disputes" element={<Shell><ProtectedRoute allowedRoles={["TRADESPERSON"]}><TradespersonDisputes /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/admin" element={<Shell><ProtectedRoute allowedRoles={["ADMIN"]}><AdminDashboard /></ProtectedRoute></Shell>} />
        <Route path="/dashboard/disputes" element={<Shell><ProtectedRoute allowedRoles={["ADMIN"]}><Disputes /></ProtectedRoute></Shell>} />
        <Route path="*" element={<Shell><Navigate to="/" replace /></Shell>} />
      </Routes>
    </BrowserRouter>
  );
}

export default AppRoutes;