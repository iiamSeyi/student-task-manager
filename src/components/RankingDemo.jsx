import { useLayoutEffect, useRef, useState } from "react";
import { dueLabel, rankDemo } from "../utils/demoRanking";

const SAMPLE = [
  { id: "essay", title: "Draft history essay", days: 4, priority: "Medium" },
  { id: "exam", title: "Study for biology exam", days: 2, priority: "High" },
  { id: "books", title: "Return library books", days: 1, priority: "Low" },
  { id: "problems", title: "Finish calculus problem set", days: 6, priority: "High" },
];
const MAX_DAYS = 14;

export default function RankingDemo() {
  const [tasks, setTasks] = useState(SAMPLE);
  const rows = useRef(new Map());
  const tops = useRef(new Map());
  const lastControl = useRef(null);
  const ranked = rankDemo(tasks);

  // Slide rows from their old position to the new one, and keep focus on the control just used.
  useLayoutEffect(() => {
    const still = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    rows.current.forEach((el, id) => {
      const top = el.offsetTop;
      const before = tops.current.get(id);
      if (!still && before !== undefined && before !== top) {
        el.animate([{ transform: `translateY(${before - top}px)` }, { transform: "none" }], { duration: 320, easing: "cubic-bezier(.2,.8,.2,1)" });
      }
      tops.current.set(id, top);
    });
    const control = lastControl.current;
    if (control && document.activeElement !== control && !control.disabled) control.focus();
    lastControl.current = null;
  }, [tasks]);

  const change = (e, id, patch) => {
    lastControl.current = e.currentTarget;
    setTasks((prev) => prev.map((t) => (t.id === id ? { ...t, ...patch } : t)));
  };

  return (
    <div className="demo">
      <p className="demoIntro">Change a due date or priority and watch the order update.</p>
      <ol className="demoList">
        {ranked.map((t) => (
          <li key={t.id} className="demoRow" ref={(el) => { if (el) rows.current.set(t.id, el); else rows.current.delete(t.id); }}>
            <div className="demoText">
              <span className="demoTitle">{t.title}</span>
              <span className="demoDue">{dueLabel(t.days)}</span>
            </div>
            <div className="demoControls">
              <button type="button" aria-label={`Make ${t.title} due a day sooner`} disabled={t.days === 0} onClick={(e) => change(e, t.id, { days: t.days - 1 })}>−</button>
              <button type="button" aria-label={`Make ${t.title} due a day later`} disabled={t.days === MAX_DAYS} onClick={(e) => change(e, t.id, { days: t.days + 1 })}>+</button>
              <select aria-label={`Priority of ${t.title}`} value={t.priority} onChange={(e) => change(e, t.id, { priority: e.target.value })}>
                <option>High</option>
                <option>Medium</option>
                <option>Low</option>
              </select>
            </div>
          </li>
        ))}
      </ol>
      <p className="srOnly" aria-live="polite">Do first: {ranked[0].title}</p>
    </div>
  );
}
