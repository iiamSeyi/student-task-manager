import Sidebar from "../components/Sidebar";
import Navbar from "../components/Navbar";
import TaskCard from "../components/TaskCard";
import ScheduleCard from "../components/ScheduleCard";

export default function Dashboard() {
  const tasksToday = [
    {
      id: 1,
      title: "COSC 412 project use cases",
      description: "Finish UC05 edits and push to repo",
      dueDate: "Today",
      priority: "High",
      course: "COSC 412",
      hasReminder: true,
      isShared: false,
    },
  ];

  const tasksUpcoming = [
    {
      id: 2,
      title: "Linear algebra quiz",
      description: "Review notes and practice problems",
      dueDate: "Fri",
      priority: "Medium",
      course: "MATH 263",
      hasReminder: true,
      isShared: false,
    },
    {
      id: 3,
      title: "Laundry and clean room",
      description: "Prep space for study weekend",
      dueDate: "Sat",
      priority: "Low",
      course: null,
      hasReminder: false,
      isShared: false,
    },
  ];

  const days = [
    {
      name: "Monday",
      sessions: [
        { title: "COSC 412 study block", time: "7 pm – 9 pm", type: "Course" },
      ],
    },
    {
      name: "Tuesday",
      sessions: [
        { title: "Math practice", time: "6 pm – 7 pm", type: "Course" },
      ],
    },
    { name: "Wednesday", sessions: [] },
    { name: "Thursday", sessions: [] },
    { name: "Friday", sessions: [] },
    { name: "Saturday", sessions: [] },
    { name: "Sunday", sessions: [] },
  ];

  return (
    <div className="appRoot">
      <Sidebar />
      <div className="mainContent">
        <Navbar />
        <main className="pageInner">
          <section className="card">
            <div className="cardTitleRow">
              <div>
                <h2 className="pageTitle">Today focus</h2>
                <p className="pageSubtitle">
                  Tasks AI would place at the top of your list
                </p>
              </div>
              <button className="btnPrimary">
                Generate study schedule
              </button>
            </div>
            {tasksToday.map((task) => (
              <TaskCard key={task.id} task={task} />
            ))}
          </section>

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Upcoming tasks</h3>
            <div className="sortRow">
              <span className="sectionHint">Sort by</span>
              <select className="selectField" style={{ maxWidth: 160 }}>
                <option>Priority then due date</option>
                <option>Due date</option>
                <option>Priority</option>
              </select>
            </div>
          </div>
          <div className="chipFilterRow">
            <button className="chipFilter chipFilterActive">All tasks</button>
            <button className="chipFilter">Personal</button>
            <button className="chipFilter">Course</button>
            <button className="chipFilter">Shared</button>
          </div>
          {tasksUpcoming.length === 0 ? (
            <p className="sectionHint">
              No tasks match your filter. Reset filters
            </p>
          ) : (
            tasksUpcoming.map((task) => <TaskCard key={task.id} task={task} />)
          )}

          <div className="sectionTitleRow">
            <h3 className="sectionTitle">Weekly study plan</h3>
            <span className="sectionHint">
              Generated using your tasks and availability
            </span>
          </div>
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(auto-fit, minmax(150px, 1fr))",
              gap: 12,
            }}
          >
            {days.map((day) => (
              <ScheduleCard key={day.name} day={day} />
            ))}
          </div>
        </main>
      </div>
    </div>
  );
}
