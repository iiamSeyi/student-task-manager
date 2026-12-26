import { describe, it, expect } from "vitest";
import { demoScore, dueLabel, rankDemo } from "./demoRanking";

describe("demo ranking", () => {
  it("matches the backend formula", () => {
    expect(demoScore({ days: 0, priority: "High" })).toBeCloseTo(93);
    expect(demoScore({ days: 3, priority: "Medium" })).toBeCloseTo(49.5);
  });
  it("puts the highest score first", () => {
    const ids = rankDemo([
      { id: "later", days: 9, priority: "High" },
      { id: "soon", days: 0, priority: "Medium" },
    ]).map((t) => t.id);
    expect(ids).toEqual(["soon", "later"]);
  });
  it("breaks ties by the earlier due date", () => {
    const tied = [{ id: "a", days: 2, priority: "Low" }, { id: "b", days: 2, priority: "Low" }];
    expect(rankDemo(tied).map((t) => t.id)).toEqual(["a", "b"]);
  });
  it("labels due dates", () => expect([0, 1, 4].map(dueLabel)).toEqual(["Due today", "Due tomorrow", "Due in 4 days"]));
});
