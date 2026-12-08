const requestError = document.getElementById('request-error');
const announcer = document.getElementById('announcer');
const focusAfterRequest = new WeakMap();

function contextualFocus() {
  return document.querySelector('#main-content [aria-invalid="true"]')
    || document.querySelector('#main-content [data-page-focus]');
}

function announceNotice() {
  const notice = document.querySelector('[data-notice]');
  if (!notice) return;
  announcer.textContent = notice.querySelector('[data-notice-message]').textContent;
  window.setTimeout(() => {
    if (!notice.contains(document.activeElement)) notice.hidden = true;
  }, 6500);
}

function showRequestError(message) {
  requestError.hidden = false;
  requestError.querySelector('[data-error-message]').textContent = message;
}

function closeMobileNav(nav, restoreFocus = false) {
  nav.open = false;
  if (restoreFocus) nav.querySelector('summary').focus();
}

function focusNewList() {
  if (location.hash === '#new-list') document.getElementById('name')?.focus();
}

contextualFocus()?.focus();
focusNewList();
announceNotice();
window.addEventListener('hashchange', focusNewList);

document.addEventListener('htmx:beforeRequest', ({detail: {elt, xhr}}) => {
  requestError.hidden = true;
  requestError.querySelector('[data-error-message]').textContent = '';
  announcer.textContent = '';
  focusAfterRequest.set(xhr, elt.dataset.afterFocus || document.activeElement?.id);
});

document.addEventListener('htmx:afterSettle', ({detail: {xhr}}) => {
  const requestedId = focusAfterRequest.get(xhr);
  const target = contextualFocus()
    || document.getElementById(requestedId)
    || document.querySelector('.filters [aria-current="page"]')
    || document.getElementById('page-title');
  target?.focus({preventScroll: target === document.activeElement});
  announceNotice();
});

document.addEventListener('htmx:historyRestore', () => {
  requestError.hidden = true;
  (contextualFocus() || document.getElementById('page-title'))?.focus();
});

document.addEventListener('htmx:historyCacheMissLoadError', () => {
  window.location.reload();
});

document.addEventListener('htmx:responseError', ({detail: {xhr}}) => {
  const message = {
    400: 'The request was invalid. Check the form and try again.',
    403: 'This form could not be verified. Reload the page and try again.',
    404: 'This list or task is no longer available.',
  }[xhr.status];
  showRequestError(message || 'The request could not be completed. Try again.');
});

for (const event of ['htmx:sendError', 'htmx:timeout']) {
  document.addEventListener(event, () => showRequestError('Could not reach the application. Try again.'));
}

document.addEventListener('keydown', (event) => {
  if (event.key !== 'Escape' || event.defaultPrevented) return;
  const nav = document.querySelector('.mobile-nav[open]');
  if (nav) {
    event.preventDefault();
    closeMobileNav(nav, true);
    return;
  }
  const cancel = event.target.closest('.inline-form, .confirmation')?.querySelector('[data-escape-link]');
  if (cancel) {
    event.preventDefault();
    cancel.click();
  }
});

document.addEventListener('focusin', ({target}) => {
  const nav = document.querySelector('.mobile-nav[open]');
  if (nav && !nav.contains(target)) closeMobileNav(nav);
});

document.addEventListener('click', ({target}) => {
  const dismiss = target.closest('[data-dismiss]');
  if (dismiss) {
    dismiss.closest('.feedback').hidden = true;
    document.getElementById('page-title')?.focus({preventScroll: true});
  }
  const nav = document.querySelector('.mobile-nav[open]');
  if (nav && !nav.contains(target)) closeMobileNav(nav);
  if (target.closest('[data-focus-link]')) requestAnimationFrame(focusNewList);
});
