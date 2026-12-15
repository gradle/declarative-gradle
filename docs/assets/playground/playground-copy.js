/* The copy buttons of the playground's panes.

   Page chrome, like playground-view.js: no Kotlin, no bundle. Each pane's button is in the
   template, in a .pg-code box with the pane's code, and initSite() reveals it with the
   other data-pg-live elements. The button carries Material's classes and a
   data-clipboard-text attribute, so Material's clipboard handler copies it and shows the
   same "Copied to clipboard" toast as every other code block of the site.

   That handler reads data-clipboard-text when the click bubbles up to the document. This
   file listens in the capture phase, before it, and writes the current text of the pane
   into the attribute:
   - an editor: the value of its textarea;
   - the effective view: its code lines, without the provenance chips.

   The box also gets --pg-scrollbar, the width of the vertical scroll bar of its scrolling
   child, so that the button stays left of the scroll bar. */
(function () {
  'use strict';

  var stage = document.getElementById('pg-stage');
  if (!stage) return;

  /* The effective view writes a zero-width space into an empty line, to give it a height. */
  var ZERO_WIDTH_SPACE = /​/g;

  function effectiveText(code) {
    var lines = code.querySelectorAll('.pg-eff-code');
    var out = [];
    for (var i = 0; i < lines.length; i++) out.push(lines[i].textContent.replace(ZERO_WIDTH_SPACE, ''));
    return out.join('\n');
  }

  function paneText(box) {
    var ta = box.querySelector('.pg-editor textarea');
    if (ta) return ta.value;
    var code = box.querySelector('code.pg-eff-doc');
    return code ? effectiveText(code) : '';
  }

  stage.addEventListener('click', function (e) {
    var button = e.target.closest && e.target.closest('.pg-code .md-code__button');
    if (!button) return;
    var text = paneText(button.closest('.pg-code')).replace(/\s+$/, '');
    if (!text) {
      /* Nothing to copy, such as an effective view that diagnostics block. With an empty
         attribute, Material's handler would look for a data-clipboard-target, and fail. */
      e.stopPropagation();
      return;
    }
    button.setAttribute('data-clipboard-text', text);
  }, true);

  /* initSite() puts the editors into the boxes, maybe after this file runs, when a shared
     link has to be decoded first. So each box measures the scroller it has when it resizes,
     and the observer also watches the boxes for that late editor. */
  if (!window.ResizeObserver) return;
  function scroller(box) {
    return box.querySelector('.pg-editor textarea') || box.querySelector('pre');
  }
  function measure(box) {
    var el = scroller(box);
    if (!el) return;
    box.style.setProperty('--pg-scrollbar', (el.offsetWidth - el.clientWidth) + 'px');
  }
  var watched = [];
  var observer = new ResizeObserver(function (entries) {
    for (var i = 0; i < entries.length; i++) {
      var box = entries[i].target.closest('.pg-code');
      if (!box) continue;
      var el = scroller(box);
      if (el && watched.indexOf(el) < 0) { watched.push(el); observer.observe(el); }
      measure(box);
    }
  });
  var boxes = stage.querySelectorAll('.pg-code');
  for (var i = 0; i < boxes.length; i++) observer.observe(boxes[i]);
})();
