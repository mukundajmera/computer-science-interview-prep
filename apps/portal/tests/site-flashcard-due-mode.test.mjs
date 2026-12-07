import assert from "node:assert/strict";
import test from "node:test";
import { loadViewerHarness } from "./helpers/viewer-harness.mjs";

// "Review due" mode of the real FlashcardViewer with the real SM-2 module.
// Never-reviewed cards are due. Good, Hard and Easy make a card not due, so it leaves the list;
// Again keeps it due. Only next/link, MarkdownRenderer, progress-schema and localStorage are stubbed.
const { mount, dispose } = await loadViewerHarness({ realSpacedRepetition: true });
test.after(dispose);

function dueMode(count) {
  const v = mount(count);
  v.click("Review due");
  return v;
}

test("Review due with 5 due cards shows each card once, in order, then says none are due", () => {
  const v = dueMode(5);
  const seen = [];
  for (let n = 0; n < 5; n++) {
    seen.push(v.card());
    v.click("Good");
  }
  assert.deepEqual(seen, ["F1", "F2", "F3", "F4", "F5"]);
  assert.match(v.html(), /No cards due today/);
});

test("Review due: Hard and Easy also take the card out of the list without skipping the next one", () => {
  const v = dueMode(4);
  assert.equal(v.card(), "F1");
  v.click("Hard");
  assert.equal(v.card(), "F2");
  assert.equal(v.counter(), "1 / 3");
  v.click("Easy");
  assert.equal(v.card(), "F3");
  assert.equal(v.counter(), "1 / 2");
});

test("Review due: Again keeps the card due and moves on; it comes back later in the list", () => {
  const v = dueMode(3);
  v.click("Again");
  assert.equal(v.card(), "F2");
  assert.equal(v.counter(), "2 / 3");
  v.click("Good");
  assert.equal(v.card(), "F3");
  assert.equal(v.counter(), "2 / 2");
  v.click("Good");
  assert.equal(v.card(), "F1");
  assert.equal(v.counter(), "1 / 1");
});

test("Review due: grading the last card clamps to the new last card and Prev needs one click, not two", () => {
  const v = dueMode(3);
  v.click("Next →"); v.click("Next →");
  assert.equal(v.card(), "F3");
  v.click("Good");
  assert.equal(v.card(), "F2");
  assert.equal(v.counter(), "2 / 2");
  v.click("← Prev");
  assert.equal(v.card(), "F1");
  assert.equal(v.counter(), "1 / 2");
});

test("Review due: Prev after grading from the first card stays on the first card of the shorter list", () => {
  const v = dueMode(5);
  v.click("Good"); v.click("Good");
  assert.equal(v.card(), "F3");
  v.click("← Prev");
  assert.equal(v.card(), "F3");
  assert.equal(v.counter(), "1 / 3");
  v.key("ArrowRight");
  assert.equal(v.card(), "F4");
});

test("Prev at card 1 banks no negative step: left arrow at the first card, then right arrow, shows card 2", () => {
  const v = mount(3);
  v.key("ArrowLeft"); v.key("ArrowLeft"); v.key("ArrowLeft");
  assert.equal(v.card(), "F1");
  v.key("ArrowRight");
  assert.equal(v.card(), "F2");
  assert.equal(v.counter(), "2 / 3");
});

test("outside Review due, grading still advances one card and stops at the last", () => {
  const v = mount(3);
  v.click("Good");
  assert.equal(v.card(), "F2");
  v.click("Good");
  assert.equal(v.card(), "F3");
  v.click("Good");
  assert.equal(v.card(), "F3");
  assert.equal(v.counter(), "3 / 3");
  v.key("ArrowLeft");
  assert.equal(v.card(), "F2");
});

test("turning Review due on starts from the first due card", () => {
  const v = mount(4);
  v.key("ArrowRight"); v.key("ArrowRight");
  v.click("Review due");
  assert.equal(v.card(), "F1");
  assert.equal(v.counter(), "1 / 4");
});

test("Review due when some cards are already not due: Again still advances, Good does not", () => {
  const v = mount(4);
  v.click("Good");
  assert.equal(v.card(), "F2");
  v.click("Review due");
  assert.equal(v.counter(), "1 / 3");
  assert.equal(v.card(), "F2");
  v.click("Again");
  assert.equal(v.card(), "F3");
  assert.equal(v.counter(), "2 / 3");
  v.click("Good");
  assert.equal(v.card(), "F4");
  assert.equal(v.counter(), "2 / 2");
});

test("the next card is face down after grading, in normal and Review due mode, with every grade", () => {
  for (const due of [false, true]) {
    for (const grade of ["Again", "Hard", "Good", "Easy"]) {
      const v = due ? dueMode(4) : mount(4);
      assert.equal(v.isFlipped(), false);
      v.flip();
      assert.equal(v.isFlipped(), true, `flip works (due=${due})`);
      v.click(grade);
      assert.equal(v.isFlipped(), false, `face down after ${grade} (due=${due})`);
    }
  }
});

test("moving with Next, Prev or the arrow keys also turns the card face down", () => {
  const v = mount(3);
  v.flip(); v.click("Next →");
  assert.equal(v.isFlipped(), false);
  v.flip(); v.click("← Prev");
  assert.equal(v.isFlipped(), false);
  v.flip(); v.key("ArrowRight");
  assert.equal(v.isFlipped(), false);
  v.flip(); v.key("ArrowLeft");
  assert.equal(v.isFlipped(), false);
});
