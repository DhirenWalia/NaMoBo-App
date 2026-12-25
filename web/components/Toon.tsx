import { Tara } from "./Art";

/** The pretend cartoon that breaks interrupt. */
export function Toon({ progress }: { progress?: number }) {
  return (
    <div className="toon">
      <div className="sun" /><div className="cloud c1" /><div className="cloud c2" />
      <svg className="kite" width="60" height="90" viewBox="0 0 60 90" aria-hidden="true"><path d="M30 2 56 30 30 58 4 30z" fill="#c2417a" /><path d="M30 2 56 30H4z" fill="#ff8a1f" /><path d="M30 58q-14 10 0 18t-6 14" fill="none" stroke="#3b2416" strokeWidth="2" /></svg>
      <div className="hill far" /><div className="hill" /><div className="walker"><Tara size={90} mood="joy" /></div>
      {progress !== undefined && <div className="play-bar"><i style={{ width: `${progress * 100}%` }} /></div>}
    </div>
  );
}
