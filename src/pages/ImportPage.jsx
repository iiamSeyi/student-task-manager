import { useState } from "react";
import Sidebar from "../components/Sidebar";

export default function ImportPage() {
  const [selectedFile, setSelectedFile] = useState(null);
  const [mappedItems, setMappedItems] = useState([
    {
      id: 1,
      title: "Topic 3 quiz",
      detectedDate: "Fri at 11 am",
      course: ""
    }
  ]);

  const handleFileChange = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    setSelectedFile(file);
    // Future: Parse file and extract tasks
  };

  const handleCourseChange = (itemId, course) => {
    setMappedItems(items =>
      items.map(item =>
        item.id === itemId ? { ...item, course } : item
      )
    );
  };

  const handleAddTasks = () => {
    // Future: Send mapped items to backend
    alert('Import functionality will be connected to backend');
  };

  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <header className="topNav">
          <div>
            <div className="topNavTitle">Import</div>
            <div className="topNavSubtitle">
              Upload syllabus or calendar
            </div>
          </div>
        </header>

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

            {selectedFile && (
              <p className="sectionHint" style={{ marginTop: 8 }}>
                Selected: {selectedFile.name}
              </p>
            )}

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

            {mappedItems.map(item => (
              <div key={item.id} className="card" style={{ padding: 14, marginBottom: 12 }}>
                <div style={{ marginBottom: 10 }}>
                  <div style={{ fontSize: 14, fontWeight: 500 }}>
                    {item.title}
                  </div>
                  <div className="sectionHint">Date detected: {item.detectedDate}</div>
                  <label className="fieldLabel">
                    Course
                    <select 
                      className="selectField" 
                      value={item.course}
                      onChange={(e) => handleCourseChange(item.id, e.target.value)}
                    >
                      <option value="">Choose course</option>
                      <option value="COSC 412">COSC 412</option>
                      <option value="MATH 263">MATH 263</option>
                    </select>
                  </label>
                </div>
              </div>
            ))}

            <div style={{ marginTop: 18 }}>
              <button className="btnPrimary" onClick={handleAddTasks}>
                Add tasks from import
              </button>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
}