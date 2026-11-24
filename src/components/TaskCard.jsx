import { formatDueLabel } from "../utils/dates";

export default function TaskCard({ task, onEdit, rank, reason }) {
  const priorityClass =
    task.priority === "High"
      ? "badge badgeHigh"
      : task.priority === "Medium"
      ? "badge badgeMedium"
      : "badge badgeLow";

  const dueLabel = formatDueLabel(task.dueDate);

  return (
    <article
      className="taskCard"
      onClick={() => onEdit && onEdit(task.id)}
      style={{ cursor: onEdit ? 'pointer' : 'default' }}
    >
      <div className="taskCardHeader">
        <div>
          <h3 className="taskCardTitle">
            {rank != null && <span className="taskCardRank">#{rank} </span>}
            {task.title}
          </h3>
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
      {reason && <p className="taskCardReason">{reason}</p>}

      <div className="taskCardFooter">
        <span className="taskCardDue">
          {dueLabel ? (
            dueLabel === "Overdue" ? "Overdue" : `Due ${dueLabel}`
          ) : (
            <span>Due <span className="badge badgePending">Pending date</span></span>
          )}
        </span>
        {task.hasReminder && <span className="taskCardBell">Reminder on</span>}
      </div>
    </article>
  );
}
