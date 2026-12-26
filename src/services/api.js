const API_BASE_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080/api";

let unauthorizedHandler = null;

// Called once when an authenticated request comes back 401.
export function setUnauthorizedHandler(fn) {
  unauthorizedHandler = fn;
}

async function request(path, { method = "GET", body, auth = true } = {}) {
  const headers = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const token = localStorage.getItem("token");
  if (auth && token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 204) return null;

  let data = null;
  try {
    data = await res.json();
  } catch {
    data = null;
  }

  if (!res.ok) {
    const err = new Error(data?.message || `Request failed (${res.status})`);
    err.status = res.status;
    err.body = data;
    // Only authenticated calls trigger the global handler; a wrong password
    // on /auth/* must surface as a normal error on the login form.
    if (res.status === 401 && auth && unauthorizedHandler) unauthorizedHandler();
    throw err;
  }
  return data;
}

const api = {
  setUnauthorizedHandler,

  // Auth
  register: (userData) => request("/auth/register", { method: "POST", body: userData, auth: false }),
  login: (email, password) =>
    request("/auth/login", { method: "POST", body: { email, password }, auth: false }),
  forgotPassword: (email) => request("/auth/forgot-password", { method: "POST", body: { email }, auth: false }),
  resetPassword: (token, newPassword) =>
    request("/auth/reset-password", { method: "POST", body: { token, newPassword }, auth: false }),
  getMe: () => request("/users/me"),

  // Account
  updateName: (name) => request("/users/me", { method: "PUT", body: { name } }),
  updateCourses: (courses) => request("/users/me/courses", { method: "PUT", body: { courses } }),
  changePassword: (currentPassword, newPassword) =>
    request("/users/me/password", { method: "PUT", body: { currentPassword, newPassword } }),
  deleteAccount: (password) => request("/users/me/delete", { method: "POST", body: { password } }),

  requestDailyEmail: () => request("/users/me/daily-email", { method: "POST" }),
  stopDailyEmail: () => request("/users/me/daily-email", { method: "DELETE" }),
  useEmailLink: (token) => request("/email-links", { method: "POST", body: { token }, auth: false }),

  // Best effort: starts a sleeping API host, and the result does not matter.
  wake: () => fetch(API_BASE_URL.replace(/\/api$/, "/")).catch(() => {}),

  // Tasks
  getTasks: () => request("/tasks"),
  getTask: (id) => request(`/tasks/${id}`),
  createTask: (data) => request("/tasks", { method: "POST", body: data }),
  updateTask: (id, data) => request(`/tasks/${id}`, { method: "PUT", body: data }),
  deleteTask: (id) => request(`/tasks/${id}`, { method: "DELETE" }),
  getPrioritized: () => request("/tasks/prioritized"),

  // Schedule
  generateSchedule: (hoursPerDay) =>
    request("/schedule/generate", {
      method: "POST",
      body: hoursPerDay != null ? { hoursPerDay } : {},
    }),
  getSchedule: () => request("/schedule"),

  // Groups (backend endpoints not implemented yet)
  getGroups: () => request("/groups"),
  createGroup: (groupData) => request("/groups", { method: "POST", body: groupData }),

  // Profile (backend endpoints not implemented yet)
  getProfile: () => request("/users/profile"),
  updateProfile: (profileData) => request("/users/profile", { method: "PUT", body: profileData }),
};

export default api;
