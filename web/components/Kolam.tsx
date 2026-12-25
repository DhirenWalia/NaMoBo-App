export const STARS_PER_PETAL = 10;
const PETALS = 24;
const INKS = ["#b04e28", "#0e8c87", "#c2417a"];

/** A kolam that grows with a child's stars: one petal for every 10. After 24 petals a new one starts in a new colour. */
export function Kolam({ stars, size = 200 }: { stars: number; size?: number }) {
  const done = Math.floor(stars / STARS_PER_PETAL);
  const filled = done % PETALS;
  const ink = INKS[Math.floor(done / PETALS) % INKS.length];
  const petal = (i: number) => {
    const ring = Math.floor(i / 8);
    const [a, b, w] = [[10, 40, 15], [34, 66, 17], [60, 94, 20]][ring];
    return { d: `M0 ${-a}Q${w} ${-(a + b) / 2} 0 ${-b}Q${-w} ${-(a + b) / 2} 0 ${-a}z`, turn: (i % 8) * 45 + (ring % 2) * 22.5 };
  };
  return (
    <svg className="kolam" width={size} height={size} viewBox="-100 -100 200 200" role="img" aria-label={`Kolam with ${filled} of ${PETALS} petals`}>
      {Array.from({ length: PETALS }, (_, i) => {
        const p = petal(i), on = i < filled;
        return <g key={i} transform={`rotate(${p.turn})`}><path className={on ? "petal on" : "petal"} d={p.d} fill={on ? (i % 2 ? "#ffc531" : "#ffe08a") : "none"} stroke={on ? ink : "#c9ad90"} strokeWidth={on ? 3 : 1.5} strokeDasharray={on ? undefined : "2 5"} strokeLinecap="round" /></g>;
      })}
      <circle r="6" fill={ink} />
    </svg>
  );
}
export function petalsLeft(stars: number) {
  const n = STARS_PER_PETAL - (stars % STARS_PER_PETAL);
  return `${n} more ${n === 1 ? "star" : "stars"} for the next petal`;
}
