/* Share links for the playground: the schema and the config travel inside the URL.

   Page chrome, like theme.js and playground-view.js — no Kotlin, no bundle. It works
   because initSite() does not carry the samples with it: it builds each editor from the
   text of its pane's static <pre>. That is a contract Entry.kt documents, so rewriting
   that text before the loader runs is enough to change what the editors open with,
   without touching a single piece of app state. Reading back out is just `.value` on two
   ordinary textareas.

   Deferred scripts run in document order, so this file's tag sits above js/playground.js.
   The decode starts as soon as this runs and the loader awaits it through the
   window.xdlPlaygroundSeed hook, which means a shared link still lands in the panes even
   if the bundle never loads and the page stays a pair of static samples.

   The payload rides in the FRAGMENT, never the query: GitHub Pages never receives it, so
   a snippet of real build config stays out of access logs, and fragments are stripped
   from Referer on the way out too.

   Format: `#p<v>.<base64url>` over a 4-byte big-endian schema length, the schema's UTF-8,
   then the config's. v1 is raw-deflated, v0 is not; encoding falls back to v0 where
   CompressionStream is missing, and both are always accepted on the way in.

   A link from a pair of the documentation, which hooks/playground_links.py writes, has a
   third part: `#p1.<base64url>.<source>`, where <source> is the base64url of the page and
   the section of the pair, such as `language/basics/#roots`. `.` is not in the base64url
   alphabet, so the pair ends at it. The banner then names that page, with a link back. */
(function () {
  'use strict';

  var PREFIX_DEFLATED = 'p1.';
  var PREFIX_PLAIN = 'p0.';
  /* A cap on what a link may expand to, so a hostile or accidental one cannot hand the
     evaluator megabytes of text in a reader's tab. Comfortably above any real snippet. */
  var MAX_BYTES = 128 * 1024;

  var schemaPane = document.getElementById('pg-schema-pane');
  var configPane = document.getElementById('pg-config-pane');
  var shareBtn = document.querySelector('.pg-share');
  var note = document.querySelector('.pg-shared-note');
  var resetBtn = document.querySelector('.pg-reset-sample');
  if (!schemaPane || !configPane || !shareBtn) return;

  /* ---------------- bytes ---------------- */

  function toBase64Url(bytes) {
    var s = '';
    for (var i = 0; i < bytes.length; i++) s += String.fromCharCode(bytes[i]);
    return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  }

  function fromBase64Url(text) {
    var s = atob(text.replace(/-/g, '+').replace(/_/g, '/'));
    var bytes = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) bytes[i] = s.charCodeAt(i);
    return bytes;
  }

  function join(chunks, total) {
    var out = new Uint8Array(total);
    var at = 0;
    for (var i = 0; i < chunks.length; i++) { out.set(chunks[i], at); at += chunks[i].length; }
    return out;
  }

  /* Reads the stream chunk by chunk with a running ceiling rather than buffering it whole.
     A few kilobytes of deflate can expand to a great deal more, and the point of the cap
     is never to hold that much, not to measure it afterwards. `limit` 0 means no ceiling,
     which is only ever the compressing direction, where the input is already in hand. */
  function through(bytes, Stream, kind, limit) {
    var stream = new Stream(kind);
    var writer = stream.writable.getWriter();
    writer.write(bytes).catch(function () {});
    writer.close().catch(function () {});
    var reader = stream.readable.getReader();
    var chunks = [];
    var total = 0;
    function pump() {
      return reader.read().then(function (r) {
        if (r.done) return join(chunks, total);
        total += r.value.length;
        if (limit && total > limit) {
          reader.cancel();
          throw new Error('shared snippet is too large');
        }
        chunks.push(r.value);
        return pump();
      });
    }
    return pump();
  }

  /* ---------------- the payload ---------------- */

  function pack(schema, config) {
    var enc = new TextEncoder();
    var s = enc.encode(schema);
    var c = enc.encode(config);
    var out = new Uint8Array(4 + s.length + c.length);
    new DataView(out.buffer).setUint32(0, s.length, false);
    out.set(s, 4);
    out.set(c, 4 + s.length);
    return out;
  }

  function unpack(bytes) {
    if (bytes.length < 4) throw new Error('payload too short');
    var len = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength).getUint32(0, false);
    if (len > bytes.length - 4) throw new Error('payload length out of range');
    var dec = new TextDecoder();
    return {
      schema: dec.decode(bytes.subarray(4, 4 + len)),
      config: dec.decode(bytes.subarray(4 + len)),
    };
  }

  function encode(schema, config) {
    var raw = pack(schema, config);
    if (typeof CompressionStream !== 'function') {
      return Promise.resolve(PREFIX_PLAIN + toBase64Url(raw));
    }
    return through(raw, CompressionStream, 'deflate-raw', 0).then(function (bytes) {
      return PREFIX_DEFLATED + toBase64Url(bytes);
    });
  }

  /* The parts of a fragment, or null when it holds no snippet. Both prefixes have the
     same length. */
  function parts(fragment) {
    var deflated = fragment.indexOf(PREFIX_DEFLATED) === 0;
    if (!deflated && fragment.indexOf(PREFIX_PLAIN) !== 0) return null;
    var rest = fragment.slice(PREFIX_DEFLATED.length);
    var dot = rest.indexOf('.');
    return {
      deflated: deflated,
      pair: dot < 0 ? rest : rest.slice(0, dot),
      source: dot < 0 ? null : rest.slice(dot + 1),
    };
  }

  function decode(link) {
    var deflated = link.deflated;
    var bytes = fromBase64Url(link.pair);
    if (!deflated) {
      if (bytes.length > MAX_BYTES) throw new Error('shared snippet is too large');
      return Promise.resolve(unpack(bytes));
    }
    return through(bytes, DecompressionStream, 'deflate-raw', MAX_BYTES).then(unpack);
  }

  /* ---------------- the panes ---------------- */

  /* The <code> inside the pane's static <pre>, which is what initSite() reads. Writing
     `.textContent` rather than markup is also what makes link content harmless: it is
     never parsed as HTML, whoever sent the link. */
  function sampleCode(pane) {
    return pane.querySelector('pre:not(.pg-hl) > code');
  }

  /* The editors once they exist, the static samples before that (or if the bundle never
     arrives), so sharing works in both states. */
  function paneText(pane) {
    var ta = pane.querySelector('.pg-editor textarea');
    if (ta) return ta.value;
    var code = sampleCode(pane);
    return code ? code.textContent : '';
  }

  function seed(snippet) {
    sampleCode(schemaPane).textContent = snippet.schema;
    sampleCode(configPane).textContent = snippet.config;
    /* Deliberately NOT a data-pg-live element: those are revealed whenever live editors
       exist, and this one belongs on screen only when a link actually brought a snippet. */
    if (note) note.hidden = false;
    return true;
  }

  /* ---------------- the page of a pair ---------------- */

  /* The page that a link names as its source, with the title of its entry in the nav of
     this page, or null. Only a page of the site gets a link back, so a crafted link cannot
     send a reader to another site. */
  function sourcePage(text) {
    var path, base;
    try {
      path = new TextDecoder('utf-8', { fatal: true }).decode(fromBase64Url(text));
      base = JSON.parse(document.getElementById('__config').textContent).base;
    } catch (e) {
      return null;
    }
    /* The path of a page, empty for the home page, and the id of a section. */
    if (!/^([a-z0-9][a-z0-9._\/-]*\/)?(#[A-Za-z0-9_-]+)?$/.test(path)) return null;
    var target = new URL(path, new URL(base + '/', location.href));
    if (target.origin !== location.origin) return null;
    var entries = document.querySelectorAll('.md-nav__link[href]');
    for (var i = 0; i < entries.length; i++) {
      if (new URL(entries[i].getAttribute('href'), location.href).pathname === target.pathname) {
        return { url: target.href, title: entries[i].textContent.replace(/\s+/g, ' ').trim() };
      }
    }
    return null;
  }

  /* Names the page in the banner, with a link back to the section of the pair. A plain
     click goes back in history, where the browser restores the page at its scroll
     position, but only from the history entry of the arrival, which this marks, and only
     when the reader came from that page. Otherwise the link opens the section. */
  function showSource(source, snippet) {
    var plain = note && note.querySelector('.pg-shared-plain');
    var from = note && note.querySelector('.pg-shared-from');
    var back = from && from.querySelector('.pg-shared-back');
    if (!plain || !back) return;
    back.textContent = source.title;
    back.href = source.url;
    plain.hidden = true;
    from.hidden = false;
    history.replaceState(Object.assign({}, history.state, { xdlPairArrival: true }), '');

    function canGoBack() {
      if (!history.state || !history.state.xdlPairArrival) return false;
      /* A tab where the reader opened the link, with Ctrl-click for example, has the referrer
         but no page to go back to, and history.back() would do nothing there. */
      var hasPrevious = window.navigation && typeof window.navigation.canGoBack === 'boolean'
        ? window.navigation.canGoBack
        : history.length > 1;
      if (!hasPrevious) return false;
      var referrer;
      try {
        referrer = new URL(document.referrer);
      } catch (e) {
        return false;
      }
      var target = new URL(source.url);
      return referrer.origin === target.origin && referrer.pathname === target.pathname;
    }

    back.addEventListener('click', function (event) {
      if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
      if (!canGoBack()) return;
      event.preventDefault();
      history.back();
    });

    /* Escape in the full-viewport mode goes back too (js/playground-view.js), but only while
       the panes still hold the pair of the link: going back drops the edits of the panes. */
    window.xdlPairBack = {
      available: function () {
        return canGoBack() &&
          paneText(schemaPane) === snippet.schema && paneText(configPane) === snippet.config;
      },
      go: function () {
        if (!this.available()) return false;
        history.back();
        return true;
      },
    };
  }

  /* ---------------- wiring ---------------- */

  var fragment = location.hash.slice(1);
  var link = fragment ? parts(fragment) : null;
  var pending = null;
  if (link) {
    try {
      pending = decode(link);
    } catch (e) {
      pending = Promise.reject(e);
    }
    if (pending) {
      pending = pending.then(function (snippet) {
        seed(snippet);
        /* The banner never stops the snippet from landing. */
        try {
          var source = link.source && sourcePage(link.source);
          if (source) showSource(source, snippet);
        } catch (e) {
          console.warn('xdl: could not show the page of the shared snippet', e);
        }
        return true;
      }, function (err) {
        /* A corrupt or truncated link leaves the page's own samples in place rather than
           half a document; the loader starts the editors either way. */
        console.warn('xdl: could not read the shared snippet in this link', err);
        return false;
      });
      window.xdlPlaygroundSeed = function () { return pending; };
      /* The same promise, resolving to whether a snippet actually landed, published for
         page chrome that wants to react to one (js/playground-view.js opens the
         full-viewport mode on it). A promise rather than an event on purpose: the decode
         can settle in the microtask gap between two deferred scripts, so an event could
         fire before a later script had subscribed, and would do it only sometimes. */
      window.xdlSharedSnippet = pending;
    }
  }

  var revert = null;
  function flash(message) {
    if (revert) clearTimeout(revert);
    shareBtn.textContent = message;
    revert = setTimeout(function () {
      shareBtn.textContent = 'Share';
      revert = null;
    }, 2000);
  }

  shareBtn.addEventListener('click', function () {
    encode(paneText(schemaPane), paneText(configPane)).then(function (payload) {
      var url = location.origin + location.pathname + location.search + '#' + payload;
      /* replaceState, not assignment: the address bar becomes the shareable link without
         another history entry, and without the jump a hash assignment would trigger. */
      history.replaceState(null, '', '#' + payload);
      if (!navigator.clipboard) return flash('Link is in the address bar');
      navigator.clipboard.writeText(url).then(
        function () { flash('Link copied'); },
        function () { flash('Link is in the address bar'); }
      );
    }, function (err) {
      console.warn('xdl: could not build a share link', err);
      flash('Could not build a link');
    });
  });

  if (resetBtn) {
    /* A reload without the fragment, rather than writing the samples back into live
       editors: it goes through the same seeding path as an ordinary visit, so there is
       one way for text to reach the panes instead of two. `replace` keeps the shared
       link out of the back button's way. */
    resetBtn.addEventListener('click', function () {
      location.replace(location.pathname + location.search);
    });
  }
})();
