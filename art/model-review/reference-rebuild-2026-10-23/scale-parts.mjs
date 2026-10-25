// Reference-led solids in local coordinates; the assembly applies its own pivot.
const mirror = polygon => polygon.map(([x, y]) => [-x, y]).reverse();
const reflectedPlane = plane => Array.isArray(plane)
  ? [plane[0], -plane[1], plane[2]] : plane;

export function scaleParts(family = 'cobalt') {
  const parts = [];
  const add = (name, polygon, bottom, top, front, wall = 'dark') => {
    parts.push({name, polygon, bottom, top, front, back: 'body', wall, uvScale: 1.4});
  };
  const pair = (name, polygon, bottom, top, front, wall = 'dark') => {
    add(`${name}_right`, polygon, bottom, top, front, wall);
    add(`${name}_left`, mirror(polygon), reflectedPlane(bottom),
      reflectedPlane(top), front, wall);
  };
  const lowerFace = ['opal', 'astral'].includes(family) ? 'transition' : 'body';
  const taperLower = polygon => polygon.map(([x, y]) => [
    x * (1 - 0.12 * Math.max(0, Math.min(1, (-y - 2.5) / 2.5))), y,
  ]);

  // A continuous convex back keeps the two small edge notches from becoming a waist.
  const halfShell = [
    [0, 10.75], [1.5, 9.25], [3.25, 7.75], [3.25, 7],
    [4.5, 7], [4.5, 6.25], [5.75, 6.25], [5.75, 5.25],
    [6.75, 5.25], [6.75, 4.25], [7.5, 4.25], [7.5, 3.25],
    [8.25, 3.25], [8.25, 0.75], [7.15, -0.35],
    [7.75, -1.25], [7.25, -2.5], [6.5, -2.5], [6.5, -3.5],
    [5.75, -3.5], [5.75, -4.5], [5, -4.5], [5, -5.5],
    [3.75, -6.75], [2.75, -7.75], [1.5, -8.75], [0, -10.75],
  ];
  pair('convex_back_shell', taperLower(halfShell), [-1.35, 0.105, 0],
    [-0.12, 0, 0.01], 'body');

  // Four broad inclined sheets carry the silhouette; their fronts are single planes.
  const upperWing = [
    [1.5, 8.65], [3.25, 7.75], [3.25, 7], [4.5, 7],
    [4.5, 6.25], [5.75, 6.25], [5.75, 5.25], [6.75, 5.25],
    [6.75, 4.25], [7.5, 4.25], [7.5, 3.25], [8.25, 3.25],
    [8.25, 1.25], [7.75, 0.75], [6.75, 1.1], [5.5, 1.75],
    [3.5, 2.8], [2.05, 1.65], [1.65, 4.4],
  ];
  pair('upper_oblique_armor', upperWing, -0.25,
    [1.18, -0.08, 0.006], 'plate');

  const lowerWing = [
    [1.45, 2.1], [3.6, 1.95], [5.75, 0.7], [7.15, -0.35],
    [7.75, -1.25], [7.25, -2.1], [6.5, -2.1], [6.5, -3.1],
    [5.75, -3.1], [5.75, -4.15], [5, -4.15], [5, -5.15],
    [3.5, -6.65], [2.25, -7.75], [0.35, -10.1],
    [0.85, -5.2], [1.35, -2.4], [1.1, -0.3],
  ];
  pair('lower_oblique_armor', taperLower(lowerWing), -0.3,
    [0.94, -0.065, 0.024], lowerFace);

  // The lip is a full support under the armor, so staircase corners cannot pinch.
  const lowerLip = [
    [1.45, 2.1], [3.6, 1.95], [5.75, 0.7], [7.15, -0.35],
    [7.75, -1.25], [7.25, -2.5], [6.5, -2.5],
    [6.5, -3.5], [5.75, -3.5], [5.75, -4.5], [5, -4.5],
    [5, -5.5], [3.75, -6.75], [2.75, -7.75], [1.5, -8.75],
    [0.2, -10.4], [0.85, -5.2], [1.35, -2.4], [1.1, -0.3],
  ];
  pair('lower_armor_lip', taperLower(lowerLip), -0.31,
    [0.78, -0.06, 0.025], 'lower');

  // The crest is 5.2 units wide at its belly. Cyan occupies its left bevel only.
  const ridgeX = y => -0.6904761905 + y / 21;
  const upperKeelRight = [
    [ridgeX(10.75), 10.75], [0.6, 10.1], [1.25, 9],
    [2.2, 7], [2.65, 5.25], [2.45, 3.25], [1.6, 1.25],
    [0.6, 0.65], [ridgeX(0.65), 0.65],
  ];
  add('upper_keel_broad_facet', upperKeelRight, -0.22,
    [1.265, -0.09, 0.004], 'body');
  const upperKeelLeft = [
    [ridgeX(10.75), 10.75], [-0.8, 10], [-1.6, 8.25],
    [-2.25, 6.5], [-2.55, 4.75], [-2.05, 2.5], [-1.25, 0.95],
    [ridgeX(0.65), 0.65],
  ];
  add('upper_keel_cyan_bevel', upperKeelLeft, -0.22,
    [1.41, 0.12, -0.006], 'edge');

  const lowerKeelRight = [
    [-0.5, -2.8], [0.65, -2.4], [1.4, -3.45], [1.6, -4.5],
    [0.95, -7.25], [0, -10.75],
  ];
  add('lower_keel_broad_facet', lowerKeelRight, -0.4,
    [1.27, -0.1, 0.075], 'plate');
  const lowerKeelLeft = [
    [-0.5, -2.8], [-1.2, -3.3], [-1.65, -4.5],
    [-1.35, -6.5], [-0.7, -9], [0, -10.75],
  ];
  add('lower_keel_cyan_bevel', lowerKeelLeft, -0.4,
    [1.4593081761, 0.18, 0.0926100629], family === 'aurora' ? 'pale' : 'edge');

  // This is one short recessed eye between the two keels, with a narrow rim.
  add('short_core_socket', [
    [-0.7, 1.5], [0.75, 1.25], [1.15, 0.15], [0.95, -1.75],
    [0.15, -3.1], [-0.65, -2.65], [-1.15, -0.55],
  ], -0.24, [0.79, -0.035, 0.012], 'dark', 'body');
  add('inset_violet_eye', [
    [-0.5, 1.3], [0.55, 0.95], [0.8, 0.05], [0.6, -1.55],
    [0.05, -2.8], [-0.55, -2.1], [-0.85, -0.5],
  ], [0.76, -0.035, 0.012], [1.08, -0.08, 0.015], 'core', 'core');

  // Short inlaid shoulder bands follow the same incline as their armor sheet.
  pair('short_gold_shoulder_inlay', [
    [3.35, 7.08], [4.2, 7.08], [4.2, 6.4], [5.05, 6.4],
    [5.05, 5.7], [4.4, 5.65], [3.35, 6.5],
  ], [1.12, -0.08, 0.006], [1.23, -0.08, 0.006], 'gold', 'gold');

  // A single shallow lower edge on each upper plate makes the overlap legible.
  pair('upper_armor_overlap_edge', [
    [2.05, 1.65], [3.5, 2.8], [5.5, 1.75], [6.75, 1.1],
    [7.75, 0.75], [8.25, 1.25], [8.25, 0.75], [7.15, -0.35],
    [5.75, 0.7], [3.6, 1.95], [2.1, 1.25],
  ], -0.26, [1.05, -0.075, 0.006], 'body');

  return parts;
}
