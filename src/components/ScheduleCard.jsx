import { parseLocalDate } from "../utils/dates";

const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

function shortDate(str) {
  const d = parseLocalDate(str);
  return d ? `${MONTHS[d.getMonth()]} ${d.getDate()}` : "";
}

export default function ScheduleCard({ day }) {
  return (
    <div className="scheduleCard">
      <div className="scheduleDay">
        {day.name}
        {day.date && <span className="sectionHint"> {shortDate(day.date)}</span>}
      </div>
      {day.sessions.length === 0 ? (
        <div className="scheduleEmpty">No blocks scheduled</div>
      ) : (
        day.sessions.map((s, index) => (
          <div key={`${s.taskId}-${s.time}-${index}`} className="scheduleSession">
            <div className="scheduleSessionTitle">{s.title}</div>
            <div className="scheduleSessionMeta">
              {s.time} • {s.durationMinutes} min • {s.type}
            </div>
          </div>
        ))
      )}
    </div>
  );
}
