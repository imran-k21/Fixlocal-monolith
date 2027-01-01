import { Link } from "react-router-dom";

function ForgotPassword() {
  return (
    <div className="flex items-center justify-center py-16">
      <div className="max-w-md w-full bg-white shadow-lg rounded-2xl p-8">
        <h1 className="text-2xl font-bold mb-2 text-center text-text-primary">Password reset temporarily unavailable</h1>
        <p className="text-sm text-slate-600 text-center mb-6">
          For your security, password changes by email address alone are disabled. A verified one-time reset link is being added. Please contact FixLocal support to recover your account in the meantime.
        </p>
        <p className="text-sm text-slate-600 text-center">
          <Link to="/login" className="text-primary hover:underline font-semibold">Back to login</Link>
        </p>
      </div>
    </div>
  );
}

export default ForgotPassword;
