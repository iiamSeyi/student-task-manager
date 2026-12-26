import { describe, it, expect } from "vitest";
import { addCourse, courseOptions, MAX_COURSES } from "./courses";

describe("addCourse", () => {
  it("adds a trimmed course", () => expect(addCourse(["A"], " BIOL 101 ")).toEqual({ courses: ["A", "BIOL 101"] }));
  it("rejects blanks", () => expect(addCourse([], "  ").error).toBeTruthy());
  it("rejects duplicates ignoring case", () => expect(addCourse(["BIOL 101"], "biol 101").error).toMatch(/already/));
  it("rejects more than the maximum", () =>
    expect(addCourse(Array.from({ length: MAX_COURSES }, (_, i) => `C${i}`), "New").error).toMatch(/up to/));
});

describe("courseOptions", () => {
  it("returns saved courses", () => expect(courseOptions(["A"], "A")).toEqual(["A"]));
  it("keeps a task's removed course", () => expect(courseOptions(["A"], "Old")).toEqual(["A", "Old"]));
  it("ignores no course", () => expect(courseOptions(["A"], "")).toEqual(["A"]));
});
