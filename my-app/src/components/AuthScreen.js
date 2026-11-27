import { useState } from 'react';

function AuthScreen({
  error,
  notice,
  resetUrl,
  isBusy,
  onLogin,
  onRegister,
  onForgotPassword,
  onResetPassword,
}) {
  const [mode, setMode] = useState(() => (
    new URLSearchParams(window.location.search).has('resetToken') ? 'reset' : 'login'
  ));

  function submit(event) {
    event.preventDefault();
    const formData = new FormData(event.currentTarget);
    const values = Object.fromEntries(formData.entries());

    if (mode === 'login') onLogin(values);
    if (mode === 'register') {
      if (values.password !== values.confirmPassword) {
        event.currentTarget.elements.confirmPassword.setCustomValidity('Mật khẩu nhập lại chưa khớp.');
        event.currentTarget.reportValidity();
        return;
      }
      delete values.confirmPassword;
      onRegister(values);
    }
    if (mode === 'forgot') {
      onForgotPassword(values.email);
    }
    if (mode === 'reset') {
      if (values.newPassword !== values.confirmPassword) {
        event.currentTarget.elements.confirmPassword.setCustomValidity('Mật khẩu nhập lại chưa khớp.');
        event.currentTarget.reportValidity();
        return;
      }
      delete values.confirmPassword;
      onResetPassword(values).then(() => setMode('login')).catch(() => {});
    }
  }

  const title = {
    login: 'Chào mừng bạn trở lại',
    register: 'Tạo tài khoản khách hàng',
    forgot: 'Đặt lại mật khẩu',
    reset: 'Tạo mật khẩu mới',
  }[mode];

  return (
    <main className="auth-page">
      <header className="public-header">
        <a className="brand" href="/" aria-label="AquaCare trang chủ">
          <span className="brand-mark" aria-hidden="true">A</span>
          <span>Aqua<span>Care</span></span>
        </a>
        <span className="public-header-note">Dịch vụ hồ bơi dành cho bạn</span>
      </header>

      <section className="auth-layout">
        <div className="auth-story">
          <div className="story-pill"><span /> HỒ BƠI · LỚP HỌC · DỊCH VỤ</div>
          <h1>Mọi trải nghiệm bơi lội, gọn trong một tài khoản.</h1>
          <p>
            Đặt vé, đăng ký lớp học và theo dõi các dịch vụ hồ bơi của bạn ở
            cùng một nơi.
          </p>
          <div className="water-illustration" aria-hidden="true">
            <div className="sun-glow" />
            <div className="pool-lane lane-one" />
            <div className="pool-lane lane-two" />
            <div className="pool-lane lane-three" />
            <div className="water-wave wave-one" />
            <div className="water-wave wave-two" />
            <div className="float-ring"><span /></div>
          </div>
          <div className="story-footnote">
            <span className="footnote-icon">✓</span>
            Thông tin và lịch sử dịch vụ được quản lý tập trung
          </div>
        </div>

        <div className="auth-card">
          <div className="auth-card-heading">
            <span className="eyebrow">KHU VỰC KHÁCH HÀNG</span>
            <h2>{title}</h2>
            <p>
              {mode === 'login' && 'Đăng nhập để xem thông tin và dịch vụ của bạn.'}
              {mode === 'register' && 'Điền thông tin bên dưới để bắt đầu sử dụng dịch vụ.'}
              {mode === 'forgot' && 'Nhập email đã đăng ký để nhận hướng dẫn đặt lại.'}
              {mode === 'reset' && 'Tạo mật khẩu mới cho tài khoản của bạn.'}
            </p>
          </div>

          {error && <div className="alert alert-error" role="alert">{error}</div>}
          {notice && (
            <div className="alert alert-success" role="status">
              {notice}
              {mode === 'forgot' && resetUrl && (
                <div className="reset-link-row"><a href={resetUrl}>Mở trang đặt mật khẩu mới</a><small>Liên kết thử nghiệm dành cho môi trường local.</small></div>
              )}
            </div>
          )}

          <form className="auth-form" onSubmit={submit}>
            {mode === 'register' && (
              <>
                <label>
                  Họ và tên
                  <input name="fullName" autoComplete="name" placeholder="Nguyễn Văn An" required maxLength="120" />
                </label>
                <label>
                  Số điện thoại
                  <input name="phone" type="tel" autoComplete="tel" placeholder="090 123 4567" required maxLength="20" />
                </label>
              </>
            )}

            {mode !== 'reset' && (
              <label>
                Email
                <input name="email" type="email" autoComplete="email" placeholder="ban@email.com" required maxLength="150" />
              </label>
            )}

            {mode === 'reset' && (
              <input type="hidden" name="token" value={new URLSearchParams(window.location.search).get('resetToken') || ''} readOnly />
            )}

            {mode === 'reset' && (
              <>
                <label>
                  Mật khẩu mới
                  <input name="newPassword" type="password" autoComplete="new-password" placeholder="Tối thiểu 8 ký tự" minLength="8" required />
                </label>
                <label>
                  Nhập lại mật khẩu mới
                  <input name="confirmPassword" type="password" autoComplete="new-password" placeholder="Nhập lại mật khẩu" minLength="8" required onChange={(event) => event.currentTarget.setCustomValidity('')} />
                </label>
              </>
            )}

            {mode !== 'forgot' && mode !== 'reset' && (
              <label>
                Mật khẩu
                <input
                  name="password"
                  type="password"
                  autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                  placeholder="Tối thiểu 8 ký tự"
                  minLength="8"
                  required
                />
              </label>
            )}

            {mode === 'register' && (
              <label>
                Nhập lại mật khẩu
                <input name="confirmPassword" type="password" autoComplete="new-password" placeholder="Nhập lại mật khẩu" minLength="8" required onChange={(event) => event.currentTarget.setCustomValidity('')} />
              </label>
            )}

            {mode === 'login' && (
              <button className="text-button forgot-link" type="button" onClick={() => setMode('forgot')}>
                Quên mật khẩu?
              </button>
            )}

            <button className="primary-button auth-submit" type="submit" disabled={isBusy}>
              {isBusy ? 'Đang xử lý...' : mode === 'login' ? 'Đăng nhập' : mode === 'register' ? 'Tạo tài khoản' : mode === 'reset' ? 'Đặt mật khẩu mới' : 'Gửi hướng dẫn'}
              {!isBusy && <span aria-hidden="true">→</span>}
            </button>
          </form>

          <div className="auth-switch">
            {mode === 'login' && <span>Chưa có tài khoản?</span>}
            {mode === 'register' && <span>Đã có tài khoản?</span>}
            {(mode === 'forgot' || mode === 'reset') && <span>Nhớ ra mật khẩu rồi?</span>}
            <button
              className="text-button"
              type="button"
              onClick={() => setMode(mode === 'login' ? 'register' : 'login')}
            >
              {mode === 'login' ? 'Đăng ký' : 'Đăng nhập'}
            </button>
          </div>

          <div className="auth-card-bottom">
            Bằng việc tiếp tục, bạn đồng ý với điều khoản sử dụng dịch vụ.
          </div>
        </div>
      </section>

      <footer className="page-footer">
        <span>© AquaCare · Khu vực khách hàng</span>
        <span>Hỗ trợ khách hàng · Chính sách bảo mật</span>
      </footer>
    </main>
  );
}

export default AuthScreen;
