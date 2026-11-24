import { describe, it, expect } from "vitest";
import { parseLocalDate, formatDueLabel, todayISO } from "./dates";

describe("dates", () => {
  const now = new Date(2026, 10, 24, 20, 0); // Nov 24 2026 8pm local
  it("parses YYYY-MM-DD as local midnight, not UTC", () => {
    const d = parseLocalDate("2026-11-24");
    expect([d.getFullYear(), d.getMonth(), d.getDate(), d.getHours()]).toEqual([2026, 10, 24, 0]);
  });
  it("labels", () => {
    expect(formatDueLabel("2026-11-24", now)).toBe("Today");
    expect(formatDueLabel("2026-11-25", now)).toBe("Tomorrow");
    expect(formatDueLabel("2026-11-23", now)).toBe("Overdue");
    expect(formatDueLabel("2026-11-27", now)).toBe("Fri");
    expect(formatDueLabel("2026-12-09", now)).toBe("Dec 9");
  });
  it("todayISO is local", () => { expect(todayISO(now)).toBe("2026-11-24"); });
  it("null-safe", () => { expect(parseLocalDate("")).toBeNull(); });
});
