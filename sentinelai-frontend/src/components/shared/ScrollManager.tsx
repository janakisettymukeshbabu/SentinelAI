import { useEffect, useLayoutEffect, useRef } from 'react';
import { useLocation, useNavigationType } from 'react-router-dom';

interface ScrollPosition {
  windowX: number;
  windowY: number;
  containerLeft: number;
  containerTop: number;
}

const ZERO_SCROLL: ScrollPosition = {
  windowX: 0,
  windowY: 0,
  containerLeft: 0,
  containerTop: 0,
};

const MAX_STORED_ENTRIES = 100;

function getMainScrollContainers(): HTMLElement[] {
  return Array.from(document.querySelectorAll<HTMLElement>('[data-scroll-container="main"]'));
}

function captureCurrentScroll(): ScrollPosition {
  const container = getMainScrollContainers()[0];
  return {
    windowX: window.scrollX || document.documentElement.scrollLeft || document.body.scrollLeft || 0,
    windowY: window.scrollY || document.documentElement.scrollTop || document.body.scrollTop || 0,
    containerLeft: container ? container.scrollLeft : 0,
    containerTop: container ? container.scrollTop : 0,
  };
}

function applyScrollPosition(pos: ScrollPosition): void {
  window.scrollTo({
    left: pos.windowX,
    top: pos.windowY,
    behavior: 'instant' as ScrollBehavior,
  });
  document.documentElement.scrollTop = pos.windowY;
  document.documentElement.scrollLeft = pos.windowX;
  document.body.scrollTop = pos.windowY;
  document.body.scrollLeft = pos.windowX;

  for (const container of getMainScrollContainers()) {
    container.scrollTo({
      left: pos.containerLeft,
      top: pos.containerTop,
      behavior: 'instant' as ScrollBehavior,
    });
    container.scrollTop = pos.containerTop;
    container.scrollLeft = pos.containerLeft;
  }
}

/**
 * Centralized pathname-based scroll manager for SentinelAI.
 *
 * - Resets both window/document and nested main layout scroll containers to (0, 0)
 *   whenever navigating to a different route pathname (PUSH / REPLACE).
 * - Preserves scroll position when only query params, hashes, or in-page tabs change
 *   within the same pathname.
 * - Restores per-history-entry scroll positions on browser Back/Forward (POP) when
 *   available, or resets to (0, 0) otherwise so scroll never leaks across modules.
 */
export function ScrollManager() {
  const { pathname, key } = useLocation();
  const navigationType = useNavigationType();

  const prevPathnameRef = useRef<string>(pathname);
  const activeKeyRef = useRef<string>(key);
  const positionsRef = useRef<Map<string, ScrollPosition>>(new Map());
  const isApplyingRef = useRef<boolean>(false);
  const rafIdRef = useRef<number | null>(null);

  // Disable browser's automatic scroll restoration so React Router + ScrollManager
  // control window and nested container restoration consistently without races.
  useEffect(() => {
    if (!('scrollRestoration' in window.history)) {
      return;
    }
    const previousMode = window.history.scrollRestoration;
    window.history.scrollRestoration = 'manual';
    return () => {
      window.history.scrollRestoration = previousMode;
    };
  }, []);

  // Track scroll positions for window and [data-scroll-container="main"] only.
  useEffect(() => {
    const handleScroll = (event: Event) => {
      if (isApplyingRef.current) {
        return;
      }

      const target = event.target;
      const isWindowOrDoc =
        target === document ||
        target === document.documentElement ||
        target === document.body;
      const isMainContainer =
        target instanceof HTMLElement && target.dataset.scrollContainer === 'main';

      if (!isWindowOrDoc && !isMainContainer) {
        return;
      }

      const map = positionsRef.current;
      const activeKey = activeKeyRef.current;
      if (!map.has(activeKey) && map.size >= MAX_STORED_ENTRIES) {
        const oldestKey = map.keys().next().value;
        if (oldestKey !== undefined) {
          map.delete(oldestKey);
        }
      }
      map.set(activeKey, captureCurrentScroll());
    };

    document.addEventListener('scroll', handleScroll, { passive: true, capture: true });
    return () => {
      document.removeEventListener('scroll', handleScroll, { capture: true });
    };
  }, []);

  useLayoutEffect(() => {
    if (rafIdRef.current !== null) {
      cancelAnimationFrame(rafIdRef.current);
      rafIdRef.current = null;
    }

    const pathnameChanged = prevPathnameRef.current !== pathname;
    prevPathnameRef.current = pathname;
    activeKeyRef.current = key;

    // Same pathname (e.g. query string filters or in-page tab transitions):
    // preserve current scroll position and sync it with the active history key.
    if (!pathnameChanged) {
      positionsRef.current.set(key, captureCurrentScroll());
      return;
    }

    const targetPosition =
      navigationType === 'POP'
        ? (positionsRef.current.get(key) ?? ZERO_SCROLL)
        : ZERO_SCROLL;

    if (navigationType !== 'POP') {
      positionsRef.current.set(key, ZERO_SCROLL);
    }

    isApplyingRef.current = true;
    applyScrollPosition(targetPosition);

    // Re-apply on the next animation frame in case Suspense / layout transitions
    // settle asynchronously after the initial synchronous commit.
    rafIdRef.current = requestAnimationFrame(() => {
      applyScrollPosition(targetPosition);
      isApplyingRef.current = false;
      rafIdRef.current = null;
    });

    return () => {
      if (rafIdRef.current !== null) {
        cancelAnimationFrame(rafIdRef.current);
        rafIdRef.current = null;
      }
      isApplyingRef.current = false;
    };
  }, [pathname, key, navigationType]);

  return null;
}
