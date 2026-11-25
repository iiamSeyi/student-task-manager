const WEEKDAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

const pad = (n) => String(n).padStart(2, "0");

// "YYYY-MM-DD" -> Date at local midnight (new Date("YYYY-MM-DD") would be UTC).
export function parseLocalDate(str) {
  if (!str) return null;
  const [y, m, d] = String(str).split("T")[0].split("-").map(Number);
  if (!y || !m || !d) return null;
  return new Date(y, m - 1, d);
}

export function todayISO(now = new Date()) {
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

export function formatDueLabel(str, now = new Date()) {
  const due = parseLocalDate(str);
  if (!due) return null;
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  // Round to absorb DST shifts between the two local midnights.
  const days = Math.round((due - today) / 86400000);
  if (days < 0) return "Overdue";
  if (days === 0) return "Today";
  if (days === 1) return "Tomorrow";
  if (days <= 6) return WEEKDAYS[due.getDay()];
  return `${MONTHS[due.getMonth()]} ${due.getDate()}`;
}
