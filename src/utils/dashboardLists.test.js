import { describe, it, expect } from "vitest";
import { splitRanked, applyFilter, sortRanked } from "./dashboardLists";

const r = (id, dueDate, extra = {}) => ({
  task: { id, dueDate, course: null, isShared: false, ...extra },
  rank: Number(id.slice(1)),
});
const ids = (list) => list.map((x) => x.task.id);

describe("splitRanked", () => {
  const ranked = [
    r("t1", "2026-11-20"), // overdue
    r("t2", "2026-12-30"),
    r("t3", "2026-11-24"), // today
    r("t4", null),
  ];
  it("puts due-today and overdue in focus, in rank order; rest upcoming", () => {
    const { focus, upcoming } = splitRanked(ranked, "2026-11-24");
    expect(ids(focus)).toEqual(["t1", "t3"]);
    expect(ids(upcoming)).toEqual(["t2", "t4"]);
  });
  it("undated tasks are never focus", () => {
    expect(splitRanked([r("t1", null)], "2026-11-24").focus).toEqual([]);
  });
});

describe("applyFilter", () => {
  const ranked = [
    r("t1", null, { course: "COSC412" }),
    r("t2", null, { isShared: true }),
    r("t3", null),
  ];
  it("all keeps everything", () => expect(ids(applyFilter(ranked, "all"))).toEqual(["t1", "t2", "t3"]));
  it("personal = no course", () => expect(ids(applyFilter(ranked, "personal"))).toEqual(["t2", "t3"]));
  it("course = has course", () => expect(ids(applyFilter(ranked, "course"))).toEqual(["t1"]));
  it("shared = isShared", () => expect(ids(applyFilter(ranked, "shared"))).toEqual(["t2"]));
});

describe("sortRanked", () => {
  const ranked = [r("t1", "2026-12-30"), r("t2", null), r("t3", "2026-12-01")];
  it("priority keeps backend order and does not mutate", () => {
    const out = sortRanked(ranked, "priority");
    expect(ids(out)).toEqual(["t1", "t2", "t3"]);
    expect(out).not.toBe(ranked);
  });
  it("dueDate sorts ascending with nulls last", () => {
    expect(ids(sortRanked(ranked, "dueDate"))).toEqual(["t3", "t1", "t2"]);
  });
  it("dueDate is stable for ties", () => {
    const tie = [r("t1", "2026-12-01"), r("t2", "2026-12-01")];
    expect(ids(sortRanked(tie, "dueDate"))).toEqual(["t1", "t2"]);
  });
});
