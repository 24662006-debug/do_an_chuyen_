package hce.edu.vn.backend.repository;

import hce.edu.vn.backend.dto.AdminCourseResponse;
import hce.edu.vn.backend.dto.AdminTicketTypeResponse;
import hce.edu.vn.backend.dto.CourseResponse;
import hce.edu.vn.backend.dto.DailyCapacityResponse;
import hce.edu.vn.backend.dto.SwimCourseRequest;
import hce.edu.vn.backend.dto.TicketTypeRequest;
import hce.edu.vn.backend.dto.TicketTypeResponse;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class PoolBookingRepository {
	private final JdbcTemplate jdbc;

	public PoolBookingRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public List<TicketTypeResponse> findActiveTicketTypes() {
		return jdbc.query("SELECT ticket_type_id,name,description,unit_price FROM ticket_types "
				+ "WHERE is_active=TRUE ORDER BY ticket_type_id",
				(rs, row) -> new TicketTypeResponse(rs.getLong("ticket_type_id"), rs.getString("name"),
						rs.getString("description"), rs.getBigDecimal("unit_price")));
	}

	public List<AdminTicketTypeResponse> findAllTicketTypes() {
		return jdbc.query("SELECT ticket_type_id,name,description,unit_price,is_active FROM ticket_types "
				+ "ORDER BY ticket_type_id",
				(rs, row) -> new AdminTicketTypeResponse(rs.getLong("ticket_type_id"), rs.getString("name"),
						rs.getString("description"), rs.getBigDecimal("unit_price"), rs.getBoolean("is_active")));
	}

	public long insertTicketType(TicketTypeRequest request) {
		KeyHolder keys = new GeneratedKeyHolder();
		jdbc.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(
					"INSERT INTO ticket_types(name,description,unit_price,is_active) VALUES(?,?,?,?)",
					Statement.RETURN_GENERATED_KEYS);
			statement.setString(1, request.name().trim());
			statement.setString(2, request.description().trim());
			statement.setBigDecimal(3, request.unitPrice());
			statement.setBoolean(4, request.active());
			return statement;
		}, keys);
		return keys.getKey().longValue();
	}

	public int updateTicketType(long id, TicketTypeRequest request) {
		return jdbc.update("UPDATE ticket_types SET name=?,description=?,unit_price=?,is_active=? WHERE ticket_type_id=?",
				request.name().trim(), request.description().trim(), request.unitPrice(), request.active(), id);
	}

	public boolean ticketTypeExists(long id) {
		Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM ticket_types WHERE ticket_type_id=?",
				Integer.class, id);
		return count != null && count > 0;
	}

	public List<CourseResponse> findActiveCourses() {
		return jdbc.query(courseQuery("WHERE c.is_active=TRUE ORDER BY c.course_id"),
				(rs, row) -> course(rs.getLong("course_id"), rs.getString("title"), rs.getString("description"),
						rs.getString("schedule"), rs.getInt("capacity"), rs.getInt("confirmed_count"),
						rs.getInt("pending_count"), rs.getBigDecimal("price")));
	}

	public List<AdminCourseResponse> findAllCourses() {
		return jdbc.query(courseQuery("ORDER BY c.course_id"),
				(rs, row) -> new AdminCourseResponse(rs.getLong("course_id"), rs.getString("title"),
						rs.getString("description"), rs.getString("schedule"), rs.getInt("capacity"),
						rs.getInt("confirmed_count"), rs.getInt("pending_count"), rs.getBigDecimal("price"),
						rs.getBoolean("is_active")));
	}

	public long insertCourse(SwimCourseRequest request) {
		KeyHolder keys = new GeneratedKeyHolder();
		jdbc.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(
					"INSERT INTO swim_courses(title,description,schedule,capacity,price,is_active) VALUES(?,?,?,?,?,?)",
					Statement.RETURN_GENERATED_KEYS);
			statement.setString(1, request.title().trim());
			statement.setString(2, request.description().trim());
			statement.setString(3, request.schedule().trim());
			statement.setInt(4, request.capacity());
			statement.setBigDecimal(5, request.price());
			statement.setBoolean(6, request.active());
			return statement;
		}, keys);
		return keys.getKey().longValue();
	}

	public CourseCapacity lockCourse(long courseId) {
		return jdbc.query("SELECT capacity,is_active,price FROM swim_courses WHERE course_id=? FOR UPDATE",
				(rs, row) -> new CourseCapacity(rs.getInt("capacity"), rs.getBoolean("is_active"),
						rs.getBigDecimal("price")), courseId)
				.stream().findFirst().orElse(null);
	}

	public int updateCourse(long courseId, SwimCourseRequest request) {
		return jdbc.update("UPDATE swim_courses SET title=?,description=?,schedule=?,capacity=?,price=?,is_active=? "
						+ "WHERE course_id=?",
				request.title().trim(), request.description().trim(), request.schedule().trim(),
				request.capacity(), request.price(), request.active(), courseId);
	}

	public List<Map<String, Object>> findCustomerBookings(long customerId) {
		return jdbc.queryForList("SELECT b.booking_id AS id,b.booking_code AS code,ts.ticket_name AS poolName,"
				+ "CONCAT(ts.ticket_name,' · ',b.quantity,' vé') AS description,b.visit_date AS date,b.status,"
				+ "b.total_amount AS totalAmount,p.payment_status AS paymentStatus,"
				+ "ci.checked_in_at AS checkedInAt,b.created_at AS createdAt FROM pool_bookings b "
				+ "JOIN pool_booking_ticket_snapshots ts ON ts.booking_id=b.booking_id "
				+ "LEFT JOIN pool_booking_payments p ON p.booking_id=b.booking_id "
				+ "LEFT JOIN pool_booking_checkins ci ON ci.booking_id=b.booking_id "
				+ "WHERE b.customer_id=? ORDER BY b.created_at DESC", customerId);
	}

	public List<Map<String, Object>> findCustomerEnrollments(long customerId) {
		return jdbc.queryForList("SELECT e.enrollment_id AS id,e.enrollment_code AS code,p.course_title AS courseName,"
				+ "e.created_at AS date,e.status,p.amount AS amount,cp.payment_status AS paymentStatus,"
				+ "e.created_at AS createdAt "
				+ "FROM course_enrollments e "
				+ "JOIN course_enrollment_prices p ON p.enrollment_id=e.enrollment_id "
				+ "JOIN course_enrollment_payments cp ON cp.enrollment_id=e.enrollment_id "
				+ "WHERE e.customer_id=? ORDER BY e.created_at DESC", customerId);
	}

	public TicketDetails activeTicket(long ticketTypeId) {
		return jdbc.query("SELECT name,unit_price FROM ticket_types WHERE ticket_type_id=? AND is_active=TRUE FOR UPDATE",
				(rs, row) -> new TicketDetails(rs.getString("name"), rs.getBigDecimal("unit_price")), ticketTypeId)
				.stream().findFirst().orElse(null);
	}

	public DailyCapacityResponse dailyCapacity(LocalDate date, int defaultCapacity) {
		return jdbc.queryForObject("SELECT COALESCE(c.capacity,?) AS capacity,COALESCE(c.is_custom,FALSE) AS is_custom,"
						+ "COALESCE((SELECT SUM(b.quantity) FROM pool_bookings b WHERE b.visit_date=? "
						+ "AND b.status IN ('PENDING','CONFIRMED','CHECKED_IN')),0) AS booked "
						+ "FROM (SELECT 1) seed LEFT JOIN pool_daily_capacities c ON c.visit_date=?",
				(rs, row) -> {
					int capacity = rs.getInt("capacity");
					int booked = rs.getInt("booked");
					return new DailyCapacityResponse(date, capacity, booked,
							Math.max(0, capacity - booked), rs.getBoolean("is_custom"));
				}, defaultCapacity, Date.valueOf(date), Date.valueOf(date));
	}

	public void ensureDailyCapacity(LocalDate date, int defaultCapacity) {
		jdbc.update("INSERT IGNORE INTO pool_daily_capacities(visit_date,capacity,is_custom) VALUES(?,?,FALSE)",
				Date.valueOf(date), defaultCapacity);
	}

	public int lockDailyCapacity(LocalDate date) {
		return jdbc.queryForObject("SELECT capacity FROM pool_daily_capacities WHERE visit_date=? FOR UPDATE",
				Integer.class, Date.valueOf(date));
	}

	public int countBookedTickets(LocalDate date) {
		Integer count = jdbc.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM pool_bookings "
				+ "WHERE visit_date=? AND status IN ('PENDING','CONFIRMED','CHECKED_IN')",
				Integer.class, Date.valueOf(date));
		return count == null ? 0 : count;
	}

	public void updateDailyCapacity(LocalDate date, int capacity) {
		jdbc.update("UPDATE pool_daily_capacities SET capacity=?,is_custom=TRUE WHERE visit_date=?",
				capacity, Date.valueOf(date));
	}

	public void insertBooking(String code, long customerId, long ticketTypeId, LocalDate date,
			int quantity, BigDecimal unitPrice, BigDecimal total, String ticketName) {
		jdbc.update("INSERT INTO pool_bookings(booking_code,customer_id,ticket_type_id,visit_date,quantity,unit_price,total_amount) "
				+ "VALUES(?,?,?,?,?,?,?)", code, customerId, ticketTypeId, Date.valueOf(date), quantity, unitPrice, total);
		Long bookingId = jdbc.queryForObject("SELECT booking_id FROM pool_bookings WHERE booking_code=?",
				Long.class, code);
		jdbc.update("INSERT INTO pool_booking_payments(booking_id,payment_status) VALUES(?,'UNPAID')", bookingId);
		jdbc.update("INSERT INTO pool_booking_ticket_snapshots(booking_id,ticket_name) VALUES(?,?)",
				bookingId, ticketName);
	}

	public void insertEnrollment(String code, long customerId, long courseId, BigDecimal amount) {
		jdbc.update("INSERT INTO course_enrollments(enrollment_code,customer_id,course_id) VALUES(?,?,?)",
				code, customerId, courseId);
		Long enrollmentId = jdbc.queryForObject("SELECT enrollment_id FROM course_enrollments WHERE enrollment_code=?",
				Long.class, code);
		String title = jdbc.queryForObject("SELECT title FROM swim_courses WHERE course_id=?", String.class, courseId);
		jdbc.update("INSERT INTO course_enrollment_prices(enrollment_id,course_title,amount) VALUES(?,?,?)",
				enrollmentId, title, amount);
		jdbc.update("INSERT INTO course_enrollment_payments(enrollment_id,payment_status) VALUES(?,'UNPAID')",
				enrollmentId);
	}

	public List<Map<String, Object>> findAdminBookings() {
		return jdbc.queryForList("SELECT b.booking_id AS id,b.booking_code AS code,c.full_name AS customerName,"
				+ "u.email AS email,c.phone AS phone,ts.ticket_name AS ticketName,b.visit_date AS date,b.quantity,"
				+ "b.total_amount AS totalAmount,b.status,p.payment_status AS paymentStatus,"
				+ "ci.checked_in_at AS checkedInAt,b.created_at AS createdAt FROM pool_bookings b "
				+ "JOIN customers c ON c.customer_id=b.customer_id JOIN users u ON u.user_id=c.user_id "
				+ "JOIN pool_booking_ticket_snapshots ts ON ts.booking_id=b.booking_id "
				+ "LEFT JOIN pool_booking_payments p ON p.booking_id=b.booking_id "
				+ "LEFT JOIN pool_booking_checkins ci ON ci.booking_id=b.booking_id "
				+ "ORDER BY b.created_at DESC");
	}

	public List<Map<String, Object>> findAdminEnrollments() {
		return jdbc.queryForList("SELECT e.enrollment_id AS id,e.enrollment_code AS code,c.full_name AS customerName,"
				+ "u.email AS email,c.phone AS phone,ep.course_title AS courseName,s.schedule,s.capacity,ep.amount AS amount,"
				+ "e.status,cp.payment_status AS paymentStatus,e.created_at AS createdAt "
				+ "FROM course_enrollments e JOIN customers c ON c.customer_id=e.customer_id "
				+ "JOIN users u ON u.user_id=c.user_id JOIN swim_courses s ON s.course_id=e.course_id "
				+ "JOIN course_enrollment_prices ep ON ep.enrollment_id=e.enrollment_id "
				+ "JOIN course_enrollment_payments cp ON cp.enrollment_id=e.enrollment_id "
				+ "ORDER BY e.created_at DESC");
	}

	public Map<String, Object> adminSummary() {
		return jdbc.queryForMap("SELECT (SELECT COUNT(*) FROM pool_bookings) AS bookingCount,"
				+ "(SELECT COUNT(*) FROM pool_bookings WHERE status='PENDING') AS pendingBookings,"
				+ "(SELECT COUNT(*) FROM pool_bookings WHERE status='CONFIRMED') AS confirmedBookings,"
				+ "(SELECT COUNT(*) FROM pool_bookings WHERE status='CHECKED_IN') AS checkedInBookings,"
				+ "((SELECT COALESCE(SUM(b.total_amount),0) FROM pool_bookings b "
				+ "JOIN pool_booking_payments p ON p.booking_id=b.booking_id "
				+ "WHERE p.payment_status='PAID') + (SELECT COALESCE(SUM(ep.amount),0) "
				+ "FROM course_enrollment_prices ep JOIN course_enrollment_payments cp "
				+ "ON cp.enrollment_id=ep.enrollment_id WHERE cp.payment_status='PAID')) AS paidRevenue,"
				+ "(SELECT COUNT(*) FROM course_enrollments) AS enrollmentCount,"
				+ "(SELECT COUNT(*) FROM course_enrollments WHERE status='PENDING') AS pendingEnrollments,"
				+ "(SELECT COUNT(*) FROM course_enrollments WHERE status='CONFIRMED') AS confirmedEnrollments");
	}

	public Map<String, Object> adminReport(LocalDate from, LocalDate to) {
		Map<String, Object> statuses = jdbc.queryForMap("SELECT "
				+ "COALESCE(SUM(status='PENDING'),0) AS pending,"
				+ "COALESCE(SUM(status='CONFIRMED'),0) AS confirmed,"
				+ "COALESCE(SUM(status='REJECTED'),0) AS rejected,"
				+ "COALESCE(SUM(status='CANCELLED'),0) AS cancelled,"
				+ "COALESCE(SUM(status='CHECKED_IN'),0) AS checkedIn,"
				+ "COUNT(*) AS total FROM pool_bookings WHERE visit_date BETWEEN ? AND ?",
				Date.valueOf(from), Date.valueOf(to));
		Map<String, Object> enrollmentStatuses = jdbc.queryForMap("SELECT "
				+ "COALESCE(SUM(status='PENDING'),0) AS pending,"
				+ "COALESCE(SUM(status='CONFIRMED'),0) AS confirmed,"
				+ "COALESCE(SUM(status='REJECTED'),0) AS rejected,"
				+ "COUNT(*) AS total FROM course_enrollments WHERE DATE(created_at) BETWEEN ? AND ?",
				Date.valueOf(from), Date.valueOf(to));
		BigDecimal revenue = jdbc.queryForObject("SELECT "
				+ "(SELECT COALESCE(SUM(b.total_amount),0) FROM pool_bookings b "
				+ "JOIN pool_booking_payments p ON p.booking_id=b.booking_id "
				+ "WHERE DATE(p.paid_at) BETWEEN ? AND ? AND p.payment_status='PAID') + "
				+ "(SELECT COALESCE(SUM(ep.amount),0) FROM course_enrollment_prices ep "
				+ "JOIN course_enrollment_payments cp ON cp.enrollment_id=ep.enrollment_id "
				+ "WHERE DATE(cp.paid_at) BETWEEN ? AND ? AND cp.payment_status='PAID')",
				BigDecimal.class, Date.valueOf(from), Date.valueOf(to), Date.valueOf(from), Date.valueOf(to));
		List<Map<String, Object>> revenueByDate = jdbc.queryForList("SELECT paid.paid_date AS date,SUM(paid.amount) AS revenue "
				+ "FROM (SELECT DATE(p.paid_at) AS paid_date,b.total_amount AS amount FROM pool_bookings b "
				+ "JOIN pool_booking_payments p ON p.booking_id=b.booking_id "
				+ "WHERE DATE(p.paid_at) BETWEEN ? AND ? AND p.payment_status='PAID' "
				+ "UNION ALL SELECT DATE(cp.paid_at) AS paid_date,ep.amount AS amount "
				+ "FROM course_enrollment_prices ep JOIN course_enrollment_payments cp "
				+ "ON cp.enrollment_id=ep.enrollment_id "
				+ "WHERE DATE(cp.paid_at) BETWEEN ? AND ? AND cp.payment_status='PAID') paid "
				+ "GROUP BY paid.paid_date ORDER BY paid.paid_date",
				Date.valueOf(from), Date.valueOf(to), Date.valueOf(from), Date.valueOf(to));
		List<Map<String, Object>> visitsByDate = jdbc.queryForList("SELECT visit_date AS date,"
				+ "SUM(quantity) AS visitors,COUNT(*) AS bookings FROM pool_bookings "
				+ "WHERE visit_date BETWEEN ? AND ? AND status='CHECKED_IN' GROUP BY visit_date ORDER BY visit_date",
				Date.valueOf(from), Date.valueOf(to));
		List<Map<String, Object>> courseOccupancy = jdbc.queryForList("SELECT c.course_id AS courseId,c.title,"
				+ "c.capacity,COALESCE(SUM(e.status IN ('PENDING','CONFIRMED')),0) AS occupied,"
				+ "COALESCE(SUM(e.status='CONFIRMED'),0) AS confirmed FROM swim_courses c "
				+ "LEFT JOIN course_enrollments e ON e.course_id=c.course_id "
				+ "WHERE c.is_active=TRUE GROUP BY c.course_id,c.title,c.capacity ORDER BY c.title");
		return Map.of("from", from, "to", to, "statuses", statuses, "enrollmentStatuses", enrollmentStatuses,
				"paidRevenue", revenue,
				"revenueByDate", revenueByDate, "visitsByDate", visitsByDate, "courseOccupancy", courseOccupancy);
	}

	public int updateBookingStatus(long bookingId, String status) {
		return jdbc.update("UPDATE pool_bookings SET status=?, confirmed_at=CASE WHEN ?='CONFIRMED' "
				+ "THEN CURRENT_TIMESTAMP ELSE NULL END WHERE booking_id=? AND status='PENDING'",
				status, status, bookingId);
	}

	public Optional<BookingRecord> findBookingForCustomerForUpdate(long bookingId, long customerId) {
		return findBookingForUpdate("WHERE b.booking_id=? AND b.customer_id=? FOR UPDATE", bookingId, customerId);
	}

	public Optional<BookingRecord> findBookingForUpdate(long bookingId) {
		return findBookingForUpdate("WHERE b.booking_id=? FOR UPDATE", bookingId);
	}

	private Optional<BookingRecord> findBookingForUpdate(String where, Object... args) {
		return jdbc.query("SELECT b.booking_id,b.visit_date,b.status,p.payment_status FROM pool_bookings b "
						+ "JOIN pool_booking_payments p ON p.booking_id=b.booking_id " + where,
				(rs, row) -> new BookingRecord(rs.getLong("booking_id"), rs.getDate("visit_date").toLocalDate(),
						rs.getString("status"), rs.getString("payment_status")), args).stream().findFirst();
	}

	public int cancelBooking(long bookingId) {
		return jdbc.update("UPDATE pool_bookings SET status='CANCELLED' WHERE booking_id=? "
				+ "AND status IN ('PENDING','CONFIRMED')", bookingId);
	}

	public void markPaymentRefunded(long bookingId) {
		jdbc.update("UPDATE pool_booking_payments SET payment_status='REFUNDED',refunded_at=CURRENT_TIMESTAMP "
				+ "WHERE booking_id=? AND payment_status='PAID'", bookingId);
	}

	public int markPaymentPaid(long bookingId) {
		return jdbc.update("UPDATE pool_booking_payments SET payment_status='PAID',paid_at=CURRENT_TIMESTAMP,"
				+ "refunded_at=NULL WHERE booking_id=? AND payment_status='UNPAID'", bookingId);
	}

	public Optional<String> findEnrollmentStatusForUpdate(long enrollmentId) {
		return jdbc.query("SELECT status FROM course_enrollments WHERE enrollment_id=? FOR UPDATE",
				(rs, row) -> rs.getString("status"), enrollmentId).stream().findFirst();
	}

	public int markEnrollmentPaymentPaid(long enrollmentId) {
		return jdbc.update("UPDATE course_enrollment_payments SET payment_status='PAID',paid_at=CURRENT_TIMESTAMP "
				+ "WHERE enrollment_id=? AND payment_status='UNPAID'", enrollmentId);
	}

	public int checkInBooking(long bookingId) {
		int updated = jdbc.update("UPDATE pool_bookings SET status='CHECKED_IN' WHERE booking_id=? AND status='CONFIRMED'",
				bookingId);
		if (updated > 0) {
			jdbc.update("INSERT INTO pool_booking_checkins(booking_id,checked_in_at) VALUES(?,CURRENT_TIMESTAMP)",
					bookingId);
		}
		return updated;
	}

	public int updateEnrollmentStatus(long enrollmentId, String status) {
		return jdbc.update("UPDATE course_enrollments SET status=?, confirmed_at=CASE WHEN ?='CONFIRMED' "
				+ "THEN CURRENT_TIMESTAMP ELSE NULL END WHERE enrollment_id=? AND status='PENDING'",
				status, status, enrollmentId);
	}

	public Long findEnrollmentCourseId(long enrollmentId) {
		return jdbc.query("SELECT course_id FROM course_enrollments WHERE enrollment_id=? AND status='PENDING' FOR UPDATE",
				(rs, row) -> rs.getLong(1), enrollmentId).stream().findFirst().orElse(null);
	}

	public boolean bookingExists(long bookingId) {
		return exists("SELECT COUNT(*) FROM pool_bookings WHERE booking_id=?", bookingId);
	}

	public boolean enrollmentExists(long enrollmentId) {
		return exists("SELECT COUNT(*) FROM course_enrollments WHERE enrollment_id=?", enrollmentId);
	}

	public int countSeatTakingEnrollments(long courseId) {
		Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM course_enrollments "
				+ "WHERE course_id=? AND status IN ('PENDING','CONFIRMED')", Integer.class, courseId);
		return count == null ? 0 : count;
	}

	public int countConfirmedEnrollments(long courseId) {
		Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM course_enrollments "
				+ "WHERE course_id=? AND status='CONFIRMED'", Integer.class, courseId);
		return count == null ? 0 : count;
	}

	public boolean enrollmentExistsForCustomer(long customerId, long courseId) {
		Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM course_enrollments WHERE customer_id=? AND course_id=?",
				Integer.class, customerId, courseId);
		return count != null && count > 0;
	}

	private boolean exists(String sql, long id) {
		Integer count = jdbc.queryForObject(sql, Integer.class, id);
		return count != null && count > 0;
	}

	private String courseQuery(String suffix) {
		return "SELECT c.course_id,c.title,c.description,c.schedule,c.capacity,c.price,c.is_active,"
				+ "(SELECT COUNT(*) FROM course_enrollments e WHERE e.course_id=c.course_id AND e.status='CONFIRMED') confirmed_count,"
				+ "(SELECT COUNT(*) FROM course_enrollments e WHERE e.course_id=c.course_id AND e.status='PENDING') pending_count "
				+ "FROM swim_courses c " + suffix;
	}

	private CourseResponse course(long id, String title, String description, String schedule, int capacity,
			int confirmed, int pending, BigDecimal price) {
		return new CourseResponse(id, title, description, schedule, capacity, confirmed, pending, price);
	}

	public record CourseCapacity(int capacity, boolean active, BigDecimal price) {
	}

	public record TicketDetails(String name, BigDecimal unitPrice) {
	}

	public record BookingRecord(long id, LocalDate visitDate, String status, String paymentStatus) {
	}
}
