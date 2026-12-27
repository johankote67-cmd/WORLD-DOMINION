/**
 * WORLD DOMINION — Core simulation prototype
 * Plain JavaScript intended to be called from GDevelop JavaScript events.
 * No rendering or browser APIs: game state remains independent from visuals.
 */

export const DEFAULT_RULES = Object.freeze({
  productionPerSecond: 0.8,
  maxUnits: 100,
  attackFraction: 0.6,
  travelSeconds: 1.5,
  minimumAttack: 1,
});

export function createTerritory(id, x, y, owner, units = 20, neighbors = []) {
  if (!Number.isInteger(id) || id < 0) throw new Error("Territory id must be a non-negative integer.");
  return {
    id, x, y, owner, units, neighbors: [...neighbors],
    production: DEFAULT_RULES.productionPerSecond,
    maxUnits: DEFAULT_RULES.maxUnits,
    productionRemainder: 0,
  };
}

export function createWorld(territories, factionIds = ["player", "red", "green", "yellow", "purple", "orange"]) {
  const ids = new Set();
  for (const t of territories) {
    if (ids.has(t.id)) throw new Error("Duplicate territory id: " + t.id);
    ids.add(t.id);
  }
  for (const t of territories) {
    for (const neighborId of t.neighbors) {
      if (!ids.has(neighborId)) throw new Error("Unknown neighbor " + neighborId + " from territory " + t.id);
    }
  }
  return {
    territories,
    factionIds: [...factionIds],
    travelingForces: [],
    elapsedSeconds: 0,
    nextForceId: 1,
  };
}

export function getTerritory(world, id) {
  return world.territories.find(t => t.id === id) ?? null;
}

export function produceUnits(world, deltaSeconds) {
  if (!Number.isFinite(deltaSeconds) || deltaSeconds < 0) throw new Error("deltaSeconds must be non-negative.");
  for (const t of world.territories) {
    if (t.owner == null || t.units >= t.maxUnits) continue;
    t.productionRemainder += t.production * deltaSeconds;
    const whole = Math.floor(t.productionRemainder);
    if (whole > 0) {
      t.units = Math.min(t.maxUnits, t.units + whole);
      t.productionRemainder -= whole;
    }
  }
}

export function launchAttack(world, fromId, toId, fraction = DEFAULT_RULES.attackFraction) {
  const from = getTerritory(world, fromId);
  const to = getTerritory(world, toId);
  if (!from || !to) return { ok: false, reason: "territory-not-found" };
  if (from.id === to.id) return { ok: false, reason: "same-territory" };
  if (from.owner == null) return { ok: false, reason: "no-owner" };
  if (to.owner === from.owner) return { ok: false, reason: "friendly-territory" };
  if (!from.neighbors.includes(to.id)) return { ok: false, reason: "not-connected" };
  if (!(fraction > 0 && fraction <= 1)) return { ok: false, reason: "invalid-fraction" };

  const amount = Math.floor(from.units * fraction);
  if (amount < DEFAULT_RULES.minimumAttack || amount >= from.units) {
    return { ok: false, reason: "insufficient-units-or-garrison" };
  }

  from.units -= amount;
  const force = {
    id: world.nextForceId++,
    owner: from.owner,
    fromId, toId,
    units: amount,
    remainingSeconds: DEFAULT_RULES.travelSeconds,
  };
  world.travelingForces.push(force);
  return { ok: true, forceId: force.id, units: amount };
}

export function resolveArrival(world, force) {
  const target = getTerritory(world, force.toId);
  if (!target) return { type: "discarded", forceId: force.id };

  if (target.owner === force.owner || target.owner == null) {
    target.owner = force.owner;
    target.units = Math.min(target.maxUnits, target.units + force.units);
    return { type: "reinforced", territoryId: target.id, owner: target.owner };
  }

  if (force.units > target.units) {
    target.units = force.units - target.units;
    target.owner = force.owner;
    return { type: "captured", territoryId: target.id, owner: target.owner };
  }

  target.units -= force.units;
  return { type: "defended", territoryId: target.id, owner: target.owner };
}

export function advanceWorld(world, deltaSeconds) {
  if (!Number.isFinite(deltaSeconds) || deltaSeconds < 0) throw new Error("deltaSeconds must be non-negative.");
  produceUnits(world, deltaSeconds);
  world.elapsedSeconds += deltaSeconds;

  const events = [];
  const stillTraveling = [];
  for (const force of world.travelingForces) {
    force.remainingSeconds -= deltaSeconds;
    if (force.remainingSeconds <= 0) events.push(resolveArrival(world, force));
    else stillTraveling.push(force);
  }
  world.travelingForces = stillTraveling;
  return events;
}

/** Deterministic circular layout helper for an initial test map. */
export function createCircularPositions(count, radius, centerX = 0, centerY = 0) {
  if (!Number.isInteger(count) || count < 1) throw new Error("count must be a positive integer.");
  if (!(radius > 0)) throw new Error("radius must be positive.");
  return Array.from({ length: count }, (_, i) => {
    const angle = (2 * Math.PI * i) / count;
    return {
      x: centerX + Math.cos(angle) * radius,
      y: centerY + Math.sin(angle) * radius,
    };
  });
}
