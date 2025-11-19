export default function CreateTask() {
  const handleSubmit = (event) => {
    event.preventDefault();
  };

  return (
    <div className="appRoot">
      <div className="mainContent">
        <main className="pageInner">
          <div className="card">
            <h2 className="pageTitle">Create new task</h2>
            <p className="pageSubtitle">
              Capture personal or course tasks with priority and reminders
            </p>

            <form onSubmit={handleSubmit}>
              <label className="fieldLabel">
                Task title
                <input
                  className="inputField"
                  type="text"
                  placeholder="Finish COSC 412 report"
                  required
                />
              </label>

              <label className="fieldLabel">
                Description
                <textarea
                  className="textAreaField"
                  placeholder="Short summary of what you need to do"
                />
              </label>

              <div className="formRow">
                <div>
                  <label className="fieldLabel">
                    Task type
                    <select className="selectField" defaultValue="personal">
                      <option value="personal">Personal</option>
                      <option value="course">Course linked</option>
                    </select>
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Course
                    <select className="selectField" defaultValue="">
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
                    <input className="inputField" type="date" />
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Priority
                    <select className="selectField" defaultValue="Medium">
                      <option>High</option>
                      <option>Medium</option>
                      <option>Low</option>
                    </select>
                  </label>
                </div>
              </div>

              <label className="fieldLabel">
                Reminder channel
                <select className="selectField" defaultValue="Email">
                  <option>Email</option>
                  <option>App notification</option>
                  <option>Text message</option>
                </select>
              </label>

              <div style={{ marginTop: 20, display: "flex", gap: 10 }}>
                <button type="submit" className="btnPrimary">
                  Save task
                </button>
                <button type="button" className="btnGhost">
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
