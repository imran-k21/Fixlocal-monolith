import { useState } from "react";
import { Link, useSearchParams, useNavigate } from "react-router-dom";
import api from "../api/axios";

function ResetPassword() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const token = params.get("token") || "";

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");
    setMessage("");
    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }
    setLoading(true);
    try {
      await api.post("/auth/reset-password", { token, newPassword: password });
      setMessage("Your password has been reset. You can now sign in.");
      window.setTimeout(() => navigate("/login", { replace: true }), 1500);
    } catch (err) {
      setError(err?.response?.data?.message || "This reset link is invalid or has expired.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex items-center justify-center py-16">
      <div className="max-w-md w-full bg-white shadow-lg rounded-2xl p-8">
        <h1 className="text-2xl font-bold mb-2 text-center text-text-primary">Choose a new password</h1>
        {!token ? (
          <p className="text-sm text-red-600 text-center">This password reset link is missing or invalid.</p>
        ) : (
          <form className="space-y-4 mt-6" onSubmit={handleSubmit}>
            <input type="password" autoComplete="new-password" minLength={12} maxLength={128}
              placeholder="New password (at least 12 characters)" value={password}
              onChange={(event) => setPassword(event.target.value)}
              className="w-full border rounded-lg p-3 focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" required />
            <input type="password" autoComplete="new-password" minLength={12} maxLength={128}
              placeholder="Confirm new password" value={confirmPassword}
              onChange={(event) => setConfirmPassword(event.target.value)}
              className="w-full border rounded-lg p-3 focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" required />
            {error && <p role="alert" className="text-red-600 text-sm">{error}</p>}
            {message && <p role="status" className="text-green-700 text-sm">{message}</p>}
            <button type="submit" disabled={loading}
              className="w-full bg-primary text-white py-3 rounded-lg transition hover:bg-accent disabled:opacity-60">
              {loading ? "Updating password..." : "Reset password"}
            </button>
          </form>
        )}
        <p className="text-sm text-center mt-6"><Link to="/login" className="text-primary hover:underline">Back to login</Link></p>
      </div>
    </div>
  );
}

export default ResetPassword;