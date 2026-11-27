const API_BASE_URL = (
  process.env.REACT_APP_API_BASE_URL || 'http://localhost:8080/api'
).replace(/\/$/, '');

async function request(path, options = {}) {
  const token = window.sessionStorage.getItem('customerToken');
  const headers = { Accept: 'application/json', ...options.headers };

  if (options.body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers,
    });
  } catch (error) {
    throw new Error(
      'Chưa kết nối được máy chủ. Hãy kiểm tra Spring Boot và địa chỉ API.'
    );
  }

  if (response.status === 204) return null;

  const contentType = response.headers.get('content-type') || '';
  const result = contentType.includes('application/json')
    ? await response.json()
    : null;

  if (!response.ok) {
    throw new Error(
      result?.message || result?.error || 'Yêu cầu chưa thực hiện được.'
    );
  }

  return result;
}

export function login(form) {
  return request('/auth/login', {
    method: 'POST',
    body: JSON.stringify(form),
  });
}

export function register(form) {
  return request('/auth/register', {
    method: 'POST',
    body: JSON.stringify(form),
  });
}

export function forgotPassword(email) {
  return request('/auth/forgot-password', {
    method: 'POST',
    body: JSON.stringify({ email }),
  });
}

export function resetPassword(form) {
  return request('/auth/reset-password', {
    method: 'POST',
    body: JSON.stringify(form),
  });
}

export function logout() {
  return request('/auth/logout', { method: 'POST' });
}

export function fetchCustomer() {
  return request('/customer/me');
}

export function updateCustomer(form) {
  return request('/customer/me', {
    method: 'PUT',
    body: JSON.stringify(form),
  });
}

export function changePassword(form) {
  return request('/customer/me/password', {
    method: 'PUT',
    body: JSON.stringify(form),
  });
}

export function fetchCustomerHistory() {
  return request('/customer/me/history');
}

export function fetchPublicTickets() {
  return request('/public/tickets');
}

export function fetchPublicCourses() {
  return request('/public/courses');
}

export function createBooking(form) {
  return request('/customer/me/bookings', {
    method: 'POST',
    body: JSON.stringify(form),
  });
}

export function cancelBooking(id) {
  return request(`/customer/me/bookings/${id}/cancel`, { method: 'POST' });
}

export function fetchDailyCapacity(date) {
  return request(`/public/daily-capacity?date=${encodeURIComponent(date)}`);
}

export function createEnrollment(form) {
  return request('/customer/me/enrollments', {
    method: 'POST',
    body: JSON.stringify(form),
  });
}
