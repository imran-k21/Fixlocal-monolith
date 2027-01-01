import { useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/axios";

function ForgotPassword() {
  const [email, setEmail] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setMessage("");
    setError("");
    setLoading(true);
    try {
      const { data } = await api.post("/auth/forgot-password", { email });
      setMessage(typeof data === "string" ? data : "If an account exists for that email, a reset link will be sent shortly.");
    } catch (err) {
      setError(err?.response?.data?.message || "Password recovery is temporarily unavailable. Please try again later.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex items-center justify-center py-16">
      <div className="max-w-md w-full bg-white shadow-lg rounded-2xl p-8">
        <h1 className="text-2xl font-bold mb-2 text-center text-text-primary">Reset your password</h1>
        <p className="text-sm text-slate-600 text-center mb-6">Enter your account email. If it matches an account, we will send a secure reset link.</p>
        <form className="space-y-4" onSubmit={handleSubmit}>
          <input type="email" autoComplete="email" placeholder="Email address" value={email}
            onChange={(event) => setEmail(event.target.value)}
            className="w-full border rounded-lg p-3 focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" required />
          {error && <p role="alert" className="text-red-600 text-sm">{error}</p>}
          {message && <p role="status" className="text-green-700 text-sm">{message}</p>}
          <button type="submit" disabled={loading}
            className="w-full bg-primary text-white py-3 rounded-lg transition hover:bg-accent disabled:opacity-60">
            {loading ? "Sending..." : "Send reset link"}
          </button>
        </form>
        <p className="text-sm text-center mt-6"><Link to="/login" className="text-primary hover:underline font-semibold">Back to login</Link></p>
      </div>
    </div>
  );
}

export default ForgotPassword;