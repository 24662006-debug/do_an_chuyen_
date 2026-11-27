const API_BASE_URL = (
  process.env.REACT_APP_API_BASE_URL || 'http://localhost:8080/api'
).replace(/\/$/, '');

async function request(path, options = {}) {
  const token = window.sessionStorage.getItem('adminToken');
  const headers = { Accept: 'application/json', ...options.headers };
  if (options.body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers });
  } catch {
    throw new Error('Chưa kết nối được máy chủ. Hãy kiểm tra Spring Boot và địa chỉ API.');
  }
  if (response.status === 204) return null;
  const contentType = response.headers.get('content-type') || '';
  const result = contentType.includes('application/json') ? await response.json() : null;
  if (!response.ok) {
    const error = new Error(result?.message || result?.error || 'Yêu cầu chưa thực hiện được.');
    error.status = response.status;
    throw error;
  }
  return result;
}

export function adminLogin(form) {
  return request('/admin/auth/login', { method: 'POST', body: JSON.stringify(form) });
}

export function adminLogout() {
  return request('/admin/auth/logout', { method: 'POST' });
}

export function fetchAdminSummary() { return request('/admin/summary'); }
export function fetchAdminBookings() { return request('/admin/bookings'); }
export function fetchAdminEnrollments() { return request('/admin/enrollments'); }
export function fetchAdminCourses() { return request('/admin/courses'); }
export function fetchAdminTickets() { return request('/admin/tickets'); }
export function fetchAdminDailyCapacity(date) {
  return request(`/admin/daily-capacity?date=${encodeURIComponent(date)}`);
}
export function saveAdminDailyCapacity(form) {
  return request('/admin/daily-capacity', { method: 'PUT', body: JSON.stringify(form) });
}
export function fetchAdminReport(from, to) {
  return request(`/admin/reports?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`);
}

export function createAdminTicket(form) {
  return request('/admin/tickets', { method: 'POST', body: JSON.stringify(form) });
}

export function updateAdminTicket(id, form) {
  return request(`/admin/tickets/${id}`, { method: 'PUT', body: JSON.stringify(form) });
}

export function createAdminCourse(form) {
  return request('/admin/courses', { method: 'POST', body: JSON.stringify(form) });
}

export function updateAdminCourse(id, form) {
  return request(`/admin/courses/${id}`, { method: 'PUT', body: JSON.stringify(form) });
}

export function updateBookingStatus(id, status) {
  return request(`/admin/bookings/${id}/status`, { method: 'PUT', body: JSON.stringify({ status }) });
}

export function recordBookingPayment(id) {
  return request(`/admin/bookings/${id}/payment`, { method: 'PUT' });
}

export function checkInBooking(id) {
  return request(`/admin/bookings/${id}/check-in`, { method: 'PUT' });
}

export function recordEnrollmentPayment(id) {
  return request(`/admin/enrollments/${id}/payment`, { method: 'PUT' });
}

export function updateEnrollmentStatus(id, status) {
  return request(`/admin/enrollments/${id}/status`, { method: 'PUT', body: JSON.stringify({ status }) });
}
