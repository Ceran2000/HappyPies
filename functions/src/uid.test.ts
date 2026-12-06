import { test } from "node:test";
import assert from "node:assert/strict";
import { clientFolderOf, isUid } from "./uid.js";

test("firebase generated uids are accepted", () => {
  assert.ok(isUid("Xk3P9aQ2bLm7Rt0uVw1yZc4dEf56"));
  assert.ok(isUid("client-1"));
});

test("values that could widen a storage prefix are rejected", () => {
  for (const input of ["", "a/b", "..", "a.b", " client", "x".repeat(129), 42, null, undefined]) {
    assert.equal(isUid(input), false, `accepted ${String(input)}`);
  }
});

test("client folder covers the whole client's storage", () => {
  assert.equal(clientFolderOf("client-1"), "clients/client-1/");
});