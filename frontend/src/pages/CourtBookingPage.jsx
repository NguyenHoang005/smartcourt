import { useEffect, useMemo, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, CheckCircle2, Clock } from 'lucide-react';
import client from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatCourtType, formatCurrency, formatTime, getTodayIso } from '../utils/format';

export default function CourtBookingPage() {
  const { courtId } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [court, setCourt] = useState(null);
  const [date, setDate] = useState(getTodayIso());
  const [availability, setAvailability] = useState(null);
  const [startIdx, setStartIdx] = useState(null);
  const [endIdx, setEndIdx] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    client
      .get(`/api/courts/${courtId}`)
      .then((res) => setCourt(res.data))
      .catch((err) => setError(err.message));
  }, [courtId]);

  useEffect(() => {
    setLoading(true);
    setError('');
    setStartIdx(null);
    setEndIdx(null);

    client
      .get(`/api/courts/${courtId}/availability`, { params: { date } })
      .then((res) => setAvailability(res.data))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, [courtId, date]);

  const handleSlotClick = (idx) => {
    const slots = availability?.slots || [];
    if (!slots[idx]?.available) return;

    if (startIdx === null || (startIdx !== null && endIdx !== null && startIdx !== endIdx)) {
      setStartIdx(idx);
      setEndIdx(idx);
      return;
    }

    if (idx < startIdx) {
      setStartIdx(idx);
      setEndIdx(idx);
      return;
    }

    // Kiểm tra toàn bộ slot nằm giữa có trống liên tiếp không
    for (let i = startIdx; i <= idx; i++) {
      if (!slots[i].available) {
        setStartIdx(idx);
        setEndIdx(idx);
        return;
      }
    }
    setEndIdx(idx);
  };

  const selection = useMemo(() => {
    if (startIdx === null || endIdx === null || !availability?.slots?.length || !court) {
      return null;
    }
    const slots = availability.slots;
    const startSlot = slots[startIdx];
    const endSlot = slots[endIdx];
    const durationMinutes = (endIdx - startIdx + 1) * 30;
    const totalPrice = (Number(court.pricePerHour) * durationMinutes) / 60;
    const validDuration =
      durationMinutes >= court.minDurationMinutes && durationMinutes <= court.maxDurationMinutes;

    return {
      startTime: startSlot.startTime,
      endTime: endSlot.endTime,
      durationMinutes,
      totalPrice,
      validDuration,
    };
  }, [startIdx, endIdx, availability, court]);

  const handleCreateBooking = async () => {
    if (!user) {
      navigate('/login', { state: { from: location.pathname } });
      return;
    }
    if (!selection || !selection.validDuration) return;

    setSubmitting(true);
    setError('');
    try {
      const res = await client.post('/api/bookings', {
        courtId: Number(courtId),
        startTime: `${date}T${selection.startTime}`,
        endTime: `${date}T${selection.endTime}`,
      });
      navigate(`/payment/${res.data.bookingCode}`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      {court && (
        <Link
          to={`/venues/${court.venueId}`}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại {court.venueName}
        </Link>
      )}

      {court && (
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div>
              <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                {formatCourtType(court.courtType)}
              </span>
              <h1 className="mt-2 text-2xl font-bold text-slate-900">
                {court.name} — {court.venueName}
              </h1>
              <p className="mt-1 text-sm text-slate-500">
                Thời lượng đặt cho phép: {court.minDurationMinutes} – {court.maxDurationMinutes} phút (chọn nhiều ô 30 phút liên tiếp)
              </p>
            </div>
            <div className="text-right">
              <div className="text-xs text-slate-500">Đơn giá</div>
              <div className="text-2xl font-bold text-emerald-700">
                {formatCurrency(court.pricePerHour)}
                <span className="text-sm font-normal text-slate-500">/giờ</span>
              </div>
            </div>
          </div>
        </div>
      )}

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs lg:col-span-2">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
              <CalendarDays className="h-5 w-5 text-emerald-600" />
              Chọn ngày & khung giờ
            </h2>
            <input
              type="date"
              min={getTodayIso()}
              value={date}
              onChange={(e) => setDate(e.target.value)}
              className="rounded-xl border border-slate-300 px-3 py-2 text-sm font-medium focus:border-emerald-500 focus:outline-none"
            />
          </div>

          <div className="mt-4 flex flex-wrap gap-4 text-xs text-slate-600">
            <span className="inline-flex items-center gap-1.5">
              <span className="h-3 w-3 rounded border border-emerald-300 bg-white" /> Trống
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-3 w-3 rounded bg-emerald-600" /> Đang chọn
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span className="h-3 w-3 rounded bg-slate-200" /> Đã đặt / Không khả dụng
            </span>
          </div>

          {loading ? (
            <div className="py-12 text-center text-sm text-slate-500">Đang tải lịch trống...</div>
          ) : availability?.isClosed ? (
            <div className="mt-6 rounded-xl bg-slate-100 p-6 text-center text-sm text-slate-600">
              Cơ sở đóng cửa hoặc sân đang tạm ngưng vào ngày này.
            </div>
          ) : (
            <div className="mt-5 grid grid-cols-3 gap-2 sm:grid-cols-4 md:grid-cols-6">
              {(availability?.slots || []).map((slot, idx) => {
                const isSelected = startIdx !== null && idx >= startIdx && idx <= endIdx;
                return (
                  <button
                    key={slot.startTime}
                    type="button"
                    disabled={!slot.available}
                    onClick={() => handleSlotClick(idx)}
                    className={`rounded-xl border px-2 py-2.5 text-xs font-semibold transition ${
                      !slot.available
                        ? 'cursor-not-allowed border-slate-200 bg-slate-100 text-slate-400 line-through'
                        : isSelected
                        ? 'border-emerald-600 bg-emerald-600 text-white shadow-xs'
                        : 'border-slate-200 bg-white text-slate-700 hover:border-emerald-500 hover:bg-emerald-50'
                    }`}
                  >
                    {formatTime(slot.startTime)} – {formatTime(slot.endTime)}
                  </button>
                );
              })}
            </div>
          )}
        </div>

        <div className="h-fit rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <Clock className="h-5 w-5 text-emerald-600" />
            Tóm tắt đặt sân
          </h2>

          {!selection ? (
            <p className="mt-4 text-sm text-slate-500">
              Bấm chọn ô bắt đầu và ô kết thúc bên trái để chọn khung giờ chơi.
            </p>
          ) : (
            <div className="mt-4 space-y-3 text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">Ngày chơi</span>
                <span className="font-semibold text-slate-900">{date}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Khung giờ</span>
                <span className="font-semibold text-slate-900">
                  {formatTime(selection.startTime)} – {formatTime(selection.endTime)}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Thời lượng</span>
                <span className="font-semibold text-slate-900">{selection.durationMinutes} phút</span>
              </div>
              <div className="flex justify-between border-t border-slate-100 pt-3 text-base">
                <span className="font-semibold text-slate-700">Tổng tiền</span>
                <span className="font-bold text-emerald-700">
                  {formatCurrency(selection.totalPrice)}
                </span>
              </div>

              {!selection.validDuration && court && (
                <div className="rounded-xl bg-amber-50 p-3 text-xs text-amber-800">
                  Vui lòng chọn thời lượng từ {court.minDurationMinutes} đến {court.maxDurationMinutes} phút.
                </div>
              )}

              <button
                type="button"
                disabled={!selection.validDuration || submitting}
                onClick={handleCreateBooking}
                className="mt-2 flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 py-3 text-sm font-semibold text-white hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <CheckCircle2 className="h-4 w-4" />
                {submitting ? 'Đang giữ chỗ...' : user ? 'Giữ chỗ 5 phút & Thanh toán' : 'Đăng nhập để đặt sân'}
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
