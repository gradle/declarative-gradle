/* Playground loader. The editor experience lives in the :playground-app module of gradle/xdl,
   shipped as playground/xdl-playground-app.js (GENERATED; regenerate with
   scripts/refresh-playground-bundle.sh, always in the same commit as this loader).
   initSite() is a progressive enhancement — without JS, or if the bundle fails to
   load, the page stays a readable pair of static samples. */
(function () {
  'use strict';
  var mod = window['xdl-playground-app'];
  if (!mod) return;
  function start() {
    mod.xdl.playground.app.initSite();
  }
  /* initSite() builds each editor from the text of its pane's static <pre>, so anything
     that wants to change what the editors open with has to land before it runs. The one
     hook: js/playground-share.js sets this when the URL carries a shared snippet, and
     resolves once it has rewritten the panes. Decoding a link is async, hence the
     promise. Absent, or rejected, the editors open on the page's own samples. */
  var seed = window.xdlPlaygroundSeed;
  if (seed) seed().then(start, start); else start();
})();
