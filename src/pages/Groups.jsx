import GroupCard from "../components/GroupCard";

export default function Groups() {
  const groups = [
    {
      id: 1,
      name: "COSC 412 project group",
      description: "Track tasks for Student Task Manager project",
      members: 5,
      sharedTasks: 8,
    },
    {
      id: 2,
      name: "Exam grind crew",
      description: "Study sessions for finals week",
      members: 3,
      sharedTasks: 4,
    },
  ];

  const handleCreateGroup = (event) => {
    event.preventDefault();
  };

  return (
    <div className="appRoot">
      <div className="mainContent">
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
                      placeholder="Example COSC 412 team"
                      required
                    />
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Description
                    <input
                      className="inputField"
                      type="text"
                      placeholder="Purpose of the group"
                    />
                  </label>
                </div>
              </div>

              <label className="fieldLabel">
                Invite members by email
                <input
                  className="inputField"
                  type="text"
                  placeholder="student1@school.edu, student2@school.edu"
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
          <div style={{ display: "grid", gap: 14 }}>
            {groups.map((group) => (
              <GroupCard key={group.id} group={group} />
            ))}
          </div>
        </main>
      </div>
    </div>
  );
}
