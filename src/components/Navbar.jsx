export default function Navbar() {
  return (
    <header className="topNav">
      <div>
        <div className="topNavTitle">Dashboard</div>
        <div className="topNavSubtitle">
          Prioritized view of tasks, reminders, and study plan
        </div>
      </div>
      <div className="topNavRight">
        <select className="topNavSelect">
          <option>All tasks</option>
          <option>Personal</option>
          <option>Course</option>
          <option>Shared</option>
        </select>
      </div>
    </header>
  );
}
