import test from "node:test";
import assert from "node:assert/strict";
import {
  createTerritory, createWorld, produceUnits, launchAttack, advanceWorld
} from "../src/core/simulation.js";

function sampleWorld() {
  const a = createTerritory(0, 0, 0, "player", 50, [1]);
  const b = createTerritory(1, 10, 0, "red", 10, [0]);
  return createWorld([a, b], ["player", "red"]);
}

test("production accumulates fractions and respects max units", () => {
  const world = sampleWorld();
  world.territories[0].units = 99;
  produceUnits(world, 10);
  assert.equal(world.territories[0].units, 100);
});

test("cannot attack a disconnected territory", () => {
  const world = sampleWorld();
  world.territories[0].neighbors = [];
  assert.equal(launchAttack(world, 0, 1).reason, "not-connected");
});

test("attack travels and captures when attackers outnumber defenders", () => {
  const world = sampleWorld();
  const result = launchAttack(world, 0, 1, 0.8);
  assert.equal(result.ok, true);
  assert.equal(world.territories[0].units, 10);
  const events = advanceWorld(world, 2);
  assert.equal(events[0].type, "captured");
  assert.equal(world.territories[1].owner, "player");
  assert.equal(world.travelingForces.length, 0);
});

test("defender holds on equal force", () => {
  const world = sampleWorld();
  world.territories[0].units = 20;
  world.territories[1].units = 12;
  launchAttack(world, 0, 1, 0.6);
  const events = advanceWorld(world, 2);
  assert.equal(events[0].type, "defended");
  assert.equal(world.territories[1].owner, "red");
  assert.equal(world.territories[1].units, 0);
});
