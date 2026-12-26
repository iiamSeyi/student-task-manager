import { Link, useNavigate } from "react-router-dom";
import { useState, useEffect } from "react";
import { useAuth } from "../context/AuthContext";

export default function Login() {
  const navigate = useNavigate();
  const { login, user } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (user) navigate('/dashboard');
  }, [user, navigate]);

  const handleLogin = async (event) => {
    event.preventDefault();
    setError('');
    setLoading(true);
    
    try {
      await login(email, password);
      navigate('/dashboard');
    } catch {
      setError('Invalid credentials. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="authPage">
      <div className="authCard card">
        <h2 className="pageTitle">Welcome back</h2>
        <p className="pageSubtitle">
          Log in with your university email to view your tasks and schedule
        </p>

        {error && (
          <div style={{ 
            color: '#ef4444', 
            marginBottom: 12, 
            fontSize: 14,
            padding: '8px 12px',
            background: '#fee2e2',
            borderRadius: 6
          }}>
            {error}
          </div>
        )}

        <form onSubmit={handleLogin}>
          <label className="fieldLabel">
            Email
            <input 
              className="inputField" 
              type="email" 
              placeholder="you@school.edu" 
              required 
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </label>

          <label className="fieldLabel">
            Password
            <input 
              className="inputField" 
              type="password" 
              placeholder="Enter password" 
              required 
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </label>

          <div style={{ marginTop: 16 }}>
            <button 
              type="submit" 
              className="btnPrimary" 
              style={{ width: "100%" }}
              disabled={loading}
            >
              {loading ? 'Logging in...' : 'Log in'}
            </button>
          </div>
        </form>

        <p style={{ marginTop: 16, fontSize: 13 }}>
          <Link to="/forgot-password">Forgot password?</Link>
        </p>
        <p style={{ marginTop: 8, fontSize: 13 }}>
          Need an account?{" "}
          <Link to="/register">
            Register
          </Link>
        </p>
      </div>
    </div>
  );
}