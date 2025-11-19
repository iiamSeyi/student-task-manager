export default function ImportPage() {
  const handleFileChange = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
  };

  return (
    <div className="appRoot">
      <div className="mainContent">
        <main className="pageInner">
          <div className="card">
            <h2 className="pageTitle">Import syllabus or calendar</h2>
            <p className="pageSubtitle">
              Bring course dates and deadlines into your task list
            </p>

            <label className="fieldLabel">
              Upload syllabus file
              <input
                className="inputField"
                type="file"
                accept=".pdf,.png,.jpg,.jpeg,.csv,.ics"
                onChange={handleFileChange}
              />
            </label>

            <p className="sectionHint">
              Supported formats include PDF, image, calendar file, and simple
              CSV. When the backend is ready, the system will parse dates and
              suggest tasks
            </p>

            <div className="sectionTitleRow">
              <h3 className="sectionTitle">Example unmapped items</h3>
              <span className="sectionHint">
                Manual mapping for items the system cannot match
              </span>
            </div>

            <div className="card" style={{ padding: 14 }}>
              <div style={{ marginBottom: 10 }}>
                <div style={{ fontSize: 14, fontWeight: 500 }}>
                  Topic 3 quiz
                </div>
                <div className="sectionHint">Date detected Fri at 11 am</div>
                <label className="fieldLabel">
                  Course
                  <select className="selectField" defaultValue="">
                    <option value="">Choose course</option>
                    <option value="COSC 412">COSC 412</option>
                    <option value="MATH 263">MATH 263</option>
                  </select>
                </label>
              </div>
            </div>

            <div style={{ marginTop: 18 }}>
              <button className="btnPrimary">Add tasks from import</button>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
}
