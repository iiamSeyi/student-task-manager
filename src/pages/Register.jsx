import { Link } from "react-router-dom";

export default function Register() {
  const handleRegister = (event) => {
    event.preventDefault();
  };

  return (
    <div className="authPage">
      <div className="authCard card">
        <h2 className="pageTitle">Create account</h2>
        <p className="pageSubtitle">
          Use your university email so reminders stay in sync with school work
        </p>

        <form onSubmit={handleRegister}>
          <label className="fieldLabel">
            Full name
            <input className="inputField" type="text" placeholder="First and last name" required />
          </label>

          <label className="fieldLabel">
            University email
            <input className="inputField" type="email" placeholder="you@school.edu" required />
          </label>

          <div className="formRow">
            <div>
              <label className="fieldLabel">
                Password
                <input className="inputField" type="password" required />
              </label>
            </div>
            <div>
              <label className="fieldLabel">
                Confirm password
                <input className="inputField" type="password" required />
              </label>
            </div>
          </div>

          <div style={{ marginTop: 16, display: "flex", gap: 8 }}>
            <button type="submit" className="btnPrimary" style={{ flex: 1 }}>
              Register
            </button>
            <button type="button" className="btnGhost" style={{ flex: 1 }}>
              Resend verification
            </button>
          </div>
        </form>

        <p style={{ marginTop: 16, fontSize: 13 }}>
          Already have an account{" "}
          <Link to="/">
            Log in
          </Link>
        </p>
      </div>
    </div>
  );
}
