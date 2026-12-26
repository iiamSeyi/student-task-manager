import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

// Email is the only channel that sends. The others are shown as ideas and cannot be picked.
export default function ReminderSelect({ value, onChange }) {
  const { user } = useAuth();
  return (
    <>
      <label className="fieldLabel">
        Reminder
        <select className="selectField" value={value} onChange={(e) => onChange(e.target.value)}>
          <option value="Email">Morning email</option>
          <option value="None">No reminder</option>
          <option value="Text message" disabled>Text message (possible extension)</option>
          <option value="App notification" disabled>App notification (possible extension)</option>
        </select>
      </label>
      {value === "Email" && !user?.dailyEmail && (
        <p className="fieldHint">
          Your morning email is off. Turn it on in <Link to="/settings">Settings</Link>.
        </p>
      )}
    </>
  );
}
