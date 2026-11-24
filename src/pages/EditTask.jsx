import { useParams, useNavigate } from "react-router-dom";
import { useState, useEffect } from "react";
import Sidebar from "../components/Sidebar";
import api from "../services/api";

export default function EditTask() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [completed, setCompleted] = useState(false);
  const [formData, setFormData] = useState({
    title: '',
    description: '',
    dueDate: '',
    priority: 'Medium',
    course: ''
  });

  useEffect(() => {
    let cancelled = false;
    api.getTask(id)
      .then((task) => {
        if (cancelled) return;
        setCompleted(!!task.completed);
        setFormData({
          title: task.title || '',
          description: task.description || '',
          dueDate: task.dueDate || '',
          priority: task.priority || 'Medium',
          course: task.course || ''
        });
      })
      .catch((err) => {
        if (cancelled) return;
        setError(err.status === 404 ? 'Task not found.' : 'Failed to load task.');
      });
    return () => { cancelled = true; };
  }, [id]);

  const buildPayload = (extra = {}) => ({
    ...formData,
    dueDate: formData.dueDate || null,
    course: formData.course || null,
    ...extra
  });

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value
    });
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setLoading(true);

    try {
      await api.updateTask(id, buildPayload());
      navigate('/dashboard');
    } catch {
      setError('Failed to update task. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleToggleComplete = async () => {
    setError('');
    setLoading(true);
    try {
      await api.updateTask(id, buildPayload({ completed: !completed }));
      navigate('/dashboard');
    } catch {
      setError('Failed to update task. Please try again.');
      setLoading(false);
    }
  };

  const handleDelete = async () => {
    const confirmDelete = window.confirm(
      "Are you sure you want to delete this task?"
    );
    if (confirmDelete) {
      setLoading(true);
      try {
        await api.deleteTask(id);
        navigate('/dashboard');
      } catch {
        setError('Failed to delete task. Please try again.');
        setLoading(false);
      }
    }
  };

  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <header className="topNav">
          <div>
            <div className="topNavTitle">Edit Task</div>
            <div className="topNavSubtitle">
              Update task details
            </div>
          </div>
        </header>

        <main className="pageInner">
          <div className="card">
            <h2 className="pageTitle">Edit task</h2>
            <p className="pageSubtitle">
              Update details, adjust due date, or remove this task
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

            <form onSubmit={handleSubmit}>
              <label className="fieldLabel">
                Task title
                <input
                  className="inputField"
                  type="text"
                  name="title"
                  required
                  value={formData.title}
                  onChange={handleChange}
                />
              </label>

              <label className="fieldLabel">
                Description
                <textarea
                  className="textAreaField"
                  name="description"
                  value={formData.description}
                  onChange={handleChange}
                />
              </label>

              <div className="formRow">
                <div>
                  <label className="fieldLabel">
                    Due date
                    <input 
                      className="inputField" 
                      type="date" 
                      name="dueDate"
                      value={formData.dueDate}
                      onChange={handleChange}
                    />
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Priority
                    <select 
                      className="selectField" 
                      name="priority"
                      value={formData.priority}
                      onChange={handleChange}
                    >
                      <option>High</option>
                      <option>Medium</option>
                      <option>Low</option>
                    </select>
                  </label>
                </div>
              </div>

              <label className="fieldLabel">
                Course
                <select 
                  className="selectField" 
                  name="course"
                  value={formData.course}
                  onChange={handleChange}
                >
                  <option value="">No course</option>
                  <option value="COSC 412">COSC 412</option>
                  <option value="COSC 350">COSC 350</option>
                  <option value="MATH 263">MATH 263</option>
                </select>
              </label>

              <p className="sectionHint" style={{ marginTop: 8 }}>
                If this new date conflicts with an existing calendar block, the
                system will show an error message when backend is connected
              </p>

              <div style={{ marginTop: 20, display: "flex", gap: 10 }}>
                <button type="submit" className="btnPrimary" disabled={loading}>
                  {loading ? 'Saving...' : 'Save changes'}
                </button>
                <button
                  type="button"
                  className="btnGhost"
                  onClick={handleToggleComplete}
                  disabled={loading}
                >
                  {completed ? 'Reopen' : 'Mark complete'}
                </button>
                <button
                  type="button"
                  className="btnDanger"
                  onClick={handleDelete}
                  disabled={loading}
                >
                  Delete task
                </button>
              </div>
            </form>
          </div>
        </main>
      </div>
    </div>
  );
}