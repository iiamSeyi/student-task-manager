export default function Settings() {
  const handleSubmit = (event) => {
    event.preventDefault();
  };

  return (
    <div className="appRoot">
      <div className="mainContent">
        <main className="pageInner">
          <div className="card">
            <h2 className="pageTitle">Settings</h2>
            <p className="pageSubtitle">
              Update profile, notification preferences, and availability for the
              study planner
            </p>

            <form onSubmit={handleSubmit}>
              <h3 className="sectionTitle" style={{ marginTop: 8 }}>
                Profile
              </h3>

              <label className="fieldLabel">
                Display name
                <input className="inputField" type="text" defaultValue="Seyi" />
              </label>

              <label className="fieldLabel">
                Email
                <input
                  className="inputField"
                  type="email"
                  defaultValue="you@school.edu"
                />
              </label>

              <div className="formRow">
                <div>
                  <label className="fieldLabel">
                    New password
                    <input className="inputField" type="password" />
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Confirm password
                    <input className="inputField" type="password" />
                  </label>
                </div>
              </div>

              <h3 className="sectionTitle" style={{ marginTop: 18 }}>
                Notifications
              </h3>
              <label className="fieldLabel">
                Reminder channel
                <select className="selectField" defaultValue="Email">
                  <option>Email</option>
                  <option>App notification</option>
                  <option>Text message</option>
                </select>
              </label>

              <label className="fieldLabel">
                Time zone
                <select className="selectField" defaultValue="EST">
                  <option value="EST">Eastern</option>
                  <option value="CST">Central</option>
                  <option value="PST">Pacific</option>
                </select>
              </label>

              <h3 className="sectionTitle" style={{ marginTop: 18 }}>
                Availability for AI schedule
              </h3>
              <p className="sectionHint">
                The planner uses these time windows to place study blocks during
                the week
              </p>

              <div className="formRow">
                <div>
                  <label className="fieldLabel">
                    Weekdays window
                    <input
                      className="inputField"
                      type="text"
                      placeholder="Example 6 pm to 10 pm"
                    />
                  </label>
                </div>
                <div>
                  <label className="fieldLabel">
                    Weekend window
                    <input
                      className="inputField"
                      type="text"
                      placeholder="Example 2 pm to 6 pm"
                    />
                  </label>
                </div>
              </div>

              <div style={{ marginTop: 20 }}>
                <button type="submit" className="btnPrimary">
                  Save settings
                </button>
              </div>
            </form>
          </div>
        </main>
      </div>
    </div>
  );
}
