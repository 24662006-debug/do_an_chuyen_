package hce.edu.vn.backend.repository;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@ExtendWith(MockitoExtension.class)
class PoolBookingRepositoryTest {
	@Mock
	private JdbcTemplate jdbc;

	private PoolBookingRepository repository;

	@BeforeEach
	void setUp() {
		repository = new PoolBookingRepository(jdbc);
	}

	@Test
	void bookingLockQueriesQualifyJoinedBookingColumns() {
		when(jdbc.query(anyString(),
				ArgumentMatchers.<RowMapper<PoolBookingRepository.BookingRecord>>any(), any(Object[].class)))
				.thenReturn(List.of());

		repository.findBookingForUpdate(4);
		repository.findBookingForCustomerForUpdate(4, 8);

		ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
		verify(jdbc, times(2)).query(sql.capture(),
				ArgumentMatchers.<RowMapper<PoolBookingRepository.BookingRecord>>any(), any(Object[].class));

		assertTrue(sql.getAllValues().get(0).contains("WHERE b.booking_id=? FOR UPDATE"));
		assertTrue(sql.getAllValues().get(1).contains("WHERE b.booking_id=? AND b.customer_id=? FOR UPDATE"));
	}
}
