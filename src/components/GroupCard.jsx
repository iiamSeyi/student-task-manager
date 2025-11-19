export default function GroupCard({ group }) {
  return (
    <article className="groupCard card">
      <div className="cardTitleRow">
        <div>
          <h3 className="groupName">{group.name}</h3>
          <p className="groupMeta">
            {group.members} members • {group.sharedTasks} shared tasks
          </p>
        </div>
        <span className="badge badgeCourse">Collaboration</span>
      </div>
      <p className="groupDescription">{group.description}</p>
    </article>
  );
}
