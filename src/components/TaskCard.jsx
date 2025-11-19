export default function TaskCard({ task }) {
  const priorityClass =
    task.priority === "High"
      ? "badge badgeHigh"
      : task.priority === "Medium"
      ? "badge badgeMedium"
      : "badge badgeLow";

  return (
    <article className="taskCard">
      <div className="taskCardHeader">
        <div>
          <h3 className="taskCardTitle">{task.title}</h3>
          <div className="taskCardMetaRow">
            {task.course && <span className="badge badgeCourse">{task.course}</span>}
            {task.isShared && <span className="badge badgePending">Shared</span>}
          </div>
        </div>
        <div className="taskCardRight">
          <span className={priorityClass}>{task.priority} priority</span>
        </div>
      </div>

      <p className="taskCardDescription">{task.description}</p>

      <div className="taskCardFooter">
        <span className="taskCardDue">
          Due {task.dueDate || <span className="badge badgePending">Pending date</span>}
        </span>
        {task.hasReminder && <span className="taskCardBell">Reminder on</span>}
      </div>
    </article>
  );
}
