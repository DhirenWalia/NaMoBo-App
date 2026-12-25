import { type Topic, topicOf } from "./plan";

export type Subject = "MATHS" | "ENGLISH" | "EVS";
export const SUBJECTS: Subject[] = ["MATHS", "ENGLISH", "EVS"];
export type Question = { subject: Subject; level: number; prompt: string; options: string[]; answer: string; hint: string };
type Rand = () => number;

/** Small seeded generator: the same questions come out every time, so each one can be recorded. */
function seeded(seed: number): Rand {
  return () => {
    seed = (seed + 0x6d2b79f5) | 0;
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
const int = (r: Rand, lo: number, hi: number) => lo + Math.floor(r() * (hi - lo + 1));
const pick = <T,>(r: Rand, xs: readonly T[]) => xs[Math.floor(r() * xs.length)];
function shuffle<T>(r: Rand, xs: readonly T[]): T[] {
  const a = [...xs];
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(r() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

function mathsQuestion(r: Rand, level: number): Question {
  const make = (prompt: string, answer: number, hint: string): Question => {
    const near = shuffle(r, [1, 2, 3, 5, 10, -1, -2, -3, -5, -10]).map((d) => answer + d).filter((n) => n >= 0);
    return { subject: "MATHS", level, prompt, answer: String(answer), hint, options: shuffle(r, [answer, ...near.slice(0, 3)]).map(String) };
  };
  const kinds = level === 1 ? ["add", "sub", "next"] : level === 2 ? ["add", "sub", "next", "mul"] : ["add", "sub", "next", "mul", "div"];
  const max = [0, 10, 30, 100, 300, 900][level];
  switch (pick(r, kinds)) {
    case "add": {
      const a = int(r, 1, max), b = int(r, 1, max);
      return make(`${a} + ${b} = ?`, a + b, level <= 2 ? `Start at ${Math.max(a, b)}, and count on ${Math.min(a, b)} more.` : "Add the ones first, then the tens.");
    }
    case "sub": {
      const a = int(r, 3, max + 5), b = int(r, 1, a - 1);
      return make(`${a} - ${b} = ?`, a - b, level <= 2 ? `Start at ${a}, and count back ${b}.` : "Take away the ones first, then the tens.");
    }
    case "next": {
      const step = level === 1 ? int(r, 1, 2) : int(r, 2, level + 4), start = int(r, 1, 10 * level);
      return make(`${[0, 1, 2, 3].map((i) => start + i * step).join(", ")}, ?`, start + 4 * step, `The numbers go up by ${step} each time.`);
    }
    case "mul": {
      const a = int(r, 2, level + 5), b = int(r, 2, 10);
      return make(`${a} × ${b} = ?`, a * b, `Think of ${b} groups of ${a}.`);
    }
    default: {
      const b = int(r, 2, level + 4), q = int(r, 2, 10);
      return make(`${b * q} ÷ ${b} = ?`, q, `Share ${b * q} equally into ${b} groups.`);
    }
  }
}

type Row = [level: number, prompt: string, answer: string, wrong: [string, string, string], hint: string];

const ENGLISH: Row[] = [
  [1, "Which word means the opposite of ‘hot’?", "Cold", ["Warm", "Red", "Big"], "Think of ice cream."],
  [1, "Which word means the opposite of ‘up’?", "Down", ["Over", "Top", "In"], "Which way does a slide take you?"],
  [1, "Which word rhymes with ‘cat’?", "Hat", ["Cup", "Dog", "Car"], "Listen for the same ending sound. Cat, and..."],
  [1, "Which word rhymes with ‘sun’?", "Run", ["Sit", "Sea", "Moon"], "It's something you do with your legs, very fast."],
  [1, "Which word starts with the same sound as ‘ball’?", "Bat", ["Cat", "Dog", "Sun"], "Say ball slowly. Which one starts the same way?"],
  [1, "Which one is an animal?", "Goat", ["Chair", "Spoon", "Shoe"], "It eats grass."],
  [2, "What do we call more than one ‘book’?", "Books", ["Booking", "Booked", "Bookish"], "Most words just add an s sound at the end."],
  [2, "What do we call more than one ‘box’?", "Boxes", ["Boxing", "Boxed", "Boxer"], "One box, two..."],
  [2, "Which word means the opposite of ‘early’?", "Late", ["Fast", "Soon", "First"], "What are you if you miss the bus?"],
  [2, "Which word is a colour?", "Purple", ["Seven", "Table", "Quick"], "A brinjal has this colour."],
  [2, "Which word fits? The birds ... in the sky.", "Fly", ["Swim", "Read", "Cook"], "Birds flap their wings to do this."],
  [2, "Which word means the opposite of ‘full’?", "Empty", ["Heavy", "Round", "Clean"], "Think of a glass with no water in it."],
  [3, "What is the past tense of ‘go’?", "Went", ["Going", "Goes", "Gone"], "Yesterday, I ... to school."],
  [3, "What is the past tense of ‘eat’?", "Ate", ["Eating", "Eats", "Eaten"], "Yesterday, I ... a mango."],
  [3, "Which word is an action word?", "Jump", ["Happy", "Tree", "Blue"], "Which one can you do?"],
  [3, "Which word means the same as ‘big’?", "Large", ["Tiny", "Thin", "Short"], "An elephant is this."],
  [3, "What do we call more than one ‘child’?", "Children", ["Childish", "Childhood", "Childlike"], "This word changes in a special way."],
  [3, "Which word means the same as ‘glad’?", "Happy", ["Sad", "Angry", "Sleepy"], "It's how you feel on your birthday."],
  [4, "Which is the describing word in ‘a brave girl ran home’?", "Brave", ["Girl", "Ran", "Home"], "It tells you what the girl is like."],
  [4, "Which word means the opposite of ‘ancient’?", "Modern", ["Old", "Broken", "Quiet"], "Think of something brand new."],
  [4, "What do we call more than one ‘leaf’?", "Leaves", ["Leafy", "Leaflet", "Leaving"], "The f sound turns into a v sound."],
  [4, "What do we call a person who writes books?", "Author", ["Farmer", "Pilot", "Singer"], "You can find this person's name on the cover."],
  [4, "Which word means the opposite of ‘generous’?", "Selfish", ["Kind", "Clever", "Polite"], "It's someone who never shares."],
  [5, "Which word joins the two ideas? I was tired, ... I slept.", "So", ["But", "Or", "Yet"], "Sleeping happened because of being tired."],
  [5, "Which word tells you how something is done?", "Slowly", ["Snail", "Yellow", "Garden"], "Think about how a tortoise walks."],
  [5, "Which word means the same as ‘difficult’?", "Hard", ["Simple", "Soft", "Quick"], "It's the opposite of easy."],
  [5, "Which word means the same as ‘enormous’?", "Gigantic", ["Tiny", "Narrow", "Gentle"], "Think of a blue whale."],
  [5, "Which word means the opposite of ‘victory’?", "Defeat", ["Success", "Battle", "Prize"], "It's what happens when your team loses."],
];

const EVS: Row[] = [
  [1, "What do we use to see?", "Eyes", ["Ears", "Nose", "Hands"], "Close them, and it gets dark."],
  [1, "How many legs does a dog have?", "4", ["2", "6", "8"], "Two at the front, and two at the back."],
  [1, "Which animal gives us milk?", "Cow", ["Lion", "Snake", "Crow"], "It says moo!"],
  [1, "What do we wear on our feet?", "Shoes", ["Hats", "Gloves", "Scarves"], "You put them on before going outside."],
  [1, "Which one can fly?", "Parrot", ["Fish", "Dog", "Cow"], "It's green, and it has wings."],
  [2, "Which part of a plant is under the soil?", "Root", ["Leaf", "Flower", "Fruit"], "It drinks water from the ground."],
  [2, "When should we wash our hands?", "Before eating", ["Never", "Once a week", "Only on Sunday"], "Think about the germs that could get on your food."],
  [2, "How many days are there in a week?", "7", ["5", "6", "10"], "Count from Monday to Sunday."],
  [2, "What falls from dark clouds?", "Rain", ["Sand", "Leaves", "Stars"], "You need an umbrella for it."],
  [2, "Who helps us when we are ill?", "Doctor", ["Driver", "Tailor", "Painter"], "This person listens to your heartbeat."],
  [3, "What do plants need to make food?", "Sunlight", ["Darkness", "Plastic", "Noise"], "It comes from the sky in the daytime."],
  [3, "Which animal lives both in water and on land?", "Frog", ["Fish", "Hen", "Goat"], "It jumps, and says croak!"],
  [3, "What is the capital of India?", "New Delhi", ["Mumbai", "Chennai", "Kolkata"], "The Red Fort is close by."],
  [3, "What is India's national bird?", "Peacock", ["Sparrow", "Crow", "Pigeon"], "It has bright blue feathers, and dances in the rain."],
  [3, "What does a caterpillar turn into?", "Butterfly", ["Spider", "Bird", "Snail"], "It has colourful wings, and visits flowers."],
  [4, "What does water turn into when it boils?", "Steam", ["Ice", "Sand", "Oil"], "You can see it rising above hot tea."],
  [4, "Which gas do we need to breathe in to live?", "Oxygen", ["Smoke", "Steam", "Helium"], "Trees help to make it."],
  [4, "Which of these can be used again and again?", "Cloth bag", ["Paper tissue", "Candle", "Matchstick"], "You can carry vegetables home in it."],
  [4, "What do bees make?", "Honey", ["Milk", "Silk", "Butter"], "It's golden, sticky and very sweet."],
  [5, "Which planet do we live on?", "Earth", ["Mars", "Venus", "Jupiter"], "It has oceans, trees, and you!"],
  [5, "Which part of the body pumps blood?", "Heart", ["Lungs", "Stomach", "Brain"], "You can feel it beating in your chest."],
  [5, "What pulls things down towards the ground?", "Gravity", ["Light", "Sound", "Heat"], "It's why a ball comes back down when you throw it up."],
  [5, "Which of these is a clean source of energy?", "Wind", ["Coal", "Petrol", "Diesel"], "It can turn the arms of a big, tall mill."],
];

const MATHS_PER_LEVEL = 16;
function buildBank(): Question[] {
  const r = seeded(20261225);
  const bank: Question[] = [];
  const seen = new Set<string>();
  for (let level = 1; level <= 5; level++) {
    while (seen.size < level * MATHS_PER_LEVEL) {
      const q = mathsQuestion(r, level);
      if (seen.has(q.prompt)) continue;
      seen.add(q.prompt);
      bank.push(q);
    }
  }
  for (const [subject, rows] of [["ENGLISH", ENGLISH], ["EVS", EVS]] as const) {
    for (const [level, prompt, answer, wrong, hint] of rows) bank.push({ subject, level, prompt, answer, hint, options: shuffle(r, [answer, ...wrong]) });
  }
  return bank;
}
export const BANK = buildBank();

/** The parent's own choice gets half the questions. The plan's mix decides the rest. */
export function chooseSubject(r: Rand, focus?: Subject, mix?: Record<Subject, number>): Subject {
  if (focus && r() < 0.5) return focus;
  if (mix) {
    let x = r() * SUBJECTS.reduce((n, s) => n + mix[s], 0);
    for (const s of SUBJECTS) if ((x -= mix[s]) < 0) return s;
  }
  return pick(r, SUBJECTS);
}

/** `recent` is newest first. Prefers unseen questions at the right level, then nearby levels, then the one seen longest ago. */
export function chooseQuestion(r: Rand, subject: Subject, level: number, recent: string[], want: { topics?: Topic[]; short?: boolean } = {}): Question {
  const all = BANK.filter((q) => q.subject === subject);
  for (const d of [0, 1]) {
    const fresh = all.filter((q) => Math.abs(q.level - level) <= d && !recent.includes(q.prompt));
    if (!fresh.length) continue;
    const planned = fresh.filter((q) => want.topics?.includes(topicOf(q)!));
    let pool = planned.length && r() < 0.6 ? planned : fresh;
    if (want.short) pool = [...pool].sort((a, b) => a.prompt.length - b.prompt.length).slice(0, Math.max(3, Math.ceil(pool.length / 2)));
    return pick(r, pool);
  }
  const near = all.filter((q) => Math.abs(q.level - level) <= 1);
  return near.sort((a, b) => recent.indexOf(b.prompt) - recent.indexOf(a.prompt))[0];
}

/** Moves one step up or down from the school class, based on the last few answers in a subject. */
export function adaptLevel(classLevel: number, recentFirstTry: boolean[]): number {
  const last = recentFirstTry.slice(0, 5);
  if (last.length < 4) return classLevel;
  const right = last.filter(Boolean).length;
  const shift = right >= 4 ? 1 : right <= 1 ? -1 : 0;
  return Math.min(5, Math.max(1, classLevel + shift));
}

/** Adds the plan's step, but never goes more than one class away from the child's own. */
export const planLevel = (classLevel: number, adapted: number, step: number) =>
  Math.min(5, classLevel + 1, Math.max(1, classLevel - 1, adapted + step));

export const starsForTry = (tryNo: number) => (tryNo === 1 ? 5 : 3);
