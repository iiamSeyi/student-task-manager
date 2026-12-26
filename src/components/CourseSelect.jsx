import { useState } from "react";
import { useAuth } from "../context/AuthContext";
import { addCourse, courseOptions, MAX_COURSE_LENGTH } from "../utils/courses";

const ADD = "__add__";

export default function CourseSelect({ value, onChange }) {
  const { user, saveCourses } = useAuth();
  const [adding, setAdding] = useState(false);
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);
  const courses = user?.courses ?? [];

  const handleSelect = (e) => {
    if (e.target.value === ADD) setAdding(true);
    else onChange(e.target.value);
  };

  const close = () => {
    setAdding(false);
    setName("");
    setError("");
  };

  const handleAdd = async () => {
    const result = addCourse(courses, name);
    if (result.error) return setError(result.error);
    setSaving(true);
    try {
      await saveCourses(result.courses);
      onChange(name.trim());
      close();
    } catch {
      setError("Could not save the course. Try again.");
    } finally {
      setSaving(false);
    }
  };

  if (!adding) {
    return (
      <label className="fieldLabel">
        Course
        <select className="selectField" value={value} onChange={handleSelect}>
          <option value="">No course (personal)</option>
          {courseOptions(courses, value).map((c) => (
            <option key={c} value={c}>{c}</option>
          ))}
          <option value={ADD}>Add a course…</option>
        </select>
      </label>
    );
  }

  return (
    <div>
      <label className="fieldLabel">
        New course
        <input
          className="inputField"
          value={name}
          maxLength={MAX_COURSE_LENGTH}
          autoFocus
          placeholder="BIOL 101"
          onChange={(e) => setName(e.target.value)}
          onKeyDown={(e) => {
            // Enter adds the course instead of submitting the task form.
            if (e.key === "Enter") {
              e.preventDefault();
              handleAdd();
            }
          }}
        />
      </label>
      {error && <p className="errorLine" role="alert">{error}</p>}
      <div className="buttonRow">
        <button type="button" className="btnPrimary" onClick={handleAdd} disabled={saving}>
          {saving ? "Adding…" : "Add course"}
        </button>
        <button type="button" className="btnGhost" onClick={close}>Cancel</button>
      </div>
    </div>
  );
}
