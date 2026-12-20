export function curve(values: number[], max = Math.max(...values, 1)) {
  const dx = 600 / Math.max(values.length - 1, 1);
  const y = values.map((v) => 160 - (160 * v) / max);
  return y.reduce(
    (path, v, i) =>
      i
        ? `${path} C${(i - 0.55) * dx},${y[i - 1]} ${(i - 0.45) * dx},${v} ${i * dx},${v}`
        : `M0,${v}`,
    "",
  );
}
