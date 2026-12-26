// Reads which kind of link a token is, only to choose the page's wording. The server checks the signature.
export function linkAction(token) {
  try {
    const payload = token.split(".")[0].replace(/-/g, "+").replace(/_/g, "/");
    const action = atob(payload).split(":")[0].toLowerCase();
    return action === "confirm" || action === "unsubscribe" ? action : null;
  } catch {
    return null;
  }
}
