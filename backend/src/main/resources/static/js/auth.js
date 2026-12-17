'use strict';

(function () {
  const alertBox = document.getElementById('auth-alert');
  const loginForm = document.getElementById('login-form');
  const registerForm = document.getElementById('register-form');

  /* Read Spring Security XSRF-TOKEN cookie for same-origin Fetch POST requests */
  function getCsrfToken() {
    const cookies = document.cookie ? document.cookie.split(';') : [];
    for (let i = 0; i < cookies.length; i += 1) {
      const part = cookies[i].trim();
      if (part.startsWith('XSRF-TOKEN=')) {
        return decodeURIComponent(part.substring('XSRF-TOKEN='.length));
      }
    }
    return '';
  }

  async function ensureCsrfCookie() {
    if (getCsrfToken()) {
      return getCsrfToken();
    }
    try {
      await fetch('/api/health', { credentials: 'same-origin' });
    } catch (_) {
      // Ignore network error here; form submission will surface it clearly.
    }
    return getCsrfToken();
  }

  function showAlert(type, message) {
    if (!alertBox) {
      return;
    }
    alertBox.textContent = message;
    alertBox.className = 'form-alert form-alert-' + type;
    alertBox.hidden = false;
  }

  function clearAlert() {
    if (!alertBox) {
      return;
    }
    alertBox.textContent = '';
    alertBox.hidden = true;
  }

  function clearFieldErrors(form) {
    form.querySelectorAll('.field-error').forEach(function (el) {
      el.textContent = '';
    });
    form.querySelectorAll('.form-input').forEach(function (input) {
      input.classList.remove('is-invalid');
      input.removeAttribute('aria-invalid');
      input.removeAttribute('aria-describedby');
    });
  }

  function setFieldError(form, fieldName, message) {
    const errorEl = form.querySelector('[data-error-for="' + fieldName + '"]');
    const inputEl = form.querySelector('[name="' + fieldName + '"]');
    if (errorEl) {
      if (!errorEl.id) {
        errorEl.id = (form.id || 'auth') + '-err-' + fieldName;
      }
      errorEl.textContent = message;
    }
    if (inputEl) {
      inputEl.classList.add('is-invalid');
      inputEl.setAttribute('aria-invalid', 'true');
      if (errorEl && errorEl.id) {
        inputEl.setAttribute('aria-describedby', errorEl.id);
      }
    }
  }

  function setLoadingState(button, isLoading, loadingText, defaultText) {
    if (!button) {
      return;
    }
    button.disabled = isLoading;
    button.textContent = isLoading ? loadingText : defaultText;
  }

  /* Password Visibility Toggles */
  document.querySelectorAll('[data-toggle-password]').forEach(function (toggleBtn) {
    toggleBtn.addEventListener('click', function () {
      const targetId = toggleBtn.getAttribute('data-toggle-password');
      const input = targetId ? document.getElementById(targetId) : null;
      if (!input) {
        return;
      }
      const reveal = input.type === 'password';
      input.type = reveal ? 'text' : 'password';
      toggleBtn.textContent = reveal ? 'Hide' : 'Show';
      toggleBtn.setAttribute('aria-pressed', String(reveal));
      toggleBtn.setAttribute('aria-label', reveal ? 'Hide password' : 'Show password');
    });
  });

  /* Show friendly info notice if user just registered and arrived at login.html */
  if (loginForm) {
    const params = new URLSearchParams(window.location.search);
    if (params.get('registered') === '1') {
      showAlert('success', 'Registration successful! Please log in with your new account.');
    }
  }

  /* Login Form Handling */
  if (loginForm) {
    const submitBtn = document.getElementById('login-submit');

    loginForm.addEventListener('submit', async function (event) {
      event.preventDefault();
      clearAlert();
      clearFieldErrors(loginForm);

      const email = loginForm.email.value.trim();
      const password = loginForm.password.value;
      let hasClientError = false;

      if (!email) {
        setFieldError(loginForm, 'email', 'Email address is required.');
        hasClientError = true;
      } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError(loginForm, 'email', 'Please enter a valid email address.');
        hasClientError = true;
      }

      if (!password) {
        setFieldError(loginForm, 'password', 'Password is required.');
        hasClientError = true;
      }

      if (hasClientError) {
        showAlert('error', 'Please fix the highlighted fields before continuing.');
        return;
      }

      setLoadingState(submitBtn, true, 'Logging in...', 'Log In');

      try {
        const csrfToken = await ensureCsrfCookie();
        const headers = { 'Content-Type': 'application/json' };
        if (csrfToken) {
          headers['X-XSRF-TOKEN'] = csrfToken;
        }

        const response = await fetch('/api/auth/login', {
          method: 'POST',
          credentials: 'same-origin',
          headers: headers,
          body: JSON.stringify({ email: email, password: password }),
        });

        const data = await response.json().catch(function () {
          return {};
        });

        if (response.ok) {
          const isAdmin = Boolean(data.user && data.user.role === 'ADMIN');
          const redirectTarget = isAdmin ? 'admin-dashboard.html' : 'index.html';
          const fallbackMsg = isAdmin
            ? 'Login successful. Redirecting to admin dashboard...'
            : 'Login successful. Redirecting to homepage...';
          showAlert('success', data.message || fallbackMsg);
          window.setTimeout(function () {
            window.location.replace(redirectTarget);
          }, 250);
          return;
        }

        if (data.errors) {
          Object.keys(data.errors).forEach(function (field) {
            setFieldError(loginForm, field, data.errors[field]);
          });
        }
        showAlert('error', data.message || 'Invalid email or password.');
      } catch (_) {
        showAlert('error', 'Unable to reach the server. Please verify the application is running.');
      } finally {
        setLoadingState(submitBtn, false, 'Logging in...', 'Log In');
      }
    });
  }

  /* Registration Form Handling */
  if (registerForm) {
    const submitBtn = document.getElementById('register-submit');

    registerForm.addEventListener('submit', async function (event) {
      event.preventDefault();
      clearAlert();
      clearFieldErrors(registerForm);

      const fullName = registerForm.fullName.value.trim();
      const email = registerForm.email.value.trim();
      const password = registerForm.password.value;
      const confirmPassword = registerForm.confirmPassword.value;
      let hasClientError = false;

      if (!fullName) {
        setFieldError(registerForm, 'fullName', 'Full name is required.');
        hasClientError = true;
      } else if (fullName.length < 2 || fullName.length > 100) {
        setFieldError(registerForm, 'fullName', 'Full name must be between 2 and 100 characters.');
        hasClientError = true;
      }

      if (!email) {
        setFieldError(registerForm, 'email', 'Email address is required.');
        hasClientError = true;
      } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
        setFieldError(registerForm, 'email', 'Please enter a valid email address.');
        hasClientError = true;
      }

      if (!password) {
        setFieldError(registerForm, 'password', 'Password is required.');
        hasClientError = true;
      } else if (password.length < 8 || password.length > 72) {
        setFieldError(registerForm, 'password', 'Password must be between 8 and 72 characters.');
        hasClientError = true;
      }

      if (!confirmPassword) {
        setFieldError(registerForm, 'confirmPassword', 'Please confirm your password.');
        hasClientError = true;
      } else if (password && password !== confirmPassword) {
        setFieldError(registerForm, 'confirmPassword', 'Password and confirm password do not match.');
        hasClientError = true;
      }

      if (hasClientError) {
        showAlert('error', 'Please correct the highlighted fields.');
        return;
      }

      setLoadingState(submitBtn, true, 'Creating account...', 'Create Account');

      try {
        const csrfToken = await ensureCsrfCookie();
        const headers = { 'Content-Type': 'application/json' };
        if (csrfToken) {
          headers['X-XSRF-TOKEN'] = csrfToken;
        }

        const response = await fetch('/api/auth/register', {
          method: 'POST',
          credentials: 'same-origin',
          headers: headers,
          body: JSON.stringify({
            fullName: fullName,
            email: email,
            password: password,
            confirmPassword: confirmPassword,
          }),
        });

        const data = await response.json().catch(function () {
          return {};
        });

        if (response.status === 201 || response.ok) {
          showAlert('success', data.message || 'Registration successful! Redirecting to login...');
          registerForm.reset();
          window.setTimeout(function () {
            window.location.href = 'login.html?registered=1';
          }, 900);
          return;
        }

        if (data.errors) {
          Object.keys(data.errors).forEach(function (field) {
            setFieldError(registerForm, field, data.errors[field]);
          });
        }
        showAlert('error', data.message || 'Registration failed. Please check your details.');
      } catch (_) {
        showAlert('error', 'Unable to reach the server. Please verify the application is running.');
      } finally {
        setLoadingState(submitBtn, false, 'Creating account...', 'Create Account');
      }
    });
  }
})();
