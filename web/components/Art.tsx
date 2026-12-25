export function Tara({ size = 96, mood = "happy", talking = false }: { size?: number; mood?: "happy" | "joy" | "think"; talking?: boolean }) {
  return (
    <svg width={size} height={size} viewBox="0 0 100 100" aria-hidden="true" className={talking ? "tara talking" : "tara"}>
      <path d="M50 8c3 0 5 2 7 6l8 17 19 3c8 1 10 8 5 13L75 61l3 19c1 8-5 12-12 8L50 79l-16 9c-7 4-13 0-12-8l3-19L11 47c-5-5-3-12 5-13l19-3 8-17c2-4 4-6 7-6z" fill="#ffc531" stroke="#e0a200" strokeWidth="2" />
      {mood === "joy" ? <path d="M35 49q4-6 8 0M57 49q4-6 8 0" stroke="#3b2416" strokeWidth="3" fill="none" strokeLinecap="round" /> : <g fill="#3b2416" className="eyes"><circle cx="39" cy="48" r="3.6" /><circle cx="61" cy="48" r="3.6" /></g>}
      <circle cx="32" cy="56" r="4" fill="#ff9d7a" opacity=".7" /><circle cx="68" cy="56" r="4" fill="#ff9d7a" opacity=".7" />
      {mood === "think" && !talking ? <circle cx="50" cy="59" r="3" fill="#3b2416" /> : <path className="mouth" d="M43 56q7 9 14 0z" fill="#3b2416" />}
      <g transform="translate(66 15)"><circle r="7" fill="#ff8a1f" /><circle r="3" fill="#b04e28" /><path d="M5-5q6-5 8 0-4 4-8 0z" fill="#3e8e41" /></g>
    </svg>
  );
}
const PAPER = ["#ffc531", "#c2417a", "#0e8c87", "#ff8a1f", "#6fb35d"];
export const Confetti = () => <div className="confetti" aria-hidden="true">{Array.from({ length: 26 }, (_, i) => <i key={i} style={{ left: `${(i * 37) % 100}%`, background: PAPER[i % 5], animationDelay: `${(i % 7) * 0.09}s`, animationDuration: `${1.5 + (i % 5) * 0.25}s` }} />)}</div>;
export function Logo() {
  return (
    <svg width="40" height="40" viewBox="0 0 40 40" aria-hidden="true">
      <rect width="40" height="40" rx="10" fill="#0e8c87" />
      <g fill="none" stroke="#fff8ef" strokeWidth="2"><path d="M20 7q6 6 0 13q-6-7 0-13zM20 33q6-6 0-13q-6 7 0 13zM7 20q6-6 13 0q-7 6-13 0zM33 20q-6-6-13 0q7 6 13 0z" /></g>
      <g fill="#ffc531"><circle cx="11" cy="11" r="2" /><circle cx="29" cy="11" r="2" /><circle cx="11" cy="29" r="2" /><circle cx="29" cy="29" r="2" /></g>
    </svg>
  );
}
export const AVATAR: Record<string, string> = { star: "⭐", mango: "🥭", peacock: "🦚" };
export const Stars = ({ n, plus }: { n: number; plus?: boolean }) => <span className="stars">★ {plus ? "+" : ""}{n}<span className="sr"> stars</span></span>;
