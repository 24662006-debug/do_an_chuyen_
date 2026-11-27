import { useEffect, useState } from 'react';
import { createBooking, createEnrollment, fetchDailyCapacity, fetchPublicCourses, fetchPublicTickets } from '../services/customerApi';

function money(value) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(Number(value || 0));
}

function BookingSection({ onRefresh }) {
  const [tickets, setTickets] = useState([]);
  const [courses, setCourses] = useState([]);
  const [capacityInfo, setCapacityInfo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [ticketId, setTicketId] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [visitDate, setVisitDate] = useState(() => {
    const today = new Date();
    return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
  });

  async function refreshCatalog() {
    setLoading(true);
    setError('');
    try {
      const [ticketData, courseData] = await Promise.all([fetchPublicTickets(), fetchPublicCourses()]);
      setTickets(ticketData || []);
      setCourses(courseData || []);
      setTicketId((current) => current || String(ticketData?.[0]?.ticketTypeId || ''));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { refreshCatalog(); }, []);

  useEffect(() => {
    let active = true;
    fetchDailyCapacity(visitDate)
      .then((capacity) => { if (active) setCapacityInfo(capacity); })
      .catch((requestError) => { if (active) setError(requestError.message); });
    return () => { active = false; };
  }, [visitDate]);

  async function submitBooking(event) {
    event.preventDefault();
    const form = event.currentTarget;
    setBusy('ticket'); setError(''); setMessage('');
    try {
      const result = await createBooking({ ticketTypeId: Number(ticketId), visitDate, quantity: Number(quantity) });
      setMessage(`${result.message} Mã yêu cầu: ${result.code}.`);
      setCapacityInfo(await fetchDailyCapacity(visitDate));
      await onRefresh();
      form.reset();
      setQuantity(1);
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(''); }
  }

  async function enroll(courseId) {
    setBusy(`course-${courseId}`); setError(''); setMessage('');
    try {
      const result = await createEnrollment({ courseId });
      setMessage(`${result.message} Mã yêu cầu: ${result.code}.`);
      await onRefresh();
      await refreshCatalog();
    } catch (requestError) { setError(requestError.message); }
    finally { setBusy(''); }
  }

  return (
    <div className="booking-area">
      <div className="booking-intro"><span className="section-kicker">ĐẶT DỊCH VỤ</span><h2>Chọn vé hoặc đăng ký lớp học</h2><p>Yêu cầu sẽ ở trạng thái chờ cho đến khi quản trị viên xác nhận.</p></div>
      {error && <div className="alert alert-error" role="alert">{error}</div>}
      {message && <div className="alert alert-success" role="status">{message}</div>}
      <section className="booking-subsection"><div className="booking-subheading"><div><h3>Đặt vé hồ bơi</h3><p>Chọn loại vé, ngày sử dụng và số lượng.</p></div></div>
        {loading ? <div className="booking-placeholder">Đang tải loại vé...</div> : tickets.length === 0 ? <div className="booking-placeholder">Hiện chưa có loại vé khả dụng.</div> : <form className="ticket-booking-form" onSubmit={submitBooking}>
          <label>Loại vé<select value={ticketId} onChange={(event) => setTicketId(event.target.value)} required>{tickets.map((ticket) => <option key={ticket.ticketTypeId} value={ticket.ticketTypeId}>{ticket.name} · {money(ticket.unitPrice)}</option>)}</select></label>
          <label>Ngày sử dụng<input type="date" value={visitDate} min={localDate()} onChange={(event) => setVisitDate(event.target.value)} required /><small>{capacityInfo ? `Còn ${capacityInfo.remainingTickets}/${capacityInfo.capacity} vé trong ngày này.` : 'Đang kiểm tra sức chứa...'}</small></label>
          <label>Số lượng<input type="number" min="1" max={Math.min(10, capacityInfo?.remainingTickets || 10)} value={quantity} onChange={(event) => setQuantity(event.target.value)} required /></label>
          <button className="primary-button" type="submit" disabled={busy !== '' || !capacityInfo || capacityInfo.remainingTickets === 0}>{busy === 'ticket' ? 'Đang gửi...' : !capacityInfo ? 'Đang kiểm tra sức chứa...' : capacityInfo.remainingTickets === 0 ? 'Ngày này đã hết vé' : 'Gửi yêu cầu đặt vé'} <span>→</span></button>
        </form>}
      </section>
      <section className="booking-subsection"><div className="booking-subheading"><div><h3>Lớp học bơi</h3><p>Đăng ký lớp học, admin sẽ kiểm tra và xác nhận chỗ.</p></div></div>
        <div className="booking-course-list">{courses.map((course) => {
          const remaining = Math.max(0, course.capacity - course.confirmedCount - course.pendingCount);
          const unavailable = remaining === 0;
          return <article className="booking-course" key={course.courseId}><div><span className="service-label">{course.schedule}</span><h4>{course.title}</h4><p>{course.description}</p><small>{course.confirmedCount} đã xác nhận · {course.pendingCount} đang chờ · {remaining} chỗ trống</small></div><div className="booking-course-action"><strong>{money(course.price)}</strong><button className="primary-button" type="button" disabled={unavailable || busy !== ''} onClick={() => enroll(course.courseId)}>{busy === `course-${course.courseId}` ? 'Đang gửi...' : unavailable ? 'Đã đủ chỗ' : 'Đăng ký'}</button></div></article>;
        })}</div>
        {!loading && courses.length === 0 && <div className="booking-placeholder">Hiện chưa có lớp học đang mở.</div>}
      </section>
      <p className="booking-footnote">Đây là yêu cầu đăng ký trong môi trường đồ án; thanh toán chưa được tích hợp.</p>
    </div>
  );
}

function localDate() {
  const today = new Date();
  return `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
}

export default BookingSection;
