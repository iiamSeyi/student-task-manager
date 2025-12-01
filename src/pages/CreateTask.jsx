import { useState } from "react";
import { useNavigate } from "react-router-dom";
import Sidebar from "../components/Sidebar";
import { useTasks } from "../hooks/useTasks";

export default function CreateTask() {
  const navigate = useNavigate();
  const { createTask } = useTasks();
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [formData, setFormData] = useState({
    title: '',
    description: '',
    taskType: 'personal',
    course: '',
    dueDate: '',
    priority: 'Medium',
    reminderChannel: 'Email',
    hasReminder: true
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
      await createTask({
        title: formData.title,
        description: formData.description,
        course: formData.taskType === 'course' ? formData.course : null,
        dueDate: formData.dueDate || null,
        priority: formData.priority,
        hasReminder: formData.hasReminder,
        reminderChannel: formData.reminderChannel,
        isShared: false
      });
      navigate('/dashboard');
    } catch (err) {
      setError('Failed to create task. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <header className="topNav">
          <div>
            <div className="topNavTitle">Create Task</div>
            <div className="topNavSubtitle">
              Add a new task to your list
            </div>
          </div>
        </header>

        <main className="pageInner">
          <div className="card">
            <h2 className="pageTitle">Create new task</h2>
            <p className="pageSubtitle">
              Capture personal or course tasks with priority and reminders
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
                  placeholder="Finish COSC 412 report"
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
                  placeholder="Short summary of what you need to do"
                  value={formData.description}
                  onChange={handleChange}
                />
              </label>

              <div className="formRow">
                <div>
                  <label className="fieldLabel">
                    Task type
                    <select 
                      className="selectField" 
                      name="taskType"
                      value={formData.taskType}
                      onChange={handleChange}
                    >
                      <option value="personal">Personal</option>
                      <option value="course">Course linked</option>
                    </select>
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Course
                    <select 
                      className="selectField" 
                      name="course"
                      value={formData.course}
                      onChange={handleChange}
                      disabled={formData.taskType === 'personal'}
                    >
                      <option value="">Select course</option>
                      <option value="COSC 412">COSC 412</option>
                      <option value="COSC 350">COSC 350</option>
                      <option value="MATH 263">MATH 263</option>
                    </select>
                  </label>
                </div>
              </div>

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
                Reminder channel
                <select 
                  className="selectField" 
                  name="reminderChannel"
                  value={formData.reminderChannel}
                  onChange={handleChange}
                >
                  <option>Email</option>
                  <option>App notification</option>
                  <option>Text message</option>
                </select>
              </label>

              <div style={{ marginTop: 20, display: "flex", gap: 10 }}>
                <button type="submit" className="btnPrimary" disabled={loading}>
                  {loading ? 'Saving...' : 'Save task'}
                </button>
                <button type="button" className="btnGhost" onClick={() => navigate('/dashboard')}>
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </main>
      </div>
    </div>
  );
}