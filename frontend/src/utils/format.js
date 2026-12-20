export const COURT_TYPES = [
  { value: 'BADMINTON', label: 'Cầu lông' },
  { value: 'FOOTBALL_5', label: 'Bóng đá 5 người' },
  { value: 'FOOTBALL_7', label: 'Bóng đá 7 người' },
  { value: 'TENNIS', label: 'Tennis' },
  { value: 'PICKLEBALL', label: 'Pickleball' },
];

export const DAYS_OF_WEEK = [
  { value: 'MONDAY', label: 'Thứ 2' },
  { value: 'TUESDAY', label: 'Thứ 3' },
  { value: 'WEDNESDAY', label: 'Thứ 4' },
  { value: 'THURSDAY', label: 'Thứ 5' },
  { value: 'FRIDAY', label: 'Thứ 6' },
  { value: 'SATURDAY', label: 'Thứ 7' },
  { value: 'SUNDAY', label: 'Chủ nhật' },
];

export function formatCurrency(amount) {
  if (amount == null) return '0 ₫';
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND',
  }).format(amount);
}

export function formatCourtType(type) {
  return COURT_TYPES.find((t) => t.value === type)?.label || type;
}

export function formatDayOfWeek(day) {
  return DAYS_OF_WEEK.find((d) => d.value === day)?.label || day;
}

export function formatTime(timeStr) {
  if (!timeStr) return '';
  return timeStr.slice(0, 5);
}

export function formatDateTime(dtStr) {
  if (!dtStr) return '';
  const d = new Date(dtStr);
  return d.toLocaleString('vi-VN', {
    hour: '2-digit',
    minute: '2-digit',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  });
}

export function getTodayIso() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export const BOOKING_STATUS_META = {
  PENDING_PAYMENT: { label: 'Chờ thanh toán', className: 'bg-amber-100 text-amber-800' },
  CONFIRMED: { label: 'Đã xác nhận', className: 'bg-emerald-100 text-emerald-800' },
  EXPIRED: { label: 'Hết hạn giữ chỗ', className: 'bg-slate-100 text-slate-600' },
  CANCELLED: { label: 'Đã hủy', className: 'bg-rose-100 text-rose-700' },
  PAYMENT_FAILED: { label: 'Thanh toán lỗi', className: 'bg-red-100 text-red-700' },
};

export const COURT_STATUS_META = {
  ACTIVE: { label: 'Hoạt động', className: 'bg-emerald-100 text-emerald-800' },
  MAINTENANCE: { label: 'Bảo trì', className: 'bg-amber-100 text-amber-800' },
  INACTIVE: { label: 'Ngưng hoạt động', className: 'bg-slate-100 text-slate-600' },
};
