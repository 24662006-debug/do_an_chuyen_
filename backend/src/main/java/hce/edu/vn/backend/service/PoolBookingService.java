package hce.edu.vn.backend.service;

import hce.edu.vn.backend.dto.BookingRequest;
import hce.edu.vn.backend.dto.AdminCourseResponse;
import hce.edu.vn.backend.dto.AdminTicketTypeResponse;
import hce.edu.vn.backend.dto.CourseResponse;
import hce.edu.vn.backend.dto.DailyCapacityRequest;
import hce.edu.vn.backend.dto.DailyCapacityResponse;
import hce.edu.vn.backend.dto.EnrollmentRequest;
import hce.edu.vn.backend.dto.SwimCourseRequest;
import hce.edu.vn.backend.dto.TicketTypeRequest;
import hce.edu.vn.backend.dto.TicketTypeResponse;
import hce.edu.vn.backend.exception.ApiException;
import hce.edu.vn.backend.repository.PoolBookingRepository;
import hce.edu.vn.backend.security.CustomerPrincipal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PoolBookingService {
	private final PoolBookingRepository repository;
	private final int defaultDailyCapacity;

	public PoolBookingService(PoolBookingRepository repository,
			@Value("${app.booking.default-daily-capacity:100}") int defaultDailyCapacity) {
		this.repository = repository;
		this.defaultDailyCapacity = defaultDailyCapacity;
	}

	public List<TicketTypeResponse> ticketTypes() { return repository.findActiveTicketTypes(); }
	public List<CourseResponse> courses() { return repository.findActiveCourses(); }
	public List<AdminCourseResponse> allCourses() { return repository.findAllCourses(); }
	public List<AdminTicketTypeResponse> allTicketTypes() { return repository.findAllTicketTypes(); }
	public List<Map<String, Object>> bookings() { return repository.findAdminBookings(); }
	public List<Map<String, Object>> enrollments() { return repository.findAdminEnrollments(); }
	public Map<String, Object> summary() { return repository.adminSummary(); }
	public Map<String, Object> report(LocalDate from, LocalDate to) {
		if (from.isAfter(to)) throw new ApiException(HttpStatus.BAD_REQUEST, "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");
		return repository.adminReport(from, to);
	}
	public DailyCapacityResponse dailyCapacity(LocalDate date) {
		return repository.dailyCapacity(date, defaultDailyCapacity);
	}
	public List<Map<String, Object>> customerBookings(long customerId) { return repository.findCustomerBookings(customerId); }
	public List<Map<String, Object>> customerEnrollments(long customerId) { return repository.findCustomerEnrollments(customerId); }

	@Transactional
	public Map<String, Object> createBooking(CustomerPrincipal customer, BookingRequest request) {
		if (request.visitDate().isBefore(LocalDate.now())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Ngày sử dụng vé không thể ở quá khứ.");
		}
		PoolBookingRepository.TicketDetails ticket = repository.activeTicket(request.ticketTypeId());
		if (ticket == null) throw new ApiException(HttpStatus.NOT_FOUND, "Loại vé không còn khả dụng.");
		repository.ensureDailyCapacity(request.visitDate(), defaultDailyCapacity);
		int capacity = repository.lockDailyCapacity(request.visitDate());
		int booked = repository.countBookedTickets(request.visitDate());
		if (booked + request.quantity() > capacity) {
			throw new ApiException(HttpStatus.CONFLICT,
					"Ngày này chỉ còn " + Math.max(0, capacity - booked) + " vé.");
		}
		BigDecimal total = ticket.unitPrice().multiply(BigDecimal.valueOf(request.quantity()));
		String code = code("VE");
		repository.insertBooking(code, customer.customerId(), request.ticketTypeId(), request.visitDate(),
				request.quantity(), ticket.unitPrice(), total, ticket.name());
		return Map.of("code", code, "status", "PENDING", "paymentStatus", "UNPAID", "totalAmount", total,
				"message", "Đã gửi yêu cầu đặt vé. Vui lòng chờ admin xác nhận.");
	}

	@Transactional
	public DailyCapacityResponse updateDailyCapacity(DailyCapacityRequest request) {
		repository.ensureDailyCapacity(request.date(), defaultDailyCapacity);
		repository.lockDailyCapacity(request.date());
		int booked = repository.countBookedTickets(request.date());
		if (request.capacity() < booked) {
			throw new ApiException(HttpStatus.CONFLICT,
					"Sức chứa không thể thấp hơn số vé đang giữ chỗ (" + booked + ").");
		}
		repository.updateDailyCapacity(request.date(), request.capacity());
		return repository.dailyCapacity(request.date(), defaultDailyCapacity);
	}

	@Transactional
	public long createTicketType(TicketTypeRequest request) {
		return repository.insertTicketType(request);
	}

	@Transactional
	public void updateTicketType(long id, TicketTypeRequest request) {
		if (!repository.ticketTypeExists(id)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy loại vé.");
		}
		repository.updateTicketType(id, request);
	}

	@Transactional
	public long createCourse(SwimCourseRequest request) {
		return repository.insertCourse(request);
	}

	@Transactional
	public void updateCourse(long id, SwimCourseRequest request) {
		PoolBookingRepository.CourseCapacity current = repository.lockCourse(id);
		if (current == null) throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy lớp học.");
		int occupied = repository.countSeatTakingEnrollments(id);
		if (request.capacity() < occupied) {
			throw new ApiException(HttpStatus.CONFLICT,
					"Sức chứa lớp không thể thấp hơn số học viên đang chờ hoặc đã xác nhận (" + occupied + ").");
		}
		repository.updateCourse(id, request);
	}

	@Transactional
	public void cancelBooking(long bookingId, long customerId) {
		PoolBookingRepository.BookingRecord booking = repository.findBookingForCustomerForUpdate(bookingId, customerId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu đặt vé."));
		if (!booking.status().equals("PENDING") && !booking.status().equals("CONFIRMED")) {
			throw new ApiException(HttpStatus.CONFLICT, "Chỉ có thể hủy yêu cầu đang chờ hoặc đã xác nhận.");
		}
		if (!booking.visitDate().isAfter(LocalDate.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "Chỉ có thể hủy vé trước ngày sử dụng.");
		}
		if (repository.cancelBooking(bookingId) == 0) {
			throw new ApiException(HttpStatus.CONFLICT, "Yêu cầu này vừa được xử lý ở nơi khác.");
		}
		if (booking.paymentStatus().equals("PAID")) repository.markPaymentRefunded(bookingId);
	}

	@Transactional
	public void recordPayment(long bookingId) {
		PoolBookingRepository.BookingRecord booking = repository.findBookingForUpdate(bookingId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu đặt vé."));
		if (!booking.status().equals("CONFIRMED")) {
			throw new ApiException(HttpStatus.CONFLICT, "Chỉ ghi nhận thanh toán cho vé đã xác nhận.");
		}
		if (booking.visitDate().isBefore(LocalDate.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "Không thể ghi nhận thanh toán cho vé đã quá ngày sử dụng.");
		}
		if (repository.markPaymentPaid(bookingId) == 0) {
			throw new ApiException(HttpStatus.CONFLICT, "Thanh toán của vé này đã được ghi nhận.");
		}
	}

	@Transactional
	public void recordEnrollmentPayment(long enrollmentId) {
		String status = repository.findEnrollmentStatusForUpdate(enrollmentId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đăng ký lớp học."));
		if (!status.equals("CONFIRMED")) {
			throw new ApiException(HttpStatus.CONFLICT, "Chỉ ghi nhận học phí cho đăng ký lớp đã xác nhận.");
		}
		if (repository.markEnrollmentPaymentPaid(enrollmentId) == 0) {
			throw new ApiException(HttpStatus.CONFLICT, "Học phí của đăng ký này đã được ghi nhận.");
		}
	}

	@Transactional
	public void checkInBooking(long bookingId) {
		PoolBookingRepository.BookingRecord booking = repository.findBookingForUpdate(bookingId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu đặt vé."));
		if (!booking.status().equals("CONFIRMED")) {
			throw new ApiException(HttpStatus.CONFLICT, "Chỉ check-in vé đã được xác nhận.");
		}
		if (!booking.paymentStatus().equals("PAID")) {
			throw new ApiException(HttpStatus.CONFLICT, "Cần ghi nhận thanh toán trước khi check-in.");
		}
		if (!booking.visitDate().equals(LocalDate.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "Chỉ check-in vào đúng ngày sử dụng vé.");
		}
		if (repository.checkInBooking(bookingId) == 0) {
			throw new ApiException(HttpStatus.CONFLICT, "Vé này vừa được xử lý ở nơi khác.");
		}
	}

	@Transactional
	public Map<String, Object> enroll(CustomerPrincipal customer, EnrollmentRequest request) {
		PoolBookingRepository.CourseCapacity course = repository.lockCourse(request.courseId());
		if (course == null || !course.active()) throw new ApiException(HttpStatus.NOT_FOUND, "Khóa học không còn mở đăng ký.");
		if (repository.enrollmentExistsForCustomer(customer.customerId(), request.courseId())) {
			throw new ApiException(HttpStatus.CONFLICT, "Bạn đã gửi đăng ký khóa học này rồi.");
		}
		if (repository.countSeatTakingEnrollments(request.courseId()) >= course.capacity()) {
			throw new ApiException(HttpStatus.CONFLICT, "Khóa học đã đủ chỗ.");
		}
		String code = code("LH");
		repository.insertEnrollment(code, customer.customerId(), request.courseId(), course.price());
		return Map.of("code", code, "status", "PENDING", "message", "Đã gửi đăng ký. Vui lòng chờ admin xác nhận.");
	}

	@Transactional
	public void updateBookingStatus(long id, String requestedStatus) {
		String status = normalizeStatus(requestedStatus);
		PoolBookingRepository.BookingRecord booking = repository.findBookingForUpdate(id)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu đặt vé."));
		if (!booking.status().equals("PENDING")) {
			throw new ApiException(HttpStatus.CONFLICT, "Yêu cầu đặt vé đã được xử lý trước đó.");
		}
		if (status.equals("CONFIRMED") && booking.visitDate().isBefore(LocalDate.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "Không thể xác nhận vé đã quá ngày sử dụng.");
		}
		int changed = repository.updateBookingStatus(id, status);
		if (changed == 0) throw new ApiException(HttpStatus.CONFLICT, "Yêu cầu này vừa được xử lý ở nơi khác.");
	}

	@Transactional
	public void updateEnrollmentStatus(long id, String requestedStatus) {
		String status = normalizeStatus(requestedStatus);
		Long courseId = repository.findEnrollmentCourseId(id);
		if (courseId == null) throw notPendingOrMissing(repository.enrollmentExists(id), "đăng ký");
		if ("CONFIRMED".equals(status)) {
			PoolBookingRepository.CourseCapacity course = repository.lockCourse(courseId);
			if (course == null || repository.countConfirmedEnrollments(courseId) >= course.capacity()) {
				throw new ApiException(HttpStatus.CONFLICT, "Khóa học đã đủ số học viên xác nhận.");
			}
		}
		if (repository.updateEnrollmentStatus(id, status) == 0) {
			throw new ApiException(HttpStatus.CONFLICT, "Yêu cầu này vừa được xử lý ở nơi khác.");
		}
	}

	private String normalizeStatus(String value) {
		String status = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
		if (!status.equals("CONFIRMED") && !status.equals("REJECTED")) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Trạng thái chỉ được là CONFIRMED hoặc REJECTED.");
		}
		return status;
	}

	private ApiException notPendingOrMissing(boolean exists, String type) {
		return exists
				? new ApiException(HttpStatus.CONFLICT, "Yêu cầu " + type + " đã được xử lý trước đó.")
				: new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu " + type + ".");
	}

	private String code(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
	}
}
