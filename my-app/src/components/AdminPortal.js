import { useCallback, useEffect, useState } from 'react';
import {
  adminLogin,
  adminLogout,
  checkInBooking,
  createAdminCourse,
  createAdminTicket,
  fetchAdminCourses,
  fetchAdminDailyCapacity,
  fetchAdminEnrollments,
  fetchAdminReport,
  fetchAdminSummary,
  fetchAdminTickets,
  fetchAdminBookings,
  recordBookingPayment,
  recordEnrollmentPayment,
  saveAdminDailyCapacity,
  updateAdminCourse,
  updateAdminTicket,
  updateBookingStatus,
  updateEnrollmentStatus,
} from '../services/adminApi';
import './AdminPortal.css';

const TABS = [
  { id: 'bookings', label: 'Yêu cầu đặt vé' },
  { id: 'enrollments', label: 'Đăng ký lớp học' },
  { id: 'tickets', label: 'Quản lý vé' },
  { id: 'courses', label: 'Quản lý lớp' },
  { id: 'capacity', label: 'Sức chứa theo ngày' },
  { id: 'reports', label: 'Báo cáo' },
];

function money(value) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(Number(value || 0));
}

function date(value, includeTime = false) {
  if (!value) return '—';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return value;
  return new Intl.DateTimeFormat('vi-VN', includeTime ? { dateStyle: 'medium', timeStyle: 'short' } : { dateStyle: 'medium' }).format(parsed);
}

function localDate() {
  const today = new Date();
  return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
}

function statusText(status) {
  return ({
    PENDING: 'Đang chờ',
    CONFIRMED: 'Đã xác nhận',
    REJECTED: 'Đã từ chối',
    CANCELLED: 'Đã hủy',
    CHECKED_IN: 'Đã check-in',
  })[status] || status || '—';
}

function AdminPortal() {
  const [authenticated, setAuthenticated] = useState(Boolean(window.sessionStorage.getItem('adminToken')));
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [activeTab, setActiveTab] = useState('bookings');
  const [summary, setSummary] = useState(null);
  const [bookings, setBookings] = useState([]);
  const [enrollments, setEnrollments] = useState([]);
  const [courses, setCourses] = useState([]);
  const [tickets, setTickets] = useState([]);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState(false);

  const loadData = useCallback(async () => {
    const [stats, bookingData, enrollmentData, courseData, ticketData] = await Promise.all([
      fetchAdminSummary(), fetchAdminBookings(), fetchAdminEnrollments(),
      fetchAdminCourses(), fetchAdminTickets(),
    ]);
    setSummary(stats);
    setBookings(bookingData || []);
    setEnrollments(enrollmentData || []);
    setCourses(courseData || []);
    setTickets(ticketData || []);
  }, []);

  useEffect(() => {
    if (!window.sessionStorage.getItem('adminToken')) return;
    loadData().catch((requestError) => {
      if (requestError.status === 401) {
        window.sessionStorage.removeItem('adminToken');
        setAuthenticated(false);
      }
      setError(requestError.message);
    });
  }, [loadData]);

  async function signIn(event) {
    event.preventDefault(); setBusy(true); setError('');
    try {
      const result = await adminLogin({ email, password });
      window.sessionStorage.setItem('adminToken', result.token);
      setAuthenticated(true);
      await loadData();
      setPassword('');
    } catch (requestError) {
      if (!window.sessionStorage.getItem('adminToken') || requestError.status === 401) {
        window.sessionStorage.removeItem('adminToken');
        setAuthenticated(false);
      }
      setError(requestError.message);
    } finally { setBusy(false); }
  }

  async function signOut() {
    try { await adminLogout(); } catch { /* clear local admin session even if server is unavailable */ }
    window.sessionStorage.removeItem('adminToken');
    setAuthenticated(false); setSummary(null); setError(''); setNotice('');
  }

  async function runAction(action, successMessage) {
    setBusy(true); setError(''); setNotice('');
    try {
      await action();
      await loadData();
      setNotice(successMessage);
      return true;
    } catch (requestError) {
      setError(requestError.message);
      return false;
    } finally { setBusy(false); }
  }

  async function changeStatus(kind, id, status) {
    await runAction(
      () => kind === 'booking' ? updateBookingStatus(id, status) : updateEnrollmentStatus(id, status),
      status === 'CONFIRMED' ? 'Đã xác nhận yêu cầu.' : 'Đã từ chối yêu cầu.'
    );
  }

  if (!authenticated) {
    return (
      <main className="admin-login-page">
        <header className="admin-login-header"><a className="brand" href="/"><span className="brand-mark">A</span><span>Aqua<span>Care</span></span></a><a href="/">← Về trang giới thiệu</a></header>
        <section className="admin-login-card">
          <div className="admin-login-icon">AC</div><span className="section-kicker">KHU VỰC QUẢN TRỊ</span><h1>Đăng nhập quản trị</h1><p>Dành cho tài khoản đã được cấp quyền admin.</p>
          {error && <div className="alert alert-error" role="alert">{error}</div>}
          <form onSubmit={signIn}>
            <label>Email quản trị<input type="email" value={email} onChange={(event) => setEmail(event.target.value)} autoComplete="username" required /></label>
            <label>Mật khẩu<input type="password" value={password} onChange={(event) => setPassword(event.target.value)} autoComplete="current-password" required /></label>
            <button className="primary-button" type="submit" disabled={busy}>{busy ? 'Đang đăng nhập...' : 'Đăng nhập'} <span>→</span></button>
          </form>
          <div className="admin-login-hint">Tài khoản admin cần được người quản lý hệ thống cấp quyền trước.</div>
        </section>
      </main>
    );
  }

  const pendingCount = Number(summary?.pendingBookings || 0) + Number(summary?.pendingEnrollments || 0);
  return (
    <main className="admin-page">
      <header className="admin-topbar">
        <a className="brand" href="/"><span className="brand-mark">A</span><span>Aqua<span>Care</span></span></a>
        <div><span className="admin-role-chip"><i /> QUẢN TRỊ VIÊN</span><a href="/">Xem trang khách</a><button type="button" onClick={signOut}>Đăng xuất</button></div>
      </header>
      <div className="admin-layout">
        <aside className="admin-sidebar"><span className="admin-side-kicker">QUẢN LÝ DỊCH VỤ</span><h2>Trung tâm quản trị</h2><p>Tiếp nhận yêu cầu và theo dõi hoạt động AquaCare.</p><div className="admin-side-note"><strong>{pendingCount}</strong><span>yêu cầu đang chờ xử lý</span></div><a href="/account">Mở khu vực khách hàng ↗</a></aside>
        <section className="admin-content">
          <div className="admin-heading"><div><span className="section-kicker">TỔNG QUAN HỆ THỐNG</span><h1>Xin chào, quản trị viên</h1><p>Quản lý yêu cầu, dịch vụ, sức chứa và báo cáo vận hành.</p></div><button className="admin-refresh" type="button" disabled={busy} onClick={() => { setBusy(true); loadData().catch((e) => setError(e.message)).finally(() => setBusy(false)); }}>↻ Làm mới</button></div>
          {error && <div className="alert alert-error admin-alert" role="alert">{error}</div>}
          {notice && <div className="alert alert-success admin-alert" role="status">{notice}</div>}
          <div className="admin-stats">
            <Stat label="Yêu cầu đặt vé" value={summary?.bookingCount ?? '—'} icon="◉" />
            <Stat label="Vé đang chờ" value={summary?.pendingBookings ?? '—'} icon="◷" tone="orange" />
            <Stat label="Đã check-in" value={summary?.checkedInBookings ?? '—'} icon="✓" tone="mint" />
            <Stat label="Doanh thu đã thanh toán (mô phỏng)" value={money(summary?.paidRevenue)} icon="₫" tone="purple" />
          </div>
          <section className="admin-panel">
            <div className="admin-tabs" role="tablist">{TABS.map((tab) => <button key={tab.id} type="button" role="tab" aria-selected={activeTab === tab.id} className={activeTab === tab.id ? 'active' : ''} onClick={() => setActiveTab(tab.id)}>{tab.label}<span>{tab.id === 'bookings' ? bookings.length : tab.id === 'enrollments' ? enrollments.length : tab.id === 'tickets' ? tickets.length : tab.id === 'courses' ? courses.length : ''}</span></button>)}</div>
            {activeTab === 'bookings' && <BookingsTable records={bookings} busy={busy} onStatus={(id, status) => changeStatus('booking', id, status)} onPayment={(id) => runAction(() => recordBookingPayment(id), 'Đã ghi nhận thanh toán mô phỏng.')} onCheckIn={(id) => runAction(() => checkInBooking(id), 'Đã check-in khách vào hồ bơi.')} />}
            {activeTab === 'enrollments' && <EnrollmentsTable records={enrollments} busy={busy} onStatus={(id, status) => changeStatus('enrollment', id, status)} onPayment={(id) => runAction(() => recordEnrollmentPayment(id), 'Đã ghi nhận học phí mô phỏng.')} />}
            {activeTab === 'tickets' && <TicketsPanel records={tickets} busy={busy} onSave={(id, form) => runAction(() => id ? updateAdminTicket(id, form) : createAdminTicket(form), id ? 'Đã cập nhật loại vé.' : 'Đã thêm loại vé.')} />}
            {activeTab === 'courses' && <CoursesPanel records={courses} busy={busy} onSave={(id, form) => runAction(() => id ? updateAdminCourse(id, form) : createAdminCourse(form), id ? 'Đã cập nhật lớp học.' : 'Đã thêm lớp học.')} />}
            {activeTab === 'capacity' && <DailyCapacityPanel onError={setError} onSave={(form) => runAction(() => saveAdminDailyCapacity(form), 'Đã cập nhật sức chứa cho ngày đã chọn.')} />}
            {activeTab === 'reports' && <ReportsPanel />}
          </section>
          <p className="admin-footnote">Thanh toán là mô phỏng: admin ghi nhận thủ công, không kết nối cổng thanh toán thật.</p>
        </section>
      </div>
    </main>
  );
}

function Stat({ label, value, icon, tone = 'blue' }) {
  return <article className="admin-stat"><span className={`admin-stat-icon ${tone}`}>{icon}</span><div><small>{label}</small><strong>{value}</strong></div></article>;
}

function Empty({ children }) { return <div className="admin-empty"><span>✓</span><strong>{children}</strong></div>; }

function statusPill(status) {
  return <span className={`admin-status ${String(status).toLowerCase()}`}>{statusText(status)}</span>;
}

function BookingActions({ record, busy, onStatus, onPayment, onCheckIn }) {
  if (record.status === 'PENDING') {
    return <div className="admin-row-actions"><button type="button" disabled={busy} onClick={() => onStatus(record.id, 'CONFIRMED')}>Xác nhận</button><button type="button" disabled={busy} onClick={() => onStatus(record.id, 'REJECTED')}>Từ chối</button></div>;
  }
  if (record.status === 'CONFIRMED' && record.paymentStatus === 'UNPAID') {
    return <button className="admin-action-button" type="button" disabled={busy} onClick={() => onPayment(record.id)}>Ghi nhận thanh toán</button>;
  }
  if (record.status === 'CONFIRMED' && record.paymentStatus === 'PAID') {
    return String(record.date).slice(0, 10) === localDate()
      ? <button className="admin-action-button" type="button" disabled={busy} onClick={() => onCheckIn(record.id)}>Check-in</button>
      : <small>Check-in đúng ngày sử dụng</small>;
  }
  return statusPill(record.status);
}

function BookingsTable({ records, busy, onStatus, onPayment, onCheckIn }) {
  if (!records.length) return <Empty>Chưa có yêu cầu đặt vé.</Empty>;
  return <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Khách hàng</th><th>Loại vé</th><th>Ngày sử dụng</th><th>Số vé</th><th>Thành tiền</th><th>Trạng thái</th><th>Thanh toán</th><th>Xử lý</th></tr></thead><tbody>{records.map((record) => <tr key={record.id}><td><strong>{record.customerName}</strong><small>{record.email} · {record.phone}</small><small>{record.code} · gửi {date(record.createdAt, true)}</small></td><td>{record.ticketName}</td><td>{date(record.date)}</td><td>{record.quantity}</td><td>{money(record.totalAmount)}</td><td>{statusPill(record.status)}</td><td>{paymentText(record.paymentStatus)}{record.checkedInAt && <small>{date(record.checkedInAt, true)}</small>}</td><td><BookingActions record={record} busy={busy} onStatus={onStatus} onPayment={onPayment} onCheckIn={onCheckIn} /></td></tr>)}</tbody></table></div>;
}

function paymentText(status) {
  return ({ UNPAID: 'Chưa thanh toán', PAID: 'Đã thanh toán (mô phỏng)', REFUNDED: 'Đã hoàn tiền (mô phỏng)' })[status] || '—';
}

function EnrollmentsTable({ records, busy, onStatus, onPayment }) {
  if (!records.length) return <Empty>Chưa có đăng ký lớp học.</Empty>;
  return <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Học viên</th><th>Lớp</th><th>Lịch học</th><th>Ngày đăng ký</th><th>Học phí</th><th>Thanh toán</th><th>Trạng thái / xử lý</th></tr></thead><tbody>{records.map((record) => <tr key={record.id}><td><strong>{record.customerName}</strong><small>{record.email} · {record.phone}</small><small>{record.code}</small></td><td><strong>{record.courseName}</strong><small>Sức chứa: {record.capacity}</small></td><td>{record.schedule}</td><td>{date(record.createdAt)}</td><td>{money(record.amount)}</td><td>{paymentText(record.paymentStatus)}</td><td><EnrollmentActions record={record} busy={busy} onStatus={onStatus} onPayment={onPayment} /></td></tr>)}</tbody></table></div>;
}

function EnrollmentActions({ record, busy, onStatus, onPayment }) {
  if (record.status === 'PENDING') {
    return <div className="admin-row-actions"><button type="button" disabled={busy} onClick={() => onStatus(record.id, 'CONFIRMED')}>Xác nhận</button><button type="button" disabled={busy} onClick={() => onStatus(record.id, 'REJECTED')}>Từ chối</button></div>;
  }
  if (record.status === 'CONFIRMED' && record.paymentStatus === 'UNPAID') {
    return <button className="admin-action-button" type="button" disabled={busy} onClick={() => onPayment(record.id)}>Ghi nhận học phí</button>;
  }
  return statusPill(record.status);
}

function TicketsPanel({ records, busy, onSave }) {
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ name: '', description: '', unitPrice: '', active: true });

  function edit(ticket) {
    setEditing(ticket.ticketTypeId);
    setForm({ name: ticket.name, description: ticket.description, unitPrice: ticket.unitPrice, active: ticket.active });
  }

  async function submit(event) {
    event.preventDefault();
    if (!await onSave(editing, { ...form, unitPrice: Number(form.unitPrice) })) return;
    setEditing(null);
    setForm({ name: '', description: '', unitPrice: '', active: true });
  }

  return <div className="admin-management">
    <form className="admin-edit-form" onSubmit={submit}>
      <h3>{editing ? 'Cập nhật loại vé' : 'Thêm loại vé'}</h3>
      <label>Tên loại vé<input value={form.name} maxLength="100" onChange={(event) => setForm({ ...form, name: event.target.value })} required /></label>
      <label>Mô tả<input value={form.description} maxLength="500" onChange={(event) => setForm({ ...form, description: event.target.value })} required /></label>
      <label>Giá vé (đồng)<input type="number" min="0" step="1000" value={form.unitPrice} onChange={(event) => setForm({ ...form, unitPrice: event.target.value })} required /></label>
      <label className="admin-checkbox"><input type="checkbox" checked={form.active} onChange={(event) => setForm({ ...form, active: event.target.checked })} /> Đang mở bán</label>
      <div className="admin-form-actions"><button className="primary-button" type="submit" disabled={busy}>{editing ? 'Lưu thay đổi' : 'Thêm loại vé'}</button>{editing && <button type="button" disabled={busy} onClick={() => { setEditing(null); setForm({ name: '', description: '', unitPrice: '', active: true }); }}>Hủy sửa</button>}</div>
    </form>
    <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Loại vé</th><th>Mô tả</th><th>Giá</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>{records.map((ticket) => <tr key={ticket.ticketTypeId}><td>{ticket.name}</td><td>{ticket.description}</td><td>{money(ticket.unitPrice)}</td><td>{ticket.active ? 'Đang mở bán' : 'Đã ngừng bán'}</td><td><div className="admin-row-actions"><button type="button" disabled={busy} onClick={() => edit(ticket)}>Sửa</button><button type="button" disabled={busy} onClick={() => onSave(ticket.ticketTypeId, { name: ticket.name, description: ticket.description, unitPrice: ticket.unitPrice, active: !ticket.active })}>{ticket.active ? 'Ngừng bán' : 'Mở bán'}</button></div></td></tr>)}</tbody></table></div>
  </div>;
}

function CoursesPanel({ records, busy, onSave }) {
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ title: '', description: '', schedule: '', capacity: '', price: '', active: true });

  function edit(course) {
    setEditing(course.courseId);
    setForm({ title: course.title, description: course.description, schedule: course.schedule, capacity: course.capacity, price: course.price, active: course.active });
  }

  async function submit(event) {
    event.preventDefault();
    if (!await onSave(editing, { ...form, capacity: Number(form.capacity), price: Number(form.price) })) return;
    setEditing(null);
    setForm({ title: '', description: '', schedule: '', capacity: '', price: '', active: true });
  }

  return <div className="admin-management">
    <form className="admin-edit-form" onSubmit={submit}>
      <h3>{editing ? 'Cập nhật lớp học' : 'Thêm lớp học'}</h3>
      <label>Tên lớp<input value={form.title} maxLength="150" onChange={(event) => setForm({ ...form, title: event.target.value })} required /></label>
      <label>Mô tả<textarea value={form.description} maxLength="1000" onChange={(event) => setForm({ ...form, description: event.target.value })} required /></label>
      <label>Lịch học<input value={form.schedule} maxLength="200" onChange={(event) => setForm({ ...form, schedule: event.target.value })} required /></label>
      <label>Sức chứa<input type="number" min="1" value={form.capacity} onChange={(event) => setForm({ ...form, capacity: event.target.value })} required /></label>
      <label>Học phí (đồng)<input type="number" min="0" step="1000" value={form.price} onChange={(event) => setForm({ ...form, price: event.target.value })} required /></label>
      <label className="admin-checkbox"><input type="checkbox" checked={form.active} onChange={(event) => setForm({ ...form, active: event.target.checked })} /> Đang nhận đăng ký</label>
      <div className="admin-form-actions"><button className="primary-button" type="submit" disabled={busy}>{editing ? 'Lưu thay đổi' : 'Thêm lớp học'}</button>{editing && <button type="button" disabled={busy} onClick={() => { setEditing(null); setForm({ title: '', description: '', schedule: '', capacity: '', price: '', active: true }); }}>Hủy sửa</button>}</div>
    </form>
    <div className="admin-course-grid">{records.map((course) => {
      const occupied = course.confirmedCount + course.pendingCount;
      const percent = course.capacity ? Math.min(100, Math.round((occupied / course.capacity) * 100)) : 0;
      return <article className="admin-course-card" key={course.courseId}><span className="course-icon">≈</span><span className="service-label">{course.active ? 'Đang mở đăng ký' : 'Đã ngừng đăng ký'} · {course.schedule}</span><h3>{course.title}</h3><p>{course.description}</p><div className="admin-capacity"><span><strong>{course.confirmedCount}</strong> xác nhận</span><span><strong>{course.pendingCount}</strong> chờ duyệt</span><span><strong>{Math.max(0, course.capacity - occupied)}</strong> còn lại</span></div><div className="capacity-track"><i style={{ width: `${percent}%` }} /></div><small>{occupied}/{course.capacity} chỗ · {money(course.price)}</small><div className="admin-form-actions"><button type="button" disabled={busy} onClick={() => edit(course)}>Sửa lớp</button><button type="button" disabled={busy} onClick={() => onSave(course.courseId, { title: course.title, description: course.description, schedule: course.schedule, capacity: course.capacity, price: course.price, active: !course.active })}>{course.active ? 'Ngừng nhận đăng ký' : 'Mở đăng ký'}</button></div></article>;
    })}</div>
  </div>;
}

function DailyCapacityPanel({ onError, onSave }) {
  const [dateValue, setDateValue] = useState(localDate());
  const [capacity, setCapacity] = useState(100);
  const [availability, setAvailability] = useState(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setAvailability(null);
    fetchAdminDailyCapacity(dateValue)
      .then((result) => {
        if (!active) return;
        setAvailability(result);
        setCapacity(result.capacity);
        onError('');
      })
      .catch((requestError) => { if (active) onError(requestError.message); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [dateValue, onError]);

  async function submit(event) {
    event.preventDefault();
    if (!await onSave({ date: dateValue, capacity: Number(capacity) })) return;
    try {
      setAvailability(await fetchAdminDailyCapacity(dateValue));
    } catch (requestError) {
      onError(requestError.message);
    }
  }

  return <div className="admin-management">
    <form className="admin-edit-form admin-capacity-form" onSubmit={submit}>
      <h3>Thiết lập sức chứa vé theo ngày</h3>
      <p>Ngày chưa cấu hình sử dụng mặc định 100 vé. Sức chứa không thể thấp hơn số vé đang giữ chỗ.</p>
      <label>Ngày<input type="date" min={localDate()} value={dateValue} onChange={(event) => setDateValue(event.target.value)} required /></label>
      <label>Sức chứa tối đa (vé)<input type="number" min="1" value={capacity} onChange={(event) => setCapacity(event.target.value)} required /></label>
      <button className="primary-button" type="submit" disabled={loading || !availability}>{loading ? 'Đang tải...' : 'Lưu sức chứa ngày này'}</button>
      {availability && <div className="admin-capacity-result"><strong>{availability.bookedTickets}/{availability.capacity}</strong> vé đã giữ chỗ · còn {availability.remainingTickets} vé{availability.custom ? ' · đã cấu hình riêng' : ' · đang dùng mặc định'}</div>}
    </form>
  </div>;
}

function ReportsPanel() {
  const today = localDate();
  const [from, setFrom] = useState(`${today.slice(0, 7)}-01`);
  const [to, setTo] = useState(today);
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function loadReport(event) {
    event.preventDefault();
    setLoading(true); setError('');
    try {
      setReport(await fetchAdminReport(from, to));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  const statuses = report?.statuses || {};
  const enrollmentStatuses = report?.enrollmentStatuses || {};
  return <div className="admin-management">
    <form className="admin-report-filter" onSubmit={loadReport}>
      <label>Từ ngày<input type="date" value={from} onChange={(event) => setFrom(event.target.value)} required /></label>
      <label>Đến ngày<input type="date" value={to} onChange={(event) => setTo(event.target.value)} required /></label>
      <button className="primary-button" type="submit" disabled={loading}>{loading ? 'Đang tổng hợp...' : 'Xem báo cáo'}</button>
    </form>
    {error && <div className="alert alert-error admin-alert" role="alert">{error}</div>}
    {report && <>
      <p className="admin-report-note">Doanh thu lọc theo ngày ghi nhận thanh toán; lượt khách và trạng thái vé lọc theo ngày sử dụng; đăng ký lớp lọc theo ngày tạo.</p>
      <div className="admin-report-stats">
        <Stat label="Tổng yêu cầu vé" value={statuses.total || 0} icon="◉" />
        <Stat label="Đã xác nhận" value={statuses.confirmed || 0} icon="✓" tone="mint" />
        <Stat label="Đã hủy / từ chối" value={Number(statuses.cancelled || 0) + Number(statuses.rejected || 0)} icon="×" tone="orange" />
        <Stat label="Doanh thu dịch vụ đã thanh toán (mô phỏng)" value={money(report.paidRevenue)} icon="₫" tone="purple" />
      </div>
      <h3>Yêu cầu vé theo trạng thái</h3>
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Chờ xác nhận</th><th>Đã xác nhận</th><th>Đã từ chối</th><th>Đã hủy</th><th>Đã check-in</th></tr></thead><tbody><tr><td>{statuses.pending || 0}</td><td>{statuses.confirmed || 0}</td><td>{statuses.rejected || 0}</td><td>{statuses.cancelled || 0}</td><td>{statuses.checkedIn || 0}</td></tr></tbody></table></div>
      <h3>Đăng ký lớp theo trạng thái (theo ngày tạo)</h3>
      <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Chờ xác nhận</th><th>Đã xác nhận</th><th>Đã từ chối</th><th>Tổng</th></tr></thead><tbody><tr><td>{enrollmentStatuses.pending || 0}</td><td>{enrollmentStatuses.confirmed || 0}</td><td>{enrollmentStatuses.rejected || 0}</td><td>{enrollmentStatuses.total || 0}</td></tr></tbody></table></div>
      <h3>Doanh thu mô phỏng theo ngày</h3>
      {!report.revenueByDate.length ? <Empty>Chưa có thanh toán được ghi nhận trong khoảng ngày này.</Empty> : <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Ngày sử dụng</th><th>Doanh thu đã thanh toán</th></tr></thead><tbody>{report.revenueByDate.map((item) => <tr key={item.date}><td>{date(item.date)}</td><td>{money(item.revenue)}</td></tr>)}</tbody></table></div>}
      <h3>Lượt khách đã check-in theo ngày</h3>
      {!report.visitsByDate.length ? <Empty>Chưa ghi nhận lượt check-in trong khoảng ngày này.</Empty> : <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Ngày sử dụng</th><th>Lượt khách</th><th>Số booking</th></tr></thead><tbody>{report.visitsByDate.map((item) => <tr key={item.date}><td>{date(item.date)}</td><td>{item.visitors}</td><td>{item.bookings}</td></tr>)}</tbody></table></div>}
      <h3>Tỷ lệ lấp đầy lớp đang mở</h3>
      {!report.courseOccupancy.length ? <Empty>Chưa có lớp đang mở.</Empty> : <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Lớp học</th><th>Sức chứa</th><th>Chờ + xác nhận</th><th>Tỷ lệ lấp đầy</th></tr></thead><tbody>{report.courseOccupancy.map((course) => <tr key={course.courseId}><td>{course.title}</td><td>{course.capacity}</td><td>{course.occupied}</td><td>{course.capacity ? `${Math.round((course.occupied / course.capacity) * 100)}%` : '—'}</td></tr>)}</tbody></table></div>}
    </>}
  </div>;
}

export default AdminPortal;
