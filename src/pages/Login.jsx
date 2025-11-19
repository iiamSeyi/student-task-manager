import { Link, useNavigate } from "react-router-dom";

export default function Login() {
  const navigate = useNavigate();

  const handleLogin = (event) => {
    event.preventDefault();
    navigate("/dashboard");
  };

  return (
    <div className="authPage">
      <div className="authCard card">
        <h2 className="pageTitle">Welcome back</h2>
        <p className="pageSubtitle">
          Log in with your university email to view your tasks and schedule
        </p>

        <form onSubmit={handleLogin}>
          <label className="fieldLabel">
            Email
            <input className="inputField" type="email" placeholder="you@school.edu" required />
          </label>

          <label className="fieldLabel">
            Password
            <input className="inputField" type="password" placeholder="Enter password" required />
          </label>

          <div style={{ marginTop: 16 }}>
            <button type="submit" className="btnPrimary" style={{ width: "100%" }}>
              Log in
            </button>
          </div>
        </form>

        <p style={{ marginTop: 16, fontSize: 13 }}>
          Need an account{" "}
          <Link to="/register">
            Register
          </Link>
        </p>
      </div>
    </div>
  );
}
