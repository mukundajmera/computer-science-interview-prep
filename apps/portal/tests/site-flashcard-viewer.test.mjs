import assert from "node:assert/strict";
import test from "node:test";
import { loadViewerHarness } from "./helpers/viewer-harness.mjs";

// Counter and navigation behaviour of the real FlashcardViewer. Spaced repetition is stubbed
// here (every card is due); the Review due behaviour is in site-flashcard-due-mode.test.mjs.
const { mount, dispose } = await loadViewerHarness();
test.after(dispose);

test("the counter never runs past the deck size when pressing the right arrow on the last card", () => {
  const v = mount(3);
  assert.equal(v.counter(), "1 / 3");
  v.key("ArrowRight"); v.key("ArrowRight");
  assert.equal(v.counter(), "3 / 3");
  v.key("ArrowRight"); v.key("ArrowRight");
  assert.equal(v.counter(), "3 / 3");
});

test("grading the last card keeps the counter at N / N", () => {
  const v = mount(2);
  v.click("Next →");
  assert.equal(v.counter(), "2 / 2");
  for (const grade of ["Again", "Hard", "Good", "Easy"]) {
    v.click(grade);
    assert.equal(v.counter(), "2 / 2", `after ${grade}`);
  }
});

test("grading moves to the next card until the last, then stays", () => {
  const v = mount(3);
  v.click("Good");
  assert.equal(v.counter(), "2 / 3");
  v.click("Good");
  assert.equal(v.counter(), "3 / 3");
  v.click("Good");
  assert.equal(v.counter(), "3 / 3");
});

test("left arrow goes back one card and stops at the first", () => {
  const v = mount(3);
  v.key("ArrowRight");
  v.key("ArrowLeft");
  assert.equal(v.counter(), "1 / 3");
  v.key("ArrowLeft");
  assert.equal(v.counter(), "1 / 3");
});

test("a one-card deck stays at 1 / 1", () => {
  const v = mount(1);
  v.key("ArrowRight");
  v.click("Good");
  assert.equal(v.counter(), "1 / 1");
});

test("pressing past the last card does not bank extra steps: left arrow goes back exactly one card", () => {
  const v = mount(3);
  v.key("ArrowRight"); v.key("ArrowRight");
  v.key("ArrowRight"); v.key("ArrowRight"); v.key("ArrowRight");
  assert.equal(v.card(), "F3");
  v.key("ArrowLeft");
  assert.equal(v.counter(), "2 / 3");
  assert.equal(v.card(), "F2");
});

test("grading the last card then going back lands on the previous card", () => {
  const v = mount(2);
  v.click("Next →");
  v.click("Good"); v.click("Good");
  assert.equal(v.card(), "F2");
  v.click("← Prev");
  assert.equal(v.card(), "F1");
  assert.equal(v.counter(), "1 / 2");
});

test("the card shown follows the counter through the whole deck and Next is disabled only on the last card", () => {
  const v = mount(4);
  for (let n = 1; n <= 4; n++) {
    assert.equal(v.card(), `F${n}`);
    assert.equal(v.counter(), `${n} / 4`);
    assert.equal(v.nextDisabled(), n === 4, `next disabled at ${n}`);
    v.key("ArrowRight");
  }
  for (let n = 4; n >= 1; n--) {
    assert.equal(v.card(), `F${n}`);
    v.key("ArrowLeft");
  }
  assert.equal(v.card(), "F1");
});

test("Space on the card page prevents default and flips the card", () => {
  const v = mount(2);
  assert.equal(v.isFlipped(), false);
  const res = v.key("Space", { target: { closest: () => null } });
  assert.equal(res.prevented, true);
  assert.equal(v.isFlipped(), true);
  v.key("Space");
  assert.equal(v.isFlipped(), false);
});

test("keyboard shortcuts do not capture Space or arrows when target is an input or dialog", () => {
  const v = mount(3);
  const inputTarget = { closest: (sel) => (sel.includes("input") ? {} : null) };
  const dialogTarget = { closest: (sel) => (sel.includes('[role="dialog"]') ? {} : null) };

  const spaceInInput = v.key("Space", { target: inputTarget });
  assert.equal(spaceInInput.prevented, false);
  assert.equal(v.isFlipped(), false);

  const spaceInDialog = v.key("Space", { target: dialogTarget });
  assert.equal(spaceInDialog.prevented, false);
  assert.equal(v.isFlipped(), false);

  v.key("ArrowRight", { target: inputTarget });
  assert.equal(v.counter(), "1 / 3");
});

test("keyboard shortcuts ignore modified or already defaultPrevented key events", () => {
  const v = mount(3);
  assert.equal(v.key("Space", { metaKey: true }).prevented, false);
  assert.equal(v.key("Space", { ctrlKey: true }).prevented, false);
  assert.equal(v.key("Space", { altKey: true }).prevented, false);
  assert.equal(v.key("Space", { defaultPrevented: true }).prevented, false);
  assert.equal(v.isFlipped(), false);
  v.key("ArrowRight", { ctrlKey: true });
  assert.equal(v.counter(), "1 / 3");
});
