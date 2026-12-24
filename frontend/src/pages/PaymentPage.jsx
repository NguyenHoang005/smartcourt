import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { AlertTriangle, CheckCircle2, Clock, CreditCard, XCircle } from 'lucide-react';
import client from '../api/client';
import { BOOKING_STATUS_META, formatCurrency, formatDateTime } from '../utils/format';

export default function PaymentPage() {
  const { bookingCode } = useParams();
  const [booking, setBooking] = useState(null);
  const [payments, setPayments] = useState([]);
  const [activeTxnId, setActiveTxnId] = useState(null);
  const [secondsLeft, setSecondsLeft] = useState(0);
  const [loading, setLoading] = useState(true);
  const [processing, setProcessing] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadData = async () => {
    try {
      const [bookingRes, paymentRes] = await Promise.all([
        client.get(`/api/bookings/${bookingCode}`),
        client.get(`/api/payments/booking/${bookingCode}`),
      ]);
      setBooking(bookingRes.data);
      const list = paymentRes.data || [];
      setPayments(list);
      const pendingTxn = list.find((p) => p.status === 'PENDING');
      setActiveTxnId(pendingTxn ? pendingTxn.transactionId : null);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [bookingCode]);

  useEffect(() => {
    if (!booking?.expiredAt || booking.status !== 'PENDING_PAYMENT') {
      setSecondsLeft(0);
      return;
    }

    const updateTimer = () => {
      const diff = Math.max(0, Math.floor((new Date(booking.expiredAt).getTime() - Date.now()) / 1000));
      setSecondsLeft(diff);
    };
    updateTimer();
    const timer = setInterval(updateTimer, 1000);
    return () => clearInterval(timer);
  }, [booking]);

  const handleInitiate = async () => {
    setProcessing(true);
    setError('');
    setMessage('');
    try {
      const res = await client.post('/api/payments/initiate', {
        bookingCode,
        paymentMethod: 'MOCK_PAYMENT',
      });
      setActiveTxnId(res.data.transactionId);
      await loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setProcessing(false);
    }
  };

  const handleSimulateCallback = async (success) => {
    if (!activeTxnId) return;
    setProcessing(true);
    setError('');
    setMessage('');
    try {
      const res = await client.post('/api/payments/callback/mock', {
        transactionId: activeTxnId,
        success,
      });
      setMessage(res.message);
      await loadData();
    } catch (err) {
      setError(err.message);
    } finally {
      setProcessing(false);
    }
  };

  if (loading) {
    return <div className="py-12 text-center text-sm text-slate-500">Đang tải đơn đặt sân...</div>;
  }

  if (!booking) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-rose-700">
        {error || 'Không tìm thấy đơn đặt sân'}
      </div>
    );
  }

  const statusMeta = BOOKING_STATUS_META[booking.status] || { label: booking.status, className: 'bg-slate-100' };
  const mins = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const secs = String(secondsLeft % 60).padStart(2, '0');

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <div className="text-xs font-semibold uppercase tracking-wider text-slate-400">
              Mã đơn đặt sân
            </div>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">{booking.bookingCode}</h1>
          </div>
          <span className={`rounded-full px-3 py-1 text-xs font-semibold ${statusMeta.className}`}>
            {statusMeta.label}
          </span>
        </div>

        <div className="mt-5 grid gap-3 rounded-xl bg-slate-50 p-4 text-sm sm:grid-cols-2">
          <div>
            <span className="text-slate-500">Cơ sở:</span>{' '}
            <span className="font-semibold text-slate-900">{booking.venueName}</span>
          </div>
          <div>
            <span className="text-slate-500">Sân:</span>{' '}
            <span className="font-semibold text-slate-900">{booking.courtName}</span>
          </div>
          <div>
            <span className="text-slate-500">Bắt đầu:</span>{' '}
            <span className="font-semibold text-slate-900">{formatDateTime(booking.startTime)}</span>
          </div>
          <div>
            <span className="text-slate-500">Kết thúc:</span>{' '}
            <span className="font-semibold text-slate-900">{formatDateTime(booking.endTime)}</span>
          </div>
          <div className="sm:col-span-2">
            <span className="text-slate-500">Tổng thanh toán:</span>{' '}
            <span className="text-lg font-bold text-emerald-700">{formatCurrency(booking.totalPrice)}</span>
          </div>
        </div>

        {booking.status === 'PENDING_PAYMENT' && (
          <div className="mt-5 flex items-center justify-between rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
            <span className="inline-flex items-center gap-2 font-medium">
              <Clock className="h-4 w-4 text-amber-600" />
              Thời gian giữ chỗ còn lại
            </span>
            <span className="font-mono text-lg font-bold">
              {secondsLeft > 0 ? `${mins}:${secs}` : 'Đã hết hạn'}
            </span>
          </div>
        )}

        {message && (
          <div className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
            {message}
          </div>
        )}

        {error && (
          <div className="mt-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        {booking.status === 'CONFIRMED' && (
          <div className="mt-6 rounded-xl border border-emerald-200 bg-emerald-50 p-5 text-center">
            <CheckCircle2 className="mx-auto h-10 w-10 text-emerald-600" />
            <h2 className="mt-2 text-lg font-bold text-emerald-900">Đặt sân thành công!</h2>
            <p className="mt-1 text-sm text-emerald-700">
              Lịch đặt sân đã được xác nhận. Bạn có thể xem lại trong mục Lịch đặt của tôi.
            </p>
            <Link
              to="/my-bookings"
              className="mt-4 inline-block rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              Xem lịch đặt của tôi
            </Link>
          </div>
        )}

        {booking.status === 'PENDING_PAYMENT' && !activeTxnId && (
          <div className="mt-6">
            <button
              type="button"
              disabled={processing || secondsLeft === 0}
              onClick={handleInitiate}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 py-3 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              <CreditCard className="h-4 w-4" />
              {processing ? 'Đang khởi tạo...' : 'Thanh toán ngay (Mock Gateway)'}
            </button>
          </div>
        )}

        {activeTxnId && (
          <div className="mt-6 rounded-2xl border border-slate-200 bg-slate-50 p-5">
            <div className="flex items-center justify-between">
              <h3 className="font-bold text-slate-900">Cổng thanh toán giả lập (Mock Payment)</h3>
              <span className="font-mono text-xs text-slate-500">{activeTxnId}</span>
            </div>
            <p className="mt-1 text-xs text-slate-500">
              Chọn kết quả callback để kiểm thử luồng thanh toán, retry hoặc late payment hybrid:
            </p>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              <button
                type="button"
                disabled={processing}
                onClick={() => handleSimulateCallback(true)}
                className="flex items-center justify-center gap-2 rounded-xl bg-emerald-600 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
              >
                <CheckCircle2 className="h-4 w-4" />
                Thanh toán thành công
              </button>
              <button
                type="button"
                disabled={processing}
                onClick={() => handleSimulateCallback(false)}
                className="flex items-center justify-center gap-2 rounded-xl border border-rose-300 bg-white py-2.5 text-sm font-semibold text-rose-600 hover:bg-rose-50 disabled:opacity-60"
              >
                <XCircle className="h-4 w-4" />
                Giả lập thất bại
              </button>
            </div>
          </div>
        )}

        {booking.status === 'EXPIRED' && (
          <div className="mt-6 flex items-center gap-3 rounded-xl border border-slate-200 bg-slate-100 p-4 text-sm text-slate-700">
            <AlertTriangle className="h-5 w-5 shrink-0 text-amber-600" />
            <span>Đơn đã quá hạn giữ chỗ 5 phút. Vui lòng quay lại chọn khung giờ khác.</span>
          </div>
        )}
      </div>

      {payments.length > 0 && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-base font-bold text-slate-900">Lịch sử giao dịch của đơn</h2>
          <div className="mt-3 divide-y divide-slate-100 text-sm">
            {payments.map((p) => (
              <div key={p.id} className="flex items-center justify-between py-2.5">
                <div>
                  <div className="font-mono font-medium text-slate-800">{p.transactionId}</div>
                  <div className="text-xs text-slate-500">{formatDateTime(p.createdAt)}</div>
                </div>
                <div className="text-right">
                  <div className="font-semibold text-slate-900">{formatCurrency(p.amount)}</div>
                  <div className="text-xs font-semibold text-slate-600">{p.status}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
