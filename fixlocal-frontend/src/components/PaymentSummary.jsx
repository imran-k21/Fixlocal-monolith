function PaymentSummary({ booking }) {
  if (!booking) return null;
  return (
    <div className="bg-white rounded-2xl shadow border border-slate-100 p-4 space-y-2">
      <h3 className="text-lg font-semibold">Demo payment status</h3>
      <p className="text-sm text-amber-700 bg-amber-50 rounded-lg p-3">
        Demo mode only. This status does not charge, hold, transfer, or refund real money. A payment provider has not been integrated.
      </p>
      <p className="text-sm text-slate-500">Status: {booking.paymentStatus || "Not initiated"}</p>
      <p className="text-xs text-slate-400">Demo reference: {booking.paymentIntentId || "-"}</p>
    </div>
  );
}

export default PaymentSummary;
