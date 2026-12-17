'use strict';

(function () {
  const menuToggle = document.getElementById('menu-toggle');
  const mobileNav = document.getElementById('mobile-nav');
  const header = document.getElementById('site-header');
  const navUserName = document.getElementById('nav-user-name');
  const navUserEmail = document.getElementById('nav-user-email');
  const navUserRole = document.getElementById('nav-user-role');
  const profileMenu = document.getElementById('profile-menu');
  const profileMenuBtn = document.getElementById('profile-menu-btn');
  const profileDropdown = document.getElementById('profile-dropdown');
  const mobileUserName = document.getElementById('mobile-user-name');
  const desktopLogoutBtn = document.getElementById('desktop-logout-btn');
  const mobileLogoutBtn = document.getElementById('mobile-logout-btn');

  const globalAlert = document.getElementById('admin-global-alert');
  const refreshBtn = document.getElementById('admin-refresh-btn');
  const tabButtons = document.querySelectorAll('[data-admin-tab]');
  const panels = {
    overview: document.getElementById('panel-overview'),
    users: document.getElementById('panel-users'),
    ideas: document.getElementById('panel-ideas'),
    evaluations: document.getElementById('panel-evaluations'),
    history: document.getElementById('panel-history'),
  };

  /* Toast */
  const toastEl = document.getElementById('admin-toast');
  const toastBadge = document.getElementById('admin-toast-badge');
  const toastMessage = document.getElementById('admin-toast-message');
  const toastClose = document.getElementById('admin-toast-close');
  let toastTimer = null;

  /* Moderation Action Modal */
  const actionModal = document.getElementById('moderation-action-modal');
  const actionModalTitle = document.getElementById('mod-modal-title');
  const actionModalSubtitle = document.getElementById('mod-modal-subtitle');
  const actionModalImpact = document.getElementById('mod-modal-impact');
  const actionModalAlert = document.getElementById('mod-modal-alert');
  const actionForm = document.getElementById('mod-action-form');
  const reasonInput = document.getElementById('mod-reason-input');
  const reasonError = document.getElementById('mod-reason-error');
  const reasonCount = document.getElementById('mod-reason-count');
  const actionSubmitBtn = document.getElementById('mod-modal-submit');
  const actionCancelBtn = document.getElementById('mod-modal-cancel');
  const actionCloseBtn = document.getElementById('mod-modal-close');

  /* Target History Modal */
  const targetHistoryModal = document.getElementById('target-history-modal');
  const targetHistoryTitle = document.getElementById('target-history-title');
  const targetHistorySubtitle = document.getElementById('target-history-subtitle');
  const targetHistoryAlert = document.getElementById('target-history-alert');
  const targetHistoryLoading = document.getElementById('target-history-loading');
  const targetHistoryEmpty = document.getElementById('target-history-empty');
  const targetHistoryList = document.getElementById('target-history-list');
  const targetHistoryPagination = document.getElementById('target-history-pagination');
  const targetHistoryPrev = document.getElementById('target-history-prev');
  const targetHistoryNext = document.getElementById('target-history-next');
  const targetHistoryPageInfo = document.getElementById('target-history-page-info');
  const targetHistoryClose = document.getElementById('target-history-close');
  const targetHistoryDone = document.getElementById('target-history-done');

  const state = {
    activeTab: 'overview',
    currentAdmin: null,
    users: { page: 0, size: 10, totalPages: 0 },
    ideas: { page: 0, size: 10, totalPages: 0 },
    evaluations: { page: 0, size: 10, totalPages: 0 },
    history: { page: 0, size: 15, totalPages: 0 },
    pendingAction: null,
    targetHistory: { endpoint: null, page: 0, size: 10, totalPages: 0 },
  };

  /* ---------------- Helpers ---------------- */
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

  async function ensureCsrfToken() {
    let token = getCsrfToken();
    if (!token) {
      try {
        await fetch('/api/health', { credentials: 'same-origin' });
        token = getCsrfToken();
      } catch (_) {
        // Ignored; request error surfaces to user.
      }
    }
    return token;
  }

  function formatDate(iso) {
    if (!iso) {
      return '—';
    }
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) {
      return '—';
    }
    return d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
  }

  function formatDateTime(iso) {
    if (!iso) {
      return '—';
    }
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) {
      return '—';
    }
    return d.toLocaleString(undefined, {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });
  }

  function formatScore(val) {
    if (val === null || val === undefined || Number.isNaN(Number(val))) {
      return '—';
    }
    return Number(val).toFixed(2) + ' / 10';
  }

  function formatActionLabel(actionType) {
    const labels = {
      BLOCK_USER: 'Block User',
      UNBLOCK_USER: 'Unblock User',
      HIDE_IDEA: 'Hide Idea',
      RESTORE_IDEA: 'Restore Idea',
      HIDE_EVALUATION: 'Hide Evaluation',
      RESTORE_EVALUATION: 'Restore Evaluation',
    };
    return labels[actionType] || actionType;
  }

  function showAlert(el, type, msg) {
    if (!el) {
      return;
    }
    el.textContent = msg;
    el.className = 'form-alert form-alert-' + type;
    el.hidden = false;
  }

  function hideAlert(el) {
    if (!el) {
      return;
    }
    el.textContent = '';
    el.hidden = true;
  }

  function showToast(message, badgeText) {
    if (!toastEl || !toastMessage) {
      return;
    }
    toastBadge.textContent = badgeText || 'Success';
    toastMessage.textContent = message;
    toastEl.hidden = false;
    if (toastTimer) {
      window.clearTimeout(toastTimer);
    }
    toastTimer = window.setTimeout(function () {
      toastEl.hidden = true;
    }, 4500);
  }

  if (toastClose) {
    toastClose.addEventListener('click', function () {
      toastEl.hidden = true;
    });
  }

  function createStatusBadge(status) {
    const span = document.createElement('span');
    if (status === 'ACTIVE' || status === 'VISIBLE') {
      span.className = 'badge badge-status-active';
      span.textContent = status === 'ACTIVE' ? 'Active' : 'Visible';
    } else {
      span.className = 'badge badge-status-restricted';
      span.textContent = status === 'BLOCKED' ? 'Blocked' : 'Hidden';
    }
    return span;
  }

  /* ---------------- Mobile Nav & Logout ---------------- */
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

  async function handleLogout(button) {
    if (button) {
      button.disabled = true;
      button.textContent = 'Logging out...';
    }
    try {
      const csrfToken = await ensureCsrfToken();
      const headers = csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {};
      await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin', headers: headers });
      window.location.href = 'index.html';
    } finally {
      if (button) {
        button.disabled = false;
        button.textContent = 'Logout';
      }
    }
  }

  if (desktopLogoutBtn) {
    desktopLogoutBtn.addEventListener('click', function () { handleLogout(desktopLogoutBtn); });
  }
  if (mobileLogoutBtn) {
    mobileLogoutBtn.addEventListener('click', function () { handleLogout(mobileLogoutBtn); });
  }

  /* ---------------- Tabs (WAI-ARIA Keyboard Pattern) ---------------- */
  const tabButtonList = Array.from(tabButtons);

  function activateTab(tabName, moveFocus) {
    state.activeTab = tabName;
    hideAlert(globalAlert);
    tabButtonList.forEach(function (btn) {
      const active = btn.getAttribute('data-admin-tab') === tabName;
      btn.classList.toggle('is-active', active);
      btn.setAttribute('aria-selected', String(active));
      btn.setAttribute('tabindex', active ? '0' : '-1');
      if (active && moveFocus) {
        btn.focus();
      }
    });
    Object.keys(panels).forEach(function (key) {
      panels[key].hidden = key !== tabName;
    });
    loadActiveTab();
  }

  tabButtonList.forEach(function (btn, index) {
    btn.addEventListener('click', function () {
      activateTab(btn.getAttribute('data-admin-tab'), false);
    });
    btn.addEventListener('keydown', function (event) {
      let nextIndex = null;
      if (event.key === 'ArrowRight') {
        nextIndex = (index + 1) % tabButtonList.length;
      } else if (event.key === 'ArrowLeft') {
        nextIndex = (index - 1 + tabButtonList.length) % tabButtonList.length;
      } else if (event.key === 'Home') {
        nextIndex = 0;
      } else if (event.key === 'End') {
        nextIndex = tabButtonList.length - 1;
      }
      if (nextIndex !== null) {
        event.preventDefault();
        activateTab(tabButtonList[nextIndex].getAttribute('data-admin-tab'), true);
      }
    });
  });

  if (refreshBtn) {
    refreshBtn.addEventListener('click', function () {
      loadActiveTab();
    });
  }

  /* Wire monitoring-only navbar links to admin tabs */
  document.querySelectorAll('[data-admin-nav-tab]').forEach(function (navLink) {
    navLink.addEventListener('click', function (event) {
      event.preventDefault();
      const targetTab = navLink.getAttribute('data-admin-nav-tab');
      if (targetTab && panels[targetTab]) {
        activateTab(targetTab, false);
        setMobileMenuOpen(false);
        const tabBar = document.querySelector('.admin-tabs');
        if (tabBar) {
          tabBar.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
      }
    });
  });

  function loadActiveTab() {
    if (state.activeTab === 'overview') {
      loadOverview();
    } else if (state.activeTab === 'users') {
      loadUsers();
    } else if (state.activeTab === 'ideas') {
      loadIdeas();
    } else if (state.activeTab === 'evaluations') {
      loadEvaluations();
    } else if (state.activeTab === 'history') {
      loadGlobalHistory();
    }
  }

  /* ---------------- Accessible Modal Focus Trap & Scroll Lock ---------------- */
  const FOCUSABLE_SELECTOR =
    'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';
  let activeModalBackdrop = null;
  let lastFocusedTrigger = null;

  function openAccessibleModal(backdropEl, initialFocusEl) {
    if (!backdropEl) {
      return;
    }
    if (!activeModalBackdrop && document.activeElement instanceof HTMLElement) {
      lastFocusedTrigger = document.activeElement;
    }
    activeModalBackdrop = backdropEl;
    backdropEl.hidden = false;
    document.body.classList.add('modal-open');
    if (initialFocusEl && typeof initialFocusEl.focus === 'function') {
      initialFocusEl.focus();
    }
  }

  function closeAccessibleModal(backdropEl) {
    if (!backdropEl) {
      return;
    }
    backdropEl.hidden = true;
    if (activeModalBackdrop === backdropEl) {
      activeModalBackdrop = null;
    }
    const anyStillOpen = Boolean(document.querySelector('.modal-backdrop:not([hidden])'));
    if (!anyStillOpen) {
      document.body.classList.remove('modal-open');
      if (lastFocusedTrigger && document.contains(lastFocusedTrigger)) {
        lastFocusedTrigger.focus();
      }
      lastFocusedTrigger = null;
    }
  }

  document.addEventListener('keydown', function (event) {
    if (event.key !== 'Tab' || !activeModalBackdrop || activeModalBackdrop.hidden) {
      return;
    }
    const focusables = Array.from(activeModalBackdrop.querySelectorAll(FOCUSABLE_SELECTOR)).filter(function (el) {
      return !el.closest('[hidden]') && el.offsetParent !== null;
    });
    if (focusables.length === 0) {
      return;
    }
    const first = focusables[0];
    const last = focusables[focusables.length - 1];
    if (event.shiftKey) {
      if (document.activeElement === first || !activeModalBackdrop.contains(document.activeElement)) {
        event.preventDefault();
        last.focus();
      }
    } else if (document.activeElement === last || !activeModalBackdrop.contains(document.activeElement)) {
      event.preventDefault();
      first.focus();
    }
  });

  /* ---------------- Moderation Action Modal ---------------- */
  function closeActionModal() {
    closeAccessibleModal(actionModal);
    state.pendingAction = null;
    actionForm.reset();
    reasonCount.textContent = '0';
    reasonError.textContent = '';
    reasonInput.classList.remove('is-invalid');
    reasonInput.removeAttribute('aria-invalid');
    hideAlert(actionModalAlert);
  }

  function openActionModal(config) {
    state.pendingAction = config;
    actionModalTitle.textContent = config.title;
    actionModalSubtitle.textContent = config.subtitle;
    actionModalImpact.textContent = config.impact;
    actionSubmitBtn.textContent = config.confirmLabel;
    actionSubmitBtn.className = config.danger ? 'btn btn-danger' : 'btn btn-primary';
    actionForm.reset();
    reasonCount.textContent = '0';
    reasonError.textContent = '';
    reasonInput.classList.remove('is-invalid');
    reasonInput.removeAttribute('aria-invalid');
    hideAlert(actionModalAlert);
    openAccessibleModal(actionModal, reasonInput);
  }

  reasonInput.addEventListener('input', function () {
    reasonCount.textContent = String(reasonInput.value.length);
  });
  actionCancelBtn.addEventListener('click', closeActionModal);
  actionCloseBtn.addEventListener('click', closeActionModal);
  actionModal.addEventListener('click', function (e) {
    if (e.target === actionModal) {
      closeActionModal();
    }
  });

  actionForm.addEventListener('submit', async function (event) {
    event.preventDefault();
    if (!state.pendingAction) {
      return;
    }

    hideAlert(actionModalAlert);
    reasonError.textContent = '';
    reasonInput.classList.remove('is-invalid');

    const trimmedReason = reasonInput.value.trim();
    if (trimmedReason.length < 5 || trimmedReason.length > 500) {
      reasonError.textContent = 'Moderation reason must be between 5 and 500 characters.';
      reasonInput.classList.add('is-invalid');
      reasonInput.setAttribute('aria-invalid', 'true');
      return;
    }

    actionSubmitBtn.disabled = true;
    actionSubmitBtn.textContent = 'Processing...';

    try {
      const csrfToken = await ensureCsrfToken();
      const headers = { 'Content-Type': 'application/json' };
      if (csrfToken) {
        headers['X-XSRF-TOKEN'] = csrfToken;
      }

      const response = await fetch(state.pendingAction.endpoint, {
        method: 'POST',
        credentials: 'same-origin',
        headers: headers,
        body: JSON.stringify({ reason: trimmedReason }),
      });

      const data = await response.json().catch(function () {
        return {};
      });

      if (!response.ok) {
        if (data.errors && data.errors.reason) {
          reasonError.textContent = data.errors.reason;
          reasonInput.classList.add('is-invalid');
        }
        showAlert(actionModalAlert, 'error', data.message || 'Moderation action failed.');
        return;
      }

      const successMessage = state.pendingAction.successMessage;
      closeActionModal();
      showToast(successMessage, 'Recorded');
      loadActiveTab();
    } catch (_) {
      showAlert(actionModalAlert, 'error', 'Unable to reach the server.');
    } finally {
      actionSubmitBtn.disabled = false;
      if (state.pendingAction) {
        actionSubmitBtn.textContent = state.pendingAction.confirmLabel;
      }
    }
  });

  /* ---------------- Target History Modal ---------------- */
  function closeTargetHistoryModal() {
    closeAccessibleModal(targetHistoryModal);
    state.targetHistory.endpoint = null;
  }

  targetHistoryClose.addEventListener('click', closeTargetHistoryModal);
  targetHistoryDone.addEventListener('click', closeTargetHistoryModal);
  targetHistoryModal.addEventListener('click', function (e) {
    if (e.target === targetHistoryModal) {
      closeTargetHistoryModal();
    }
  });
  targetHistoryPrev.addEventListener('click', function () {
    if (state.targetHistory.page > 0) {
      state.targetHistory.page -= 1;
      loadTargetHistoryPage();
    }
  });
  targetHistoryNext.addEventListener('click', function () {
    if (state.targetHistory.page + 1 < state.targetHistory.totalPages) {
      state.targetHistory.page += 1;
      loadTargetHistoryPage();
    }
  });

  function openTargetHistoryModal(title, subtitle, endpoint) {
    targetHistoryTitle.textContent = title;
    targetHistorySubtitle.textContent = subtitle;
    state.targetHistory.endpoint = endpoint;
    state.targetHistory.page = 0;
    openAccessibleModal(targetHistoryModal, targetHistoryClose);
    loadTargetHistoryPage();
  }

  async function loadTargetHistoryPage() {
    if (!state.targetHistory.endpoint) {
      return;
    }
    hideAlert(targetHistoryAlert);
    targetHistoryLoading.hidden = false;
    targetHistoryEmpty.hidden = true;
    targetHistoryList.textContent = '';
    targetHistoryPagination.hidden = true;

    try {
      const params = new URLSearchParams({
        page: String(state.targetHistory.page),
        size: String(state.targetHistory.size),
      });
      const response = await fetch(state.targetHistory.endpoint + '?' + params.toString(), {
        credentials: 'same-origin',
      });
      const data = await response.json().catch(function () { return {}; });
      targetHistoryLoading.hidden = true;

      if (!response.ok) {
        showAlert(targetHistoryAlert, 'error', data.message || 'Unable to load moderation history.');
        return;
      }

      const items = Array.isArray(data.content) ? data.content : [];
      state.targetHistory.totalPages = data.totalPages || 0;

      if (items.length === 0) {
        targetHistoryEmpty.hidden = false;
        return;
      }

      items.forEach(function (entry) {
        const card = document.createElement('article');
        card.className = 'feedback-item-card';

        const headerRow = document.createElement('div');
        headerRow.className = 'feedback-item-header';

        const actionSpan = document.createElement('strong');
        actionSpan.textContent = formatActionLabel(entry.actionType) + ' (' + entry.previousStatus + ' -> ' + entry.newStatus + ')';

        const dateSpan = document.createElement('span');
        dateSpan.className = 'idea-date';
        dateSpan.textContent = formatDateTime(entry.createdAt);

        headerRow.appendChild(actionSpan);
        headerRow.appendChild(dateSpan);

        const reasonP = document.createElement('p');
        reasonP.className = 'feedback-comment-text';
        reasonP.textContent = entry.reason;

        const actorP = document.createElement('p');
        actorP.className = 'dashboard-anon-note';
        actorP.textContent = 'Admin: ' + (entry.adminName || 'Administrator') + ' (ID #' + entry.adminId + ')';

        card.appendChild(headerRow);
        card.appendChild(reasonP);
        card.appendChild(actorP);
        targetHistoryList.appendChild(card);
      });

      if (state.targetHistory.totalPages > 1) {
        targetHistoryPageInfo.textContent = 'Page ' + (state.targetHistory.page + 1) + ' of ' + state.targetHistory.totalPages;
        targetHistoryPrev.disabled = state.targetHistory.page <= 0;
        targetHistoryNext.disabled = state.targetHistory.page + 1 >= state.targetHistory.totalPages;
        targetHistoryPagination.hidden = false;
      }
    } catch (_) {
      targetHistoryLoading.hidden = true;
      showAlert(targetHistoryAlert, 'error', 'Unable to reach the server.');
    }
  }

  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') {
      if (!actionModal.hidden) {
        closeActionModal();
      }
      if (!targetHistoryModal.hidden) {
        closeTargetHistoryModal();
      }
    }
  });

  /* ---------------- 1. OVERVIEW ---------------- */
  async function loadOverview() {
    const loading = document.getElementById('overview-loading');
    const content = document.getElementById('overview-content');
    loading.hidden = false;
    content.hidden = true;
    hideAlert(globalAlert);

    try {
      const response = await fetch('/api/admin/overview', { credentials: 'same-origin' });
      const data = await response.json().catch(function () { return {}; });
      loading.hidden = true;

      if (!response.ok) {
        showAlert(globalAlert, 'error', data.message || 'Unable to load platform overview.');
        return;
      }

      const m = data.metrics || {};
      document.getElementById('ov-total-users').textContent = String(m.totalUsers ?? 0);
      document.getElementById('ov-active-users').textContent = String(m.activeUsers ?? 0);
      document.getElementById('ov-blocked-users').textContent = String(m.blockedUsers ?? 0);
      document.getElementById('ov-total-ideas').textContent = String(m.totalIdeas ?? 0);
      document.getElementById('ov-visible-ideas').textContent = String(m.visibleIdeas ?? 0);
      document.getElementById('ov-hidden-ideas').textContent = String(m.hiddenIdeas ?? 0);
      document.getElementById('ov-visible-evals').textContent = String(m.totalVisibleEvaluations ?? 0);
      document.getElementById('ov-hidden-evals').textContent = String(m.hiddenEvaluations ?? 0);
      document.getElementById('ov-avg-score').textContent = formatScore(m.averagePlatformWeightedScore);

      /* Category Distribution */
      const catBody = document.getElementById('ov-categories-body');
      catBody.textContent = '';
      const cats = Array.isArray(data.categoryDistribution) ? data.categoryDistribution : [];
      if (cats.length === 0) {
        const tr = document.createElement('tr');
        const td = document.createElement('td');
        td.colSpan = 3;
        td.textContent = 'No ideas submitted yet.';
        tr.appendChild(td);
        catBody.appendChild(tr);
      } else {
        cats.forEach(function (row) {
          const tr = document.createElement('tr');
          const tdCat = document.createElement('td');
          tdCat.textContent = row.category;
          const tdTotal = document.createElement('td');
          tdTotal.textContent = String(row.totalCount);
          const tdVis = document.createElement('td');
          tdVis.textContent = String(row.visibleCount);
          tr.appendChild(tdCat);
          tr.appendChild(tdTotal);
          tr.appendChild(tdVis);
          catBody.appendChild(tr);
        });
      }

      /* Recent Registrations */
      const regList = document.getElementById('ov-registrations-list');
      regList.textContent = '';
      const regs = Array.isArray(data.recentRegistrations) ? data.recentRegistrations : [];
      if (regs.length === 0) {
        const p = document.createElement('p');
        p.className = 'empty-inline-text';
        p.textContent = 'No registrations found.';
        regList.appendChild(p);
      } else {
        regs.forEach(function (u) {
          const item = document.createElement('div');
          item.className = 'overview-mini-item';

          const left = document.createElement('div');
          const name = document.createElement('strong');
          name.textContent = u.fullName;
          const sub = document.createElement('p');
          sub.className = 'overview-mini-sub';
          sub.textContent = u.email + ' • ' + u.role + ' • ' + formatDate(u.createdAt);
          left.appendChild(name);
          left.appendChild(sub);

          item.appendChild(left);
          item.appendChild(createStatusBadge(u.accountStatus));
          regList.appendChild(item);
        });
      }

      /* Recent Ideas */
      const ideasList = document.getElementById('ov-ideas-list');
      ideasList.textContent = '';
      const rIdeas = Array.isArray(data.recentIdeas) ? data.recentIdeas : [];
      if (rIdeas.length === 0) {
        const p = document.createElement('p');
        p.className = 'empty-inline-text';
        p.textContent = 'No ideas submitted yet.';
        ideasList.appendChild(p);
      } else {
        rIdeas.forEach(function (idea) {
          const item = document.createElement('div');
          item.className = 'overview-mini-item';

          const left = document.createElement('div');
          const title = document.createElement('strong');
          title.textContent = idea.title;
          const sub = document.createElement('p');
          sub.className = 'overview-mini-sub';
          sub.textContent = idea.category + ' • ' + idea.evaluationCount + ' evals • Score: ' + formatScore(idea.averageWeightedScore);
          left.appendChild(title);
          left.appendChild(sub);

          item.appendChild(left);
          item.appendChild(createStatusBadge(idea.moderationStatus));
          ideasList.appendChild(item);
        });
      }

      /* Recent Moderation Activity */
      const modList = document.getElementById('ov-moderation-list');
      modList.textContent = '';
      const mods = Array.isArray(data.recentModerationActivity) ? data.recentModerationActivity : [];
      if (mods.length === 0) {
        const p = document.createElement('p');
        p.className = 'empty-inline-text';
        p.textContent = 'No moderation actions have been recorded yet.';
        modList.appendChild(p);
      } else {
        mods.forEach(function (entry) {
          const item = document.createElement('div');
          item.className = 'overview-mini-item';

          const left = document.createElement('div');
          const title = document.createElement('strong');
          title.textContent = formatActionLabel(entry.actionType) + ' (' + entry.targetType + ' #' + entry.targetId + ')';
          const sub = document.createElement('p');
          sub.className = 'overview-mini-sub';
          sub.textContent = entry.reason + ' • ' + formatDateTime(entry.createdAt);
          left.appendChild(title);
          left.appendChild(sub);

          item.appendChild(left);
          modList.appendChild(item);
        });
      }

      content.hidden = false;
    } catch (_) {
      loading.hidden = true;
      showAlert(globalAlert, 'error', 'Unable to reach the server.');
    }
  }

  /* ---------------- 2. USERS ---------------- */
  const usersSearchInput = document.getElementById('users-search-input');
  const usersStatusFilter = document.getElementById('users-status-filter');
  const usersSearchBtn = document.getElementById('users-search-btn');
  const usersPrevBtn = document.getElementById('users-prev-btn');
  const usersNextBtn = document.getElementById('users-next-btn');

  usersSearchBtn.addEventListener('click', function () {
    state.users.page = 0;
    loadUsers();
  });
  usersSearchInput.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
      state.users.page = 0;
      loadUsers();
    }
  });
  usersStatusFilter.addEventListener('change', function () {
    state.users.page = 0;
    loadUsers();
  });
  usersPrevBtn.addEventListener('click', function () {
    if (state.users.page > 0) {
      state.users.page -= 1;
      loadUsers();
    }
  });
  usersNextBtn.addEventListener('click', function () {
    if (state.users.page + 1 < state.users.totalPages) {
      state.users.page += 1;
      loadUsers();
    }
  });

  async function loadUsers() {
    const loading = document.getElementById('users-loading');
    const empty = document.getElementById('users-empty');
    const wrap = document.getElementById('users-table-wrap');
    const body = document.getElementById('users-table-body');
    const pagination = document.getElementById('users-pagination');
    const pageInfo = document.getElementById('users-page-info');

    loading.hidden = false;
    empty.hidden = true;
    wrap.hidden = true;
    pagination.hidden = true;
    hideAlert(globalAlert);

    try {
      const params = new URLSearchParams({
        page: String(state.users.page),
        size: String(state.users.size),
        status: usersStatusFilter.value || 'ALL',
      });
      if (usersSearchInput.value.trim()) {
        params.set('search', usersSearchInput.value.trim());
      }

      const response = await fetch('/api/admin/users?' + params.toString(), { credentials: 'same-origin' });
      const data = await response.json().catch(function () { return {}; });
      loading.hidden = true;

      if (!response.ok) {
        showAlert(globalAlert, 'error', data.message || 'Unable to load users.');
        return;
      }

      const rows = Array.isArray(data.content) ? data.content : [];
      state.users.totalPages = data.totalPages || 0;
      body.textContent = '';

      if (rows.length === 0) {
        empty.hidden = false;
        return;
      }

      rows.forEach(function (user) {
        const tr = document.createElement('tr');

        const tdId = document.createElement('td');
        tdId.textContent = '#' + user.id;

        const tdUser = document.createElement('td');
        const nameStrong = document.createElement('strong');
        nameStrong.textContent = user.fullName;
        const emailDiv = document.createElement('div');
        emailDiv.className = 'table-subtext';
        emailDiv.textContent = user.email;
        tdUser.appendChild(nameStrong);
        tdUser.appendChild(emailDiv);
        if (user.accountStatus === 'BLOCKED' && user.blockedReason) {
          const reasonDiv = document.createElement('div');
          reasonDiv.className = 'table-reason-note';
          reasonDiv.textContent = 'Reason: ' + user.blockedReason;
          tdUser.appendChild(reasonDiv);
        }

        const tdRole = document.createElement('td');
        const roleBadge = document.createElement('span');
        roleBadge.className = user.role === 'ADMIN' ? 'badge badge-indigo' : 'badge';
        roleBadge.textContent = user.role;
        tdRole.appendChild(roleBadge);

        const tdJoined = document.createElement('td');
        tdJoined.textContent = formatDate(user.createdAt);

        const tdIdeas = document.createElement('td');
        tdIdeas.textContent = String(user.ideasSubmittedCount);

        const tdEvals = document.createElement('td');
        tdEvals.textContent = String(user.evaluationsSubmittedCount);

        const tdStatus = document.createElement('td');
        tdStatus.appendChild(createStatusBadge(user.accountStatus));

        const tdActions = document.createElement('td');
        const actionGroup = document.createElement('div');
        actionGroup.className = 'table-actions';

        const isSelf = state.currentAdmin && state.currentAdmin.id === user.id;
        const isAdminTarget = user.role === 'ADMIN';

        if (!isSelf && !isAdminTarget) {
          if (user.accountStatus === 'ACTIVE') {
            const blockBtn = document.createElement('button');
            blockBtn.type = 'button';
            blockBtn.className = 'btn btn-danger-outline btn-xs';
            blockBtn.textContent = 'Block';
            blockBtn.addEventListener('click', function () {
              openActionModal({
                title: 'Block User Account',
                subtitle: user.fullName + ' (' + user.email + ')',
                impact: 'Blocking prevents new logins, invalidates active sessions, and rejects protected requests while preserving all existing records.',
                confirmLabel: 'Confirm Block',
                danger: true,
                endpoint: '/api/admin/users/' + encodeURIComponent(user.id) + '/block',
                successMessage: 'User account blocked and recorded in audit history.',
              });
            });
            actionGroup.appendChild(blockBtn);
          } else {
            const unblockBtn = document.createElement('button');
            unblockBtn.type = 'button';
            unblockBtn.className = 'btn btn-primary btn-xs';
            unblockBtn.textContent = 'Unblock';
            unblockBtn.addEventListener('click', function () {
              openActionModal({
                title: 'Unblock User Account',
                subtitle: user.fullName + ' (' + user.email + ')',
                impact: 'Restores login and normal platform access for this user account.',
                confirmLabel: 'Confirm Unblock',
                danger: false,
                endpoint: '/api/admin/users/' + encodeURIComponent(user.id) + '/unblock',
                successMessage: 'User account unblocked and recorded in audit history.',
              });
            });
            actionGroup.appendChild(unblockBtn);
          }
        } else {
          const protectedLabel = document.createElement('span');
          protectedLabel.className = 'table-subtext';
          protectedLabel.textContent = isSelf ? 'Current Admin' : 'Protected Admin';
          actionGroup.appendChild(protectedLabel);
        }

        const histBtn = document.createElement('button');
        histBtn.type = 'button';
        histBtn.className = 'btn btn-outline btn-xs';
        histBtn.textContent = 'History';
        histBtn.addEventListener('click', function () {
          openTargetHistoryModal(
            'User Moderation History',
            user.fullName + ' (#' + user.id + ')',
            '/api/admin/users/' + encodeURIComponent(user.id) + '/moderation-history'
          );
        });
        actionGroup.appendChild(histBtn);
        tdActions.appendChild(actionGroup);

        tr.appendChild(tdId);
        tr.appendChild(tdUser);
        tr.appendChild(tdRole);
        tr.appendChild(tdJoined);
        tr.appendChild(tdIdeas);
        tr.appendChild(tdEvals);
        tr.appendChild(tdStatus);
        tr.appendChild(tdActions);
        body.appendChild(tr);
      });

      wrap.hidden = false;
      if (state.users.totalPages > 1) {
        pageInfo.textContent = 'Page ' + (state.users.page + 1) + ' of ' + state.users.totalPages;
        usersPrevBtn.disabled = state.users.page <= 0;
        usersNextBtn.disabled = state.users.page + 1 >= state.users.totalPages;
        pagination.hidden = false;
      }
    } catch (_) {
      loading.hidden = true;
      showAlert(globalAlert, 'error', 'Unable to reach the server.');
    }
  }

  /* ---------------- 3. IDEAS ---------------- */
  const ideasSearchInput = document.getElementById('ideas-search-input');
  const ideasCategoryFilter = document.getElementById('ideas-category-filter');
  const ideasStatusFilter = document.getElementById('ideas-status-filter');
  const ideasSearchBtn = document.getElementById('ideas-search-btn');
  const ideasPrevBtn = document.getElementById('ideas-prev-btn');
  const ideasNextBtn = document.getElementById('ideas-next-btn');

  ideasSearchBtn.addEventListener('click', function () {
    state.ideas.page = 0;
    loadIdeas();
  });
  ideasSearchInput.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
      state.ideas.page = 0;
      loadIdeas();
    }
  });
  ideasCategoryFilter.addEventListener('change', function () {
    state.ideas.page = 0;
    loadIdeas();
  });
  ideasStatusFilter.addEventListener('change', function () {
    state.ideas.page = 0;
    loadIdeas();
  });
  ideasPrevBtn.addEventListener('click', function () {
    if (state.ideas.page > 0) {
      state.ideas.page -= 1;
      loadIdeas();
    }
  });
  ideasNextBtn.addEventListener('click', function () {
    if (state.ideas.page + 1 < state.ideas.totalPages) {
      state.ideas.page += 1;
      loadIdeas();
    }
  });

  async function loadIdeas() {
    const loading = document.getElementById('ideas-loading');
    const empty = document.getElementById('ideas-empty');
    const wrap = document.getElementById('ideas-table-wrap');
    const body = document.getElementById('ideas-table-body');
    const pagination = document.getElementById('ideas-pagination');
    const pageInfo = document.getElementById('ideas-page-info');

    loading.hidden = false;
    empty.hidden = true;
    wrap.hidden = true;
    pagination.hidden = true;
    hideAlert(globalAlert);

    try {
      const params = new URLSearchParams({
        page: String(state.ideas.page),
        size: String(state.ideas.size),
        status: ideasStatusFilter.value || 'ALL',
      });
      if (ideasSearchInput.value.trim()) {
        params.set('search', ideasSearchInput.value.trim());
      }
      if (ideasCategoryFilter.value) {
        params.set('category', ideasCategoryFilter.value);
      }

      const response = await fetch('/api/admin/ideas?' + params.toString(), { credentials: 'same-origin' });
      const data = await response.json().catch(function () { return {}; });
      loading.hidden = true;

      if (!response.ok) {
        showAlert(globalAlert, 'error', data.message || 'Unable to load ideas.');
        return;
      }

      const rows = Array.isArray(data.content) ? data.content : [];
      state.ideas.totalPages = data.totalPages || 0;
      body.textContent = '';

      if (rows.length === 0) {
        empty.hidden = false;
        return;
      }

      rows.forEach(function (idea) {
        const tr = document.createElement('tr');

        const tdId = document.createElement('td');
        tdId.textContent = '#' + idea.id;

        const tdTitle = document.createElement('td');
        const titleStrong = document.createElement('strong');
        titleStrong.textContent = idea.title;
        const descDiv = document.createElement('div');
        descDiv.className = 'table-subtext';
        descDiv.textContent = idea.description.length > 110 ? idea.description.slice(0, 110) + '...' : idea.description;
        tdTitle.appendChild(titleStrong);
        tdTitle.appendChild(descDiv);
        if (idea.moderationStatus === 'HIDDEN' && idea.moderationReason) {
          const reasonDiv = document.createElement('div');
          reasonDiv.className = 'table-reason-note';
          reasonDiv.textContent = 'Hidden reason: ' + idea.moderationReason;
          tdTitle.appendChild(reasonDiv);
        }

        const tdCat = document.createElement('td');
        const catBadge = document.createElement('span');
        catBadge.className = 'badge badge-indigo';
        catBadge.textContent = idea.category;
        tdCat.appendChild(catBadge);

        const tdDate = document.createElement('td');
        tdDate.textContent = formatDate(idea.createdAt);

        const tdCount = document.createElement('td');
        tdCount.textContent = String(idea.evaluationCount);

        const tdScore = document.createElement('td');
        tdScore.textContent = formatScore(idea.averageWeightedScore);

        const tdStatus = document.createElement('td');
        tdStatus.appendChild(createStatusBadge(idea.moderationStatus));

        const tdActions = document.createElement('td');
        const group = document.createElement('div');
        group.className = 'table-actions';

        if (idea.moderationStatus === 'VISIBLE') {
          const hideBtn = document.createElement('button');
          hideBtn.type = 'button';
          hideBtn.className = 'btn btn-danger-outline btn-xs';
          hideBtn.textContent = 'Hide';
          hideBtn.addEventListener('click', function () {
            openActionModal({
              title: 'Hide Idea',
              subtitle: 'Idea #' + idea.id + ': ' + idea.title,
              impact: 'Removes this idea from public Explore discovery and prevents edits/evaluations while preserving original records.',
              confirmLabel: 'Hide Idea',
              danger: true,
              endpoint: '/api/admin/ideas/' + encodeURIComponent(idea.id) + '/hide',
              successMessage: 'Idea hidden from public discovery and logged.',
            });
          });
          group.appendChild(hideBtn);
        } else {
          const restoreBtn = document.createElement('button');
          restoreBtn.type = 'button';
          restoreBtn.className = 'btn btn-primary btn-xs';
          restoreBtn.textContent = 'Restore';
          restoreBtn.addEventListener('click', function () {
            openActionModal({
              title: 'Restore Idea',
              subtitle: 'Idea #' + idea.id + ': ' + idea.title,
              impact: 'Restores this idea to public Explore discovery and re-includes its visible evaluations in platform scores.',
              confirmLabel: 'Restore Idea',
              danger: false,
              endpoint: '/api/admin/ideas/' + encodeURIComponent(idea.id) + '/restore',
              successMessage: 'Idea restored to public discovery and logged.',
            });
          });
          group.appendChild(restoreBtn);
        }

        const histBtn = document.createElement('button');
        histBtn.type = 'button';
        histBtn.className = 'btn btn-outline btn-xs';
        histBtn.textContent = 'History';
        histBtn.addEventListener('click', function () {
          openTargetHistoryModal(
            'Idea Moderation History',
            'Idea #' + idea.id + ' — ' + idea.title,
            '/api/admin/ideas/' + encodeURIComponent(idea.id) + '/moderation-history'
          );
        });
        group.appendChild(histBtn);
        tdActions.appendChild(group);

        tr.appendChild(tdId);
        tr.appendChild(tdTitle);
        tr.appendChild(tdCat);
        tr.appendChild(tdDate);
        tr.appendChild(tdCount);
        tr.appendChild(tdScore);
        tr.appendChild(tdStatus);
        tr.appendChild(tdActions);
        body.appendChild(tr);
      });

      wrap.hidden = false;
      if (state.ideas.totalPages > 1) {
        pageInfo.textContent = 'Page ' + (state.ideas.page + 1) + ' of ' + state.ideas.totalPages;
        ideasPrevBtn.disabled = state.ideas.page <= 0;
        ideasNextBtn.disabled = state.ideas.page + 1 >= state.ideas.totalPages;
        pagination.hidden = false;
      }
    } catch (_) {
      loading.hidden = true;
      showAlert(globalAlert, 'error', 'Unable to reach the server.');
    }
  }

  /* ---------------- 4. EVALUATIONS ---------------- */
  const evalsSearchInput = document.getElementById('evals-search-input');
  const evalsStatusFilter = document.getElementById('evals-status-filter');
  const evalsFeedbackOnly = document.getElementById('evals-feedback-only');
  const evalsSearchBtn = document.getElementById('evals-search-btn');
  const evalsPrevBtn = document.getElementById('evals-prev-btn');
  const evalsNextBtn = document.getElementById('evals-next-btn');

  evalsSearchBtn.addEventListener('click', function () {
    state.evaluations.page = 0;
    loadEvaluations();
  });
  evalsSearchInput.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
      state.evaluations.page = 0;
      loadEvaluations();
    }
  });
  evalsStatusFilter.addEventListener('change', function () {
    state.evaluations.page = 0;
    loadEvaluations();
  });
  evalsFeedbackOnly.addEventListener('change', function () {
    state.evaluations.page = 0;
    loadEvaluations();
  });
  evalsPrevBtn.addEventListener('click', function () {
    if (state.evaluations.page > 0) {
      state.evaluations.page -= 1;
      loadEvaluations();
    }
  });
  evalsNextBtn.addEventListener('click', function () {
    if (state.evaluations.page + 1 < state.evaluations.totalPages) {
      state.evaluations.page += 1;
      loadEvaluations();
    }
  });

  async function loadEvaluations() {
    const loading = document.getElementById('evals-loading');
    const empty = document.getElementById('evals-empty');
    const list = document.getElementById('evals-list');
    const pagination = document.getElementById('evals-pagination');
    const pageInfo = document.getElementById('evals-page-info');

    loading.hidden = false;
    empty.hidden = true;
    list.hidden = true;
    pagination.hidden = true;
    hideAlert(globalAlert);

    try {
      const params = new URLSearchParams({
        page: String(state.evaluations.page),
        size: String(state.evaluations.size),
        status: evalsStatusFilter.value || 'ALL',
        hasFeedback: String(Boolean(evalsFeedbackOnly.checked)),
      });
      if (evalsSearchInput.value.trim()) {
        params.set('search', evalsSearchInput.value.trim());
      }

      const response = await fetch('/api/admin/evaluations?' + params.toString(), { credentials: 'same-origin' });
      const data = await response.json().catch(function () { return {}; });
      loading.hidden = true;

      if (!response.ok) {
        showAlert(globalAlert, 'error', data.message || 'Unable to load evaluations.');
        return;
      }

      const items = Array.isArray(data.content) ? data.content : [];
      state.evaluations.totalPages = data.totalPages || 0;
      list.textContent = '';

      if (items.length === 0) {
        empty.hidden = false;
        return;
      }

      items.forEach(function (ev) {
        const card = document.createElement('article');
        card.className = 'admin-eval-card';

        const topRow = document.createElement('div');
        topRow.className = 'admin-eval-top';

        const left = document.createElement('div');
        const heading = document.createElement('h3');
        heading.className = 'admin-eval-title';
        heading.textContent = 'Evaluation #' + ev.id + ' on "' + ev.ideaTitle + '"';
        const sub = document.createElement('p');
        sub.className = 'table-subtext';
        sub.textContent = 'Anonymous Evaluator • ' + ev.ideaCategory + ' • Submitted ' + formatDateTime(ev.createdAt);
        left.appendChild(heading);
        left.appendChild(sub);

        const right = document.createElement('div');
        right.className = 'admin-eval-badges';
        const scoreBadge = document.createElement('span');
        scoreBadge.className = 'badge badge-indigo';
        scoreBadge.textContent = 'Weighted: ' + formatScore(ev.weightedScore);
        right.appendChild(scoreBadge);
        right.appendChild(createStatusBadge(ev.moderationStatus));

        topRow.appendChild(left);
        topRow.appendChild(right);

        const scoresStrip = document.createElement('div');
        scoresStrip.className = 'feedback-scores-strip';
        [
          'Originality: ' + ev.originalityScore + '/10',
          'Feasibility: ' + ev.feasibilityScore + '/10',
          'Usefulness: ' + ev.usefulnessScore + '/10',
          'Impact: ' + ev.impactScore + '/10',
        ].forEach(function (label) {
          const pill = document.createElement('span');
          pill.className = 'criterion-mini-pill';
          pill.textContent = label;
          scoresStrip.appendChild(pill);
        });

        const feedbackP = document.createElement('p');
        if (ev.feedback && ev.feedback.trim().length > 0) {
          feedbackP.className = 'feedback-comment-text';
          feedbackP.textContent = ev.feedback;
        } else {
          feedbackP.className = 'feedback-comment-empty';
          feedbackP.textContent = 'No written feedback provided (numerical scores only).';
        }

        card.appendChild(topRow);
        card.appendChild(scoresStrip);
        card.appendChild(feedbackP);

        if (ev.moderationStatus === 'HIDDEN' && ev.moderationReason) {
          const reasonNote = document.createElement('p');
          reasonNote.className = 'table-reason-note';
          reasonNote.textContent = 'Hidden reason: ' + ev.moderationReason;
          card.appendChild(reasonNote);
        }

        const actions = document.createElement('div');
        actions.className = 'table-actions admin-eval-actions';

        if (ev.moderationStatus === 'VISIBLE') {
          const hideBtn = document.createElement('button');
          hideBtn.type = 'button';
          hideBtn.className = 'btn btn-danger-outline btn-xs';
          hideBtn.textContent = 'Hide Evaluation';
          hideBtn.addEventListener('click', function () {
            openActionModal({
              title: 'Hide Evaluation',
              subtitle: 'Evaluation #' + ev.id + ' on "' + ev.ideaTitle + '" (Anonymous)',
              impact: 'Excludes this evaluation from public counts, weighted scores, and owner feedback without deleting the record or allowing a replacement.',
              confirmLabel: 'Hide Evaluation',
              danger: true,
              endpoint: '/api/admin/evaluations/' + encodeURIComponent(ev.id) + '/hide',
              successMessage: 'Evaluation hidden and score calculations updated.',
            });
          });
          actions.appendChild(hideBtn);
        } else {
          const restoreBtn = document.createElement('button');
          restoreBtn.type = 'button';
          restoreBtn.className = 'btn btn-primary btn-xs';
          restoreBtn.textContent = 'Restore Evaluation';
          restoreBtn.addEventListener('click', function () {
            openActionModal({
              title: 'Restore Evaluation',
              subtitle: 'Evaluation #' + ev.id + ' on "' + ev.ideaTitle + '" (Anonymous)',
              impact: 'Re-includes this evaluation in public counts, weighted scores, and owner feedback.',
              confirmLabel: 'Restore Evaluation',
              danger: false,
              endpoint: '/api/admin/evaluations/' + encodeURIComponent(ev.id) + '/restore',
              successMessage: 'Evaluation restored and original scores included again.',
            });
          });
          actions.appendChild(restoreBtn);
        }

        const histBtn = document.createElement('button');
        histBtn.type = 'button';
        histBtn.className = 'btn btn-outline btn-xs';
        histBtn.textContent = 'History';
        histBtn.addEventListener('click', function () {
          openTargetHistoryModal(
            'Evaluation Moderation History',
            'Evaluation #' + ev.id + ' (Evaluator identity hidden)',
            '/api/admin/evaluations/' + encodeURIComponent(ev.id) + '/moderation-history'
          );
        });
        actions.appendChild(histBtn);
        card.appendChild(actions);

        list.appendChild(card);
      });

      list.hidden = false;
      if (state.evaluations.totalPages > 1) {
        pageInfo.textContent = 'Page ' + (state.evaluations.page + 1) + ' of ' + state.evaluations.totalPages;
        evalsPrevBtn.disabled = state.evaluations.page <= 0;
        evalsNextBtn.disabled = state.evaluations.page + 1 >= state.evaluations.totalPages;
        pagination.hidden = false;
      }
    } catch (_) {
      loading.hidden = true;
      showAlert(globalAlert, 'error', 'Unable to reach the server.');
    }
  }

  /* ---------------- 5. MODERATION HISTORY ---------------- */
  const historyTargetFilter = document.getElementById('history-target-filter');
  const historyActionFilter = document.getElementById('history-action-filter');
  const historyFilterBtn = document.getElementById('history-filter-btn');
  const historyPrevBtn = document.getElementById('history-prev-btn');
  const historyNextBtn = document.getElementById('history-next-btn');

  historyFilterBtn.addEventListener('click', function () {
    state.history.page = 0;
    loadGlobalHistory();
  });
  historyTargetFilter.addEventListener('change', function () {
    state.history.page = 0;
    loadGlobalHistory();
  });
  historyActionFilter.addEventListener('change', function () {
    state.history.page = 0;
    loadGlobalHistory();
  });
  historyPrevBtn.addEventListener('click', function () {
    if (state.history.page > 0) {
      state.history.page -= 1;
      loadGlobalHistory();
    }
  });
  historyNextBtn.addEventListener('click', function () {
    if (state.history.page + 1 < state.history.totalPages) {
      state.history.page += 1;
      loadGlobalHistory();
    }
  });

  async function loadGlobalHistory() {
    const loading = document.getElementById('history-loading');
    const empty = document.getElementById('history-empty');
    const wrap = document.getElementById('history-table-wrap');
    const body = document.getElementById('history-table-body');
    const pagination = document.getElementById('history-pagination');
    const pageInfo = document.getElementById('history-page-info');

    loading.hidden = false;
    empty.hidden = true;
    wrap.hidden = true;
    pagination.hidden = true;
    hideAlert(globalAlert);

    try {
      const params = new URLSearchParams({
        page: String(state.history.page),
        size: String(state.history.size),
        targetType: historyTargetFilter.value || 'ALL',
        actionType: historyActionFilter.value || 'ALL',
      });

      const response = await fetch('/api/admin/moderation-history?' + params.toString(), {
        credentials: 'same-origin',
      });
      const data = await response.json().catch(function () { return {}; });
      loading.hidden = true;

      if (!response.ok) {
        showAlert(globalAlert, 'error', data.message || 'Unable to load moderation history.');
        return;
      }

      const rows = Array.isArray(data.content) ? data.content : [];
      state.history.totalPages = data.totalPages || 0;
      body.textContent = '';

      if (rows.length === 0) {
        empty.hidden = false;
        return;
      }

      rows.forEach(function (entry) {
        const tr = document.createElement('tr');

        const tdDate = document.createElement('td');
        tdDate.textContent = formatDateTime(entry.createdAt);

        const tdAdmin = document.createElement('td');
        tdAdmin.textContent = (entry.adminName || 'Admin') + ' (#' + entry.adminId + ')';

        const tdAction = document.createElement('td');
        const actionBadge = document.createElement('span');
        actionBadge.className = 'badge badge-indigo';
        actionBadge.textContent = formatActionLabel(entry.actionType);
        tdAction.appendChild(actionBadge);

        const tdTarget = document.createElement('td');
        tdTarget.textContent = entry.targetType + ' #' + entry.targetId;

        const tdTransition = document.createElement('td');
        tdTransition.textContent = entry.previousStatus + ' -> ' + entry.newStatus;

        const tdReason = document.createElement('td');
        tdReason.textContent = entry.reason;

        tr.appendChild(tdDate);
        tr.appendChild(tdAdmin);
        tr.appendChild(tdAction);
        tr.appendChild(tdTarget);
        tr.appendChild(tdTransition);
        tr.appendChild(tdReason);
        body.appendChild(tr);
      });

      wrap.hidden = false;
      if (state.history.totalPages > 1) {
        pageInfo.textContent = 'Page ' + (state.history.page + 1) + ' of ' + state.history.totalPages;
        historyPrevBtn.disabled = state.history.page <= 0;
        historyNextBtn.disabled = state.history.page + 1 >= state.history.totalPages;
        pagination.hidden = false;
      }
    } catch (_) {
      loading.hidden = true;
      showAlert(globalAlert, 'error', 'Unable to reach the server.');
    }
  }

  /* ---------------- Bootstrap ---------------- */
  async function initAdminDashboard() {
    try {
      const meRes = await fetch('/api/auth/me', { credentials: 'same-origin' });
      if (meRes.ok) {
        state.currentAdmin = await meRes.json();
        if (navUserName) {
          navUserName.textContent = state.currentAdmin.fullName || 'Administrator';
        }
        if (navUserEmail) {
          navUserEmail.textContent = state.currentAdmin.email || '';
        }
        if (navUserRole) {
          navUserRole.textContent = state.currentAdmin.role === 'ADMIN' ? 'Administrator' : 'Member';
        }
        if (mobileUserName) {
          mobileUserName.textContent = state.currentAdmin.fullName || 'Administrator';
        }
      }
    } catch (_) {
      // Backend authorization still enforces ROLE_ADMIN on every /api/admin/** call.
    }
    loadOverview();
  }

  initAdminDashboard();
})();
