import { useCallback, useEffect, useState } from 'react';
import './App.css';
import AuthScreen from './components/AuthScreen';
import CustomerDashboard from './components/CustomerDashboard';
import PublicLandingPage from './components/PublicLandingPage';
import AdminPortal from './components/AdminPortal';
import {
  changePassword,
  cancelBooking,
  fetchCustomer,
  fetchCustomerHistory,
  forgotPassword,
  login,
  logout,
  register,
  resetPassword,
  updateCustomer,
} from './services/customerApi';

const EMPTY_HISTORY = {
  bookings: [],
  enrollments: [],
  orders: [],
  transactions: [],
};

function App() {
  const path = window.location.pathname;
  const isAdminRoute = path.startsWith('/admin');
  const isAccountRoute = path.startsWith('/account') || new URLSearchParams(window.location.search).has('resetToken');
  const [customer, setCustomer] = useState(null);
  const [history, setHistory] = useState(EMPTY_HISTORY);
  const [isLoading, setIsLoading] = useState(
    Boolean(window.sessionStorage.getItem('customerToken'))
  );
  const [isBusy, setIsBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [resetUrl, setResetUrl] = useState('');

  const loadCustomerArea = useCallback(async () => {
    const [profile, activity] = await Promise.all([
      fetchCustomer(),
      fetchCustomerHistory(),
    ]);
    setCustomer(profile);
    setHistory({ ...EMPTY_HISTORY, ...activity });
  }, []);

  useEffect(() => {
    if (!isAccountRoute || !window.sessionStorage.getItem('customerToken')) {
      setIsLoading(false);
      return;
    }

    loadCustomerArea()
      .catch((requestError) => {
        window.sessionStorage.removeItem('customerToken');
        setError(requestError.message);
      })
      .finally(() => setIsLoading(false));
  }, [loadCustomerArea, isAccountRoute]);

  async function handleLogin(form) {
    setIsBusy(true);
    setError('');
    setNotice('');
    setResetUrl('');
    try {
      const result = await login(form);
      window.sessionStorage.setItem('customerToken', result.token);
      await loadCustomerArea();
    } catch (requestError) {
      window.sessionStorage.removeItem('customerToken');
      setCustomer(null);
      setError(requestError.message);
    } finally {
      setIsBusy(false);
    }
  }

  async function handleRegister(form) {
    setIsBusy(true);
    setError('');
    setNotice('');
    setResetUrl('');
    try {
      const result = await register(form);
      window.sessionStorage.setItem('customerToken', result.token);
      await loadCustomerArea();
    } catch (requestError) {
      window.sessionStorage.removeItem('customerToken');
      setCustomer(null);
      setError(requestError.message);
    } finally {
      setIsBusy(false);
    }
  }

  async function handleForgotPassword(email) {
    setIsBusy(true);
    setError('');
    setNotice('');
    setResetUrl('');
    try {
      const result = await forgotPassword(email);
      setResetUrl(result.resetUrl || '');
      setNotice(result.message || 'Nếu email tồn tại, hướng dẫn đặt lại mật khẩu sẽ được gửi đến bạn.');
      return result;
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setIsBusy(false);
    }
  }

  async function handleResetPassword(form) {
    setIsBusy(true);
    setError('');
    setNotice('');
    try {
      const result = await resetPassword(form);
      setNotice(result.message || 'Mật khẩu đã được đặt lại. Bạn có thể đăng nhập.');
      window.history.replaceState({}, document.title, window.location.pathname);
    } catch (requestError) {
      setError(requestError.message);
      throw requestError;
    } finally {
      setIsBusy(false);
    }
  }

  async function handleProfileSave(form) {
    setIsBusy(true);
    setError('');
    setNotice('');
    try {
      const updatedCustomer = await updateCustomer(form);
      setCustomer(updatedCustomer);
      setNotice('Thông tin cá nhân đã được cập nhật.');
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setIsBusy(false);
    }
  }

  async function handleBookingCancel(id) {
    setIsBusy(true);
    setError('');
    setNotice('');
    try {
      await cancelBooking(id);
      const activity = await fetchCustomerHistory();
      setHistory({ ...EMPTY_HISTORY, ...activity });
      setNotice('Yêu cầu đặt vé đã được hủy. Nếu đã thanh toán mô phỏng, hệ thống ghi nhận hoàn tiền.');
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setIsBusy(false);
    }
  }

  async function handlePasswordChange(form) {
    setIsBusy(true);
    setError('');
    setNotice('');
    try {
      const result = await changePassword(form);
      setNotice(result.message || 'Mật khẩu đã được đổi.');
      return result;
    } catch (requestError) {
      setError(requestError.message);
      throw requestError;
    } finally {
      setIsBusy(false);
    }
  }

  async function handleLogout() {
    try {
      await logout();
    } catch {
      // Xóa phiên tại trình duyệt ngay cả khi backend đang tạm thời không phản hồi.
    }
    window.sessionStorage.removeItem('customerToken');
    setCustomer(null);
    setHistory(EMPTY_HISTORY);
    setError('');
    setNotice('Bạn đã đăng xuất.');
  }

  if (isAdminRoute) return <AdminPortal />;
  if (!isAccountRoute) {
    return <PublicLandingPage isSignedIn={Boolean(window.sessionStorage.getItem('customerToken'))} />;
  }

  if (isLoading) {
    return (
      <main className="loading-screen">
        <span className="loader" aria-hidden="true" />
        <p>Đang tải khu vực khách hàng...</p>
      </main>
    );
  }

  if (!customer) {
    return (
      <AuthScreen
        error={error}
        notice={notice}
        resetUrl={resetUrl}
        isBusy={isBusy}
        onLogin={handleLogin}
        onRegister={handleRegister}
        onForgotPassword={handleForgotPassword}
        onResetPassword={handleResetPassword}
      />
    );
  }

  return (
    <CustomerDashboard
      customer={customer}
      history={history}
      error={error}
      notice={notice}
      isBusy={isBusy}
      onProfileSave={handleProfileSave}
      onPasswordChange={handlePasswordChange}
      onCancelBooking={handleBookingCancel}
      onLogout={handleLogout}
      onRefreshHistory={async () => {
        const activity = await fetchCustomerHistory();
        setHistory({ ...EMPTY_HISTORY, ...activity });
      }}
    />
  );
}

export default App;
