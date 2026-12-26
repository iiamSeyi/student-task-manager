import { createContext, useContext, useState, useEffect, useCallback, useRef } from "react";
import { useNavigate } from "react-router-dom";
import api from "../services/api";

const AuthContext = createContext();

export function AuthProvider({ children }) {
  const navigate = useNavigate();
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(localStorage.getItem("token"));
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const storedUser = localStorage.getItem("user");
    if (storedUser && token) {
      setUser(JSON.parse(storedUser));
    }
    setLoading(false);
  }, [token]);

  // Counts user changes, so a slow refresh cannot overwrite a newer one.
  const changes = useRef(0);

  const updateUser = useCallback((updated) => {
    changes.current += 1;
    setUser(updated);
    localStorage.setItem("user", JSON.stringify(updated));
  }, []);

  const storeSession = (data) => {
    setToken(data.token);
    localStorage.setItem("token", data.token);
    updateUser(data.user);
  };

  const saveCourses = async (courses) => updateUser(await api.updateCourses(courses));

  // Pick up a name or course list that changed on another device. The stored copy is used until then.
  useEffect(() => {
    if (!token) return;
    let cancelled = false;
    const before = changes.current;
    api.getMe()
      .then((me) => { if (!cancelled && changes.current === before) updateUser(me); })
      .catch(() => {});
    return () => { cancelled = true; };
  }, [token, updateUser]);

  const login = async (email, password) => {
    storeSession(await api.login(email, password));
  };

  const register = async (userData) => {
    storeSession(await api.register(userData));
  };

  const logout = useCallback(() => {
    setUser(null);
    setToken(null);
    localStorage.removeItem("token");
    localStorage.removeItem("user");
  }, []);

  useEffect(() => {
    api.setUnauthorizedHandler(() => {
      logout();
      navigate("/login");
    });
    return () => api.setUnauthorizedHandler(null);
  }, [logout, navigate]);

  return (
    <AuthContext.Provider
      value={{ user, token, login, register, logout, loading, updateUser, saveCourses }}
    >
      {children}
    </AuthContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
