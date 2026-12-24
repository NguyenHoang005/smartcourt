import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, Clock, MapPin } from 'lucide-react';
import client from '../api/client';
import { COURT_TYPES, formatCourtType, formatCurrency, formatDayOfWeek, formatTime } from '../utils/format';

export default function VenueDetailPage() {
  const { venueId } = useParams();
  const [venue, setVenue] = useState(null);
  const [hours, setHours] = useState([]);
  const [courts, setCourts] = useState([]);
  const [selectedType, setSelectedType] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    Promise.all([
      client.get(`/api/venues/${venueId}`),
      client.get(`/api/venues/${venueId}/operating-hours`),
      client.get(`/api/venues/${venueId}/courts`),
    ])
      .then(([venueRes, hoursRes, courtsRes]) => {
        setVenue(venueRes.data);
        setHours(hoursRes.data || []);
        setCourts(courtsRes.data || []);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, [venueId]);

  const handleFilterType = async (type) => {
    setSelectedType(type);
    try {
      const params = type ? { type } : {};
      const res = await client.get(`/api/venues/${venueId}/courts`, { params });
      setCourts(res.data || []);
    } catch (err) {
      setError(err.message);
    }
  };

  if (loading) {
    return <div className="py-12 text-center text-sm text-slate-500">Đang tải thông tin cơ sở...</div>;
  }

  if (error || !venue) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-rose-700">
        {error || 'Không tìm thấy cơ sở'}
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <div>
        <Link to="/" className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900">
          <ArrowLeft className="h-4 w-4" />
          Quay lại danh sách cơ sở
        </Link>

        <div className="mt-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div>
              <h1 className="text-2xl font-bold text-slate-900">{venue.name}</h1>
              <p className="mt-1.5 flex items-center gap-1.5 text-sm text-slate-600">
                <MapPin className="h-4 w-4 text-emerald-600" />
                {venue.address}, {venue.district}, {venue.city}
              </p>
              {venue.description && <p className="mt-3 text-sm text-slate-600">{venue.description}</p>}
            </div>
          </div>

          <div className="mt-6 border-t border-slate-100 pt-4">
            <h2 className="flex items-center gap-1.5 text-sm font-semibold text-slate-800">
              <Clock className="h-4 w-4 text-emerald-600" />
              Giờ mở cửa trong tuần
            </h2>
            <div className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-4 lg:grid-cols-7">
              {hours.map((oh) => (
                <div
                  key={oh.id}
                  className={`rounded-xl border px-3 py-2 text-xs ${
                    oh.isClosed
                      ? 'border-slate-200 bg-slate-50 text-slate-400'
                      : 'border-emerald-100 bg-emerald-50/50 text-slate-700'
                  }`}
                >
                  <div className="font-semibold">{formatDayOfWeek(oh.dayOfWeek)}</div>
                  <div className="mt-0.5">
                    {oh.isClosed ? 'Đóng cửa' : `${formatTime(oh.openTime)} – ${formatTime(oh.closeTime)}`}
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      <div className="space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-xl font-bold text-slate-900">Danh sách sân ({courts.length})</h2>

          <div className="flex flex-wrap gap-2">
            <button
              onClick={() => handleFilterType('')}
              className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                selectedType === ''
                  ? 'bg-emerald-600 text-white'
                  : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-100'
              }`}
            >
              Tất cả
            </button>
            {COURT_TYPES.map((t) => (
              <button
                key={t.value}
                onClick={() => handleFilterType(t.value)}
                className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                  selectedType === t.value
                    ? 'bg-emerald-600 text-white'
                    : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-100'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>

        {courts.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
            Chưa có sân nào khả dụng cho bộ lọc hiện tại.
          </div>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {courts.map((court) => (
              <div
                key={court.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs"
              >
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="text-lg font-bold text-slate-900">{court.name}</h3>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                      {formatCourtType(court.courtType)}
                    </span>
                  </div>

                  {court.description && (
                    <p className="mt-2 text-sm text-slate-500">{court.description}</p>
                  )}

                  <div className="mt-4 space-y-1 text-sm text-slate-600">
                    <p>
                      Giá thuê:{' '}
                      <span className="font-bold text-emerald-700">
                        {formatCurrency(court.pricePerHour)}/giờ
                      </span>
                    </p>
                    <p className="text-xs text-slate-500">
                      Thời lượng đặt: {court.minDurationMinutes} – {court.maxDurationMinutes} phút
                    </p>
                  </div>
                </div>

                <Link
                  to={`/courts/${court.id}`}
                  className="mt-5 inline-flex items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
                >
                  <Calendar className="h-4 w-4" />
                  Xem lịch trống & Đặt sân
                </Link>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
