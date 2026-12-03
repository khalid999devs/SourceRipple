// A non-secret flag that says this browser had a session before. The session cookie itself is
// http-only, so public pages read this flag to decide whether asking for the current user is worth
// a request (an anonymous visitor would only get a 401).
const KEY = 'sourceripple.signed-in';

export function hasSessionHint(): boolean {
  try {
    return window.localStorage.getItem(KEY) === '1';
  } catch {
    return false;
  }
}

export function setSessionHint(signedIn: boolean): void {
  try {
    if (signedIn) {
      window.localStorage.setItem(KEY, '1');
    } else {
      window.localStorage.removeItem(KEY);
    }
  } catch {
    // Storage can be blocked; the hint is only an optimisation.
  }
}
