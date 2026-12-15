// A link to a content tab selects its label in every tab set, as a click on the tab does with
// content.tabs.link in mkdocs.yml. Material selects only the tab of the link, and on a change it
// scrolls to keep the first tab set in place, so this script scrolls the linked set back.
function selectLinkedTab() {
  const id = decodeURIComponent(location.hash.slice(1));
  const input = id && document.getElementById(id);
  if (!input || !input.matches(".tabbed-set > input")) return;
  const set = input.closest(".tabbed-set");
  const top = set.getBoundingClientRect().top;
  input.checked = true;
  input.dispatchEvent(new Event("change"));
  window.scrollBy(0, set.getBoundingClientRect().top - top);
}

// After Material, which listens to the tabs from its own subscription.
document$.subscribe(() => setTimeout(selectLinkedTab));
window.addEventListener("hashchange", selectLinkedTab);
