import { useParams } from "react-router-dom";

export default function EditTask() {
  const { id } = useParams();

  const handleSubmit = (event) => {
    event.preventDefault();
  };

  const handleDelete = () => {
    const confirmDelete = window.confirm(
      "Are you sure you want to delete this task"
    );
    if (confirmDelete) {
      // delete call later
    }
  };

  return (
    <div className="appRoot">
      <div className="mainContent">
        <main className="pageInner">
          <div className="card">
            <h2 className="pageTitle">Edit task #{id}</h2>
            <p className="pageSubtitle">
              Update details, adjust due date, or remove this task
            </p>

            <form onSubmit={handleSubmit}>
              <label className="fieldLabel">
                Task title
                <input
                  className="inputField"
                  type="text"
                  defaultValue="Sample task title"
                  required
                />
              </label>

              <label className="fieldLabel">
                Description
                <textarea
                  className="textAreaField"
                  defaultValue="Sample description of the task"
                />
              </label>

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
                    <select className="selectField" defaultValue="High">
                      <option>High</option>
                      <option>Medium</option>
                      <option>Low</option>
                    </select>
                  </label>
                </div>
              </div>

              <p className="sectionHint" style={{ marginTop: 8 }}>
                If this new date conflicts with an existing calendar block, the
                system will show an error message when backend is connected
              </p>

              <div style={{ marginTop: 20, display: "flex", gap: 10 }}>
                <button type="submit" className="btnPrimary">
                  Save changes
                </button>
                <button
                  type="button"
                  className="btnDanger"
                  onClick={handleDelete}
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
