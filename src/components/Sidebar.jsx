import { NavLink } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Sidebar() {
  const { user, logout } = useAuth();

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
        <NavLink to="/settings" className="sidebarLink">
          Settings
        </NavLink>
      </nav>

      <div className="sidebarFooter">
        <div className="sidebarUserName">Logged in as {user?.name || 'User'}</div>
        <button className="sidebarLogout" onClick={logout}>
          Log out
        </button>
      </div>
    </aside>
  );
}