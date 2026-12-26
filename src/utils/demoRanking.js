// The landing page demo uses the same formula as the backend's RuleBasedScorer.
const WEIGHTS = { High: 1, Medium: 0.6, Low: 0.2 };

export function demoScore({ days, priority }) {
  return 70 * (0.9 / (1 + days / 3)) + 30 * WEIGHTS[priority];
}

export function dueLabel(days) {
  if (days === 0) return "Due today";
  if (days === 1) return "Due tomorrow";
  return `Due in ${days} days`;
}

export function rankDemo(tasks) {
  return [...tasks].sort((a, b) => demoScore(b) - demoScore(a) || a.days - b.days);
}
