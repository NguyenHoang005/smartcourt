import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Building2, MapPin, Search } from 'lucide-react';
import client from '../api/client';

export default function HomePage() {
  const [venues, setVenues] = useState([]);
  const [city, setCity] = useState('');
  const [district, setDistrict] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchVenues = async (filterCity = city, filterDistrict = district) => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (filterCity.trim()) params.city = filterCity.trim();
      if (filterDistrict.trim()) params.district = filterDistrict.trim();
      const res = await client.get('/api/venues', { params });
      setVenues(res.data || []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchVenues('', '');
  }, []);

  const handleSearch = (e) => {
    e.preventDefault();
    fetchVenues();
  };

  const handleReset = () => {
    setCity('');
    setDistrict('');
    fetchVenues('', '');
  };

  return (
    <div className="space-y-8">
      <section className="rounded-3xl bg-gradient-to-br from-emerald-700 via-emerald-600 to-teal-600 p-8 text-white shadow-sm sm:p-10">
        <h1 className="text-3xl font-bold tracking-tight sm:text-4xl">
          Tìm & Đặt sân thể thao chỉ trong 1 phút
        </h1>
        <p className="mt-2 max-w-2xl text-emerald-50">
          Chọn cụm sân gần bạn, xem lịch trống theo thời gian thực và giữ chỗ ngay lập tức.
        </p>

        <form
          onSubmit={handleSearch}
          className="mt-6 grid gap-3 rounded-2xl bg-white p-3 text-slate-900 shadow-md sm:grid-cols-12"
        >
          <div className="sm:col-span-5">
            <input
              type="text"
              value={city}
              onChange={(e) => setCity(e.target.value)}
              placeholder="Tỉnh / Thành phố (vd: Hà Nội, TP.HCM)"
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:border-emerald-500 focus:outline-none"
            />
          </div>
          <div className="sm:col-span-4">
            <input
              type="text"
              value={district}
              onChange={(e) => setDistrict(e.target.value)}
              placeholder="Quận / Huyện (vd: Cầu Giấy)"
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:border-emerald-500 focus:outline-none"
            />
          </div>
          <div className="flex gap-2 sm:col-span-3">
            <button
              type="submit"
              className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              <Search className="h-4 w-4" />
              Tìm kiếm
            </button>
            {(city || district) && (
              <button
                type="button"
                onClick={handleReset}
                className="rounded-xl border border-slate-200 px-3 py-2.5 text-sm font-medium text-slate-600 hover:bg-slate-100"
              >
                Xóa
              </button>
            )}
          </div>
        </form>
      </section>

      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold text-slate-900">
            Cơ sở đang hoạt động ({venues.length})
          </h2>
        </div>

        {error && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        {loading ? (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-48 animate-pulse rounded-2xl bg-slate-200" />
            ))}
          </div>
        ) : venues.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
            <Building2 className="mx-auto h-10 w-10 text-slate-400" />
            <p className="mt-3 font-medium text-slate-700">Không tìm thấy cơ sở phù hợp</p>
            <p className="mt-1 text-sm text-slate-500">
              Thử xóa bộ lọc hoặc đăng nhập tài khoản Admin để tạo cơ sở mới.
            </p>
          </div>
        ) : (
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {venues.map((venue) => (
              <Link
                key={venue.id}
                to={`/venues/${venue.id}`}
                className="group flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs transition hover:-translate-y-0.5 hover:border-emerald-300 hover:shadow-md"
              >
                <div>
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="text-lg font-bold text-slate-900 group-hover:text-emerald-700">
                      {venue.name}
                    </h3>
                    <span className="shrink-0 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                      {venue.city}
                    </span>
                  </div>

                  <p className="mt-2 flex items-start gap-1.5 text-sm text-slate-600">
                    <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
                    <span>
                      {venue.address}, {venue.district}, {venue.city}
                    </span>
                  </p>

                  {venue.description && (
                    <p className="mt-3 line-clamp-2 text-sm text-slate-500">{venue.description}</p>
                  )}
                </div>

                <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-3 text-sm font-semibold text-emerald-600">
                  <span>Xem sân & lịch trống</span>
                  <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-1" />
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
