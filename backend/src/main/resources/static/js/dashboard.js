'use strict';

(function () {
  const menuToggle = document.getElementById('menu-toggle');
  const mobileNav = document.getElementById('mobile-nav');
  const header = document.getElementById('site-header');
  const navGuestActions = document.getElementById('nav-guest-actions');
  const navUserActions = document.getElementById('nav-user-actions');
  const navUserName = document.getElementById('nav-user-name');
  const navUserEmail = document.getElementById('nav-user-email');
  const navUserRole = document.getElementById('nav-user-role');
  const profileMenu = document.getElementById('profile-menu');
  const profileMenuBtn = document.getElementById('profile-menu-btn');
  const profileDropdown = document.getElementById('profile-dropdown');
  const desktopLogoutBtn = document.getElementById('desktop-logout-btn');
  const mobileGuestActions = document.getElementById('mobile-guest-actions');
  const mobileUserActions = document.getElementById('mobile-user-actions');
  const mobileUserName = document.getElementById('mobile-user-name');
  const mobileLogoutBtn = document.getElementById('mobile-logout-btn');

  const alertBox = document.getElementById('dashboard-alert');
  const loadingEl = document.getElementById('dashboard-loading');
  const contentEl = document.getElementById('dashboard-content');

  const headingEl = document.getElementById('dashboard-heading');
  const profileAvatarEl = document.getElementById('profile-avatar');
  const profileNameEl = document.getElementById('profile-full-name');
  const profileEmailEl = document.getElementById('profile-email');
  const profileRoleEl = document.getElementById('profile-role');
  const profileStatusEl = document.getElementById('profile-status');
  const profileJoinedEl = document.getElementById('profile-joined');

  const statTotalIdeasEl = document.getElementById('stat-total-ideas');
  const statEvaluatedIdeasEl = document.getElementById('stat-evaluated-ideas');
  const statEvalsReceivedEl = document.getElementById('stat-evals-received');
  const statAvgScoreEl = document.getElementById('stat-avg-score');
  const statEvalsGivenEl = document.getElementById('stat-evals-given');

  const feedbackEmptyEl = document.getElementById('recent-feedback-empty');
  const feedbackListEl = document.getElementById('recent-feedback-list');
  const activityEmptyEl = document.getElementById('recent-activity-empty');
  const activityListEl = document.getElementById('recent-activity-list');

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

  function formatDate(isoString) {
    if (!isoString) {
      return '';
    }
    const date = new Date(isoString);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleDateString(undefined, {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    });
  }

  function formatDateTime(isoString) {
    if (!isoString) {
      return '';
    }
    const date = new Date(isoString);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleString(undefined, {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });
  }

  function formatScore(value) {
    if (value === null || value === undefined || Number.isNaN(Number(value))) {
      return '—';
    }
    return Number(value).toFixed(2) + ' / 10';
  }

  function showAlert(type, message) {
    if (!alertBox) {
      return;
    }
    alertBox.textContent = message;
    alertBox.className = 'form-alert form-alert-' + type;
    alertBox.hidden = false;
  }

  function setMobileMenuOpen(isOpen) {
    if (!menuToggle || !mobileNav) {
      return;
    }
    menuToggle.setAttribute('aria-expanded', String(isOpen));
    menuToggle.setAttribute('aria-label', isOpen ? 'Close navigation menu' : 'Open navigation menu');
    mobileNav.hidden = !isOpen;
  }

  if (menuToggle && mobileNav) {
    menuToggle.addEventListener('click', function () {
      setMobileMenuOpen(menuToggle.getAttribute('aria-expanded') !== 'true');
    });

    document.addEventListener('click', function (event) {
      if (menuToggle.getAttribute('aria-expanded') === 'true' && header && !header.contains(event.target)) {
        setMobileMenuOpen(false);
      }
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && menuToggle.getAttribute('aria-expanded') === 'true') {
        setMobileMenuOpen(false);
        menuToggle.focus();
      }
    });

    window.addEventListener('resize', function () {
      if (window.innerWidth >= 1024) {
        setMobileMenuOpen(false);
      }
    });
  }

  function setProfileDropdownOpen(isOpen) {
    if (!profileMenuBtn || !profileDropdown) {
      return;
    }
    profileMenuBtn.setAttribute('aria-expanded', String(isOpen));
    profileDropdown.hidden = !isOpen;
  }

  if (profileMenuBtn && profileDropdown) {
    profileMenuBtn.addEventListener('click', function (event) {
      event.stopPropagation();
      const currentlyOpen = profileMenuBtn.getAttribute('aria-expanded') === 'true';
      setProfileDropdownOpen(!currentlyOpen);
    });

    profileDropdown.querySelectorAll('a').forEach(function (link) {
      link.addEventListener('click', function () {
        setProfileDropdownOpen(false);
      });
    });

    document.addEventListener('click', function (event) {
      if (
        profileMenuBtn.getAttribute('aria-expanded') === 'true' &&
        profileMenu &&
        !profileMenu.contains(event.target)
      ) {
        setProfileDropdownOpen(false);
      }
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && profileMenuBtn.getAttribute('aria-expanded') === 'true') {
        setProfileDropdownOpen(false);
        profileMenuBtn.focus();
      }
    });

    window.addEventListener('resize', function () {
      if (window.innerWidth < 1024) {
        setProfileDropdownOpen(false);
      }
    });
  }

  function renderAuthNavigation(profile) {
    const isAuthenticated = Boolean(profile && profile.fullName);
    const isAdmin = Boolean(isAuthenticated && profile.role === 'ADMIN');

    document.querySelectorAll('[data-auth-only]').forEach(function (el) {
      el.hidden = !isAuthenticated;
    });
    document.querySelectorAll('[data-user-only]').forEach(function (el) {
      el.hidden = !(isAuthenticated && !isAdmin);
    });
    document.querySelectorAll('[data-admin-only]').forEach(function (el) {
      el.hidden = !isAdmin;
    });

    if (navGuestActions && navUserActions && navUserName) {
      navGuestActions.hidden = isAuthenticated;
      navUserActions.hidden = !isAuthenticated;
      navUserName.textContent = isAuthenticated ? profile.fullName : '';
      if (navUserEmail) {
        navUserEmail.textContent = isAuthenticated && profile.email ? profile.email : '';
      }
      if (navUserRole) {
        navUserRole.textContent = isAuthenticated ? (isAdmin ? 'Administrator' : 'Member') : '';
      }
      if (!isAuthenticated) {
        setProfileDropdownOpen(false);
      }
    }
    if (mobileGuestActions && mobileUserActions && mobileUserName) {
      mobileGuestActions.hidden = isAuthenticated;
      mobileUserActions.hidden = !isAuthenticated;
      mobileUserName.textContent = isAuthenticated ? profile.fullName : '';
    }
  }

  async function handleLogout(button) {
    if (button) {
      button.disabled = true;
      button.textContent = 'Logging out...';
    }
    try {
      const csrfToken = getCsrfToken();
      const headers = csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {};
      await fetch('/api/auth/logout', {
        method: 'POST',
        credentials: 'same-origin',
        headers: headers,
      });
      window.location.href = 'index.html';
    } finally {
      if (button) {
        button.disabled = false;
        button.textContent = 'Logout';
      }
    }
  }

  if (desktopLogoutBtn) {
    desktopLogoutBtn.addEventListener('click', function () {
      handleLogout(desktopLogoutBtn);
    });
  }
  if (mobileLogoutBtn) {
    mobileLogoutBtn.addEventListener('click', function () {
      handleLogout(mobileLogoutBtn);
    });
  }

  function renderFeedbackList(items) {
    feedbackListEl.textContent = '';
    if (!Array.isArray(items) || items.length === 0) {
      feedbackEmptyEl.hidden = false;
      return;
    }
    feedbackEmptyEl.hidden = true;

    items.forEach(function (item) {
      const card = document.createElement('article');
      card.className = 'feedback-item-card';

      const topRow = document.createElement('div');
      topRow.className = 'feedback-item-header';

      const ideaTitle = document.createElement('strong');
      ideaTitle.className = 'dashboard-item-title';
      ideaTitle.textContent = item.ideaTitle || 'Untitled Idea';

      const meta = document.createElement('div');
      meta.className = 'feedback-item-meta';

      const scoreBadge = document.createElement('span');
      scoreBadge.className = 'badge badge-indigo';
      scoreBadge.textContent = formatScore(item.weightedScore);

      const dateSpan = document.createElement('span');
      dateSpan.className = 'idea-date';
      dateSpan.textContent = formatDate(item.createdAt);

      meta.appendChild(scoreBadge);
      meta.appendChild(dateSpan);
      topRow.appendChild(ideaTitle);
      topRow.appendChild(meta);

      const comment = document.createElement('p');
      comment.className = 'feedback-comment-text';
      comment.textContent = item.feedback || '';

      const footer = document.createElement('p');
      footer.className = 'dashboard-anon-note';
      footer.textContent = 'From Anonymous Evaluator';

      card.appendChild(topRow);
      card.appendChild(comment);
      card.appendChild(footer);
      feedbackListEl.appendChild(card);
    });
  }

  function renderActivityList(items) {
    activityListEl.textContent = '';
    if (!Array.isArray(items) || items.length === 0) {
      activityEmptyEl.hidden = false;
      return;
    }
    activityEmptyEl.hidden = true;

    items.forEach(function (item) {
      const li = document.createElement('li');
      li.className = 'activity-item';

      const badge = document.createElement('span');
      badge.className = 'activity-type-pill';
      if (item.type === 'IDEA_SUBMITTED') {
        badge.classList.add('pill-idea');
        badge.textContent = 'Idea';
      } else if (item.type === 'FEEDBACK_RECEIVED') {
        badge.classList.add('pill-received');
        badge.textContent = 'Received';
      } else {
        badge.classList.add('pill-given');
        badge.textContent = 'Evaluated';
      }

      const body = document.createElement('div');
      body.className = 'activity-body';

      const title = document.createElement('p');
      title.className = 'activity-title';
      title.textContent = item.title || '';

      const detail = document.createElement('p');
      detail.className = 'activity-detail';
      detail.textContent = (item.detail || '') + ' • ' + formatDateTime(item.timestamp);

      body.appendChild(title);
      body.appendChild(detail);

      li.appendChild(badge);
      li.appendChild(body);
      activityListEl.appendChild(li);
    });
  }

  async function loadDashboard() {
    try {
      const response = await fetch('/api/dashboard/me', { credentials: 'same-origin' });
      if (response.status === 401) {
        window.location.replace('login.html');
        return;
      }

      const data = await response.json().catch(function () {
        return {};
      });

      if (!response.ok) {
        loadingEl.hidden = true;
        showAlert('error', data.message || 'Unable to load dashboard right now.');
        return;
      }

      const profile = data.profile || {};
      const stats = data.stats || {};

      if (profile.role === 'ADMIN') {
        window.location.replace('admin-dashboard.html');
        return;
      }

      renderAuthNavigation(profile);

      headingEl.textContent = 'Welcome back, ' + (profile.fullName || 'Innovator');
      profileAvatarEl.textContent = (profile.fullName || 'U').trim().charAt(0).toUpperCase();
      profileNameEl.textContent = profile.fullName || '';
      profileEmailEl.textContent = profile.email || '';
      profileRoleEl.textContent = profile.role === 'ADMIN' ? 'Administrator' : 'Member';
      profileStatusEl.textContent = profile.accountStatus === 'BLOCKED' ? 'Restricted' : 'Active Account';
      profileJoinedEl.textContent = profile.createdAt ? 'Joined ' + formatDate(profile.createdAt) : '';

      statTotalIdeasEl.textContent = String(stats.totalIdeasSubmitted ?? 0);
      statEvaluatedIdeasEl.textContent = String(stats.evaluatedIdeasCount ?? 0);
      statEvalsReceivedEl.textContent = String(stats.totalEvaluationsReceived ?? 0);
      statAvgScoreEl.textContent = formatScore(stats.averageWeightedScore);
      statEvalsGivenEl.textContent = String(stats.evaluationsGiven ?? 0);

      renderFeedbackList(data.recentAnonymousFeedback);
      renderActivityList(data.recentActivity);

      loadingEl.hidden = true;
      contentEl.hidden = false;
    } catch (_) {
      loadingEl.hidden = true;
      showAlert('error', 'Unable to reach the server. Please verify IdeaBridge is running.');
    }
  }

  loadDashboard();
})();
