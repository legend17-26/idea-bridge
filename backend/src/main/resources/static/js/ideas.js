'use strict';

(function () {
  const pageType = document.body.getAttribute('data-page');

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
  const authOnlyItems = document.querySelectorAll('[data-auth-only]');
  const userOnlyItems = document.querySelectorAll('[data-user-only]');
  const adminOnlyItems = document.querySelectorAll('[data-admin-only]');
  const hideForAdminItems = document.querySelectorAll('[data-hide-for-admin]');

  let currentUser = null;

  /* ---------------- Shared Helpers ---------------- */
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
        // Handled by caller if offline.
      }
    }
    return token;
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

  function formatScore(value) {
    if (value === null || value === undefined || Number.isNaN(Number(value))) {
      return '—';
    }
    return Number(value).toFixed(2);
  }

  function createScoreSummaryBadge(idea) {
    const badge = document.createElement('span');
    if (idea.evaluationCount > 0 && idea.averageWeightedScore !== null && idea.averageWeightedScore !== undefined) {
      badge.className = 'score-chip score-chip-rated';
      const label = idea.evaluationCount === 1 ? '1 evaluation' : idea.evaluationCount + ' evaluations';
      badge.textContent = formatScore(idea.averageWeightedScore) + ' / 10 (' + label + ')';
    } else {
      badge.className = 'score-chip score-chip-empty';
      badge.textContent = 'Not evaluated yet';
    }
    return badge;
  }

  function showAlert(box, type, message) {
    if (!box) {
      return;
    }
    box.textContent = message;
    box.className = 'form-alert form-alert-' + type;
    box.hidden = false;
  }

  function hideAlert(box) {
    if (!box) {
      return;
    }
    box.textContent = '';
    box.hidden = true;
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
        errorEl.id = (form.id || 'form') + '-err-' + fieldName;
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

  function validateIdeaPayload(form, payload) {
    let valid = true;

    if (!payload.title || payload.title.length < 5 || payload.title.length > 150) {
      setFieldError(form, 'title', 'Idea title must be between 5 and 150 characters.');
      valid = false;
    }
    if (!payload.category) {
      setFieldError(form, 'category', 'Please select a category.');
      valid = false;
    }
    if (!payload.description || payload.description.length < 10 || payload.description.length > 2000) {
      setFieldError(form, 'description', 'Description must be between 10 and 2000 characters.');
      valid = false;
    }
    if (!payload.problemStatement || payload.problemStatement.length < 10 || payload.problemStatement.length > 2000) {
      setFieldError(form, 'problemStatement', 'Problem statement must be between 10 and 2000 characters.');
      valid = false;
    }
    if (!payload.proposedSolution || payload.proposedSolution.length < 10 || payload.proposedSolution.length > 2000) {
      setFieldError(form, 'proposedSolution', 'Proposed solution must be between 10 and 2000 characters.');
      valid = false;
    }
    if (!payload.expectedImpact || payload.expectedImpact.length < 10 || payload.expectedImpact.length > 2000) {
      setFieldError(form, 'expectedImpact', 'Expected impact must be between 10 and 2000 characters.');
      valid = false;
    }

    return valid;
  }

  /* ---------------- Mobile Navigation ---------------- */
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

  /* ---------------- Accessible Account Profile Dropdown ---------------- */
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

  /* ---------------- Auth Navigation ---------------- */
  function renderAuthNavigation(user) {
    const isAuthenticated = Boolean(user && user.fullName);
    const isAdmin = Boolean(isAuthenticated && user.role === 'ADMIN');
    authOnlyItems.forEach(function (el) {
      el.hidden = !isAuthenticated;
    });
    userOnlyItems.forEach(function (el) {
      el.hidden = !(isAuthenticated && !isAdmin);
    });
    adminOnlyItems.forEach(function (el) {
      el.hidden = !isAdmin;
    });
    hideForAdminItems.forEach(function (el) {
      el.hidden = isAdmin;
    });

    if (navGuestActions && navUserActions && navUserName) {
      navGuestActions.hidden = isAuthenticated;
      navUserActions.hidden = !isAuthenticated;
      navUserName.textContent = isAuthenticated ? user.fullName : '';
      if (navUserEmail) {
        navUserEmail.textContent = isAuthenticated && user.email ? user.email : '';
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
      mobileUserName.textContent = isAuthenticated ? user.fullName : '';
    }
  }

  async function fetchCurrentUser() {
    try {
      const response = await fetch('/api/auth/me', { credentials: 'same-origin' });
      if (response.ok) {
        currentUser = await response.json();
      } else {
        currentUser = null;
      }
    } catch (_) {
      currentUser = null;
    }
    renderAuthNavigation(currentUser);
    return currentUser;
  }

  async function handleLogout(button) {
    if (button) {
      button.disabled = true;
      button.textContent = 'Logging out...';
    }
    try {
      const csrfToken = await ensureCsrfToken();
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

  /* ---------------- Page A: Explore Ideas & Anonymous Evaluation ---------------- */
  function initExplorePage() {
    const searchForm = document.getElementById('explore-search-form');
    const searchInput = document.getElementById('explore-search-input');
    const clearBtn = document.getElementById('explore-clear-btn');
    const categoryButtons = document.querySelectorAll('[data-explore-category]');
    const summaryEl = document.getElementById('explore-summary');
    const loadingEl = document.getElementById('explore-loading');
    const errorEl = document.getElementById('explore-error');
    const emptyEl = document.getElementById('explore-empty');
    const emptyTextEl = document.getElementById('explore-empty-text');
    const resetBtn = document.getElementById('explore-reset-btn');
    const gridEl = document.getElementById('explore-ideas-grid');
    const paginationEl = document.getElementById('explore-pagination');
    const prevBtn = document.getElementById('page-prev-btn');
    const nextBtn = document.getElementById('page-next-btn');
    const pageInfoEl = document.getElementById('page-info');

    const detailModal = document.getElementById('idea-detail-modal');
    const detailClose = document.getElementById('detail-modal-close');
    const detailDone = document.getElementById('detail-modal-done');

    const evalSummaryCount = document.getElementById('eval-summary-count');
    const evalOverallScore = document.getElementById('eval-overall-score');
    const evalCriteriaBreakdown = document.getElementById('eval-criteria-breakdown');
    const evalStatusNotice = document.getElementById('eval-status-notice');
    const evalFormAlert = document.getElementById('eval-form-alert');
    const evalForm = document.getElementById('evaluation-form');
    const evalSubmitBtn = document.getElementById('eval-submit-btn');
    const evalLivePreview = document.getElementById('eval-live-preview');
    const evalFeedbackInput = document.getElementById('eval-feedback');
    const evalFeedbackCount = document.getElementById('eval-feedback-count');

    const state = {
      category: 'all',
      search: '',
      page: 0,
      size: 9,
      totalPages: 0,
      activeIdeaId: null,
    };

    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.get('category')) {
      state.category = urlParams.get('category');
    }
    if (urlParams.get('search')) {
      state.search = urlParams.get('search');
      if (searchInput) {
        searchInput.value = state.search;
      }
    }

    function syncCategoryPills() {
      categoryButtons.forEach(function (btn) {
        const isMatch = btn.getAttribute('data-explore-category') === state.category;
        btn.classList.toggle('is-active', isMatch);
        btn.setAttribute('aria-pressed', String(isMatch));
      });
    }

    function setCriterionBar(valueId, barId, scoreValue) {
      const textEl = document.getElementById(valueId);
      const barEl = document.getElementById(barId);
      if (!textEl || !barEl) {
        return;
      }
      if (scoreValue === null || scoreValue === undefined) {
        textEl.textContent = '—';
        barEl.style.width = '0%';
      } else {
        const num = Number(scoreValue);
        textEl.textContent = num.toFixed(2) + ' / 10';
        barEl.style.width = Math.max(0, Math.min(100, num * 10)) + '%';
      }
    }

    function renderPublicSummary(summary) {
      if (!summary || summary.evaluationCount <= 0) {
        evalSummaryCount.textContent = 'No evaluations submitted yet.';
        evalOverallScore.textContent = 'Not rated';
        evalCriteriaBreakdown.hidden = true;
        return;
      }

      const label = summary.evaluationCount === 1 ? '1 anonymous evaluation' : summary.evaluationCount + ' anonymous evaluations';
      evalSummaryCount.textContent = 'Based on ' + label + '.';
      evalOverallScore.textContent = formatScore(summary.averageWeightedScore) + ' / 10';
      setCriterionBar('eval-avg-originality', 'eval-bar-originality', summary.averageOriginality);
      setCriterionBar('eval-avg-feasibility', 'eval-bar-feasibility', summary.averageFeasibility);
      setCriterionBar('eval-avg-usefulness', 'eval-bar-usefulness', summary.averageUsefulness);
      setCriterionBar('eval-avg-impact', 'eval-bar-impact', summary.averageImpact);
      evalCriteriaBreakdown.hidden = false;
    }

    function showStatusNotice(message, includeLoginLink) {
      evalStatusNotice.textContent = '';
      const text = document.createElement('span');
      text.textContent = message;
      evalStatusNotice.appendChild(text);

      if (includeLoginLink) {
        const link = document.createElement('a');
        link.href = 'login.html';
        link.className = 'auth-link eval-status-link';
        link.textContent = 'Log in now';
        evalStatusNotice.appendChild(document.createTextNode(' '));
        evalStatusNotice.appendChild(link);
      }

      evalStatusNotice.hidden = false;
    }

    function updateLiveScorePreview() {
      const o = parseInt(evalForm.originalityScore.value, 10);
      const f = parseInt(evalForm.feasibilityScore.value, 10);
      const u = parseInt(evalForm.usefulnessScore.value, 10);
      const im = parseInt(evalForm.impactScore.value, 10);
      const allValid = [o, f, u, im].every(function (v) {
        return Number.isInteger(v) && v >= 1 && v <= 10;
      });
      if (!allValid) {
        evalLivePreview.textContent = '— / 10';
        return;
      }
      const preview = (o * 0.3 + f * 0.25 + u * 0.25 + im * 0.2).toFixed(2);
      evalLivePreview.textContent = preview + ' / 10';
    }

    ['originalityScore', 'feasibilityScore', 'usefulnessScore', 'impactScore'].forEach(function (fieldName) {
      const input = evalForm ? evalForm.querySelector('[name="' + fieldName + '"]') : null;
      if (input) {
        input.addEventListener('input', updateLiveScorePreview);
      }
    });

    if (evalFeedbackInput && evalFeedbackCount) {
      evalFeedbackInput.addEventListener('input', function () {
        evalFeedbackCount.textContent = String(evalFeedbackInput.value.length);
      });
    }

    async function loadEvaluationPanel(ideaId) {
      evalSummaryCount.textContent = 'Loading evaluation summary...';
      evalOverallScore.textContent = '—';
      evalCriteriaBreakdown.hidden = true;
      evalStatusNotice.hidden = true;
      evalForm.hidden = true;
      hideAlert(evalFormAlert);
      clearFieldErrors(evalForm);
      evalForm.reset();
      evalLivePreview.textContent = '— / 10';
      if (evalFeedbackCount) {
        evalFeedbackCount.textContent = '0';
      }

      try {
        const summaryRes = await fetch('/api/ideas/' + encodeURIComponent(ideaId) + '/evaluations', {
          credentials: 'same-origin',
        });
        if (summaryRes.ok) {
          const summary = await summaryRes.json();
          renderPublicSummary(summary);
        } else {
          evalSummaryCount.textContent = 'Unable to load evaluation summary.';
        }
      } catch (_) {
        evalSummaryCount.textContent = 'Unable to load evaluation summary.';
      }

      if (!currentUser) {
        showStatusNotice('Sign in to evaluate this idea anonymously.', true);
        return;
      }

      try {
        const statusRes = await fetch('/api/ideas/' + encodeURIComponent(ideaId) + '/evaluations/status', {
          credentials: 'same-origin',
        });
        if (statusRes.status === 401) {
          showStatusNotice('Sign in to evaluate this idea anonymously.', true);
          return;
        }
        if (!statusRes.ok) {
          showStatusNotice('Unable to verify evaluation eligibility right now.', false);
          return;
        }
        const status = await statusRes.json();
        if (status.canEvaluate) {
          evalForm.hidden = false;
        } else if (status.reason === 'ADMIN_MONITORING_ONLY') {
          showStatusNotice('Administrator accounts are monitoring-only and cannot submit evaluations.', false);
        } else if (status.reason === 'OWN_IDEA') {
          showStatusNotice('You submitted this idea. Self-evaluation is not allowed.', false);
        } else if (status.reason === 'ALREADY_EVALUATED') {
          showStatusNotice('You have already evaluated this idea. Each user may submit one evaluation per idea.', false);
        } else {
          showStatusNotice('Evaluation is currently unavailable for this idea.', false);
        }
      } catch (_) {
        showStatusNotice('Unable to verify evaluation eligibility right now.', false);
      }
    }

    function closeDetailModal() {
      if (detailModal) {
        closeAccessibleModal(detailModal);
      }
      state.activeIdeaId = null;
    }

    async function openIdeaDetail(ideaId) {
      try {
        const response = await fetch('/api/ideas/' + encodeURIComponent(ideaId), {
          credentials: 'same-origin',
        });
        if (!response.ok) {
          throw new Error('Could not load idea details.');
        }
        const idea = await response.json();
        state.activeIdeaId = idea.id;
        document.getElementById('detail-category').textContent = idea.category;
        document.getElementById('detail-modal-title').textContent = idea.title;
        document.getElementById('detail-date').textContent = 'Submitted on ' + formatDate(idea.createdAt);
        document.getElementById('detail-description').textContent = idea.description;
        document.getElementById('detail-problem').textContent = idea.problemStatement;
        document.getElementById('detail-solution').textContent = idea.proposedSolution;
        document.getElementById('detail-impact').textContent = idea.expectedImpact;
        openAccessibleModal(detailModal, detailClose);
        loadDetailStarRatingPanel(idea.id);
        loadEvaluationPanel(idea.id);
      } catch (err) {
        showAlert(errorEl, 'error', err.message || 'Unable to load idea details.');
      }
    }

    if (evalForm) {
      evalForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        if (!state.activeIdeaId) {
          return;
        }
        hideAlert(evalFormAlert);
        clearFieldErrors(evalForm);

        const fields = [
          { name: 'originalityScore', label: 'Originality' },
          { name: 'feasibilityScore', label: 'Feasibility' },
          { name: 'usefulnessScore', label: 'Usefulness' },
          { name: 'impactScore', label: 'Practical/Social Impact' },
        ];

        const payload = {};
        let hasError = false;

        fields.forEach(function (field) {
          const raw = evalForm[field.name].value.trim();
          const num = Number(raw);
          if (!raw || !Number.isInteger(num) || num < 1 || num > 10) {
            setFieldError(evalForm, field.name, field.label + ' score must be a whole number from 1 to 10.');
            hasError = true;
          } else {
            payload[field.name] = num;
          }
        });

        const feedbackVal = evalForm.feedback.value.trim();
        if (feedbackVal.length > 1500) {
          setFieldError(evalForm, 'feedback', 'Constructive feedback must not exceed 1500 characters.');
          hasError = true;
        } else {
          payload.feedback = feedbackVal;
        }

        if (hasError) {
          showAlert(evalFormAlert, 'error', 'Please enter whole-number scores between 1 and 10 for all criteria.');
          return;
        }

        evalSubmitBtn.disabled = true;
        evalSubmitBtn.textContent = 'Submitting evaluation...';

        try {
          const csrfToken = await ensureCsrfToken();
          const headers = { 'Content-Type': 'application/json' };
          if (csrfToken) {
            headers['X-XSRF-TOKEN'] = csrfToken;
          }

          const response = await fetch(
            '/api/ideas/' + encodeURIComponent(state.activeIdeaId) + '/evaluations',
            {
              method: 'POST',
              credentials: 'same-origin',
              headers: headers,
              body: JSON.stringify(payload),
            }
          );

          const data = await response.json().catch(function () {
            return {};
          });

          if (response.status === 201 || response.ok) {
            evalForm.hidden = true;
            showAlert(
              evalFormAlert,
              'success',
              'Evaluation submitted! Backend-calculated weighted score: ' + formatScore(data.weightedScore) + ' / 10.'
            );
            showStatusNotice('Thank you! You have evaluated this idea anonymously.', false);

            // Refresh summary and Explore grid scores
            const summaryRes = await fetch('/api/ideas/' + encodeURIComponent(state.activeIdeaId) + '/evaluations', {
              credentials: 'same-origin',
            });
            if (summaryRes.ok) {
              renderPublicSummary(await summaryRes.json());
            }
            loadIdeas();
            return;
          }

          if (data.errors) {
            Object.keys(data.errors).forEach(function (field) {
              setFieldError(evalForm, field, data.errors[field]);
            });
          }
          showAlert(evalFormAlert, 'error', data.message || 'Unable to submit evaluation.');
        } catch (_) {
          showAlert(evalFormAlert, 'error', 'Unable to reach the server. Please verify the application is running.');
        } finally {
          evalSubmitBtn.disabled = false;
          evalSubmitBtn.textContent = 'Submit Anonymous Evaluation';
        }
      });
    }

    if (detailClose) {
      detailClose.addEventListener('click', closeDetailModal);
    }
    if (detailDone) {
      detailDone.addEventListener('click', closeDetailModal);
    }
    if (detailModal) {
      detailModal.addEventListener('click', function (event) {
        if (event.target === detailModal) {
          closeDetailModal();
        }
      });
    }

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && detailModal && !detailModal.hidden) {
        closeDetailModal();
      }
    });

    /* -------- Independent Anonymous 1-5 Star Rating Helpers -------- */
    function formatStarAverage(avg) {
      if (avg === null || avg === undefined || Number.isNaN(Number(avg))) {
        return null;
      }
      return Number(avg).toFixed(1);
    }

    function buildStarSvg(filled) {
      const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
      svg.setAttribute('viewBox', '0 0 24 24');
      svg.setAttribute('width', '18');
      svg.setAttribute('height', '18');
      svg.setAttribute('aria-hidden', 'true');
      svg.classList.add('star-svg', filled ? 'is-filled' : 'is-empty');
      const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
      path.setAttribute(
        'd',
        'M12 2.5l2.92 5.92 6.53.95-4.72 4.6 1.11 6.5L12 17.4l-5.84 3.07 1.11-6.5-4.72-4.6 6.53-.95L12 2.5z'
      );
      svg.appendChild(path);
      return svg;
    }

    function renderAverageStarIcons(container, averageRating) {
      if (!container) {
        return;
      }
      container.textContent = '';
      const rounded = averageRating !== null && averageRating !== undefined ? Math.round(Number(averageRating)) : 0;
      for (let i = 1; i <= 5; i += 1) {
        container.appendChild(buildStarSvg(i <= rounded));
      }
    }

    function formatRatingCountLabel(count) {
      if (!count || count <= 0) {
        return 'No ratings yet';
      }
      return count === 1 ? '1 rating' : count + ' ratings';
    }

    async function submitStarRatingRequest(ideaId, ratingValue, isUpdate) {
      const csrfToken = await ensureCsrfToken();
      const headers = { 'Content-Type': 'application/json' };
      if (csrfToken) {
        headers['X-XSRF-TOKEN'] = csrfToken;
      }
      const response = await fetch('/api/ideas/' + encodeURIComponent(ideaId) + '/ratings', {
        method: isUpdate ? 'PUT' : 'POST',
        credentials: 'same-origin',
        headers: headers,
        body: JSON.stringify({ rating: ratingValue }),
      });
      const data = await response.json().catch(function () {
        return {};
      });
      return { ok: response.ok, status: response.status, data: data };
    }

    function renderInteractiveStarGroup(container, options) {
      container.textContent = '';
      const currentSelected = options.userRating || 0;
      const canRate = Boolean(options.canRate);
      const buttons = [];

      function paintStars(hoverValue) {
        const activeVal = hoverValue > 0 ? hoverValue : currentSelected;
        buttons.forEach(function (btn, idx) {
          const starVal = idx + 1;
          btn.classList.toggle('is-active', starVal <= activeVal);
          btn.classList.toggle('is-hover', hoverValue > 0 && starVal <= hoverValue);
        });
      }

      for (let star = 1; star <= 5; star += 1) {
        (function (starValue) {
          const btn = document.createElement('button');
          btn.type = 'button';
          btn.className = 'star-rate-btn';
          btn.setAttribute('role', 'radio');
          btn.setAttribute('aria-checked', String(currentSelected === starValue));
          btn.setAttribute('aria-label', 'Rate ' + starValue + ' out of 5 stars');
          btn.setAttribute('tabindex', (currentSelected === starValue || (currentSelected === 0 && starValue === 1)) ? '0' : '-1');
          btn.disabled = !canRate;
          btn.appendChild(buildStarSvg(starValue <= currentSelected));

          if (canRate) {
            btn.addEventListener('mouseenter', function () {
              paintStars(starValue);
            });
            btn.addEventListener('focus', function () {
              paintStars(starValue);
            });
            btn.addEventListener('click', function () {
              btn.classList.add('is-pop');
              window.setTimeout(function () {
                btn.classList.remove('is-pop');
              }, 260);
              options.onSelect(starValue);
            });
            btn.addEventListener('keydown', function (event) {
              let nextIdx = null;
              if (event.key === 'ArrowRight' || event.key === 'ArrowUp') {
                nextIdx = Math.min(4, starValue);
              } else if (event.key === 'ArrowLeft' || event.key === 'ArrowDown') {
                nextIdx = Math.max(0, starValue - 2);
              } else if (event.key === 'Home') {
                nextIdx = 0;
              } else if (event.key === 'End') {
                nextIdx = 4;
              }
              if (nextIdx !== null) {
                event.preventDefault();
                buttons.forEach(function (b, i) {
                  b.setAttribute('tabindex', i === nextIdx ? '0' : '-1');
                });
                buttons[nextIdx].focus();
              }
            });
          }

          buttons.push(btn);
          container.appendChild(btn);
        })(star);
      }

      container.addEventListener('mouseleave', function () {
        paintStars(0);
      });
      paintStars(0);
    }

    async function loadDetailStarRatingPanel(ideaId) {
      const avgEl = document.getElementById('detail-star-avg');
      const countEl = document.getElementById('detail-star-count');
      const displayEl = document.getElementById('detail-star-display');
      const controlsEl = document.getElementById('detail-star-controls');
      const feedbackEl = document.getElementById('detail-star-feedback');
      if (!avgEl || !countEl || !controlsEl || !feedbackEl) {
        return;
      }

      avgEl.textContent = '—';
      countEl.textContent = 'Loading ratings...';
      feedbackEl.textContent = '';
      feedbackEl.className = 'star-rating-feedback';
      controlsEl.textContent = '';

      try {
        const res = await fetch('/api/ideas/' + encodeURIComponent(ideaId) + '/ratings', {
          credentials: 'same-origin',
        });
        if (!res.ok) {
          countEl.textContent = 'Unable to load ratings.';
          return;
        }
        const summary = await res.json();
        updateDetailStarUi(ideaId, summary);
      } catch (_) {
        countEl.textContent = 'Unable to load ratings.';
      }
    }

    function updateDetailStarUi(ideaId, summary) {
      const avgEl = document.getElementById('detail-star-avg');
      const countEl = document.getElementById('detail-star-count');
      const controlsEl = document.getElementById('detail-star-controls');
      const feedbackEl = document.getElementById('detail-star-feedback');

      const formattedAvg = formatStarAverage(summary.averageRating);
      avgEl.textContent = formattedAvg ? formattedAvg + ' / 5.0' : '—';
      countEl.textContent = formatRatingCountLabel(summary.ratingCount);

      if (summary.reason === 'RATINGS_UNAVAILABLE') {
        feedbackEl.textContent = 'Star ratings are temporarily unavailable until database migration V005 is applied.';
      } else if (summary.reason === 'UNAUTHENTICATED') {
        feedbackEl.textContent = 'Log in to rate this idea from 1 to 5 stars.';
      } else if (summary.reason === 'ADMIN_MONITORING_ONLY') {
        feedbackEl.textContent = 'Administrator accounts are monitoring-only and cannot rate ideas.';
      } else if (summary.reason === 'SELF_RATING_NOT_ALLOWED') {
        feedbackEl.textContent = 'You submitted this idea. Self-rating is not allowed.';
      } else if (summary.userRating) {
        feedbackEl.textContent = 'Your rating: ' + summary.userRating + ' / 5 stars. Click any star to update.';
      } else {
        feedbackEl.textContent = 'Select a star (1–5) to submit your anonymous rating.';
      }

      async function handleDetailStarSelect(starValue) {
        feedbackEl.textContent = 'Saving your rating...';
        feedbackEl.className = 'star-rating-feedback';
        try {
          const result = await submitStarRatingRequest(ideaId, starValue, Boolean(summary.userRating));
          if (result.ok) {
            feedbackEl.textContent = result.data.message || 'Your anonymous star rating has been saved.';
            feedbackEl.className = 'star-rating-feedback is-success';
            summary.userRating = result.data.userRating;
            summary.averageRating = result.data.averageRating;
            summary.ratingCount = result.data.ratingCount;
            summary.reason = 'CAN_UPDATE';
            const newAvg = formatStarAverage(summary.averageRating);
            avgEl.textContent = newAvg ? newAvg + ' / 5.0' : '—';
            countEl.textContent = formatRatingCountLabel(summary.ratingCount);
            renderInteractiveStarGroup(controlsEl, {
              userRating: summary.userRating,
              canRate: true,
              onSelect: handleDetailStarSelect,
            });
            loadIdeas();
          } else {
            feedbackEl.textContent = result.data.message || 'Unable to save rating right now.';
            feedbackEl.className = 'star-rating-feedback is-error';
          }
        } catch (_) {
          feedbackEl.textContent = 'Unable to reach the server. Please try again.';
          feedbackEl.className = 'star-rating-feedback is-error';
        }
      }

      const displayRating = summary.canRate
        ? (summary.userRating || 0)
        : (summary.averageRating !== null && summary.averageRating !== undefined
            ? Math.round(Number(summary.averageRating))
            : 0);

      renderInteractiveStarGroup(controlsEl, {
        userRating: displayRating,
        canRate: summary.canRate,
        onSelect: handleDetailStarSelect,
      });
    }

    function formatCardStarSummaryText(averageRating, ratingCount) {
      const formattedAvg = formatStarAverage(averageRating);
      return formattedAvg
        ? formattedAvg + ' ★ (' + formatRatingCountLabel(ratingCount) + ')'
        : 'No star ratings yet';
    }

    function createCardStarRatingBlock(idea, userRatingsMap) {
      const block = document.createElement('div');
      block.className = 'card-star-rating';

      const singleRow = document.createElement('div');
      singleRow.className = 'card-star-single-row';

      const controls = document.createElement('div');
      controls.className = 'star-rating-interactive star-rating-compact';
      controls.setAttribute('role', 'radiogroup');
      controls.setAttribute('aria-label', 'Rate ' + idea.title + ' from 1 to 5 stars');

      const meta = document.createElement('span');
      meta.className = 'card-star-meta';
      meta.textContent = formatCardStarSummaryText(idea.averageStarRating, idea.starRatingCount);

      singleRow.appendChild(controls);
      singleRow.appendChild(meta);
      block.appendChild(singleRow);

      const isRegularUser = Boolean(currentUser && currentUser.role !== 'ADMIN');
      let cardUserRating = isRegularUser && userRatingsMap && userRatingsMap[idea.id]
        ? Number(userRatingsMap[idea.id])
        : 0;

      if (isRegularUser) {
        const statusLine = document.createElement('span');
        statusLine.className = 'card-star-status';
        statusLine.setAttribute('aria-live', 'polite');

        function bindControls() {
          renderInteractiveStarGroup(controls, {
            userRating: cardUserRating,
            canRate: true,
            onSelect: async function (starValue) {
              statusLine.textContent = 'Saving...';
              statusLine.className = 'card-star-status';
              try {
                const res = await submitStarRatingRequest(idea.id, starValue, cardUserRating > 0);
                if (res.ok) {
                  cardUserRating = res.data.userRating;
                  meta.textContent = formatCardStarSummaryText(res.data.averageRating, res.data.ratingCount);
                  statusLine.textContent = res.data.updated
                    ? 'Updated to ' + cardUserRating + '★'
                    : 'Rated ' + cardUserRating + '★';
                  statusLine.className = 'card-star-status is-success';
                  bindControls();
                } else {
                  statusLine.textContent = res.data.message || 'Unable to save rating.';
                  statusLine.className = 'card-star-status is-error';
                }
              } catch (_) {
                statusLine.textContent = 'Network error.';
                statusLine.className = 'card-star-status is-error';
              }
            },
          });
        }

        bindControls();
        block.appendChild(statusLine);
      } else {
        const avgRounded = idea.averageStarRating !== null && idea.averageStarRating !== undefined
          ? Math.round(Number(idea.averageStarRating))
          : 0;
        renderInteractiveStarGroup(controls, {
          userRating: avgRounded,
          canRate: false,
          onSelect: function () {},
        });
      }

      return block;
    }

    function createPublicIdeaCard(idea, userRatingsMap) {
      const card = document.createElement('article');
      card.className = 'idea-card';

      const top = document.createElement('div');
      top.className = 'idea-card-top';

      const catBadge = document.createElement('span');
      catBadge.className = 'badge badge-indigo';
      catBadge.textContent = idea.category;

      const dateSpan = document.createElement('span');
      dateSpan.className = 'idea-date';
      dateSpan.textContent = formatDate(idea.createdAt);

      top.appendChild(catBadge);
      top.appendChild(dateSpan);

      const title = document.createElement('h2');
      title.className = 'idea-title';
      title.textContent = idea.title;

      const summary = document.createElement('p');
      summary.className = 'idea-summary';
      summary.textContent = idea.description;

      const starBlock = createCardStarRatingBlock(idea);

      const scoreRow = document.createElement('div');
      scoreRow.className = 'idea-score-row';
      scoreRow.appendChild(createScoreSummaryBadge(idea));

      const footer = document.createElement('div');
      footer.className = 'idea-footer';

      const anon = document.createElement('span');
      anon.className = 'idea-author';
      anon.textContent = 'Submitted Anonymously';

      const viewBtn = document.createElement('button');
      viewBtn.type = 'button';
      viewBtn.className = 'btn btn-outline btn-sm';
      viewBtn.textContent = currentUser && currentUser.role === 'ADMIN' ? 'Inspect Idea' : 'View & Evaluate';
      viewBtn.addEventListener('click', function () {
        openIdeaDetail(idea.id);
      });

      footer.appendChild(anon);
      footer.appendChild(viewBtn);

      card.appendChild(top);
      card.appendChild(title);
      card.appendChild(summary);
      card.appendChild(starBlock);
      card.appendChild(scoreRow);
      card.appendChild(footer);
      return card;
    }

    async function loadIdeas() {
      syncCategoryPills();
      hideAlert(errorEl);
      loadingEl.hidden = false;
      emptyEl.hidden = true;
      gridEl.hidden = true;
      paginationEl.hidden = true;
      clearBtn.hidden = !state.search;

      const params = new URLSearchParams();
      params.set('page', String(state.page));
      params.set('size', String(state.size));
      if (state.category && state.category !== 'all') {
        params.set('category', state.category);
      }
      if (state.search) {
        params.set('search', state.search);
      }

      try {
        const response = await fetch('/api/ideas?' + params.toString(), {
          credentials: 'same-origin',
        });
        const data = await response.json().catch(function () {
          return {};
        });

        if (!response.ok) {
          throw new Error(data.message || 'Failed to load ideas.');
        }

        loadingEl.hidden = true;
        gridEl.innerHTML = '';

        const items = Array.isArray(data.content) ? data.content : [];
        state.totalPages = data.totalPages || 0;

        const hasFilters = state.category !== 'all' || Boolean(state.search);
        summaryEl.textContent =
          'Showing ' + items.length + ' of ' + (data.totalElements || 0) + ' community idea(s).';

        if (items.length === 0) {
          emptyTextEl.textContent = hasFilters
            ? 'No ideas matched your current search or category filter.'
            : 'No community ideas have been submitted yet. Be the first to share an innovative concept!';
          resetBtn.hidden = !hasFilters;
          emptyEl.hidden = false;
          return;
        }

        let userRatingsMap = {};
        if (currentUser && currentUser.role !== 'ADMIN') {
          try {
            const idsParam = items.map(function (i) { return i.id; }).join(',');
            const myRatingsRes = await fetch('/api/ideas/ratings/my?ideaIds=' + encodeURIComponent(idsParam), {
              credentials: 'same-origin',
            });
            if (myRatingsRes.ok) {
              userRatingsMap = await myRatingsRes.json();
            }
          } catch (_) {
            userRatingsMap = {};
          }
        }

        items.forEach(function (idea) {
          gridEl.appendChild(createPublicIdeaCard(idea, userRatingsMap));
        });
        gridEl.hidden = false;
        if (window.IdeaBridgeAnimations && typeof window.IdeaBridgeAnimations.animateIdeaCards === 'function') {
          window.IdeaBridgeAnimations.animateIdeaCards('#explore-ideas-grid');
        }

        if (state.totalPages > 1) {
          pageInfoEl.textContent = 'Page ' + (state.page + 1) + ' of ' + state.totalPages;
          prevBtn.disabled = state.page <= 0;
          nextBtn.disabled = state.page + 1 >= state.totalPages;
          paginationEl.hidden = false;
        }
      } catch (err) {
        loadingEl.hidden = true;
        showAlert(errorEl, 'error', err.message || 'Unable to load community ideas right now.');
      }
    }

    if (searchForm) {
      searchForm.addEventListener('submit', function (event) {
        event.preventDefault();
        state.search = searchInput.value.trim();
        state.page = 0;
        loadIdeas();
      });
    }

    if (clearBtn) {
      clearBtn.addEventListener('click', function () {
        searchInput.value = '';
        state.search = '';
        state.page = 0;
        loadIdeas();
      });
    }

    if (resetBtn) {
      resetBtn.addEventListener('click', function () {
        searchInput.value = '';
        state.search = '';
        state.category = 'all';
        state.page = 0;
        loadIdeas();
      });
    }

    categoryButtons.forEach(function (btn) {
      btn.addEventListener('click', function () {
        state.category = btn.getAttribute('data-explore-category') || 'all';
        state.page = 0;
        loadIdeas();
      });
    });

    if (prevBtn) {
      prevBtn.addEventListener('click', function () {
        if (state.page > 0) {
          state.page -= 1;
          loadIdeas();
        }
      });
    }

    if (nextBtn) {
      nextBtn.addEventListener('click', function () {
        if (state.page + 1 < state.totalPages) {
          state.page += 1;
          loadIdeas();
        }
      });
    }

    loadIdeas();
  }

  /* ---------------- Page B: Submit Idea ---------------- */
  function initSubmitPage(user) {
    const loadingEl = document.getElementById('submit-auth-loading');
    const authRequiredEl = document.getElementById('submit-auth-required');
    const formCard = document.getElementById('submit-form-card');
    const form = document.getElementById('submit-idea-form');
    const alertBox = document.getElementById('submit-alert');
    const submitBtn = document.getElementById('submit-idea-btn');

    loadingEl.hidden = true;

    if (!user) {
      authRequiredEl.hidden = false;
      return;
    }

    if (user.role === 'ADMIN') {
      authRequiredEl.hidden = false;
      authRequiredEl.innerHTML =
        '<h2>Administrator Monitoring-Only Account</h2>' +
        '<p>Administrator accounts oversee platform moderation and cannot submit ideas as ordinary users.</p>' +
        '<div class="state-actions">' +
        '<a href="admin-dashboard.html" class="btn btn-primary">Go to Admin Dashboard</a>' +
        '<a href="explore.html" class="btn btn-outline">Monitor Ideas</a>' +
        '</div>';
      return;
    }

    formCard.hidden = false;

    form.addEventListener('submit', async function (event) {
      event.preventDefault();
      hideAlert(alertBox);
      clearFieldErrors(form);

      const payload = {
        title: form.title.value.trim(),
        category: form.category.value.trim(),
        description: form.description.value.trim(),
        problemStatement: form.problemStatement.value.trim(),
        proposedSolution: form.proposedSolution.value.trim(),
        expectedImpact: form.expectedImpact.value.trim(),
      };

      if (!validateIdeaPayload(form, payload)) {
        showAlert(alertBox, 'error', 'Please correct the highlighted fields before submitting.');
        return;
      }

      submitBtn.disabled = true;
      submitBtn.textContent = 'Submitting idea...';

      try {
        const csrfToken = await ensureCsrfToken();
        const headers = { 'Content-Type': 'application/json' };
        if (csrfToken) {
          headers['X-XSRF-TOKEN'] = csrfToken;
        }

        const response = await fetch('/api/ideas', {
          method: 'POST',
          credentials: 'same-origin',
          headers: headers,
          body: JSON.stringify(payload),
        });

        const data = await response.json().catch(function () {
          return {};
        });

        if (response.status === 201 || response.ok) {
          form.reset();
          showAlert(
            alertBox,
            'success',
            'Your idea "' + (data.title || payload.title) + '" has been submitted! It is now visible anonymously in Explore Ideas.'
          );
          return;
        }

        if (response.status === 401) {
          showAlert(alertBox, 'error', 'Your session expired. Please log in again.');
          return;
        }

        if (data.errors) {
          Object.keys(data.errors).forEach(function (field) {
            setFieldError(form, field, data.errors[field]);
          });
        }
        showAlert(alertBox, 'error', data.message || 'Could not submit your idea. Please check the form.');
      } catch (_) {
        showAlert(alertBox, 'error', 'Unable to reach the server. Please verify the application is running.');
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = 'Submit Idea';
      }
    });
  }

  /* ---------------- Page C: My Ideas & Owner-Only Private Feedback ---------------- */
  function initMyIdeasPage(user) {
    const loadingEl = document.getElementById('my-auth-loading');
    const authRequiredEl = document.getElementById('my-auth-required');
    const emptyEl = document.getElementById('my-ideas-empty');
    const errorStateEl = document.getElementById('my-ideas-error');
    const errorStateTextEl = document.getElementById('my-ideas-error-text');
    const retryBtn = document.getElementById('my-ideas-retry-btn');
    const gridEl = document.getElementById('my-ideas-grid');
    const pageAlert = document.getElementById('my-ideas-alert');

    const editModal = document.getElementById('edit-idea-modal');
    const editClose = document.getElementById('edit-modal-close');
    const editCancel = document.getElementById('edit-cancel-btn');
    const editForm = document.getElementById('edit-idea-form');
    const editAlert = document.getElementById('edit-alert');
    const editSaveBtn = document.getElementById('edit-save-btn');

    const deleteModal = document.getElementById('delete-idea-modal');
    const deleteClose = document.getElementById('delete-modal-close');
    const deleteCancel = document.getElementById('delete-cancel-btn');
    const deleteConfirmBtn = document.getElementById('delete-confirm-btn');
    const deleteTitleEl = document.getElementById('delete-idea-title');

    const feedbackModal = document.getElementById('owner-feedback-modal');
    const feedbackClose = document.getElementById('feedback-modal-close');
    const feedbackDone = document.getElementById('feedback-modal-done');
    const feedbackSubtitle = document.getElementById('feedback-modal-subtitle');
    const ownerSummaryBox = document.getElementById('owner-summary-box');
    const ownerSummaryCount = document.getElementById('owner-summary-count');
    const ownerOverallScore = document.getElementById('owner-overall-score');
    const ownerCriteriaPills = document.getElementById('owner-criteria-pills');
    const ownerFeedbackAlert = document.getElementById('owner-feedback-alert');
    const ownerFeedbackLoading = document.getElementById('owner-feedback-loading');
    const ownerFeedbackEmpty = document.getElementById('owner-feedback-empty');
    const ownerFeedbackList = document.getElementById('owner-feedback-list');
    const feedbackPagination = document.getElementById('owner-feedback-pagination');
    const feedbackPrevBtn = document.getElementById('feedback-prev-btn');
    const feedbackNextBtn = document.getElementById('feedback-next-btn');
    const feedbackPageInfo = document.getElementById('feedback-page-info');

    let pendingDeleteId = null;
    const feedbackState = {
      ideaId: null,
      page: 0,
      size: 5,
      totalPages: 0,
    };

    if (!user) {
      loadingEl.hidden = true;
      authRequiredEl.hidden = false;
      return;
    }

    if (user.role === 'ADMIN') {
      loadingEl.hidden = true;
      authRequiredEl.hidden = false;
      authRequiredEl.innerHTML =
        '<h2>Administrator Monitoring-Only Account</h2>' +
        '<p>Administrator accounts manage community moderation and do not maintain personal idea submissions.</p>' +
        '<div class="state-actions">' +
        '<a href="admin-dashboard.html" class="btn btn-primary">Go to Admin Dashboard</a>' +
        '<a href="explore.html" class="btn btn-outline">Monitor Ideas</a>' +
        '</div>';
      return;
    }

    function closeEditModal() {
      closeAccessibleModal(editModal);
      hideAlert(editAlert);
      clearFieldErrors(editForm);
    }

    function openEditModal(idea) {
      hideAlert(editAlert);
      clearFieldErrors(editForm);
      document.getElementById('edit-idea-id').value = idea.id;
      document.getElementById('edit-title').value = idea.title;
      document.getElementById('edit-category').value = idea.category;
      document.getElementById('edit-description').value = idea.description;
      document.getElementById('edit-problem').value = idea.problemStatement;
      document.getElementById('edit-solution').value = idea.proposedSolution;
      document.getElementById('edit-impact').value = idea.expectedImpact;
      openAccessibleModal(editModal, document.getElementById('edit-title'));
    }

    function closeDeleteModal() {
      pendingDeleteId = null;
      closeAccessibleModal(deleteModal);
    }

    function openDeleteModal(idea) {
      pendingDeleteId = idea.id;
      deleteTitleEl.textContent = '"' + idea.title + '"';
      openAccessibleModal(deleteModal, deleteCancel);
    }

    function closeFeedbackModal() {
      closeAccessibleModal(feedbackModal);
      feedbackState.ideaId = null;
    }

    function createFeedbackItemCard(item) {
      const card = document.createElement('article');
      card.className = 'feedback-item-card';

      const headerRow = document.createElement('div');
      headerRow.className = 'feedback-item-header';

      const anonLabel = document.createElement('span');
      anonLabel.className = 'feedback-anon-label';
      anonLabel.textContent = 'Anonymous Evaluator';

      const rightMeta = document.createElement('div');
      rightMeta.className = 'feedback-item-meta';

      const scoreBadge = document.createElement('span');
      scoreBadge.className = 'badge badge-indigo';
      scoreBadge.textContent = 'Weighted: ' + formatScore(item.weightedScore) + ' / 10';

      const dateText = document.createElement('span');
      dateText.className = 'idea-date';
      dateText.textContent = formatDate(item.createdAt);

      rightMeta.appendChild(scoreBadge);
      rightMeta.appendChild(dateText);
      headerRow.appendChild(anonLabel);
      headerRow.appendChild(rightMeta);

      const scoresStrip = document.createElement('div');
      scoresStrip.className = 'feedback-scores-strip';
      [
        'Originality: ' + item.originalityScore + '/10',
        'Feasibility: ' + item.feasibilityScore + '/10',
        'Usefulness: ' + item.usefulnessScore + '/10',
        'Impact: ' + item.impactScore + '/10',
      ].forEach(function (label) {
        const pill = document.createElement('span');
        pill.className = 'criterion-mini-pill';
        pill.textContent = label;
        scoresStrip.appendChild(pill);
      });

      const body = document.createElement('p');
      if (item.feedback && item.feedback.trim().length > 0) {
        body.className = 'feedback-comment-text';
        body.textContent = item.feedback;
      } else {
        body.className = 'feedback-comment-empty';
        body.textContent = 'No written comment provided (numerical rating only).';
      }

      card.appendChild(headerRow);
      card.appendChild(scoresStrip);
      card.appendChild(body);
      return card;
    }

    async function loadOwnerFeedbackPage() {
      if (!feedbackState.ideaId) {
        return;
      }
      hideAlert(ownerFeedbackAlert);
      ownerFeedbackLoading.hidden = false;
      ownerFeedbackEmpty.hidden = true;
      ownerFeedbackList.hidden = true;
      feedbackPagination.hidden = true;

      try {
        const params = new URLSearchParams({
          page: String(feedbackState.page),
          size: String(feedbackState.size),
        });
        const response = await fetch(
          '/api/ideas/' + encodeURIComponent(feedbackState.ideaId) + '/evaluations/feedback?' + params.toString(),
          { credentials: 'same-origin' }
        );
        const data = await response.json().catch(function () {
          return {};
        });

        ownerFeedbackLoading.hidden = true;

        if (!response.ok) {
          showAlert(ownerFeedbackAlert, 'error', data.message || 'Unable to load feedback for this idea.');
          return;
        }

        const items = Array.isArray(data.content) ? data.content : [];
        feedbackState.totalPages = data.totalPages || 0;
        ownerFeedbackList.textContent = '';

        if (items.length === 0) {
          ownerFeedbackEmpty.hidden = false;
          return;
        }

        items.forEach(function (item) {
          ownerFeedbackList.appendChild(createFeedbackItemCard(item));
        });
        ownerFeedbackList.hidden = false;

        if (feedbackState.totalPages > 1) {
          feedbackPageInfo.textContent = 'Page ' + (feedbackState.page + 1) + ' of ' + feedbackState.totalPages;
          feedbackPrevBtn.disabled = feedbackState.page <= 0;
          feedbackNextBtn.disabled = feedbackState.page + 1 >= feedbackState.totalPages;
          feedbackPagination.hidden = false;
        }
      } catch (_) {
        ownerFeedbackLoading.hidden = true;
        showAlert(ownerFeedbackAlert, 'error', 'Unable to reach the server.');
      }
    }

    async function openFeedbackModal(idea) {
      feedbackState.ideaId = idea.id;
      feedbackState.page = 0;
      feedbackSubtitle.textContent = 'Idea: ' + idea.title + ' (evaluator identities are hidden)';
      ownerSummaryBox.hidden = true;
      openAccessibleModal(feedbackModal, feedbackClose);

      // Load aggregate summary
      try {
        const summaryRes = await fetch('/api/ideas/' + encodeURIComponent(idea.id) + '/evaluations', {
          credentials: 'same-origin',
        });
        if (summaryRes.ok) {
          const summary = await summaryRes.json();
          if (summary.evaluationCount > 0) {
            const countLabel = summary.evaluationCount === 1 ? '1 anonymous evaluation' : summary.evaluationCount + ' anonymous evaluations';
            ownerSummaryCount.textContent = 'Aggregated from ' + countLabel + '.';
            ownerOverallScore.textContent = formatScore(summary.averageWeightedScore) + ' / 10';
            ownerCriteriaPills.textContent = '';
            [
              'Originality: ' + formatScore(summary.averageOriginality),
              'Feasibility: ' + formatScore(summary.averageFeasibility),
              'Usefulness: ' + formatScore(summary.averageUsefulness),
              'Impact: ' + formatScore(summary.averageImpact),
            ].forEach(function (text) {
              const span = document.createElement('span');
              span.className = 'criterion-mini-pill';
              span.textContent = text;
              ownerCriteriaPills.appendChild(span);
            });
            ownerSummaryBox.hidden = false;
          }
        }
      } catch (_) {
        // Summary failure does not block loading feedback list.
      }

      loadOwnerFeedbackPage();
    }

    editClose.addEventListener('click', closeEditModal);
    editCancel.addEventListener('click', closeEditModal);
    editModal.addEventListener('click', function (event) {
      if (event.target === editModal) {
        closeEditModal();
      }
    });

    deleteClose.addEventListener('click', closeDeleteModal);
    deleteCancel.addEventListener('click', closeDeleteModal);
    deleteModal.addEventListener('click', function (event) {
      if (event.target === deleteModal) {
        closeDeleteModal();
      }
    });

    feedbackClose.addEventListener('click', closeFeedbackModal);
    feedbackDone.addEventListener('click', closeFeedbackModal);
    feedbackModal.addEventListener('click', function (event) {
      if (event.target === feedbackModal) {
        closeFeedbackModal();
      }
    });

    feedbackPrevBtn.addEventListener('click', function () {
      if (feedbackState.page > 0) {
        feedbackState.page -= 1;
        loadOwnerFeedbackPage();
      }
    });

    feedbackNextBtn.addEventListener('click', function () {
      if (feedbackState.page + 1 < feedbackState.totalPages) {
        feedbackState.page += 1;
        loadOwnerFeedbackPage();
      }
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape') {
        if (!editModal.hidden) {
          closeEditModal();
        }
        if (!deleteModal.hidden) {
          closeDeleteModal();
        }
        if (!feedbackModal.hidden) {
          closeFeedbackModal();
        }
      }
    });

    function createOwnedIdeaCard(idea) {
      const card = document.createElement('article');
      card.className = 'idea-card';

      const top = document.createElement('div');
      top.className = 'idea-card-top';

      const catBadge = document.createElement('span');
      catBadge.className = 'badge badge-indigo';
      catBadge.textContent = idea.category;

      const dateSpan = document.createElement('span');
      dateSpan.className = 'idea-date';
      dateSpan.textContent = 'Created ' + formatDate(idea.createdAt);

      top.appendChild(catBadge);
      top.appendChild(dateSpan);

      const title = document.createElement('h2');
      title.className = 'idea-title';
      title.textContent = idea.title;

      const summary = document.createElement('p');
      summary.className = 'idea-summary';
      summary.textContent = idea.description;

      const scoreRow = document.createElement('div');
      scoreRow.className = 'idea-score-row';
      scoreRow.appendChild(createScoreSummaryBadge(idea));

      const isHiddenByModerator = idea.moderationStatus === 'HIDDEN';
      if (isHiddenByModerator) {
        const hiddenBadge = document.createElement('span');
        hiddenBadge.className = 'badge badge-status-restricted';
        hiddenBadge.textContent = 'Hidden by Moderator';
        scoreRow.appendChild(hiddenBadge);
      }

      const actions = document.createElement('div');
      actions.className = 'idea-card-actions';

      const feedbackBtn = document.createElement('button');
      feedbackBtn.type = 'button';
      feedbackBtn.className = 'btn btn-primary btn-sm';
      feedbackBtn.textContent = 'View Feedback';
      feedbackBtn.addEventListener('click', function () {
        openFeedbackModal(idea);
      });

      const editBtn = document.createElement('button');
      editBtn.type = 'button';
      editBtn.className = 'btn btn-outline btn-sm';
      editBtn.textContent = 'Edit';
      editBtn.disabled = isHiddenByModerator;
      if (isHiddenByModerator) {
        editBtn.title = 'Hidden ideas cannot be edited until restored by a moderator.';
      } else {
        editBtn.addEventListener('click', function () {
          openEditModal(idea);
        });
      }

      const deleteBtn = document.createElement('button');
      deleteBtn.type = 'button';
      deleteBtn.className = 'btn btn-danger-outline btn-sm';
      deleteBtn.textContent = 'Delete';
      deleteBtn.disabled = isHiddenByModerator;
      if (isHiddenByModerator) {
        deleteBtn.title = 'Hidden ideas cannot be deleted until restored by a moderator.';
      } else {
        deleteBtn.addEventListener('click', function () {
          openDeleteModal(idea);
        });
      }

      actions.appendChild(feedbackBtn);
      actions.appendChild(editBtn);
      actions.appendChild(deleteBtn);

      card.appendChild(top);
      card.appendChild(title);
      card.appendChild(summary);
      card.appendChild(scoreRow);
      card.appendChild(actions);
      return card;
    }

    async function loadMyIdeas() {
      hideAlert(pageAlert);
      loadingEl.hidden = false;
      emptyEl.hidden = true;
      if (errorStateEl) {
        errorStateEl.hidden = true;
      }
      gridEl.hidden = true;

      try {
        const response = await fetch('/api/ideas/my', { credentials: 'same-origin' });
        if (response.status === 401) {
          loadingEl.hidden = true;
          authRequiredEl.hidden = false;
          return;
        }
        if (response.status === 403) {
          loadingEl.hidden = true;
          if (errorStateEl && errorStateTextEl) {
            errorStateTextEl.textContent = 'You do not have permission to view personal idea submissions.';
            errorStateEl.hidden = false;
          } else {
            showAlert(pageAlert, 'error', 'You do not have permission to view personal idea submissions.');
          }
          return;
        }
        if (!response.ok) {
          const errData = await response.json().catch(function () {
            return {};
          });
          throw new Error(errData.message || 'Unable to load your submitted ideas right now. Please try again.');
        }

        const ideas = await response.json();
        loadingEl.hidden = true;
        gridEl.innerHTML = '';

        if (!Array.isArray(ideas) || ideas.length === 0) {
          emptyEl.hidden = false;
          return;
        }

        ideas.forEach(function (idea) {
          gridEl.appendChild(createOwnedIdeaCard(idea));
        });
        gridEl.hidden = false;
      } catch (err) {
        loadingEl.hidden = true;
        const message = err.message || 'Unable to load your submitted ideas right now. Please try again.';
        if (errorStateEl && errorStateTextEl) {
          errorStateTextEl.textContent = message;
          errorStateEl.hidden = false;
        } else {
          showAlert(pageAlert, 'error', message);
        }
      }
    }

    if (retryBtn) {
      retryBtn.addEventListener('click', function () {
        loadMyIdeas();
      });
    }

    editForm.addEventListener('submit', async function (event) {
      event.preventDefault();
      hideAlert(editAlert);
      clearFieldErrors(editForm);

      const ideaId = document.getElementById('edit-idea-id').value;
      const payload = {
        title: editForm.title.value.trim(),
        category: editForm.category.value.trim(),
        description: editForm.description.value.trim(),
        problemStatement: editForm.problemStatement.value.trim(),
        proposedSolution: editForm.proposedSolution.value.trim(),
        expectedImpact: editForm.expectedImpact.value.trim(),
      };

      if (!validateIdeaPayload(editForm, payload)) {
        showAlert(editAlert, 'error', 'Please fix the highlighted fields.');
        return;
      }

      editSaveBtn.disabled = true;
      editSaveBtn.textContent = 'Saving...';

      try {
        const csrfToken = await ensureCsrfToken();
        const headers = { 'Content-Type': 'application/json' };
        if (csrfToken) {
          headers['X-XSRF-TOKEN'] = csrfToken;
        }

        const response = await fetch('/api/ideas/' + encodeURIComponent(ideaId), {
          method: 'PUT',
          credentials: 'same-origin',
          headers: headers,
          body: JSON.stringify(payload),
        });

        const data = await response.json().catch(function () {
          return {};
        });

        if (response.ok) {
          closeEditModal();
          showAlert(pageAlert, 'success', 'Idea updated successfully.');
          loadMyIdeas();
          return;
        }

        if (data.errors) {
          Object.keys(data.errors).forEach(function (field) {
            setFieldError(editForm, field, data.errors[field]);
          });
        }
        showAlert(editAlert, 'error', data.message || 'Unable to update this idea.');
      } catch (_) {
        showAlert(editAlert, 'error', 'Unable to reach the server.');
      } finally {
        editSaveBtn.disabled = false;
        editSaveBtn.textContent = 'Save Changes';
      }
    });

    deleteConfirmBtn.addEventListener('click', async function () {
      if (!pendingDeleteId) {
        return;
      }
      deleteConfirmBtn.disabled = true;
      deleteConfirmBtn.textContent = 'Deleting...';

      try {
        const csrfToken = await ensureCsrfToken();
        const headers = csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {};

        const response = await fetch('/api/ideas/' + encodeURIComponent(pendingDeleteId), {
          method: 'DELETE',
          credentials: 'same-origin',
          headers: headers,
        });

        const data = await response.json().catch(function () {
          return {};
        });

        closeDeleteModal();

        if (response.ok) {
          showAlert(pageAlert, 'success', data.message || 'Idea deleted successfully.');
          loadMyIdeas();
        } else {
          showAlert(pageAlert, 'error', data.message || 'Unable to delete this idea.');
        }
      } catch (_) {
        closeDeleteModal();
        showAlert(pageAlert, 'error', 'Unable to reach the server.');
      } finally {
        deleteConfirmBtn.disabled = false;
        deleteConfirmBtn.textContent = 'Delete Idea';
      }
    });

    loadMyIdeas();
  }

  /* ---------------- Boot ---------------- */
  fetchCurrentUser().then(function (user) {
    if (pageType === 'explore') {
      initExplorePage();
    } else if (pageType === 'submit') {
      initSubmitPage(user);
    } else if (pageType === 'my-ideas') {
      initMyIdeasPage(user);
    }
  });
})();
