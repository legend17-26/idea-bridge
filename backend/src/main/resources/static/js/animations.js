'use strict';

(function () {
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  let dynamicTriggers = [];

  function canAnimate() {
    return (
      !prefersReducedMotion.matches &&
      typeof window.gsap !== 'undefined' &&
      typeof window.ScrollTrigger !== 'undefined'
    );
  }

  function registerPluginOnce() {
    if (typeof window.gsap !== 'undefined' && typeof window.ScrollTrigger !== 'undefined') {
      window.gsap.registerPlugin(window.ScrollTrigger);
    }
  }

  function clearDynamicTriggers() {
    dynamicTriggers.forEach(function (trigger) {
      if (trigger && typeof trigger.kill === 'function') {
        trigger.kill();
      }
    });
    dynamicTriggers = [];
  }

  /**
   * Animate alternating left/right + gentle upward fade-in for idea cards.
   * Uses gsap.from with immediateRender: false so cards are NEVER left invisible
   * if JS/GSAP fails or before ScrollTrigger fires.
   */
  function animateIdeaCards(containerSelector) {
    clearDynamicTriggers();
    if (!canAnimate()) {
      return;
    }
    registerPluginOnce();

    const root = containerSelector ? document.querySelector(containerSelector) : document;
    if (!root) {
      return;
    }
    const cards = Array.from(root.querySelectorAll('.idea-card:not([hidden])'));
    if (cards.length === 0) {
      return;
    }

    cards.forEach(function (card, index) {
      const fromX = index % 2 === 0 ? -24 : 24;
      const tween = window.gsap.from(card, {
        x: fromX,
        y: 22,
        opacity: 0,
        duration: 0.62,
        delay: Math.min((index % 3) * 0.07, 0.21),
        ease: 'power2.out',
        clearProps: 'transform,opacity',
        scrollTrigger: {
          trigger: card,
          start: 'top 90%',
          once: true,
        },
      });
      if (tween && tween.scrollTrigger) {
        dynamicTriggers.push(tween.scrollTrigger);
      }
    });

    window.ScrollTrigger.refresh();
  }

  function initStaticAnimations() {
    if (!canAnimate()) {
      return;
    }
    registerPluginOnce();

    // Smooth section heading reveals
    document.querySelectorAll('.section-header, .page-banner-row').forEach(function (header) {
      window.gsap.from(header, {
        y: 18,
        opacity: 0,
        duration: 0.6,
        ease: 'power2.out',
        clearProps: 'transform,opacity',
        scrollTrigger: {
          trigger: header,
          start: 'top 90%',
          once: true,
        },
      });
    });

    // Staggered card grids (How It Works, Categories, Benefits, KPIs)
    const gridSelectors = [
      '.steps-grid .step-card',
      '.categories-grid .category-card',
      '.benefits-grid .benefit-card',
      '.kpi-grid .kpi-card',
    ];

    gridSelectors.forEach(function (selector) {
      const items = Array.from(document.querySelectorAll(selector));
      if (items.length === 0) {
        return;
      }
      const parent = items[0].parentElement;
      window.gsap.from(items, {
        y: 20,
        opacity: 0,
        duration: 0.55,
        stagger: 0.08,
        ease: 'power2.out',
        clearProps: 'transform,opacity',
        scrollTrigger: {
          trigger: parent,
          start: 'top 88%',
          once: true,
        },
      });
    });

    // Subtle reveal for evaluation preview card & media containers
    document.querySelectorAll('.preview-card, .auth-card').forEach(function (el) {
      window.gsap.from(el, {
        y: 20,
        scale: 0.985,
        opacity: 0,
        duration: 0.65,
        ease: 'power2.out',
        clearProps: 'transform,opacity',
        scrollTrigger: {
          trigger: el,
          start: 'top 90%',
          once: true,
        },
      });
    });

    // Animate any static idea cards on the homepage
    if (document.querySelector('#featured-ideas .idea-card')) {
      animateIdeaCards('#featured-ideas');
    }
  }

  // Expose helper for dynamic Explore / My Ideas renders
  window.IdeaBridgeAnimations = {
    animateIdeaCards: animateIdeaCards,
    clearDynamicTriggers: clearDynamicTriggers,
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initStaticAnimations);
  } else {
    initStaticAnimations();
  }

  window.addEventListener('beforeunload', function () {
    clearDynamicTriggers();
    if (typeof window.ScrollTrigger !== 'undefined') {
      window.ScrollTrigger.getAll().forEach(function (t) {
        t.kill();
      });
    }
  });
})();
