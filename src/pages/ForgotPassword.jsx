import { useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";

export default function ForgotPassword() {
  const [email, setEmail] = useState("");
  const [state, setState] = useState({ busy: false, error: "", sentTo: "" });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setState({ busy: true, error: "", sentTo: "" });
    try {
      await api.forgotPassword(email.trim());
      setState({ busy: false, error: "", sentTo: email.trim() });
    } catch (err) {
      const known = ["too_many_requests", "email_unavailable"].includes(err.body?.error);
      setState({ busy: false, sentTo: "", error: known ? err.message : "Could not send the link. Check the address and try again." });
    }
  };

  return (
    <div className="authPage">
      <div className="authCard card">
        <h1 className="pageTitle">{state.sentTo ? "Check your email" : "Reset your password"}</h1>
        {state.sentTo ? (
          <p className="pageSubtitle" role="status">
            If {state.sentTo} has an account, a reset link is on its way. It works for one hour. Look in spam too.
          </p>
        ) : (
          <form onSubmit={handleSubmit}>
            <p className="pageSubtitle">Enter the email you signed up with, and we'll send you a link.</p>
            <label className="fieldLabel">
              Email
              <input className="inputField" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
            </label>
            {state.error && <p className="errorLine" role="alert">{state.error}</p>}
            <div className="buttonRow">
              <button className="btnPrimary" disabled={state.busy}>{state.busy ? "Sending…" : "Send reset link"}</button>
            </div>
          </form>
        )}
        <p style={{ marginTop: 16, fontSize: 13 }}><Link to="/login">Back to log in</Link></p>
      </div>
    </div>
  );
}
