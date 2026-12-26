import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";
import { linkAction } from "../utils/emailLink";

const TEXT = {
  confirm: {
    title: "Morning email",
    intro: "Get one email on mornings when something is overdue, due today or due tomorrow.",
    button: "Turn on morning email",
  },
  unsubscribe: {
    title: "Stop the morning email?",
    intro: "Your tasks and account stay as they are. You can turn the email back on in Settings.",
    button: "Stop the email",
  },
};

// A button, not an automatic request: mail scanners open links, and that must not confirm or unsubscribe anyone.
export default function EmailLink() {
  const [params] = useSearchParams();
  const token = params.get("token") ?? "";
  const { user, updateUser } = useAuth();
  const [state, setState] = useState({ busy: false, error: "", done: "" });
  const text = TEXT[linkAction(token)];

  const handleClick = async () => {
    setState({ busy: true, error: "", done: "" });
    try {
      const { dailyEmail } = await api.useEmailLink(token);
      // The link may belong to a different account than the one logged in here, so reload instead of assuming.
      if (user) await api.getMe().then(updateUser).catch(() => {});
      setState({ busy: false, error: "", done: dailyEmail ? "Your morning email is on." : "Your morning email is off." });
    } catch (err) {
      const expired = err.body?.error === "invalid_link";
      setState({
        busy: false,
        done: "",
        error: expired ? "This link has expired or is incomplete. Get a new one in Settings." : "Something went wrong. Try again in a minute.",
      });
    }
  };

  return (
    <div className="authPage">
      <div className="authCard card">
        <h1 className="pageTitle">{text ? text.title : "This link doesn't work"}</h1>
        {!text && <p className="pageSubtitle">It may have been cut off. Open it from the email again, or change your morning email in Settings.</p>}
        {text && !state.done && (
          <>
            <p className="pageSubtitle">{text.intro}</p>
            <div className="buttonRow">
              <button className="btnPrimary" onClick={handleClick} disabled={state.busy}>
                {state.busy ? "Saving…" : text.button}
              </button>
            </div>
          </>
        )}
        {state.done && <p className="doneLine" role="status">{state.done}</p>}
        {state.error && <p className="errorLine" role="alert">{state.error}</p>}
        <p style={{ marginTop: 16, fontSize: 13 }}>
          <Link to={user ? "/dashboard" : "/login"}>{user ? "Go to your dashboard" : "Log in"}</Link>
        </p>
      </div>
    </div>
  );
}
