import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import Sidebar from "../components/Sidebar";
import TaskCard from "../components/TaskCard";
import ScheduleCard from "../components/ScheduleCard";
import { useTasks } from "../hooks/useTasks";

export default function Dashboard() {
  const navigate = useNavigate();
  const { tasks, loading } = useTasks();
  const [filter, setFilter] = useState('all');
  const [sortBy, setSortBy] = useState('priority');

  const filteredTasks = tasks.filter(task => {
    if (filter === 'all') return true;
    if (filter === 'personal') return !task.course;
    if (filter === 'course') return task.course;
    if (filter === 'shared') return task.isShared;
    return true;
  });

  const sortedTasks = [...filteredTasks].sort((a, b) => {
    if (sortBy === 'priority') {
      const priorityOrder = { High: 3, Medium: 2, Low: 1 };
      return priorityOrder[b.priority] - priorityOrder[a.priority];
    }
    if (sortBy === 'dueDate') {
      return new Date(a.dueDate) - new Date(b.dueDate);
    }
    return 0;
  });

  const tasksToday = sortedTasks.filter(task => {
    if (!task.dueDate) return false;
    const today = new Date().toDateString();
    return new Date(task.dueDate).toDateString() === today;
  });

  const tasksUpcoming = sortedTasks.filter(task => {
    if (!task.dueDate) return true;
    const today = new Date().toDateString();
    return new Date(task.dueDate).toDateString() !== today;
  });

  const days = [
    { name: "Monday", sessions: [] },
    { name: "Tuesday", sessions: [] },
    { name: "Wednesday", sessions: [] },
    { name: "Thursday", sessions: [] },
    { name: "Friday", sessions: [] },
    { name: "Saturday", sessions: [] },
    { name: "Sunday", sessions: [] },
  ];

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
              <option value="all">All tasks</option>
              <option value="personal">Personal</option>
              <option value="course">Course</option>
              <option value="shared">Shared</option>
            </select>
          </div>
        </header>

        <main className="pageInner">
          <section className="card">
            <div className="cardTitleRow">
              <div>
                <h2 className="pageTitle">Today's focus</h2>
                <p className="pageSubtitle">
                  Tasks due today
                </p>
              </div>
              <button className="btnPrimary">
                Generate study schedule
              </button>
            </div>
            {loading ? (
              <p>Loading tasks...</p>
            ) : tasksToday.length === 0 ? (
              <p className="sectionHint">No tasks due today</p>
            ) : (
              tasksToday.map((task) => (
                <TaskCard key={task._id} task={task} onEdit={(id) => navigate(`/edit/${id}`)} />
              ))
            )}
          </section>

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Upcoming tasks</h3>
            <div className="sortRow">
              <span className="sectionHint">Sort by</span>
              <select className="selectField" style={{ maxWidth: 160 }} value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
                <option value="priority">Priority</option>
                <option value="dueDate">Due date</option>
              </select>
            </div>
          </div>

          <div className="chipFilterRow">
            <button 
              className={`chipFilter ${filter === 'all' ? 'chipFilterActive' : ''}`}
              onClick={() => setFilter('all')}
            >
              All tasks
            </button>
            <button 
              className={`chipFilter ${filter === 'personal' ? 'chipFilterActive' : ''}`}
              onClick={() => setFilter('personal')}
            >
              Personal
            </button>
            <button 
              className={`chipFilter ${filter === 'course' ? 'chipFilterActive' : ''}`}
              onClick={() => setFilter('course')}
            >
              Course
            </button>
            <button 
              className={`chipFilter ${filter === 'shared' ? 'chipFilterActive' : ''}`}
              onClick={() => setFilter('shared')}
            >
              Shared
            </button>
          </div>

          {loading ? (
            <p>Loading tasks...</p>
          ) : tasksUpcoming.length === 0 ? (
            <p className="sectionHint">
              No tasks match your filter
            </p>
          ) : (
            tasksUpcoming.map((task) => (
              <TaskCard key={task._id} task={task} onEdit={(id) => navigate(`/edit/${id}`)} />
            ))
          )}

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Weekly study plan</h3>
            <span className="sectionHint">
              Generated using your tasks and availability
            </span>
          </div>
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(auto-fit, minmax(150px, 1fr))",
              gap: 12,
            }}
          >
            {days.map((day) => (
              <ScheduleCard key={day.name} day={day} />
            ))}
          </div>
        </main>
      </div>
    </div>
  );
}