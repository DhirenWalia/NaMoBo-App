"use client";
import { useState } from "react";
import { Stars } from "./Art";
import { Kolam, petalsLeft } from "./Kolam";

/** Lets visitors see how stars become a kolam. */
export function StarPlay() {
  const [stars, setStars] = useState(135);
  return <div className="star-play"><Kolam stars={stars} size={300} /><div className="row"><Stars n={stars} /><button className="btn small" onClick={() => setStars(stars + 5)}>Get one right: +5</button></div><p className="muted" role="status">{petalsLeft(stars)}</p></div>;
}
