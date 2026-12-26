import Link from "next/link";
import { Logo, Tara } from "@/components/Art";
import { HeroPhone } from "@/components/HeroPhone";
import { StarPlay } from "@/components/StarPlay";
import { BANK } from "@/convex/questions";
import { APK_URL, VIDEO_URL } from "@/lib/links";

const { prompt, options, answer, hint } = BANK.find((q) => q.prompt.includes("rhymes with ‘cat’"))!;

export default function Home() {
  return (
    <main className="home">
      <section className="band top">
        <div className="wrap">
          <header className="bar"><span className="brand"><Logo /> NaMoBo</span><nav><a href="#app">Get the app</a><Link href="/parent">Parents</Link></nav></header>
          <div className="hero">
            <div>
              <h1>Don’t ban the phone. Break up the scrolling.</h1>
              <p className="lead">NaMoBo is an Android app that pauses your child’s videos for one short question, reads it aloud, and sends them back with stars.</p>
              <div className="row"><Link className="btn sun-btn" href="/try">Try the demo</Link><a className="btn" href="#app">Get the app</a></div>
              <p className="under">Or answer Tara’s question on the phone. Sound on!</p>
            </div>
            <HeroPhone {...{ prompt, options, answer, hint }} />
          </div>
        </div>
      </section>

      {/* A picture that links to YouTube, not a player, so YouTube loads nothing until someone chooses to watch. */}
      <section className="band"><div className="wrap"><h2>Watch the two-minute video</h2><a className="video" href={VIDEO_URL} target="_blank" rel="noreferrer"><img src="/video.jpg" width={1280} height={720} loading="lazy" alt="Play the demo video on YouTube" /></a></div></section>

      <section className="band">
        <div className="wrap">
          <h2>A break, from start to finish</h2>
          <ol className="steps">
            <li><div className="art a1" aria-hidden="true"><span className="ico fun">▶</span><span className="ico learn-i">Aa</span><span className="ico no off">₹</span></div><h3>You choose the apps</h3><p>Mark each app on the phone as fun, learning or not allowed.</p></li>
            <li><div className="art a2" aria-hidden="true"><Tara size={104} /><span className="bubble">What is 7 plus 6?</span></div><h3>A break pops up</h3><p>After a few minutes of videos, Tara the star reads out one question.</p></li>
            <li><div className="art a3" aria-hidden="true"><span className="stars big">★ +5</span></div><h3>They answer and carry on</h3><p>Every try earns stars. Wrong answers get a hint, never a telling-off.</p></li>
          </ol>
        </div>
      </section>

      <section className="band sunny">
        <div className="wrap split">
          <div><h2>Stars grow into a kolam</h2><p className="lead">Every 10 stars draws a new petal. Finish all 24 and a fresh pattern begins.</p><p>Children compete with nobody. The pattern only ever grows.</p></div>
          <StarPlay />
        </div>
      </section>

      <section className="band">
        <div className="wrap split">
          <div><h2>Parents see what helped</h2><p className="lead">What your child practised, what went well, and one thing to try together this week.</p><div className="row"><Link className="btn primary" href="/parent">See my child’s progress</Link><Link href="/setup">Set up a family</Link></div></div>
          <figure className="card peek"><figcaption>Sample report</figcaption><h3>EVS is going best. Maths needs a little help.</h3>{([["Maths", 5], ["English", 8], ["EVS", 9]] as const).map(([n, x]) => <div className="subject" key={n}><span>{n}</span><div className="track"><i style={{ width: `${x * 10}%` }} /></div><span>{x} of 10</span></div>)}</figure>
        </div>
      </section>

      <section className="band get" id="app">
        <div className="wrap split">
          <div>
            <h2>Get the Android app</h2>
            {APK_URL ? <><p className="lead">For Android 8 and newer. Free, 38 MB.</p><a className="btn sun-btn" href={APK_URL}>Download for Android</a><p className="under">Android will ask you to allow installs from your browser. If it later says a setting is restricted, open Settings → Apps → NaMoBo → More → Allow restricted settings.</p></>
              : <><p className="lead">The download is coming soon. Until then, the demo shows what a child sees.</p><Link className="btn sun-btn" href="/try">Try the demo</Link></>}
          </div>
          <div><h3>What we never collect</h3><p>No names, no voice recordings, no location, no messages. Nicknames stay on your own device.</p></div>
        </div>
        <footer className="wrap">Built for Build Break with Convex, Mastra and Sentry. For children in Classes 1 to 5.</footer>
      </section>
    </main>
  );
}
