import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";
import { useAuth } from "../context/AuthContext";

export default function Register() {
  const navigate = useNavigate();
  const { register } = useAuth();
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: '',
    confirmPassword: ''
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value
    });
  };

  const handleRegister = async (event) => {
    event.preventDefault();
    setError('');

    if (formData.password !== formData.confirmPassword) {
      setError('Passwords do not match');
      return;
    }

    setLoading(true);
    
    try {
      await register({
        name: formData.name,
        email: formData.email,
        password: formData.password
      });
      navigate('/dashboard');
    } catch (err) {
      setError('Registration failed. Email may already be in use.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="authPage">
      <div className="authCard card">
        <h2 className="pageTitle">Create account</h2>
        <p className="pageSubtitle">
          Use your university email so reminders stay in sync with school work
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

        <form onSubmit={handleRegister}>
          <label className="fieldLabel">
            Full name
            <input 
              className="inputField" 
              type="text" 
              name="name"
              placeholder="First and last name" 
              required 
              value={formData.name}
              onChange={handleChange}
            />
          </label>

          <label className="fieldLabel">
            University email
            <input 
              className="inputField" 
              type="email" 
              name="email"
              placeholder="you@school.edu" 
              required 
              value={formData.email}
              onChange={handleChange}
            />
          </label>

          <div className="formRow">
            <div>
              <label className="fieldLabel">
                Password
                <input 
                  className="inputField" 
                  type="password" 
                  name="password"
                  required 
                  value={formData.password}
                  onChange={handleChange}
                />
              </label>
            </div>
            <div>
              <label className="fieldLabel">
                Confirm password
                <input 
                  className="inputField" 
                  type="password" 
                  name="confirmPassword"
                  required 
                  value={formData.confirmPassword}
                  onChange={handleChange}
                />
              </label>
            </div>
          </div>

          <div style={{ marginTop: 16, display: "flex", gap: 8 }}>
            <button 
              type="submit" 
              className="btnPrimary" 
              style={{ flex: 1 }}
              disabled={loading}
            >
              {loading ? 'Registering...' : 'Register'}
            </button>
          </div>
        </form>

        <p style={{ marginTop: 16, fontSize: 13 }}>
          Already have an account?{" "}
          <Link to="/">
            Log in
          </Link>
        </p>
      </div>
    </div>
  );
}