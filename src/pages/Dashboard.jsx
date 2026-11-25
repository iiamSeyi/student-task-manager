import { useState, useEffect, useMemo } from "react";
import { useNavigate } from "react-router-dom";
import Sidebar from "../components/Sidebar";
import TaskCard from "../components/TaskCard";
import ScheduleCard from "../components/ScheduleCard";
import { usePrioritizedTasks } from "../hooks/usePrioritizedTasks";
import { useSchedule } from "../hooks/useSchedule";
import api from "../services/api";
import { todayISO } from "../utils/dates";
import { splitRanked, applyFilter, sortRanked } from "../utils/dashboardLists";

const FILTERS = [
  ["all", "All tasks"],
  ["personal", "Personal"],
  ["course", "Course"],
  ["shared", "Shared"],
];

export default function Dashboard() {
  const navigate = useNavigate();
  const { data, loading, error } = usePrioritizedTasks();
  const { schedule, generating, error: scheduleError, generate } = useSchedule();
  const [filter, setFilter] = useState("all");
  const [sortBy, setSortBy] = useState("priority");
  const [showCompleted, setShowCompleted] = useState(false);
  const [completed, setCompleted] = useState(null);
  const [completedError, setCompletedError] = useState(null);

  // Completed tasks are only fetched once the section is first expanded.
  useEffect(() => {
    if (!showCompleted || completed !== null) return;
    let cancelled = false;
    api
      .getTasks()
      .then((all) => {
        if (!cancelled) setCompleted(all.filter((t) => t.completed === true));
      })
      .catch((err) => {
        if (!cancelled) setCompletedError(err.message);
      });
    return () => {
      cancelled = true;
    };
  }, [showCompleted, completed]);

  const { focus, upcoming } = useMemo(() => {
    const ranked = data?.tasks ?? [];
    const { focus, upcoming } = splitRanked(ranked, todayISO());
    return {
      focus: sortRanked(applyFilter(focus, filter), "priority"),
      upcoming: sortRanked(applyFilter(upcoming, filter), sortBy),
    };
  }, [data, filter, sortBy]);

  const openTask = (id) => navigate(`/edit/${id}`);
  const renderRanked = (item) => (
    <TaskCard key={item.task.id} task={item.task} rank={item.rank} reason={item.reason} onEdit={openTask} />
  );

  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <header className="topNav">
          <div>
            <div className="topNavTitle">Dashboard</div>
            <div className="topNavSubtitle">
              Prioritized view of tasks, reminders, and study plan
            </div>
          </div>
          <div className="topNavRight">
            <select className="topNavSelect" value={filter} onChange={(e) => setFilter(e.target.value)}>
              {FILTERS.map(([value, label]) => (
                <option key={value} value={value}>{label}</option>
              ))}
            </select>
          </div>
        </header>

        <main className="pageInner">
          <section className="card">
            <div className="cardTitleRow">
              <div>
                <h2 className="pageTitle">Today's focus</h2>
                <p className="pageSubtitle">
                  Tasks due today or overdue
                  {data && data.tasks?.length > 0 && (
                    <> · {data.source === "ai" ? "Ranked by AI" : "Ranked by rules (AI unavailable)"}</>
                  )}
                </p>
              </div>
              <div>
                <button className="btnPrimary" onClick={() => generate()} disabled={generating}>
                  {generating ? "Generating…" : "Generate study schedule"}
                </button>
                {schedule?.stale && (
                  <span className="sectionHint"> Schedule out of date. Regenerate?</span>
                )}
                {scheduleError && <p className="errorLine">{scheduleError}</p>}
              </div>
            </div>
            {loading ? (
              <p>Loading tasks...</p>
            ) : error ? (
              <p className="errorLine">Could not load tasks: {error}</p>
            ) : focus.length === 0 ? (
              <p className="sectionHint">No tasks due today</p>
            ) : (
              focus.map(renderRanked)
            )}
          </section>

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Upcoming tasks</h3>
            <div className="sortRow">
              <span className="sectionHint">Sort by</span>
              <select className="selectField" style={{ maxWidth: 160 }} value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
                <option value="priority">{data?.source === "ai" ? "AI ranking" : "Rule ranking"}</option>
                <option value="dueDate">Due date</option>
              </select>
            </div>
          </div>

          <div className="chipFilterRow">
            {FILTERS.map(([value, label]) => (
              <button
                key={value}
                className={`chipFilter ${filter === value ? "chipFilterActive" : ""}`}
                onClick={() => setFilter(value)}
              >
                {label}
              </button>
            ))}
          </div>

          {loading ? (
            <p>Loading tasks...</p>
          ) : error ? null : upcoming.length === 0 ? (
            <p className="sectionHint">No tasks match your filter</p>
          ) : (
            upcoming.map(renderRanked)
          )}

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Weekly study plan</h3>
            <span className="sectionHint">
              Generated using your tasks and availability
            </span>
          </div>
          {schedule ? (
            <div className="scheduleGrid">
              {schedule.days.map((day) => (
                <ScheduleCard key={day.date} day={day} />
              ))}
            </div>
          ) : (
            <p className="sectionHint">No schedule yet. Click Generate study schedule.</p>
          )}

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Completed{completed ? ` (${completed.length})` : ""}</h3>
            <button className="btnGhost" onClick={() => setShowCompleted((v) => !v)}>
              {showCompleted ? "Hide" : "Show"}
            </button>
          </div>
          {showCompleted &&
            (completedError ? (
              <p className="errorLine">Could not load completed tasks: {completedError}</p>
            ) : completed === null ? (
              <p>Loading tasks...</p>
            ) : completed.length === 0 ? (
              <p className="sectionHint">No completed tasks</p>
            ) : (
              completed.map((task) => (
                <TaskCard key={task.id} task={task} onEdit={openTask} />
              ))
            ))}
        </main>
      </div>
    </div>
  );
}
