import { useEffect, useState } from 'react';
import { fetchPublicCourses, fetchPublicTickets } from '../services/customerApi';
import './PublicSite.css';

function money(value) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(Number(value || 0));
}

function PublicLandingPage({ isSignedIn = false }) {
  const [tickets, setTickets] = useState([]);
  const [courses, setCourses] = useState([]);
  const [catalogError, setCatalogError] = useState('');

  useEffect(() => {
    Promise.all([fetchPublicTickets(), fetchPublicCourses()])
      .then(([ticketData, courseData]) => {
        setTickets(ticketData || []);
        setCourses(courseData || []);
      })
      .catch((error) => setCatalogError(error.message));
  }, []);

  return (
    <main className="public-site">
      <header className="site-header">
        <a className="brand" href="/" aria-label="AquaCare trang chủ"><span className="brand-mark">A</span><span>Aqua<span>Care</span></span></a>
        <nav className="site-nav" aria-label="Điều hướng chính">
          <a href="#services">Dịch vụ</a><a href="#courses">Lớp học</a><a href="#about">Về AquaCare</a><a href="#contact">Liên hệ</a>
        </nav>
        <div className="site-actions"><a className="site-login" href="/account">{isSignedIn ? 'Khu vực khách hàng' : 'Đăng nhập'}</a><a className="primary-button site-cta" href="/account?section=booking">Đặt dịch vụ <span>→</span></a></div>
      </header>

      <section className="site-hero">
        <div className="hero-content">
          <span className="hero-kicker"><i /> HỒ BƠI · LỚP HỌC · TRẢI NGHIỆM</span>
          <h1>Mỗi ngày là một ngày <em>năng động</em> dưới làn nước xanh.</h1>
          <p>AquaCare giúp bạn tận hưởng hồ bơi, học bơi đúng cách và quản lý lịch sử dịch vụ thật tiện lợi.</p>
          <div className="hero-actions"><a className="primary-button" href="/account?section=booking">Khám phá dịch vụ <span>→</span></a><a className="hero-secondary" href="#about">Tìm hiểu AquaCare <span>↓</span></a></div>
          <div className="hero-proof"><span className="proof-avatar">AC</span><span><strong>Chăm sóc trải nghiệm của bạn</strong><small>Đặt dịch vụ và theo dõi ngay trong tài khoản</small></span></div>
        </div>
        <div className="hero-visual" aria-hidden="true"><div className="visual-sun" /><div className="visual-water"><span /><span /><span /></div><div className="visual-ring"><i /></div><div className="visual-caption"><b>01</b><span>Thoải mái · An toàn · Tiện lợi</span></div></div>
      </section>

      <section className="site-section services-section" id="services">
        <div className="section-heading"><div><span className="section-kicker">DỊCH VỤ</span><h2>Chọn trải nghiệm phù hợp với bạn</h2><p>Thông tin vé được lấy trực tiếp từ hệ thống AquaCare.</p></div><a href="/account?section=booking">Xem và đặt dịch vụ <span>→</span></a></div>
        {catalogError && <div className="site-message">Chưa tải được danh sách dịch vụ. Hãy chắc chắn máy chủ đang chạy rồi tải lại trang.</div>}
        <div className="service-grid">
          {tickets.length ? tickets.map((ticket, index) => (
            <article className={`service-card service-tone-${index % 3}`} key={ticket.ticketTypeId}>
              <span className="service-icon" aria-hidden="true">{['◉', '◌', '☼'][index % 3]}</span><span className="service-label">VÉ HỒ BƠI</span>
              <h3>{ticket.name}</h3><p>{ticket.description}</p><div className="service-bottom"><strong>{money(ticket.unitPrice)}<small> / vé</small></strong><a href="/account?section=booking" aria-label={`Đặt ${ticket.name}`}>Đặt vé <span>→</span></a></div>
            </article>
          )) : !catalogError && [0, 1, 2].map((item) => <div className="service-card service-loading" key={item} />)}
        </div>
      </section>

      <section className="site-section courses-section" id="courses">
        <div className="section-heading"><div><span className="section-kicker">LỚP HỌC BƠI</span><h2>Tự tin hơn qua từng buổi học</h2><p>Đăng ký trước, đội ngũ sẽ xác nhận chỗ học cho bạn.</p></div><a href="/account?section=booking">Đăng ký lớp học <span>→</span></a></div>
        <div className="course-grid">
          {courses.length ? courses.map((course) => {
            const remaining = Math.max(0, course.capacity - course.confirmedCount - course.pendingCount);
            return <article className="course-card" key={course.courseId}><div className="course-card-top"><span className="course-icon">≈</span><span className={`seat-chip ${remaining === 0 ? 'full' : ''}`}>{remaining === 0 ? 'Tạm hết chỗ' : `Còn ${remaining} chỗ`}</span></div><span className="service-label">CHƯƠNG TRÌNH ĐÀO TẠO</span><h3>{course.title}</h3><p>{course.description}</p><div className="course-detail"><span>◷ {course.schedule}</span><strong>{money(course.price)}</strong></div><a className="course-link" href="/account?section=booking">Tìm hiểu và đăng ký <span>→</span></a></article>;
          }) : !catalogError && <div className="empty-courses">Đang tải các lớp học...</div>}
        </div>
      </section>

      <section className="site-section about-section" id="about">
        <div className="about-copy"><span className="section-kicker">VỀ AQUACARE</span><h2>Một nơi để vận động, học hỏi và thư giãn.</h2><p>AquaCare hướng đến trải nghiệm hồ bơi thuận tiện cho mọi thành viên. Khách hàng có thể xem dịch vụ, gửi yêu cầu đặt vé hoặc đăng ký lớp học; đội ngũ quản trị tiếp nhận và xác nhận trên cùng hệ thống.</p><a className="primary-button" href="/account">{isSignedIn ? 'Vào khu vực khách hàng' : 'Tạo tài khoản khách hàng'} <span>→</span></a></div>
        <div className="about-points"><article><span>01</span><div><h3>Chọn dịch vụ</h3><p>Xem loại vé, lịch học và chỗ còn lại.</p></div></article><article><span>02</span><div><h3>Gửi yêu cầu trực tuyến</h3><p>Đăng nhập để đặt vé hoặc giữ chỗ lớp học.</p></div></article><article><span>03</span><div><h3>Theo dõi xác nhận</h3><p>Xem trạng thái yêu cầu trong lịch sử tài khoản.</p></div></article></div>
      </section>

      <section className="site-contact" id="contact"><div><span className="section-kicker">SẴN SÀNG BẮT ĐẦU?</span><h2>Hẹn gặp bạn tại hồ bơi.</h2><p>Tạo tài khoản để đặt dịch vụ và theo dõi thông tin của bạn.</p></div><a className="primary-button" href="/account?section=booking">Bắt đầu ngay <span>→</span></a></section>
      <footer className="site-footer"><a className="brand" href="/"><span className="brand-mark">A</span><span>Aqua<span>Care</span></span></a><span>© {new Date().getFullYear()} AquaCare · Dự án quản lý dịch vụ hồ bơi</span><div><a href="/account">Khu vực khách hàng</a><a href="/admin">Quản trị viên</a></div></footer>
    </main>
  );
}

export default PublicLandingPage;
