package hce.edu.vn.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hce.edu.vn.backend.dto.BookingRequest;
import hce.edu.vn.backend.dto.DailyCapacityRequest;
import hce.edu.vn.backend.exception.ApiException;
import hce.edu.vn.backend.repository.PoolBookingRepository;
import hce.edu.vn.backend.security.CustomerPrincipal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class PoolBookingServiceTest {
	@Mock
	private PoolBookingRepository repository;

	private PoolBookingService service;

	@BeforeEach
	void setUp() {
		service = new PoolBookingService(repository, 100);
	}

	@Test
	void bookingIsRejectedWhenTheDailyCapacityWouldBeExceeded() {
		LocalDate visitDate = LocalDate.now().plusDays(1);
		when(repository.activeTicket(3)).thenReturn(
				new PoolBookingRepository.TicketDetails("Vé người lớn", new BigDecimal("60000")));
		when(repository.lockDailyCapacity(visitDate)).thenReturn(100);
		when(repository.countBookedTickets(visitDate)).thenReturn(99);

		ApiException exception = assertThrows(ApiException.class,
				() -> service.createBooking(new CustomerPrincipal(1, 7, "customer@example.com"),
						new BookingRequest(3L, visitDate, 2)));

		assertEquals(HttpStatus.CONFLICT, exception.getStatus());
		verify(repository).ensureDailyCapacity(visitDate, 100);
		verify(repository, never()).insertBooking(org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyLong(),
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyString());
	}

	@Test
	void customerCannotCancelOnOrAfterTheVisitDay() {
		LocalDate visitDate = LocalDate.now();
		when(repository.findBookingForCustomerForUpdate(12, 7)).thenReturn(Optional.of(
				new PoolBookingRepository.BookingRecord(12, visitDate, "CONFIRMED", "UNPAID")));

		ApiException exception = assertThrows(ApiException.class, () -> service.cancelBooking(12, 7));

		assertEquals(HttpStatus.CONFLICT, exception.getStatus());
		verify(repository, never()).cancelBooking(12);
	}

	@Test
	void paidFutureBookingCancellationRecordsSimulatedRefund() {
		when(repository.findBookingForCustomerForUpdate(14, 7)).thenReturn(Optional.of(
				new PoolBookingRepository.BookingRecord(14, LocalDate.now().plusDays(1), "CONFIRMED", "PAID")));
		when(repository.cancelBooking(14)).thenReturn(1);

		service.cancelBooking(14, 7);

		verify(repository).markPaymentRefunded(14);
	}

	@Test
	void checkInRequiresRecordedPayment() {
		when(repository.findBookingForUpdate(9)).thenReturn(Optional.of(
				new PoolBookingRepository.BookingRecord(9, LocalDate.now(), "CONFIRMED", "UNPAID")));

		ApiException exception = assertThrows(ApiException.class, () -> service.checkInBooking(9));

		assertEquals(HttpStatus.CONFLICT, exception.getStatus());
		verify(repository, never()).checkInBooking(9);
	}

	@Test
	void courseFeeCanOnlyBeRecordedAfterEnrollmentConfirmation() {
		when(repository.findEnrollmentStatusForUpdate(4)).thenReturn(Optional.of("PENDING"));

		ApiException exception = assertThrows(ApiException.class, () -> service.recordEnrollmentPayment(4));

		assertEquals(HttpStatus.CONFLICT, exception.getStatus());
		verify(repository, never()).markEnrollmentPaymentPaid(4);
	}

	@Test
	void dailyCapacityCannotBeReducedBelowExistingReservations() {
		LocalDate date = LocalDate.now().plusDays(2);
		when(repository.countBookedTickets(date)).thenReturn(8);

		ApiException exception = assertThrows(ApiException.class,
				() -> service.updateDailyCapacity(new DailyCapacityRequest(date, 7)));

		assertEquals(HttpStatus.CONFLICT, exception.getStatus());
		verify(repository, never()).updateDailyCapacity(date, 7);
	}
}
