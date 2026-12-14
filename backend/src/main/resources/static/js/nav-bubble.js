'use strict';

(function () {
  const navList = document.querySelector('.primary-nav .nav-links');
  if (!navList) {
    return;
  }

  const STORAGE_KEY = 'ideabridge_nav_bubble_prev';
  const MAX_HANDOFF_MS = 3500;
  const STRETCH_DURATION_MS = 500;
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

  /* Inject one shared liquid-glass bubble indicator behind all nav links */
  const bubble = document.createElement('span');
  bubble.className = 'nav-liquid-bubble is-no-transition';
  bubble.setAttribute('aria-hidden', 'true');

  const bubbleBody = document.createElement('span');
  bubbleBody.className = 'nav-liquid-bubble-body';
  bubble.appendChild(bubbleBody);

  navList.classList.add('has-liquid-bubble');
  navList.insertBefore(bubble, navList.firstChild);

  let currentActiveLink = null;
  let hasInitialized = false;
  let pendingFromKey = readPendingHandoff();
  let stretchTimerId = null;
  let rafId = null;
  let resizeRafId = null;
  let observerRafId = null;
  let isSyncing = false;

  function getLinkKey(link) {
    if (!link) {
      return '';
    }
    const rawHref = (link.getAttribute('href') || '').trim();
    if (!rawHref) {
      return '';
    }
    if (rawHref === '#home' || rawHref === '/' || rawHref === 'index.html') {
      return 'index.html';
    }
    if (rawHref.startsWith('#')) {
      return rawHref.toLowerCase();
    }
    const cleanPath = rawHref.split('#')[0].split('?')[0].toLowerCase();
    return cleanPath || 'index.html';
  }

  function isLinkVisible(link) {
    if (!link) {
      return false;
    }
    if (link.hidden || link.closest('[hidden]')) {
      return false;
    }
    return link.offsetWidth > 0 && link.offsetHeight > 0;
  }

  function readPendingHandoff() {
    try {
      const raw = window.sessionStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      window.sessionStorage.removeItem(STORAGE_KEY);
      const parsed = JSON.parse(raw);
      if (
        parsed &&
        typeof parsed.fromKey === 'string' &&
        typeof parsed.timestamp === 'number' &&
        Date.now() - parsed.timestamp <= MAX_HANDOFF_MS
      ) {
        return parsed.fromKey;
      }
    } catch (_) {
      // Ignore storage access errors in restricted browsing modes.
    }
    return null;
  }

  function savePendingHandoff(fromKey) {
    if (!fromKey) {
      return;
    }
    try {
      window.sessionStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({ fromKey: fromKey, timestamp: Date.now() })
      );
    } catch (_) {
      // Ignore storage access errors.
    }
  }

  function getActiveNavLink() {
    const active = navList.querySelector('.nav-link.is-active');
    if (active) {
      return active;
    }
    const currentPath = (window.location.pathname.split('/').pop() || 'index.html').toLowerCase();
    const links = navList.querySelectorAll('.nav-link');
    for (let i = 0; i < links.length; i += 1) {
      if (getLinkKey(links[i]) === currentPath) {
        links[i].classList.add('is-active');
        return links[i];
      }
    }
    return null;
  }

  function findLinkByKey(key) {
    if (!key) {
      return null;
    }
    const links = navList.querySelectorAll('.nav-link');
    for (let i = 0; i < links.length; i += 1) {
      if (getLinkKey(links[i]) === key && isLinkVisible(links[i])) {
        return links[i];
      }
    }
    return null;
  }

  function measureLink(link) {
    const listRect = navList.getBoundingClientRect();
    const linkRect = link.getBoundingClientRect();
    return {
      x: Math.round((linkRect.left - listRect.left) * 100) / 100,
      y: Math.round((linkRect.top - listRect.top) * 100) / 100,
      width: Math.round(linkRect.width * 100) / 100,
      height: Math.round(linkRect.height * 100) / 100,
    };
  }

  function applyBubbleGeometry(metrics) {
    bubble.style.width = metrics.width + 'px';
    bubble.style.height = metrics.height + 'px';
    bubble.style.transform = 'translate3d(' + metrics.x + 'px, ' + metrics.y + 'px, 0)';
  }

  function cancelPendingStretch() {
    if (stretchTimerId !== null) {
      window.clearTimeout(stretchTimerId);
      stretchTimerId = null;
    }
    if (rafId !== null) {
      window.cancelAnimationFrame(rafId);
      rafId = null;
    }
    bubbleBody.classList.remove('is-stretching', 'is-moving-right', 'is-moving-left');
  }

  function triggerLiquidStretch(direction) {
    if (prefersReducedMotion.matches) {
      return;
    }
    cancelPendingStretch();
    // Flush layout once to restart the droplet stretch cleanly if mid-flight.
    void bubbleBody.offsetWidth;
    bubbleBody.classList.add(
      'is-stretching',
      direction >= 0 ? 'is-moving-right' : 'is-moving-left'
    );
    stretchTimerId = window.setTimeout(function () {
      bubbleBody.classList.remove('is-stretching', 'is-moving-right', 'is-moving-left');
      stretchTimerId = null;
    }, STRETCH_DURATION_MS);
  }

  function positionBubble(targetLink, options) {
    const opts = options || {};
    if (!isLinkVisible(targetLink)) {
      bubble.classList.remove('is-visible');
      return;
    }

    const animate = Boolean(opts.animate) && !prefersReducedMotion.matches;
    const fromLink = opts.fromLink && isLinkVisible(opts.fromLink) ? opts.fromLink : null;
    const targetMetrics = measureLink(targetLink);

    if (fromLink && fromLink !== targetLink && animate) {
      const fromMetrics = measureLink(fromLink);
      cancelPendingStretch();
      bubble.classList.add('is-no-transition', 'is-visible');
      applyBubbleGeometry(fromMetrics);
      void bubble.offsetWidth;

      rafId = window.requestAnimationFrame(function () {
        rafId = null;
        bubble.classList.remove('is-no-transition');
        applyBubbleGeometry(targetMetrics);
        triggerLiquidStretch(targetMetrics.x - fromMetrics.x);
      });
      return;
    }

    if (!animate) {
      cancelPendingStretch();
      bubble.classList.add('is-no-transition', 'is-visible');
      applyBubbleGeometry(targetMetrics);
      void bubble.offsetWidth;
      if (!prefersReducedMotion.matches) {
        bubble.classList.remove('is-no-transition');
      }
      return;
    }

    const prevX = parseFloat(bubble.dataset.lastX || String(targetMetrics.x));
    bubble.classList.remove('is-no-transition');
    bubble.classList.add('is-visible');
    applyBubbleGeometry(targetMetrics);
    if (Math.abs(targetMetrics.x - prevX) > 2) {
      triggerLiquidStretch(targetMetrics.x - prevX);
    }
  }

  function syncBubble(forceAnimate) {
    if (isSyncing) {
      return;
    }
    isSyncing = true;
    try {
      const activeLink = getActiveNavLink();
      if (activeLink) {
        syncMobileActiveState(getLinkKey(activeLink));
      }
      if (!activeLink || !isLinkVisible(activeLink)) {
        bubble.classList.remove('is-visible');
        return;
      }

      const activeKey = getLinkKey(activeLink);

      if (!hasInitialized) {
        hasInitialized = true;
        currentActiveLink = activeLink;

        const fromLink =
          pendingFromKey && pendingFromKey !== activeKey ? findLinkByKey(pendingFromKey) : null;
        pendingFromKey = null;

        if (fromLink && !prefersReducedMotion.matches) {
          positionBubble(activeLink, { animate: true, fromLink: fromLink });
        } else {
          positionBubble(activeLink, { animate: false });
        }

        const m = measureLink(activeLink);
        bubble.dataset.lastX = String(m.x);
        syncMobileActiveState(activeKey);
        return;
      }

      const activeChanged = activeLink !== currentActiveLink;
      const prevLink = currentActiveLink;
      currentActiveLink = activeLink;

      if (activeChanged || forceAnimate) {
        positionBubble(activeLink, { animate: true, fromLink: prevLink });
      } else {
        positionBubble(activeLink, { animate: false });
      }

      const updated = measureLink(activeLink);
      bubble.dataset.lastX = String(updated.x);
      syncMobileActiveState(activeKey);
    } finally {
      isSyncing = false;
    }
  }

  /* Sync Mobile Active Link Styling */
  function syncMobileActiveState(activeKey) {
    const mobileLinks = document.querySelectorAll('.mobile-nav-link');
    mobileLinks.forEach(function (link) {
      const match = getLinkKey(link) === activeKey;
      link.classList.toggle('is-active', match);
      if (match) {
        link.setAttribute('aria-current', 'page');
      } else {
        link.removeAttribute('aria-current');
      }
    });
  }

  /* Handle Link Clicks for Both Same-Page and Cross-Page Smooth Liquid Glide */
  navList.querySelectorAll('.nav-link').forEach(function (link) {
    link.addEventListener('click', function (event) {
      if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || event.button !== 0) {
        return;
      }
      const href = (link.getAttribute('href') || '').trim();
      const clickedKey = getLinkKey(link);
      const activeKey = getLinkKey(currentActiveLink || getActiveNavLink());

      if (href.startsWith('#')) {
        /* Same-page anchor: immediately move liquid bubble toward clicked item */
        if (link !== currentActiveLink) {
          const prev = currentActiveLink;
          navList.querySelectorAll('.nav-link.is-active').forEach(function (el) {
            el.classList.remove('is-active');
          });
          link.classList.add('is-active');
          currentActiveLink = link;
          positionBubble(link, { animate: true, fromLink: prev });
          const m = measureLink(link);
          bubble.dataset.lastX = String(m.x);
          syncMobileActiveState(clickedKey);
        }
        return;
      }

      /* Cross-page navigation: persist origin link for arrival glide + start subtle pull */
      if (clickedKey && activeKey && clickedKey !== activeKey) {
        savePendingHandoff(activeKey);
        if (!prefersReducedMotion.matches && isLinkVisible(link)) {
          positionBubble(link, { animate: true, fromLink: currentActiveLink });
        }
      }
    });
  });

  /* Watch for auth/admin [hidden] reveals and programmatic .is-active updates (ignoring own bubble) */
  const navObserver = new MutationObserver(function (mutations) {
    const hasExternalNavChange = mutations.some(function (m) {
      return m.target !== bubble && m.target !== bubbleBody && !bubble.contains(m.target);
    });
    if (!hasExternalNavChange || observerRafId !== null) {
      return;
    }
    observerRafId = window.requestAnimationFrame(function () {
      observerRafId = null;
      syncBubble(false);
    });
  });
  navObserver.observe(navList, {
    subtree: true,
    attributes: true,
    attributeFilter: ['hidden', 'class'],
  });

  /* Re-align cleanly on viewport resize */
  window.addEventListener(
    'resize',
    function () {
      if (resizeRafId !== null) {
        window.cancelAnimationFrame(resizeRafId);
      }
      resizeRafId = window.requestAnimationFrame(function () {
        resizeRafId = null;
        syncBubble(false);
      });
    },
    { passive: true }
  );

  /* Ensure accurate geometry once fonts & layout finish settling */
  window.addEventListener('load', function () {
    syncBubble(false);
  });

  if (typeof prefersReducedMotion.addEventListener === 'function') {
    prefersReducedMotion.addEventListener('change', function () {
      syncBubble(false);
    });
  }

  /* Initial placement */
  syncBubble(false);
})();
