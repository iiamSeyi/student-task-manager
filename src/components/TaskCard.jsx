export default function TaskCard({ task, onEdit }) {
  const priorityClass =
    task.priority === "High"
      ? "badge badgeHigh"
      : task.priority === "Medium"
      ? "badge badgeMedium"
      : "badge badgeLow";

  const formatDate = (dateString) => {
    if (!dateString) return null;
    const date = new Date(dateString);
    const today = new Date();
    
    if (date.toDateString() === today.toDateString()) {
      return 'Today';
    }
    
    const tomorrow = new Date(today);
    tomorrow.setDate(tomorrow.getDate() + 1);
    if (date.toDateString() === tomorrow.toDateString()) {
      return 'Tomorrow';
    }
    
    const daysOfWeek = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
    return daysOfWeek[date.getDay()];
  };

  return (
    <article 
      className="taskCard" 
      onClick={() => onEdit && onEdit(task._id)} 
      style={{ cursor: onEdit ? 'pointer' : 'default' }}
    >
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
          {task.dueDate ? (
            `Due ${formatDate(task.dueDate)}`
          ) : (
            <span>Due <span className="badge badgePending">Pending date</span></span>
          )}
        </span>
        {task.hasReminder && <span className="taskCardBell">Reminder on</span>}
      </div>
    </article>
  );
}