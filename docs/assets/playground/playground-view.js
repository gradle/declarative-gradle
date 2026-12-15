/* Full-viewport mode for the playground page.

   This is page chrome, like theme.js — not editor behavior, which is single-sourced in
   the :playground-app module of gradle/xdl and ships inside playground/xdl-playground-app.js.
   Nothing here reaches into the editors; it moves one class on the stage and lets the
   stylesheet do the rest. The toggle itself is static markup carrying `data-pg-live
   hidden`, so the shared UI's initSite() reveals it exactly when live editors exist.

   Two things this file owes that shared UI:

   - The completion popup is a body-level child positioned in DOCUMENT coordinates
     (textarea rect + window.scrollY). Inside a fixed stage those two agree only while
     the offset is stable, so entering scrolls to the top before locking the page —
     at scrollY 0 document and viewport coordinates are the same — and exiting puts the
     reader back where they were.
   - That popup and the caret mirror are body-level too, so the inert sweep has to skip
     them, or the combobox's aria-controls target goes inert mid-session. */
(function () {
  'use strict';

  var stage = document.getElementById('pg-stage');
  var toggle = document.querySelector('.pg-full-toggle');
  if (!stage || !toggle) return;

  var savedScroll = 0;
  var savedHeights = [];

  /* `html` scrolls smoothly site-wide, and an animated jump would leave scrollY unsettled
     exactly while the stage is fixed — the window in which a popup would position itself
     against a moving offset. Both jumps here are state changes, not navigation. */
  function jump(top) {
    window.scrollTo({ top: top, left: 0, behavior: 'instant' });
  }

  function isFull() {
    return stage.classList.contains('is-full');
  }

  /* Queried per toggle, never cached: initSite() replaces each pane's static <pre> with
     the editor, so these elements do not exist until the bundle has run. */
  function textareas() {
    return stage.querySelectorAll('.pg-editor textarea');
  }

  /* Everything beside the stage, at every level up to <body>, stops taking focus and
     leaves the accessibility tree. A fixed overlay on its own would still leave the
     header, the prose and the page-next card reachable by Tab and by a screen reader. */
  function inertAround(on) {
    for (var node = stage; node && node !== document.body; node = node.parentElement) {
      var siblings = node.parentElement.children;
      for (var i = 0; i < siblings.length; i++) {
        var el = siblings[i];
        if (el === node) continue;
        if (el.classList.contains('pg-popup') || el.classList.contains('pg-mirror')) continue;
        el.inert = on;
      }
    }
  }

  /* The tooltip "Esc" sits on what the key does in the mode: the banner's link back to the
     page of a pair while Escape goes back there (js/playground-share.js), the exit button
     otherwise. */
  var back = document.querySelector('.pg-shared-back');
  function updateEscHint() {
    var goesBack = isFull() && !!window.xdlPairBack && window.xdlPairBack.available();
    if (isFull() && !goesBack) toggle.title = 'Esc'; else toggle.removeAttribute('title');
    if (!back) return;
    if (goesBack) back.title = 'Esc'; else back.removeAttribute('title');
  }

  function setFull(on, quiet) {
    if (on === isFull()) return;
    var tas = textareas();
    var i;
    if (on) {
      savedScroll = window.scrollY;
      jump(0);
      savedHeights = [];
      for (i = 0; i < tas.length; i++) {
        savedHeights.push(tas[i].style.height);
        tas[i].style.height = '';
      }
      stage.classList.add('is-full');
      document.documentElement.classList.add('pg-locked');
      inertAround(true);
    } else {
      inertAround(false);
      document.documentElement.classList.remove('pg-locked');
      stage.classList.remove('is-full');
      for (i = 0; i < tas.length; i++) tas[i].style.height = savedHeights[i] || '';
      jump(savedScroll);
    }
    toggle.setAttribute('aria-pressed', String(on));
    toggle.textContent = on ? 'Exit full viewport' : 'Full viewport';
    updateEscHint();
    if (!quiet) toggle.focus();
  }

  toggle.addEventListener('click', function () {
    setFull(!isFull());
  });

  /* Escape leaves the mode, but the editors get it first: the shared UI calls
     preventDefault() when Escape dismisses a completion popup or ends a snippet session,
     so an already-handled event is not ours to act on. When the reader came from a pair
     of the documentation and has not changed it, Escape goes back to that page instead. */
  document.addEventListener('keydown', function (e) {
    if (e.key !== 'Escape' || e.defaultPrevented || !isFull()) return;
    if (window.xdlPairBack && window.xdlPairBack.go()) {
      /* Chrome runs its Stop command on an Escape that the page leaves unhandled, and Stop
         cancels the navigation that history.back() has just started. */
      e.preventDefault();
      return;
    }
    setFull(false);
  });
  document.addEventListener('input', updateEscHint);

  /* A shared link opens straight into the mode: its whole purpose is the snippet, and both
     the notice and the exit button sit inside .pg-head, so the way out stays on screen.
     js/playground-share.js publishes the promise; reading it here rather than listening
     for an event is what makes this reliable, since the decode can settle before a later
     deferred script has subscribed.

     The gate is the toggle's OWN computed display, not offsetParent. This runs before
     initSite() has revealed the bar, so the button is still inside a hidden box and
     offsetParent is null at every width; its own display is decided by exactly one rule,
     the stylesheet's 880px query, which is where that call belongs. Below it the button is
     gone, and dropping a phone into a fixed overlay with no exit and no Escape key to fall
     back on would be a trap.

     Running before the editors exist is fine rather than lucky: setFull reads the
     textareas lazily, `height: 100%` is a descendant rule so editors built afterwards pick
     it up, and a fresh load has no hand-resized inline height to stash. `quiet` leaves
     focus where the reader's own actions put it — moving it with no gesture behind it
     would announce the exit button as the page's landing point. */
  if (window.xdlSharedSnippet) {
    window.xdlSharedSnippet.then(function (loaded) {
      if (!loaded) return;
      /* Same condition the loader starts the editors on. Without the bundle the bar is
         never revealed, so the mode would open onto two static panes with its own exit
         button still hidden — the narrow-viewport trap by another route. */
      if (!window['xdl-playground-app']) return;
      if (getComputedStyle(toggle).display === 'none') return;
      setFull(true, true);
    });
  }
})();
