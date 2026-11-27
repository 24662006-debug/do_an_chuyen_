import { useState } from 'react';
import BookingSection from './BookingSection';

const SECTIONS = [
  { id: 'overview', label: 'Tổng quan', icon: '◫' },
  { id: 'profile', label: 'Thông tin cá nhân', icon: '◎' },
  { id: 'history', label: 'Lịch sử dịch vụ', icon: '◷' },
  { id: 'security', label: 'Bảo mật', icon: '◇' },
  { id: 'booking', label: 'Đặt vé & lớp học', icon: '＋' },
];

const HISTORY_TYPES = [
  { id: 'bookings', label: 'Vé hồ bơi', empty: 'Bạn chưa có lượt đặt vé nào.' },
  { id: 'enrollments', label: 'Lớp học bơi', empty: 'Bạn chưa đăng ký lớp học nào.' },
  { id: 'orders', label: 'Đơn hàng', empty: 'Bạn chưa có đơn hàng nào.' },
  { id: 'transactions', label: 'Giao dịch', empty: 'Chưa có giao dịch để hiển thị.' },
];

function money(value) {
  if (value === null || value === undefined || value === '') return '—';
  return new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND',
    maximumFractionDigits: 0,
  }).format(Number(value));
}

function date(value) {
  if (!value) return '—';
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return value;
  return new Intl.DateTimeFormat('vi-VN', { dateStyle: 'medium' }).format(parsed);
}

function statusLabel(status) {
  return ({
    PENDING: 'Đang chờ xác nhận',
    CONFIRMED: 'Đã xác nhận',
    REJECTED: 'Đã từ chối',
    CANCELLED: 'Đã hủy',
    CHECKED_IN: 'Đã check-in',
  })[status] || status || 'Mới';
}

function CustomerDashboard({
  customer,
  history,
  error,
  notice,
  isBusy,
  onProfileSave,
  onPasswordChange,
  onLogout,
  onRefreshHistory,
  onCancelBooking,
}) {
  const [section, setSection] = useState(() => {
    const requested = new URLSearchParams(window.location.search).get('section');
    return SECTIONS.some((item) => item.id === requested) ? requested : 'overview';
  });
  const [historyType, setHistoryType] = useState('bookings');
  const [showAccountMenu, setShowAccountMenu] = useState(false);

  const displayName = customer.fullName || customer.name || 'Khách hàng';
  const initials = displayName
    .split(/\s+/)
    .filter(Boolean)
    .slice(-2)
    .map((word) => word[0])
    .join('')
    .toLocaleUpperCase('vi-VN');
  const bookingCount = history.bookings?.length || 0;
  const enrollmentCount = history.enrollments?.length || 0;
  const orderCount = history.orders?.length || 0;

  function goToSection(nextSection) {
    setSection(nextSection);
    const url = new URL(window.location.href);
    if (nextSection === 'overview') url.searchParams.delete('section');
    else url.searchParams.set('section', nextSection);
    window.history.replaceState({}, document.title, `${url.pathname}${url.search}${url.hash}`);
  }

  function submitProfile(event) {
    event.preventDefault();
    const formData = new FormData(event.currentTarget);
    onProfileSave(Object.fromEntries(formData.entries()));
  }

  function submitPassword(event) {
    event.preventDefault();
    const formData = new FormData(event.currentTarget);
    const values = Object.fromEntries(formData.entries());
    if (values.newPassword !== values.confirmPassword) {
      event.currentTarget.elements.confirmPassword.setCustomValidity('Mật khẩu nhập lại chưa khớp.');
      event.currentTarget.reportValidity();
      return;
    }
    event.currentTarget.elements.confirmPassword.setCustomValidity('');
    const form = event.currentTarget;
    onPasswordChange({
      currentPassword: values.currentPassword,
      newPassword: values.newPassword,
    }).then(() => form.reset()).catch(() => {});
  }

  return (
    <main className="customer-app">
      <header className="customer-topbar">
        <a className="brand" href="/" aria-label="AquaCare trang chủ">
          <span className="brand-mark" aria-hidden="true">A</span>
          <span>Aqua<span>Care</span></span>
        </a>
        <div className="topbar-right">
          <span className="topbar-label">Khu vực khách hàng</span>
          <div className="account-menu-wrap">
            <button
              className="account-trigger"
              type="button"
              aria-expanded={showAccountMenu}
              onClick={() => setShowAccountMenu((shown) => !shown)}
            >
              <span className="avatar avatar-small">{initials}</span>
              <span className="account-trigger-name">{displayName}</span>
              <span className="chevron" aria-hidden="true">⌄</span>
            </button>
            {showAccountMenu && (
              <div className="account-menu">
                <button type="button" onClick={() => { goToSection('profile'); setShowAccountMenu(false); }}>Thông tin cá nhân</button>
                <button type="button" onClick={onLogout}>Đăng xuất</button>
              </div>
            )}
          </div>
        </div>
      </header>

      <div className="customer-shell">
        <aside className="customer-sidebar">
          <div className="sidebar-label">TÀI KHOẢN CỦA TÔI</div>
          <div className="sidebar-profile">
            <span className="avatar avatar-large">{initials}</span>
            <strong>{displayName}</strong>
            <span>{customer.email}</span>
          </div>
          <nav className="customer-nav" aria-label="Khu vực tài khoản">
            {SECTIONS.map((item) => (
              <button
                key={item.id}
                type="button"
                className={`nav-item ${section === item.id ? 'active' : ''}`}
                onClick={() => goToSection(item.id)}
              >
                <span className="nav-icon" aria-hidden="true">{item.icon}</span>
                {item.label}
                {item.id === 'history' && <span className="nav-count">{bookingCount + enrollmentCount + orderCount}</span>}
              </button>
            ))}
          </nav>
          <div className="sidebar-help">
            <span className="help-icon" aria-hidden="true">?</span>
            <strong>Cần hỗ trợ?</strong>
            <p>Gửi câu hỏi cho đội ngũ AquaCare để được hỗ trợ.</p>
            <button type="button" onClick={() => goToSection('history')}>Xem hoạt động <span aria-hidden="true">→</span></button>
          </div>
          <button className="sidebar-logout" type="button" onClick={onLogout}>
            <span aria-hidden="true">↪</span> Đăng xuất
          </button>
        </aside>

        <section className="customer-main">
          <div className="content-heading">
            <div>
              <div className="breadcrumb">Tài khoản <span>/</span> {SECTIONS.find((item) => item.id === section)?.label}</div>
              <h1>{section === 'overview' ? `Xin chào, ${displayName.split(' ')[0]}!` : SECTIONS.find((item) => item.id === section)?.label}</h1>
              <p>{section === 'overview' ? 'Quản lý thông tin và theo dõi các dịch vụ bạn đã sử dụng.' : 'Thông tin tài khoản của bạn được hiển thị tại đây.'}</p>
            </div>
            <span className="member-chip"><span /> Tài khoản khách hàng</span>
          </div>

          {error && <div className="alert alert-error dashboard-alert" role="alert">{error}</div>}
          {notice && <div className="alert alert-success dashboard-alert" role="status">{notice}</div>}

          {section === 'overview' && (
            <Overview
              customer={customer}
              history={history}
              bookingCount={bookingCount}
              enrollmentCount={enrollmentCount}
              orderCount={orderCount}
              onNavigate={goToSection}
            />
          )}

          {section === 'profile' && (
            <section className="content-card">
              <div className="card-title-row">
                <div><h2>Hồ sơ cá nhân</h2><p>Cập nhật thông tin liên hệ của bạn.</p></div>
                <span className="profile-badge">Thông tin bảo mật</span>
              </div>
              <form className="profile-form" onSubmit={submitProfile}>
                <label>Họ và tên<input name="fullName" defaultValue={customer.fullName || customer.name || ''} required maxLength="120" /></label>
                <label>Email<input value={customer.email || ''} disabled readOnly /><small>Email đăng nhập hiện chưa thể thay đổi tại đây.</small></label>
                <label>Số điện thoại<input name="phone" type="tel" defaultValue={customer.phone || ''} maxLength="20" /></label>
                <label className="form-full">Địa chỉ<input name="address" defaultValue={customer.address || ''} maxLength="255" /></label>
                <div className="form-actions form-full"><button className="primary-button" type="submit" disabled={isBusy}>{isBusy ? 'Đang lưu...' : 'Lưu thay đổi'}</button></div>
              </form>
            </section>
          )}

          {section === 'history' && (
            <section className="content-card history-card">
              <div className="card-title-row">
                <div><h2>Lịch sử dịch vụ</h2><p>Theo dõi dịch vụ. Có thể hủy vé trước ngày sử dụng; thanh toán đã ghi nhận sẽ được hoàn mô phỏng.</p></div>
                <span className="history-total">{bookingCount + enrollmentCount + orderCount} hoạt động</span>
              </div>
              <div className="history-tabs" role="tablist" aria-label="Loại lịch sử">
                {HISTORY_TYPES.map((item) => (
                  <button key={item.id} type="button" role="tab" aria-selected={historyType === item.id} className={historyType === item.id ? 'selected' : ''} onClick={() => setHistoryType(item.id)}>
                    {item.label}<span>{history[item.id]?.length || 0}</span>
                  </button>
                ))}
              </div>
              <HistoryList type={historyType} records={history[historyType] || []} isBusy={isBusy} onCancelBooking={onCancelBooking} />
            </section>
          )}

          {section === 'security' && (
            <section className="content-card security-card">
              <div className="card-title-row">
                <div><h2>Đổi mật khẩu</h2><p>Dùng mật khẩu mạnh và không chia sẻ với người khác.</p></div>
                <span className="security-icon" aria-hidden="true">◇</span>
              </div>
              <form className="password-form" onSubmit={submitPassword}>
                <label>Mật khẩu hiện tại<input name="currentPassword" type="password" autoComplete="current-password" required /></label>
                <label>Mật khẩu mới<input name="newPassword" type="password" autoComplete="new-password" minLength="8" required /><small>Tối thiểu 8 ký tự.</small></label>
                <label>Nhập lại mật khẩu mới<input name="confirmPassword" type="password" autoComplete="new-password" minLength="8" required /></label>
                <div className="form-actions"><button className="primary-button" type="submit" disabled={isBusy}>{isBusy ? 'Đang cập nhật...' : 'Cập nhật mật khẩu'}</button></div>
              </form>
            </section>
          )}

          {section === 'booking' && (
            <section className="content-card booking-card">
              <BookingSection onRefresh={onRefreshHistory} />
            </section>
          )}

          <footer className="dashboard-footer">Cần trợ giúp với tài khoản? <a href="mailto:support@aquacare.local">Liên hệ bộ phận hỗ trợ</a></footer>
        </section>
      </div>
    </main>
  );
}

function Overview({ customer, history, bookingCount, enrollmentCount, orderCount, onNavigate }) {
  const latestBooking = history.bookings?.[0];
  const stats = [
    { title: 'Lượt đặt vé', value: bookingCount, icon: '◉', color: 'blue' },
    { title: 'Lớp học đã đăng ký', value: enrollmentCount, icon: '≈', color: 'mint' },
    { title: 'Đơn hàng', value: orderCount, icon: '▣', color: 'orange' },
  ];

  return (
    <>
      <div className="welcome-banner">
        <div className="welcome-copy">
          <span className="welcome-kicker">AQUACARE MEMBER</span>
          <h2>Ngày mới thật nhiều năng lượng!</h2>
          <p>Khám phá dịch vụ hồ bơi, lớp học và các tiện ích dành cho bạn.</p>
          <button className="welcome-link" type="button" onClick={() => onNavigate('history')}>Xem lịch sử của tôi <span aria-hidden="true">→</span></button>
        </div>
        <div className="welcome-art" aria-hidden="true"><span className="art-sun" /><span className="art-pool" /><span className="art-wave wave-a" /><span className="art-wave wave-b" /><span className="art-float" /></div>
      </div>

      <div className="stats-grid">
        {stats.map((item) => (
          <article className="stat-card" key={item.title}>
            <div className={`stat-icon ${item.color}`} aria-hidden="true">{item.icon}</div>
            <div><span>{item.title}</span><strong>{item.value}</strong></div>
            <span className="stat-arrow" aria-hidden="true">↗</span>
          </article>
        ))}
      </div>

      <div className="overview-grid">
        <section className="content-card recent-card">
          <div className="card-title-row"><div><h2>Hoạt động gần đây</h2><p>Các lượt đặt và giao dịch mới nhất.</p></div><button className="text-button" type="button" onClick={() => onNavigate('history')}>Xem tất cả <span aria-hidden="true">→</span></button></div>
          {latestBooking ? (
            <div className="recent-item"><span className="recent-icon">◉</span><div><strong>{latestBooking.poolName || latestBooking.name || 'Lượt đặt hồ bơi'}</strong><span>{date(latestBooking.date || latestBooking.createdAt)} · {statusLabel(latestBooking.status)}</span></div><strong>{money(latestBooking.totalAmount)}</strong></div>
          ) : (
            <div className="empty-recent"><span className="empty-icon">◷</span><div><strong>Chưa có hoạt động mới</strong><span>Các lượt đặt vé, đăng ký lớp học và đơn hàng sẽ xuất hiện tại đây.</span></div></div>
          )}
        </section>

        <section className="content-card account-summary">
          <div className="card-title-row"><div><h2>Tài khoản của bạn</h2><p>Thông tin đăng nhập và liên hệ.</p></div><button className="round-edit" type="button" aria-label="Sửa hồ sơ" onClick={() => onNavigate('profile')}>↗</button></div>
          <div className="summary-person"><span className="avatar avatar-medium">{(customer.fullName || customer.name || 'K').split(/\s+/).filter(Boolean).slice(-2).map((word) => word[0]).join('').toLocaleUpperCase('vi-VN')}</span><div><strong>{customer.fullName || customer.name || 'Khách hàng'}</strong><span>Khách hàng AquaCare</span></div></div>
          <div className="summary-line"><span>Email</span><strong>{customer.email || 'Chưa cập nhật'}</strong></div>
          <div className="summary-line"><span>Số điện thoại</span><strong>{customer.phone || 'Chưa cập nhật'}</strong></div>
          <button className="summary-edit-link" type="button" onClick={() => onNavigate('profile')}>Chỉnh sửa hồ sơ <span aria-hidden="true">→</span></button>
        </section>
      </div>
    </>
  );
}

function HistoryList({ type, records, isBusy, onCancelBooking }) {
  const selectedType = HISTORY_TYPES.find((item) => item.id === type);
  if (!records.length) {
    return <div className="history-empty"><span aria-hidden="true">◷</span><strong>Chưa có dữ liệu</strong><p>{selectedType?.empty}</p></div>;
  }

  return (
    <div className="table-wrap">
      <table className="history-table">
        <thead><tr><th>Mã / Nội dung</th><th>Ngày</th><th>Trạng thái</th><th className="amount-column">Thành tiền</th>{type === 'bookings' && <th>Thao tác</th>}</tr></thead>
        <tbody>
          {records.map((record, index) => (
            <tr key={record.id || record.code || `${type}-${index}`}>
              <td><strong>{record.poolName || record.courseName || record.productName || record.description || record.code || record.id || selectedType?.label}</strong><span>{record.code ? `Mã ${record.code}` : record.location || record.note || 'AquaCare'}</span></td>
              <td>{date(record.date || record.createdAt || record.bookingDate)}</td>
              <td><span className={`status-pill ${String(record.status || 'mới').toLowerCase().replace(/\s+/g, '-')}`}>{statusLabel(record.status)}</span>{['bookings', 'enrollments'].includes(type) && <small className="history-payment-state">{type === 'bookings' ? 'Thanh toán' : 'Học phí'}: {paymentLabel(record.paymentStatus)}</small>}</td>
              <td className="amount-column">{money(record.totalAmount ?? record.amount ?? record.total)}</td>
              {type === 'bookings' && <td>{canCancelBooking(record) ? <button className="history-cancel-button" type="button" disabled={isBusy} onClick={() => { if (window.confirm('Bạn muốn hủy vé này? Nếu đã thanh toán, hệ thống sẽ ghi nhận hoàn tiền mô phỏng.')) onCancelBooking(record.id); }}>Hủy vé</button> : '—'}</td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function paymentLabel(status) {
  return ({ UNPAID: 'Chưa thanh toán', PAID: 'Đã thanh toán (mô phỏng)', REFUNDED: 'Đã hoàn tiền (mô phỏng)' })[status] || '—';
}

function canCancelBooking(record) {
  if (!['PENDING', 'CONFIRMED'].includes(record.status)) return false;
  const dateValue = String(record.date || '').slice(0, 10);
  const today = new Date();
  const todayValue = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
  return dateValue > todayValue;
}

export default CustomerDashboard;
