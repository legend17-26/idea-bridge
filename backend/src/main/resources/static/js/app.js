'use strict';

(function () {
  const header = document.getElementById('site-header');
  const menuToggle = document.getElementById('menu-toggle');
  const mobileNav = document.getElementById('mobile-nav');
  const navLinks = document.querySelectorAll('.nav-link');
  const mobileNavLinks = document.querySelectorAll('.mobile-nav-link');
  const comingSoonButtons = document.querySelectorAll('[data-coming-soon]');
  const toast = document.getElementById('coming-soon-toast');
  const toastMessage = document.getElementById('toast-message');
  const toastClose = document.getElementById('toast-close');
  const filterPills = document.querySelectorAll('.filter-pill');
  const categoryCards = document.querySelectorAll('[data-category-trigger]');
  const ideaCards = document.querySelectorAll('.idea-card');
  const filterStatus = document.getElementById('filter-status');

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

  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  let toastTimerId = null;

  /* Sticky Header Scroll State & Off-Screen / Hidden-Tab Hero Animation Control */
  const heroSection = document.getElementById('home');
  let cachedHeaderHeight = header ? header.offsetHeight || 68 : 68;
  let lastScrolledState = null;
  let lastOverLightState = null;
  let scrollRafId = null;
  let heroInViewport = true;

  function syncHeroAnimationPlayback() {
    if (!heroSection) {
      return;
    }
    const shouldPause =
      prefersReducedMotion.matches || document.visibilityState === 'hidden' || !heroInViewport;
    heroSection.classList.toggle('is-animation-paused', shouldPause);
  }

  function updateHeaderState() {
    scrollRafId = null;
    if (!header) {
      return;
    }
    const isScrolled = window.scrollY > 12;
    if (isScrolled !== lastScrolledState) {
      lastScrolledState = isScrolled;
      header.classList.toggle('is-scrolled', isScrolled);
    }
    if (heroSection && document.body.classList.contains('has-hero-header')) {
      const isOverLight = heroSection.getBoundingClientRect().bottom <= cachedHeaderHeight;
      if (isOverLight !== lastOverLightState) {
        lastOverLightState = isOverLight;
        header.classList.toggle('is-over-light', isOverLight);
      }
    }
  }

  function scheduleHeaderUpdate() {
    if (scrollRafId !== null) {
      return;
    }
    scrollRafId = window.requestAnimationFrame(updateHeaderState);
  }

  window.addEventListener('scroll', scheduleHeaderUpdate, { passive: true });
  window.addEventListener(
    'resize',
    function () {
      if (header) {
        cachedHeaderHeight = header.offsetHeight || 68;
      }
      scheduleHeaderUpdate();
    },
    { passive: true }
  );
  updateHeaderState();

  if (heroSection && 'IntersectionObserver' in window) {
    const heroObserver = new IntersectionObserver(
      function (entries) {
        if (entries.length > 0) {
          heroInViewport = entries[0].isIntersecting;
          syncHeroAnimationPlayback();
        }
      },
      { threshold: 0 }
    );
    heroObserver.observe(heroSection);
  }

  document.addEventListener('visibilitychange', syncHeroAnimationPlayback);
  if (typeof prefersReducedMotion.addEventListener === 'function') {
    prefersReducedMotion.addEventListener('change', syncHeroAnimationPlayback);
  }
  syncHeroAnimationPlayback();

  /* Accessible Mobile Menu */
  function setMobileMenuOpen(isOpen) {
    if (!menuToggle || !mobileNav) {
      return;
    }
    menuToggle.setAttribute('aria-expanded', String(isOpen));
    menuToggle.setAttribute(
      'aria-label',
      isOpen ? 'Close navigation menu' : 'Open navigation menu'
    );
    mobileNav.hidden = !isOpen;
    if (header) {
      header.classList.toggle('has-mobile-open', isOpen);
    }
  }

  /* Accessible Account Profile Dropdown */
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

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && profileMenuBtn.getAttribute('aria-expanded') === 'true') {
        setProfileDropdownOpen(false);
        profileMenuBtn.focus();
      }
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

    window.addEventListener('resize', function () {
      if (window.innerWidth < 1024) {
        setProfileDropdownOpen(false);
      }
    });
  }

  if (menuToggle && mobileNav) {
    menuToggle.addEventListener('click', function () {
      const currentlyOpen = menuToggle.getAttribute('aria-expanded') === 'true';
      setMobileMenuOpen(!currentlyOpen);
    });

    mobileNavLinks.forEach(function (link) {
      link.addEventListener('click', function () {
        setMobileMenuOpen(false);
      });
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && menuToggle.getAttribute('aria-expanded') === 'true') {
        setMobileMenuOpen(false);
        menuToggle.focus();
      }
    });

    document.addEventListener('click', function (event) {
      if (
        menuToggle.getAttribute('aria-expanded') === 'true' &&
        header &&
        !header.contains(event.target)
      ) {
        setMobileMenuOpen(false);
      }
    });

    window.addEventListener('resize', function () {
      if (window.innerWidth >= 1024) {
        setMobileMenuOpen(false);
      }
    });
  }

  /* Smooth Section Navigation & Active Link State */
  function setActiveNavLink(targetId) {
    navLinks.forEach(function (link) {
      const isMatch = link.getAttribute('href') === targetId;
      link.classList.toggle('is-active', isMatch);
    });
  }

  document.querySelectorAll('a[href^="#"]').forEach(function (anchor) {
    anchor.addEventListener('click', function (event) {
      const targetId = anchor.getAttribute('href');
      if (!targetId || targetId === '#') {
        return;
      }

      const targetElement = document.querySelector(targetId);
      if (!targetElement) {
        return;
      }

      event.preventDefault();
      targetElement.scrollIntoView({
        behavior: prefersReducedMotion.matches ? 'auto' : 'smooth',
        block: 'start',
      });
      setActiveNavLink(targetId);
      setMobileMenuOpen(false);
    });
  });

  /* Coming-Soon Placeholder Notice */
  function hideToast() {
    if (!toast) {
      return;
    }
    toast.hidden = true;
    if (toastTimerId) {
      window.clearTimeout(toastTimerId);
      toastTimerId = null;
    }
  }

  function showComingSoonToast(message, badgeLabel) {
    if (!toast || !toastMessage) {
      return;
    }
    const toastBadge = document.getElementById('toast-badge');
    if (toastBadge) {
      toastBadge.textContent = badgeLabel || 'Coming Soon';
    }
    toastMessage.textContent = message;
    toast.hidden = false;

    if (toastTimerId) {
      window.clearTimeout(toastTimerId);
    }
    toastTimerId = window.setTimeout(hideToast, 4500);
  }

  comingSoonButtons.forEach(function (button) {
    button.addEventListener('click', function () {
      const message =
        button.getAttribute('data-coming-soon') ||
        'This feature will be implemented in an upcoming phase.';
      setMobileMenuOpen(false);
      showComingSoonToast(message);
    });
  });

  if (toastClose) {
    toastClose.addEventListener('click', hideToast);
  }

  /* Static Demo Category Filtering */
  function applyCategoryFilter(selectedCategory) {
    let visibleCount = 0;

    ideaCards.forEach(function (card) {
      const cardCategory = card.getAttribute('data-category');
      const shouldShow = selectedCategory === 'all' || cardCategory === selectedCategory;
      card.hidden = !shouldShow;
      if (shouldShow) {
        visibleCount += 1;
      }
    });

    filterPills.forEach(function (pill) {
      const isMatch = pill.getAttribute('data-filter') === selectedCategory;
      pill.classList.toggle('is-active', isMatch);
      pill.setAttribute('aria-pressed', String(isMatch));
    });

    categoryCards.forEach(function (card) {
      const isMatch = card.getAttribute('data-category-trigger') === selectedCategory;
      card.classList.toggle('is-selected', isMatch);
      card.setAttribute('aria-pressed', String(isMatch));
    });

    if (filterStatus) {
      filterStatus.textContent =
        selectedCategory === 'all'
          ? 'Showing all ' + visibleCount + ' static demonstration ideas.'
          : 'Showing ' + visibleCount + ' static demonstration idea(s) in ' + selectedCategory + '.';
    }
  }

  filterPills.forEach(function (pill) {
    pill.addEventListener('click', function () {
      applyCategoryFilter(pill.getAttribute('data-filter') || 'all');
    });
  });

  categoryCards.forEach(function (card) {
    card.addEventListener('click', function () {
      const category = card.getAttribute('data-category-trigger') || 'all';
      const isAlreadySelected = card.classList.contains('is-selected');
      applyCategoryFilter(isAlreadySelected ? 'all' : category);

      const featuredSection = document.getElementById('featured-ideas');
      if (featuredSection && !isAlreadySelected) {
        featuredSection.scrollIntoView({
          behavior: prefersReducedMotion.matches ? 'auto' : 'smooth',
          block: 'start',
        });
      }
    });
  });

  /* Authenticated Session State & Logout (Phase 4) */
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

  function renderAuthNavigation(user) {
    const isAuthenticated = Boolean(user && user.fullName);
    const isAdmin = Boolean(isAuthenticated && user.role === 'ADMIN');

    document.querySelectorAll('[data-auth-only]').forEach(function (el) {
      el.hidden = !isAuthenticated;
    });

    document.querySelectorAll('[data-user-only]').forEach(function (el) {
      el.hidden = !(isAuthenticated && !isAdmin);
    });

    document.querySelectorAll('[data-admin-only]').forEach(function (el) {
      el.hidden = !isAdmin;
    });

    document.querySelectorAll('[data-hide-for-admin]').forEach(function (el) {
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

  async function loadCurrentUser() {
    try {
      const response = await fetch('/api/auth/me', {
        method: 'GET',
        credentials: 'same-origin',
      });
      if (response.ok) {
        const user = await response.json();
        renderAuthNavigation(user);
      } else {
        renderAuthNavigation(null);
      }
    } catch (_) {
      renderAuthNavigation(null);
    }
  }

  async function ensureCsrfToken() {
    let token = getCsrfToken();
    if (!token) {
      try {
        await fetch('/api/health', { credentials: 'same-origin' });
        token = getCsrfToken();
      } catch (_) {
        // Ignored; logout handler handles network failures cleanly.
      }
    }
    return token;
  }

  async function handleLogout(button) {
    if (button) {
      button.disabled = true;
      button.textContent = 'Logging out...';
    }
    try {
      const csrfToken = await ensureCsrfToken();
      const headers = {};
      if (csrfToken) {
        headers['X-XSRF-TOKEN'] = csrfToken;
      }

      await fetch('/api/auth/logout', {
        method: 'POST',
        credentials: 'same-origin',
        headers: headers,
      });

      renderAuthNavigation(null);
      setProfileDropdownOpen(false);
      setMobileMenuOpen(false);
      showComingSoonToast('You have been logged out.', 'Signed Out');
    } catch (_) {
      showComingSoonToast('Unable to log out right now. Please try again.', 'Error');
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

  loadCurrentUser();
})();
