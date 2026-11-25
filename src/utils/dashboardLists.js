// Pure list logic for the dashboard. Items are ranked entries: { task, rank, score, reason }.
// Dates are "YYYY-MM-DD" strings, which compare correctly as strings.

export function splitRanked(ranked, todayStr) {
  const focus = [];
  const upcoming = [];
  for (const item of ranked) {
    const due = item.task.dueDate;
    if (due && due <= todayStr) focus.push(item);
    else upcoming.push(item);
  }
  return { focus, upcoming };
}

export function applyFilter(ranked, filter) {
  switch (filter) {
    case "personal":
      return ranked.filter((i) => !i.task.course);
    case "course":
      return ranked.filter((i) => !!i.task.course);
    case "shared":
      return ranked.filter((i) => !!i.task.isShared);
    default:
      return [...ranked];
  }
}

export function sortRanked(ranked, sortBy) {
  const out = [...ranked];
  if (sortBy !== "dueDate") return out;
  return out.sort((a, b) => {
    const da = a.task.dueDate;
    const db = b.task.dueDate;
    if (da === db) return 0;
    if (!da) return 1;
    if (!db) return -1;
    return da < db ? -1 : 1;
  });
}
