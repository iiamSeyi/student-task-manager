export const MAX_COURSES = 30;
export const MAX_COURSE_LENGTH = 50;

const same = (a, b) => a.trim().toLowerCase() === b.trim().toLowerCase();

// Returns { courses } with the name added, or { error } saying why it was not.
export function addCourse(courses, name) {
  const trimmed = name.trim();
  if (!trimmed) return { error: "Enter a course name." };
  if (courses.some((c) => same(c, trimmed))) return { error: `${trimmed} is already in your list.` };
  if (courses.length >= MAX_COURSES) return { error: `You can save up to ${MAX_COURSES} courses.` };
  return { courses: [...courses, trimmed] };
}

// A task keeps its course after that course is removed from the list, so it must stay selectable.
export function courseOptions(courses, current) {
  return current && !courses.includes(current) ? [...courses, current] : courses;
}
