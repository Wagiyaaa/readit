const key = "logged-in";

/**
 * Whether you were logged in last time. The columns depend on it, so this lets
 * them stand in the right place before the server has answered.
 */
export function wasLoggedIn() {
  try {
    return localStorage.getItem(key) === "yes";
  } catch {
    return false; // some browsers refuse to store anything
  }
}

export function rememberLoggedIn(loggedIn: boolean) {
  try {
    localStorage.setItem(key, loggedIn ? "yes" : "no");
  } catch {}
}
