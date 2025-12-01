import { useState, useEffect } from "react";
import Sidebar from "../components/Sidebar";
import GroupCard from "../components/GroupCard";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export default function Groups() {
  const { token } = useAuth();
  const [groups, setGroups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [formData, setFormData] = useState({
    name: '',
    description: '',
    emails: ''
  });

  useEffect(() => {
    fetchGroups();
  }, []);

  const fetchGroups = async () => {
    try {
      const data = await api.getGroups(token);
      setGroups(data);
    } catch (err) {
      setError('Failed to load groups');
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value
    });
  };

  const handleCreateGroup = async (event) => {
    event.preventDefault();
    setError('');

    try {
      const emails = formData.emails.split(',').map(e => e.trim()).filter(e => e);
      const newGroup = await api.createGroup(token, {
        name: formData.name,
        description: formData.description,
        invitedEmails: emails
      });
      setGroups([...groups, newGroup]);
      setFormData({ name: '', description: '', emails: '' });
    } catch (err) {
      setError('Failed to create group. Please try again.');
    }
  };

  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <header className="topNav">
          <div>
            <div className="topNavTitle">Groups</div>
            <div className="topNavSubtitle">
              Collaborate with classmates
            </div>
          </div>
        </header>

        <main className="pageInner">
          <div className="card">
            <div className="cardTitleRow">
              <div>
                <h2 className="pageTitle">Groups</h2>
                <p className="pageSubtitle">
                  Create collaboration spaces and share tasks with classmates
                </p>
              </div>
            </div>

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

            <form
              onSubmit={handleCreateGroup}
              style={{ marginBottom: 20, marginTop: 8 }}
            >
              <div className="formRow">
                <div>
                  <label className="fieldLabel">
                    Group name
                    <input
                      className="inputField"
                      type="text"
                      name="name"
                      placeholder="Example: COSC 412 team"
                      required
                      value={formData.name}
                      onChange={handleChange}
                    />
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Description
                    <input
                      className="inputField"
                      type="text"
                      name="description"
                      placeholder="Purpose of the group"
                      value={formData.description}
                      onChange={handleChange}
                    />
                  </label>
                </div>
              </div>

              <label className="fieldLabel">
                Invite members by email
                <input
                  className="inputField"
                  type="text"
                  name="emails"
                  placeholder="student1@school.edu, student2@school.edu"
                  value={formData.emails}
                  onChange={handleChange}
                />
              </label>

              <div style={{ marginTop: 14 }}>
                <button type="submit" className="btnPrimary">
                  Create group
                </button>
              </div>
            </form>

            <p className="sectionHint">
              If an invite fails, the system will show Copy invite link as a
              backup sharing option
            </p>
          </div>

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Your groups</h3>
          </div>
          
          {loading ? (
            <p>Loading groups...</p>
          ) : groups.length === 0 ? (
            <p className="sectionHint">No groups yet. Create one above!</p>
          ) : (
            <div style={{ display: "grid", gap: 14 }}>
              {groups.map((group) => (
                <GroupCard key={group._id} group={group} />
              ))}
            </div>
          )}
        </main>
      </div>
    </div>
  );
}