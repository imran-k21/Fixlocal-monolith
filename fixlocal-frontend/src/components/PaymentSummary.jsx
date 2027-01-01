function PaymentSummary({ booking, onInitiate, onAuthorize, onCapture, onRefund }) {
  if (!booking) return null;
  return (
    <div className="bg-white rounded-2xl shadow border border-slate-100 p-4 space-y-2">
      <h3 className="text-lg font-semibold">Demo payment status</h3>
      <p className="text-sm text-amber-700 bg-amber-50 rounded-lg p-3">
        Demo mode only. These status changes do not charge, hold, transfer, or refund real money. A payment provider has not been integrated.
      </p>
      <p className="text-sm text-slate-500">Status: {booking.paymentStatus || "Not initiated"}</p>
      <p className="text-xs text-slate-400">Demo reference: {booking.paymentIntentId || "-"}</p>
      <div className="flex flex-wrap gap-2 text-sm">
        <button className="bg-slate-100 px-3 py-1 rounded" onClick={() => onInitiate?.(booking)}>Start demo</button>
        <button className="bg-slate-100 px-3 py-1 rounded" onClick={() => onAuthorize?.(booking)}>Authorize demo</button>
        <button className="bg-slate-100 px-3 py-1 rounded" onClick={() => onCapture?.(booking)}>Record capture (admin)</button>
        <button className="bg-slate-100 px-3 py-1 rounded" onClick={() => onRefund?.(booking)}>Record refund (admin)</button>
      </div>
    </div>
  );
}

export default PaymentSummary;
