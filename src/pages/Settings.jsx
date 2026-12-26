import { useState } from "react";
import Sidebar from "../components/Sidebar";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import { addCourse, MAX_COURSE_LENGTH } from "../utils/courses";

// Server errors whose message is written for the user.
const SHOWN_ERRORS = ["invalid_password", "email_unavailable", "too_many_requests"];

function errorText(err, fallback) {
  const field = Object.values(err.body?.fields ?? {})[0];
  if (SHOWN_ERRORS.includes(err.body?.error)) return err.message;
  return field ? `That value ${field}.` : fallback;
}

// Shared saving state and result message for each settings section.
function useAction() {
  const [state, setState] = useState({ busy: false, error: "", done: "" });
  const run = async (action, done, fallback) => {
    setState({ busy: true, error: "", done: "" });
    try {
      await action();
      setState({ busy: false, error: "", done });
      return true;
    } catch (err) {
      setState({ busy: false, error: errorText(err, fallback), done: "" });
      return false;
    }
  };
  const fail = (error) => setState({ busy: false, error, done: "" });
  return { ...state, run, fail };
}

function Result({ error, done }) {
  if (error) return <p className="errorLine" role="alert">{error}</p>;
  return <p className="doneLine" role="status">{done}</p>;
}

function ProfileSection() {
  const { user, updateUser } = useAuth();
  const [name, setName] = useState(user?.name ?? "");
  const action = useAction();

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!name.trim()) return action.fail("Enter your name.");
    action.run(async () => updateUser(await api.updateName(name)), "Name saved.", "Could not save your name. Try again.");
  };

  return (
    <section className="card settingsSection">
      <h2 className="sectionTitle">Profile</h2>
      <form onSubmit={handleSubmit}>
        <label className="fieldLabel">
          Name
          <input className="inputField" value={name} maxLength={100} autoComplete="name" onChange={(e) => setName(e.target.value)} />
        </label>
        <p className="settingsEmail">Signed in as {user?.email}</p>
        <Result {...action} />
        <button className="btnPrimary" disabled={action.busy}>Save name</button>
      </form>
    </section>
  );
}

function CoursesSection() {
  const { user, saveCourses } = useAuth();
  const [name, setName] = useState("");
  const action = useAction();
  const courses = user?.courses ?? [];

  const handleAdd = async (e) => {
    e.preventDefault();
    const result = addCourse(courses, name);
    if (result.error) return action.fail(result.error);
    const saved = await action.run(() => saveCourses(result.courses), `${name.trim()} added.`, "Could not add the course. Try again.");
    if (saved) setName("");
  };

  const handleRemove = (course) =>
    action.run(() => saveCourses(courses.filter((c) => c !== course)), `${course} removed.`, "Could not remove the course. Try again.");

  return (
    <section className="card settingsSection">
      <h2 className="sectionTitle">Courses</h2>
      <p className="pageSubtitle">
        Pick from these when you create a task. Removing one leaves its existing tasks unchanged.
      </p>
      {courses.length === 0 ? (
        <p className="sectionHint">No courses yet. Add your first one below.</p>
      ) : (
        <ul className="courseList">
          {courses.map((course) => (
            <li key={course}>
              <span>{course}</span>
              <button className="btnGhost" onClick={() => handleRemove(course)} disabled={action.busy} aria-label={`Remove ${course}`}>
                Remove
              </button>
            </li>
          ))}
        </ul>
      )}
      <form onSubmit={handleAdd}>
        <label className="fieldLabel">
          Course name
          <input className="inputField" value={name} maxLength={MAX_COURSE_LENGTH} placeholder="BIOL 101" onChange={(e) => setName(e.target.value)} />
        </label>
        <Result {...action} />
        <button className="btnPrimary" disabled={action.busy}>Add course</button>
      </form>
    </section>
  );
}

function EmailSection() {
  const { user, updateUser } = useAuth();
  const action = useAction();
  const on = !!user?.dailyEmail;

  const handleClick = () =>
    on
      ? action.run(async () => updateUser(await api.stopDailyEmail()), "Morning email turned off.", "Could not turn it off. Try again.")
      : action.run(api.requestDailyEmail, `Check ${user?.email} for a confirmation link. Look in spam too.`, "Could not send the confirmation. Try again.");

  return (
    <section className="card settingsSection">
      <h2 className="sectionTitle">Morning email</h2>
      <p className="pageSubtitle">
        One email on mornings when something is overdue, due today or due tomorrow. It is {on ? "on" : "off"}.
      </p>
      <Result {...action} />
      <div className="buttonRow">
        <button className={on ? "btnGhost" : "btnPrimary"} onClick={handleClick} disabled={action.busy}>
          {on ? "Turn off" : "Turn on"}
        </button>
      </div>
    </section>
  );
}

const EMPTY_PASSWORDS = { current: "", next: "", confirm: "" };

function PasswordSection() {
  const [form, setForm] = useState(EMPTY_PASSWORDS);
  const action = useAction();
  const set = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (form.next.length < 8) return action.fail("Use at least 8 characters for the new password.");
    if (form.next !== form.confirm) return action.fail("The new passwords do not match.");
    const saved = await action.run(() => api.changePassword(form.current, form.next), "Password changed.", "Could not change your password. Try again.");
    if (saved) setForm(EMPTY_PASSWORDS);
  };

  return (
    <section className="card settingsSection">
      <h2 className="sectionTitle">Password</h2>
      <form onSubmit={handleSubmit}>
        <label className="fieldLabel">
          Current password
          <input className="inputField" type="password" name="current" required autoComplete="current-password" value={form.current} onChange={set} />
        </label>
        <label className="fieldLabel">
          New password
          <input className="inputField" type="password" name="next" required autoComplete="new-password" value={form.next} onChange={set} />
        </label>
        <label className="fieldLabel">
          Confirm new password
          <input className="inputField" type="password" name="confirm" required autoComplete="new-password" value={form.confirm} onChange={set} />
        </label>
        <Result {...action} />
        <button className="btnPrimary" disabled={action.busy}>Change password</button>
      </form>
    </section>
  );
}

function DeleteSection() {
  const { logout } = useAuth();
  const [open, setOpen] = useState(false);
  const [password, setPassword] = useState("");
  const action = useAction();

  const handleDelete = async (e) => {
    e.preventDefault();
    const deleted = await action.run(() => api.deleteAccount(password), "", "Could not delete your account. Try again.");
    if (deleted) logout();
  };

  return (
    <section className="card settingsSection">
      <h2 className="sectionTitle">Delete account</h2>
      <p className="pageSubtitle">
        Permanently deletes your account, tasks, courses and study schedule. This can't be undone.
      </p>
      {!open ? (
        <button className="btnGhost" onClick={() => setOpen(true)}>Delete account…</button>
      ) : (
        <form onSubmit={handleDelete}>
          <label className="fieldLabel">
            Enter your password to confirm
            <input className="inputField" type="password" required autoFocus autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
          </label>
          <Result {...action} />
          <div className="buttonRow">
            <button className="btnDanger" disabled={action.busy}>Delete account</button>
            <button type="button" className="btnGhost" onClick={() => { setOpen(false); setPassword(""); }}>Cancel</button>
          </div>
        </form>
      )}
    </section>
  );
}

export default function Settings() {
  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <header className="topNav">
          <div>
            <h1 className="topNavTitle">Settings</h1>
            <div className="topNavSubtitle">Your profile, courses, morning email and password</div>
          </div>
        </header>
        <main className="pageInner settingsPage">
          <ProfileSection />
          <CoursesSection />
          <EmailSection />
          <PasswordSection />
          <DeleteSection />
        </main>
      </div>
    </div>
  );
}
