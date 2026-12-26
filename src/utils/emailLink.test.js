import { describe, expect, it } from "vitest";
import { linkAction } from "./emailLink";

const token = (payload) => `${btoa(payload).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "")}.sig`;

describe("linkAction", () => {
  it("reads the action from an unpadded token", () => {
    expect(linkAction(token("CONFIRM:1798400000:6b30121b7594260cc341081d"))).toBe("confirm");
    expect(linkAction(token("UNSUBSCRIBE:1:u1"))).toBe("unsubscribe");
  });

  it("returns null for anything else", () => {
    for (const bad of ["", "%%%", "abc", token("DELETE:1:u1")]) expect(linkAction(bad)).toBeNull();
  });
});
