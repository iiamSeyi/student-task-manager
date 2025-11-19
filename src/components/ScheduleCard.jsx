export default function ScheduleCard({ day }) {
  return (
    <div className="scheduleCard">
      <div className="scheduleDay">{day.name}</div>
      {day.sessions.length === 0 ? (
        <div className="scheduleEmpty">No blocks scheduled</div>
      ) : (
        day.sessions.map((s, index) => (
          <div key={index} className="scheduleSession">
            <div className="scheduleSessionTitle">{s.title}</div>
            <div className="scheduleSessionMeta">
              {s.time} • {s.type}
            </div>
          </div>
        ))
      )}
    </div>
  );
}
