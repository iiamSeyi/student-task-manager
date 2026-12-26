import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export default function ResetPassword() {
  const [params] = useSearchParams();
  const token = params.get("token") ?? "";
  const { logout } = useAuth();
  const [form, setForm] = useState({ next: "", confirm: "" });
  const [state, setState] = useState({ busy: false, error: "", done: false, expired: !token });
  const set = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    const fail = (error) => setState({ busy: false, error, done: false, expired: false });
    if (form.next.length < 8) return fail("Use at least 8 characters for the new password.");
    if (form.next !== form.confirm) return fail("The new passwords do not match.");
    setState({ busy: true, error: "", done: false, expired: false });
    try {
      await api.resetPassword(token, form.next);
      // Whoever was logged in here may be someone else, so start clean.
      logout();
      setState({ busy: false, error: "", done: true, expired: false });
    } catch (err) {
      if (err.body?.error === "invalid_link") return setState({ busy: false, error: "", done: false, expired: true });
      const field = err.body?.fields?.newPassword;
      fail(field ? `The new password ${field}.` : "Could not change your password. Try again in a minute.");
    }
  };

  if (state.done || state.expired) {
    return (
      <div className="authPage">
        <div className="authCard card">
          <h1 className="pageTitle">{state.done ? "Password changed" : "This link no longer works"}</h1>
          <p className="pageSubtitle" role="status">
            {state.done
              ? "Log in with your new password."
              : "Reset links work once and expire after an hour. Send yourself a new one."}
          </p>
          <p>{state.done ? <Link to="/login">Log in</Link> : <Link to="/forgot-password">Get a new link</Link>}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="authPage">
      <div className="authCard card">
        <h1 className="pageTitle">Choose a new password</h1>
        <form onSubmit={handleSubmit}>
          <label className="fieldLabel">
            New password
            <input className="inputField" type="password" name="next" required autoComplete="new-password" value={form.next} onChange={set} />
          </label>
          <label className="fieldLabel">
            Confirm new password
            <input className="inputField" type="password" name="confirm" required autoComplete="new-password" value={form.confirm} onChange={set} />
          </label>
          {state.error && <p className="errorLine" role="alert">{state.error}</p>}
          <div className="buttonRow">
            <button className="btnPrimary" disabled={state.busy}>{state.busy ? "Saving…" : "Change password"}</button>
          </div>
        </form>
      </div>
    </div>
  );
}
