import { NavLink } from "react-router-dom";

export default function Sidebar() {
  return (
    <aside className="sidebarRoot">
      <div className="sidebarHeader">
        <div className="sidebarLogoMark">ST</div>
        <div>
          <div className="sidebarTitle">Student Tasks</div>
          <div className="sidebarSubtitle">Task Manager</div>
        </div>
      </div>

      <nav className="sidebarNav">
        <NavLink to="/dashboard" className="sidebarLink">
          Dashboard
        </NavLink>
        <NavLink to="/create" className="sidebarLink">
          Create Task
        </NavLink>
        <NavLink to="/groups" className="sidebarLink">
          Groups
        </NavLink>
        <NavLink to="/import" className="sidebarLink">
          Import Syllabus
        </NavLink>
        <NavLink to="/settings" className="sidebarLink">
          Settings
        </NavLink>
      </nav>

      <div className="sidebarFooter">
        <div className="sidebarUserName">Logged in as Seyi</div>
        <button className="btnGhost" style={{ width: "100%", marginTop: 8 }}>
          Log out
        </button>
      </div>
    </aside>
  );
}
