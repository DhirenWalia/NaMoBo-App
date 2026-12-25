#!/usr/bin/env python3
"""Generates a rich, validated 1,100-item NaMoBo draft content pack (Classes 1-5)."""
import json
import random
from pathlib import Path

rng = random.Random(2026)

SUBJ_PREFIX = {"MATHS": "MAT", "ENGLISH": "ENG", "HINDI": "HIN", "EVS": "EVS"}
counters = {}
items = []

def next_id(subj, cls, topic):
    key = (subj, cls, topic)
    counters[key] = counters.get(key, 0) + 1
    return f"{SUBJ_PREFIX[subj]}-C{cls}-{topic}-{counters[key]:04d}"

def add_item(kind, fmt, subj, cls, lang, topic, diff, prompt="", tts=None, options=None, answer="", hint=None, exp=None, speakable=False, text=None):
    obj = {
        "id": next_id(subj, cls, topic),
        "kind": kind,
        "format": fmt,
        "subject": subj,
        "class": cls,
        "lang": lang,
        "topic": topic,
        "difficulty": diff,
        "reviewed": False,
        "source": "draft-agent",
    }
    if kind == "READ_ALOUD":
        obj["text"] = text
    else:
        obj["prompt"] = prompt
        if tts:
            obj["ttsText"] = tts
        if options is not None:
            obj["options"] = options
        obj["answer"] = str(answer)
        if hint:
            obj["hint"] = hint
        if exp:
            obj["explanation"] = exp
        obj["speakable"] = speakable
    items.append(obj)

def make_num_options(ans, spread=4, min_val=0, max_val=9999):
    opts = {ans}
    candidates = [ans + d for d in range(-spread * 3, spread * 3 + 1) if d != 0 and min_val <= ans + d <= max_val]
    rng.shuffle(candidates)
    for c in candidates:
        if len(opts) == 4:
            break
        opts.add(c)
    res = [str(x) for x in opts]
    rng.shuffle(res)
    return res

def generate_maths():
    # Each class: 32 items in EN and 32 items in HI (spread across QUIZ MCQ, NUMBER, PATTERN, ODD_ONE_OUT, SEQUENCE)
    for cls in range(1, 6):
        for lang in ("en", "hi"):
            is_hi = lang == "hi"
            # 12 Addition/Subtraction/Mul/Div NUMBER speakable items
            for i in range(12):
                diff = (i % 5) + 1
                if cls == 1:
                    a, b = 2 + i, 1 + (i % 6)
                    if i % 2 == 0:
                        ans = a + b
                        p = f"{a} + {b} = ?"
                        tts = f"{a} और {b} जोड़ो तो कितने?" if is_hi else f"What is {a} plus {b}?"
                        hint = f"{a} से {b} आगे गिनो" if is_hi else f"Count {b} forward from {a}"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "ADD", diff, p, tts, answer=ans, hint=hint, exp=f"{a} + {b} = {ans}", speakable=True)
                    else:
                        big, sm = a + 3, b
                        ans = big - sm
                        p = f"{big} − {sm} = ?"
                        tts = f"{big} में से {sm} घटाओ" if is_hi else f"What is {big} minus {sm}?"
                        hint = f"{big} से पीछे गिनो" if is_hi else f"Count back {sm} from {big}"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "SUB", diff, p, tts, answer=ans, hint=hint, exp=f"{big} − {sm} = {ans}", speakable=True)
                elif cls == 2:
                    a, b = 14 + i * 3, 5 + (i % 9) * 2
                    if i % 2 == 0:
                        ans = a + b
                        p = f"{a} + {b} = ?"
                        tts = f"{a} और {b} कितने होते हैं?" if is_hi else f"What is {a} plus {b}?"
                        hint = "पहले इकाई जोड़ो" if is_hi else "Add the ones digits first"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "ADD", diff, p, tts, answer=ans, hint=hint, exp=f"{a} + {b} = {ans}", speakable=True)
                    else:
                        big = 35 + i * 4
                        sm = 8 + i
                        ans = big - sm
                        p = f"{big} − {sm} = ?"
                        tts = f"{big} में से {sm} घटाने पर क्या बचेगा?" if is_hi else f"What is {big} minus {sm}?"
                        hint = "दहाई से पहले घटाओ" if is_hi else "Subtract tens first"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "SUB", diff, p, tts, answer=ans, hint=hint, exp=f"{big} − {sm} = {ans}", speakable=True)
                elif cls == 3:
                    if i % 2 == 0:
                        a, b = 2 + (i % 8), 3 + (i // 2) + 2
                        ans = a * b
                        p = f"{a} × {b} = ?"
                        tts = f"{a} गुणा {b} कितना?" if is_hi else f"What is {a} times {b}?"
                        hint = f"{a} का पहाड़ा बोलो" if is_hi else f"Skip count by {a}"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "MUL", diff, p, tts, answer=ans, hint=hint, exp=f"{a} × {b} = {ans}", speakable=True)
                    else:
                        b = 2 + (i % 5)
                        q = 3 + i
                        a = b * q
                        p = f"{a} ÷ {b} = ?"
                        tts = f"{a} को {b} से भाग दो" if is_hi else f"What is {a} divided by {b}?"
                        hint = f"{b} में किससे गुणा करें कि {a} आए?" if is_hi else f"Think: {b} times what gives {a}?"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "DIV", diff, p, tts, answer=q, hint=hint, exp=f"{a} ÷ {b} = {q}", speakable=True)
                elif cls == 4:
                    if i % 2 == 0:
                        a, b = 12 + i, 4 + (i % 6)
                        ans = a * b
                        p = f"{a} × {b} = ?"
                        tts = f"{a} गुणा {b} कितना होता है?" if is_hi else f"What is {a} multiplied by {b}?"
                        hint = f"10 × {b} और {(a - 10)} × {b} जोड़ो" if is_hi else f"Split {a} into 10 and {a - 10}"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "MUL", diff, p, tts, answer=ans, hint=hint, exp=f"{a} × {b} = {ans}", speakable=True)
                    else:
                        w, h = 4 + i, 3 + (i % 5)
                        ans = 2 * (w + h)
                        p = f"{w} cm × {h} cm आयत का परिमाप (cm)?" if is_hi else f"Perimeter of a {w} cm by {h} cm rectangle (cm)?"
                        tts = p
                        hint = "लंबाई और चौड़ाई जोड़कर दुगुना करो" if is_hi else "Add length + width, then double it"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "ARE", diff, p, tts, answer=ans, hint=hint, exp=f"2 × ({w} + {h}) = {ans} cm", speakable=True)
                else:
                    if i % 2 == 0:
                        l, b = 6 + i, 4 + (i % 7)
                        ans = l * b
                        p = f"{l} m × {b} m कमरे का क्षेत्रफल (sq m)?" if is_hi else f"Area of a {l} m by {b} m room (sq m)?"
                        tts = p
                        hint = "लंबाई × चौड़ाई करो" if is_hi else "Multiply length times width"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "ARE", diff, p, tts, answer=ans, hint=hint, exp=f"{l} × {b} = {ans} sq m", speakable=True)
                    else:
                        a, b = 25 + i * 2, 11 + (i % 5)
                        ans = a * b
                        p = f"{a} × {b} = ?"
                        tts = f"{a} गुणा {b} कितना?" if is_hi else f"What is {a} times {b}?"
                        hint = f"{a} × 10 में {a} × {b - 10} जोड़ो" if is_hi else f"Compute {a} × 10 + {a} × {b - 10}"
                        add_item("QUIZ", "NUMBER", "MATHS", cls, lang, "MUL", diff, p, tts, answer=ans, hint=hint, exp=f"{a} × {b} = {ans}", speakable=True)

            # 10 MCQ money/time/shapes/fractions items
            for i in range(10):
                diff = (i % 5) + 1
                if cls in (1, 2):
                    if i < 4:
                        price = 5 + i * 5 + cls * 2
                        paid = ((price // 10) + 1) * 10
                        ans = paid - price
                        p = f"₹{paid} देकर ₹{price} की पेंसिल ली। कितने बचे?" if is_hi else f"Paid ₹{paid} for a ₹{price} pencil. Change?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "MON", diff, p, p, make_num_options(ans, 3, 1, 100), ans,
                                 "बड़े अंक से छोटा घटाओ" if is_hi else "Subtract price from paid", f"₹{paid} − ₹{price} = ₹{ans}", True)
                    elif i < 7:
                        sides_data = [(3, "Triangle", "त्रिभुज"), (4, "Square", "वर्ग"), (0, "Circle", "वृत्त")]
                        s_cnt, en_n, hi_n = sides_data[i - 4]
                        p = f"{s_cnt} भुजाओं वाला आकार कौन-सा?" if is_hi else f"Which shape has {s_cnt} sides?"
                        opts = ["त्रिभुज", "वर्ग", "वृत्त", "आयत"] if is_hi else ["Triangle", "Square", "Circle", "Oval"]
                        if s_cnt == 4:
                            opts = ["त्रिभुज", "वर्ग", "वृत्त", "तारा"] if is_hi else ["Triangle", "Square", "Circle", "Star"]
                        ans_w = hi_n if is_hi else en_n
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "SHP", diff, p, p, opts, ans_w,
                                 "कोने गिनो" if is_hi else "Count the corners", f"{ans_w} = {s_cnt}")
                    else:
                        hr = 6 + (i - 7) * 3
                        p = f"घड़ी में {hr}:00 बजे हैं। छोटी सुई कहाँ?" if is_hi else f"At {hr}:00, the short hand points to?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "TIM", diff, p, p, make_num_options(hr, 2, 1, 12), hr,
                                 "छोटी सुई घंटे दिखाती है" if is_hi else "Short hand shows the hour", f"{hr}:00 → {hr}", True)
                elif cls == 3:
                    if i < 4:
                        cost = 12 + i * 7
                        qty = 3 + (i % 3)
                        ans = cost * qty
                        p = f"₹{cost} के हिसाब से {qty} सेब कितने के?" if is_hi else f"{qty} apples at ₹{cost} each cost?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "MON", diff, p, p, make_num_options(ans, 6, 10, 500), ans,
                                 f"{cost} × {qty} निकालो" if is_hi else f"Multiply {cost} × {qty}", f"₹{cost} × {qty} = ₹{ans}", True)
                    elif i < 7:
                        m = 2 + (i - 4)
                        ans = m * 100
                        p = f"{m} मीटर में कितने सेंटीमीटर?" if is_hi else f"How many cm in {m} metres?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "MEA", diff, p, p, make_num_options(ans, 50, 50, 900), ans,
                                 "1 मीटर = 100 सेमी" if is_hi else "1 metre = 100 cm", f"{m} × 100 = {ans} cm", True)
                    else:
                        base = 100 + (i - 7) * 150
                        ans = base + 50
                        p = f"{base} के ठीक 50 बाद कौन-सी संख्या?" if is_hi else f"Which number is 50 more than {base}?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "NUM", diff, p, p, make_num_options(ans, 20, 50, 999), ans,
                                 "सैकड़ा वही रहेगा, दहाई जोड़ो" if is_hi else "Add 50 to the tens place", f"{base} + 50 = {ans}", True)
                else:
                    if i < 4:
                        denom = [2, 4, 5, 10][i]
                        whole = denom * (3 + cls)
                        ans = whole // denom
                        p = f"{whole} का 1/{denom} भाग कितना?" if is_hi else f"What is 1/{denom} of {whole}?"
                        tts = f"{whole} का {denom}वाँ भाग कितना?" if is_hi else f"What is one over {denom} of {whole}?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "FRA", diff, p, tts, make_num_options(ans, 3, 1, 500), ans,
                                 f"{whole} ÷ {denom} करो" if is_hi else f"Divide {whole} by {denom}", f"{whole} ÷ {denom} = {ans}", True)
                    elif i < 7:
                        n = 12 + (i - 4) * 6 + cls
                        facs = [d for d in range(2, 10) if n % d == 0]
                        ans = facs[0] if facs else 2
                        non_facs = [d for d in range(3, 13) if n % d != 0][:3]
                        opts = [str(ans)] + [str(x) for x in non_facs]
                        rng.shuffle(opts)
                        p = f"इनमें से {n} का गुणनखंड कौन-सा?" if is_hi else f"Which is a factor of {n}?"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "FAC", diff, p, p, opts, ans,
                                 "जिससे पूरा भाग जाए" if is_hi else "It divides evenly with no remainder", f"{n} ÷ {ans} = {n // ans}")
                    else:
                        d_val = (i - 6) * 2
                        ans_str = f"0.{d_val}"
                        opts = [f"0.{d_val}", f"0.0{d_val}", f"{d_val}.0", f"1.{d_val}"]
                        rng.shuffle(opts)
                        p = f"{d_val}/10 को दशमलव में कैसे लिखें?" if is_hi else f"Write {d_val}/10 as a decimal:"
                        tts = f"{d_val} बटे दस को दशमलव में कैसे लिखेंगे?" if is_hi else f"Write {d_val} tenths as a decimal"
                        add_item("QUIZ", "MCQ", "MATHS", cls, lang, "DEC", diff, p, tts, opts, ans_str,
                                 "दशमलव के बाद एक अंक" if is_hi else "One digit after the decimal point", f"{d_val}/10 = {ans_str}")

            # 10 PUZZLE items (PATTERN + SEQUENCE)
            for i in range(6):
                step = 2 + i + (cls - 1)
                start = cls + i * 2
                seq = [start, start + step, start + 2 * step, start + 3 * step]
                ans = start + 4 * step
                seq_txt = ", ".join(map(str, seq))
                p = f"अगला अंक क्या? {seq_txt}, ?" if is_hi else f"What comes next? {seq_txt}, ?"
                tts = f"{seq_txt} के बाद कौन सी संख्या आएगी?" if is_hi else f"What comes next after {seq_txt}?"
                add_item("PUZZLE", "PATTERN", "MATHS", cls, lang, "PAT", (i % 5) + 1, p, tts, make_num_options(ans, step, 1, 999), ans,
                         f"हर बार {step} बढ़ रहा है" if is_hi else f"Each number increases by {step}", f"{seq[-1]} + {step} = {ans}", True)

            for i in range(4):
                nums = [cls * 10 + i * 3 + 2, cls * 10 + i * 3 + 9, cls * 10 + i * 3 + 5, cls * 10 + i * 3 + 12]
                asc = sorted(nums)
                correct_str = ", ".join(map(str, asc))
                wrong1 = ", ".join(map(str, reversed(asc)))
                wrong2 = ", ".join(map(str, [asc[1], asc[0], asc[2], asc[3]]))
                wrong3 = ", ".join(map(str, [asc[0], asc[2], asc[1], asc[3]]))
                opts = [correct_str, wrong1, wrong2, wrong3]
                rng.shuffle(opts)
                p = f"छोटे से बड़े क्रम में लगाओ: {nums[0]}, {nums[1]}, {nums[2]}, {nums[3]}" if is_hi else f"Order smallest to largest: {nums[0]}, {nums[1]}, {nums[2]}, {nums[3]}"
                add_item("PUZZLE", "SEQUENCE", "MATHS", cls, lang, "NUM", (i % 4) + 1, p, p, opts, correct_str,
                         "सबसे छोटी संख्या पहले" if is_hi else "Start with the smallest number", correct_str)

def generate_evs():
    en_bank = {
        1: [
            ("ANI", "Which one is a pet animal?", ["🐕 Dog", "🦁 Lion", "🐘 Elephant", "🐯 Tiger"], "🐕 Dog"),
            ("ANI", "Which animal gives us milk?", ["🐄 Cow", "🦅 Eagle", "🐟 Fish", "🐸 Frog"], "🐄 Cow"),
            ("ANI", "Which bird can swim?", ["🦆 Duck", "🦜 Parrot", "🐦 Sparrow", "🦅 Eagle"], "🦆 Duck"),
            ("ANI", "Who lives in a nest?", ["🐦 Bird", "🐕 Dog", "🐟 Fish", "🐄 Cow"], "🐦 Bird"),
            ("ANI", "Which animal jumps and eats carrots?", ["🐇 Rabbit", "🐢 Turtle", "🐍 Snake", "🐄 Cow"], "🐇 Rabbit"),
            ("ANI", "Which animal says meow?", ["🐈 Cat", "🐕 Dog", "🦆 Duck", "🐐 Goat"], "🐈 Cat"),
            ("PLA", "Which part of a plant is green?", ["Leaf", "Root", "Soil", "Seed"], "Leaf"),
            ("PLA", "Which one is a fruit?", ["🥭 Mango", "🥔 Potato", "🥕 Carrot", "🧅 Onion"], "🥭 Mango"),
            ("PLA", "Which flower is yellow and faces the sun?", ["Sunflower", "Rose", "Lotus", "Lily"], "Sunflower"),
            ("PLA", "What do plants need to grow?", ["Water & Sun", "Toys", "Stones", "Plastic"], "Water & Sun"),
            ("FOO", "Which food comes from hens?", ["🥚 Egg", "🍎 Apple", "🍚 Rice", "🥔 Potato"], "🥚 Egg"),
            ("FOO", "What should we drink every day?", ["Clean water", "Ink", "Oil", "Soap"], "Clean water"),
            ("FOO", "Which meal do we eat in the morning?", ["Breakfast", "Dinner", "Midnight snack", "Lunch"], "Breakfast"),
            ("FOO", "Which is a healthy snack?", ["🍌 Banana", "Too much candy", "Chalk", "Paper"], "🍌 Banana"),
            ("BOD", "How many times should we brush teeth?", ["Twice a day", "Once a week", "Never", "Once a month"], "Twice a day"),
            ("BOD", "Which part helps us see?", ["Eyes", "Ears", "Nose", "Feet"], "Eyes"),
            ("BOD", "Which part helps us hear music?", ["Ears", "Eyes", "Hands", "Teeth"], "Ears"),
            ("BOD", "What should we use to wash hands?", ["Soap & water", "Dust", "Sand", "Glue"], "Soap & water"),
            ("BOD", "Which part helps us smell a flower?", ["Nose", "Knee", "Elbow", "Hair"], "Nose"),
            ("FAM", "Who is your mother's father?", ["Grandfather", "Brother", "Friend", "Neighbour"], "Grandfather"),
            ("FAM", "Where does a family usually cook food?", ["Kitchen", "Roof", "Road", "Bus"], "Kitchen"),
            ("FAM", "Who keeps our room clean together?", ["Everyone", "Nobody", "Only pets", "Only toys"], "Everyone"),
            ("FAM", "What do we say when someone helps us?", ["Thank you", "Go away", "Never", "Nothing"], "Thank you"),
            ("FOO", "Which one is a vegetable?", ["🥕 Carrot", "🍇 Grapes", "🍌 Banana", "🥭 Mango"], "🥕 Carrot"),
            ("ANI", "Which one lives in water?", ["🐟 Fish", "🐈 Cat", "🐐 Goat", "🐪 Camel"], "🐟 Fish"),
        ],
        2: [
            ("ANI", "Which animal lives in the desert?", ["🐪 Camel", "🐧 Penguin", "🐬 Dolphin", "🐸 Frog"], "🐪 Camel"),
            ("ANI", "Which insect makes honey?", ["🐝 Honeybee", "🐜 Ant", "🦟 Mosquito", "🪰 Fly"], "🐝 Honeybee"),
            ("ANI", "Which is the largest land animal?", ["🐘 Elephant", "🐈 Cat", "🐇 Rabbit", "🦊 Fox"], "🐘 Elephant"),
            ("ANI", "What covers a bird's body?", ["Feathers", "Shell", "Scales", "Bark"], "Feathers"),
            ("PLA", "Which part fixes the plant in soil?", ["Root", "Leaf", "Flower", "Fruit"], "Root"),
            ("PLA", "Which tree gives us shade and twigs?", ["Neem", "Grass", "Mushroom", "Cactus"], "Neem"),
            ("PLA", "Which spice is yellow in Indian food?", ["Turmeric", "Sugar", "Salt", "Ice"], "Turmeric"),
            ("FOO", "Which food helps build strong bones?", ["🥛 Milk", "Fizzy soda", "Chips", "Candy"], "🥛 Milk"),
            ("FOO", "Where do grains like wheat grow?", ["In fields", "In bottles", "On walls", "In pipes"], "In fields"),
            ("FOO", "Which nut grows underground?", ["Peanut", "Mango", "Apple", "Orange"], "Peanut"),
            ("BOD", "How long should we wash hands with soap?", ["20 seconds", "1 second", "Never", "1 hour"], "20 seconds"),
            ("BOD", "What protects our brain?", ["Skull", "Hair clip", "Shoes", "Gloves"], "Skull"),
            ("BOD", "Which sense helps us taste a lemon?", ["Tongue", "Ear", "Foot", "Nail"], "Tongue"),
            ("FAM", "A family with grandparents is called?", ["Joint family", "School", "Market", "Shop"], "Joint family"),
            ("FAM", "Which festival lights up homes with diyas?", ["Diwali", "Exam day", "Monday", "Rainy day"], "Diwali"),
            ("FAM", "What do we use to cross a road safely?", ["Zebra crossing", "Middle of curve", "Running blind", "Red light"], "Zebra crossing"),
            ("ANI", "A baby dog is called a?", ["Puppy", "Kitten", "Calf", "Cub"], "Puppy"),
            ("ANI", "A baby cat is called a?", ["Kitten", "Puppy", "Foal", "Duckling"], "Kitten"),
            ("PLA", "Which plant climbs with support?", ["Money plant", "Banyan tree", "Rose bush", "Wheat"], "Money plant"),
            ("FOO", "Which is a dairy product?", ["Paneer", "Rice", "Spinach", "Bread"], "Paneer"),
            ("BOD", "Why should we sleep early?", ["To rest & grow", "To miss school", "To stay tired", "No reason"], "To rest & grow"),
            ("ANI", "Which bird cannot fly far?", ["🐔 Hen", "🦅 Eagle", "🕊 Pigeon", "🐦 Crow"], "🐔 Hen"),
            ("FOO", "Which drink is best in hot summer?", ["Nimbu pani", "Hot soup", "Ink", "Salt water"], "Nimbu pani"),
            ("FAM", "Who brings letters and parcels?", ["Postperson", "Chef", "Pilot", "Diver"], "Postperson"),
            ("PLA", "Which flower grows in a pond?", ["Lotus", "Cactus", "Sunflower", "Pine"], "Lotus"),
        ],
        3: [
            ("WAT", "What turns water into ice?", ["Cooling", "Boiling", "Wind", "Music"], "Cooling"),
            ("WAT", "Which source gives us rainwater?", ["Clouds", "Pipes", "Fans", "Roads"], "Clouds"),
            ("WAT", "How can we save water while brushing?", ["Turn tap off", "Leave tap open", "Fill bucket", "Pour on floor"], "Turn tap off"),
            ("WAT", "What is steam?", ["Water gas", "Ice block", "Dry stone", "Sand"], "Water gas"),
            ("WAT", "Why should we boil dirty water?", ["Kill germs", "Make it salty", "Freeze it", "Colour it"], "Kill germs"),
            ("WAT", "Which water body is largest?", ["Ocean", "Pond", "Puddle", "Well"], "Ocean"),
            ("SAF", "What does a red traffic light mean?", ["Stop", "Run fast", "Turn left", "Honk"], "Stop"),
            ("SAF", "What should you wear on a scooter?", ["Helmet", "Slippers", "Cap", "Scarf"], "Helmet"),
            ("SAF", "Where should we play outdoor games?", ["In a park", "On main road", "Near wires", "On stairs"], "In a park"),
            ("SAF", "Who should handle sharp scissors?", ["Adult help", "Toddlers alone", "Pets", "Babies"], "Adult help"),
            ("SAF", "Which light means get ready?", ["Yellow", "Blue", "Pink", "White"], "Yellow"),
            ("SAF", "Never touch electric switches with?", ["Wet hands", "Dry stick", "Safe cover", "Nothing"], "Wet hands"),
            ("TRA", "Which vehicle runs on steel tracks?", ["🚂 Train", "🚌 Bus", "🚲 Bicycle", "⛵ Boat"], "🚂 Train"),
            ("TRA", "Which transport flies in the sky?", ["✈️ Aeroplane", "🚜 Tractor", "🛵 Scooter", "🚢 Ship"], "✈️ Aeroplane"),
            ("TRA", "Which vehicle sails on water?", ["🚢 Ship", "🚗 Car", "🏍 Bike", "🚂 Train"], "🚢 Ship"),
            ("TRA", "Which ride has zero smoke?", ["🚲 Bicycle", "Old truck", "Diesel bus", "Rocket"], "🚲 Bicycle"),
            ("TRA", "Where do aeroplanes land?", ["Airport", "Bus stand", "Harbour", "Park"], "Airport"),
            ("WAT", "Rainwater harvesting helps to?", ["Store rainwater", "Waste water", "Dry wells", "Cut trees"], "Store rainwater"),
            ("SAF", "In a car, what keeps you safe?", ["Seatbelt", "Standing up", "Open door", "Loud horn"], "Seatbelt"),
            ("TRA", "Which animal pulls carts in villages?", ["Bullock", "Fish", "Duck", "Parrot"], "Bullock"),
            ("WAT", "Which form of water is solid?", ["Ice", "Steam", "River", "Rain"], "Ice"),
            ("SAF", "Who puts out big fires?", ["Firefighter", "Baker", "Painter", "Singer"], "Firefighter"),
            ("TRA", "What slows traffic at school gates?", ["Speed breaker", "Fast lane", "Dark paint", "No sign"], "Speed breaker"),
            ("WAT", "Which season brings heavy rain in India?", ["Monsoon", "Winter", "Spring", "Frost"], "Monsoon"),
            ("SAF", "For a small cut, first wash with?", ["Clean water", "Mud", "Paint", "Dust"], "Clean water"),
        ],
        4: [
            ("ENV", "Which gas do trees give us to breathe?", ["Oxygen", "Smoke", "Dust", "Helium"], "Oxygen"),
            ("ENV", "Which energy comes from the sun?", ["Solar energy", "Coal smoke", "Loud sound", "Plastic"], "Solar energy"),
            ("ENV", "What does the '3Rs' rule stand for?", ["Reduce Reuse Recycle", "Run Read Rest", "Rip Roll Rub", "Red Round Raw"], "Reduce Reuse Recycle"),
            ("ENV", "Which bin takes vegetable peels?", ["Wet/Green bin", "Blue bin", "Metal box", "Glass jar"], "Wet/Green bin"),
            ("ENV", "Which bin takes dry paper and plastic?", ["Dry/Blue bin", "Wet bin", "Food bowl", "Water pot"], "Dry/Blue bin"),
            ("ENV", "Which season is coolest in North India?", ["Winter", "Summer", "Monsoon", "Heatwave"], "Winter"),
            ("ENV", "What protects us from UV rays?", ["Ozone layer", "Plastic bag", "Thick smoke", "Road tar"], "Ozone layer"),
            ("LAN", "Which tall mountains are in North India?", ["Himalayas", "Alps", "Andes", "Rockies"], "Himalayas"),
            ("LAN", "Which river flows through Delhi?", ["Yamuna", "Kaveri", "Narmada", "Godavari"], "Yamuna"),
            ("LAN", "Which desert is in western India?", ["Thar Desert", "Sahara", "Gobi", "Arctic"], "Thar Desert"),
            ("LAN", "What is the capital of India?", ["New Delhi", "Mumbai", "Jaipur", "Pune"], "New Delhi"),
            ("LAN", "Which ocean lies south of India?", ["Indian Ocean", "Arctic Ocean", "Atlantic", "Pacific"], "Indian Ocean"),
            ("LAN", "Which dance style comes from Kerala?", ["Kathakali", "Bhangra", "Garba", "Bihu"], "Kathakali"),
            ("SAF", "What is the emergency number in India?", ["112", "9999", "000", "555"], "112"),
            ("SAF", "If you get a minor burn, hold under?", ["Cool tap water", "Hot oil", "Toothpaste", "Sand"], "Cool tap water"),
            ("SAF", "Which box holds bandages at home?", ["First-aid kit", "Toy box", "Shoe rack", "Oven"], "First-aid kit"),
            ("ENV", "Cutting too many trees causes?", ["Soil erosion", "More rain", "Cooler air", "Clean rivers"], "Soil erosion"),
            ("LAN", "Which crop grows well in flooded fields?", ["Rice", "Cactus", "Apple", "Almond"], "Rice"),
            ("ENV", "Which breeze blows during daytime by sea?", ["Sea breeze", "Snow storm", "Heat wave", "Dry gust"], "Sea breeze"),
            ("SAF", "What helps prevent mosquito bites?", ["Nets & no puddles", "Open buckets", "Sweet syrup", "Wet clothes"], "Nets & no puddles"),
            ("LAN", "Which bird is India's national bird?", ["Peacock", "Crow", "Sparrow", "Eagle"], "Peacock"),
            ("ENV", "Compost is made from?", ["Kitchen plant waste", "Batteries", "Broken glass", "Plastic bottles"], "Kitchen plant waste"),
            ("LAN", "Which city is known as the Pink City?", ["Jaipur", "Kochi", "Shimla", "Nagpur"], "Jaipur"),
            ("SAF", "If clothes catch fire, what should you do?", ["Stop Drop Roll", "Run fast", "Jump high", "Wave arms"], "Stop Drop Roll"),
            ("ENV", "Which fuel causes least air smoke?", ["CNG", "Open coal", "Burning tyres", "Wet wood"], "CNG"),
        ],
        5: [
            ("ENV", "What is the process of plants making food?", ["Photosynthesis", "Digestion", "Evaporation", "Freezing"], "Photosynthesis"),
            ("ENV", "Which part carries water up from roots?", ["Stem", "Petal", "Seed coat", "Fruit"], "Stem"),
            ("ENV", "Which gas do plants absorb during daytime?", ["Carbon dioxide", "Neon", "Argon", "Smoke"], "Carbon dioxide"),
            ("ENV", "What causes day and night on Earth?", ["Earth's rotation", "Clouds moving", "Rain falling", "Ocean tides"], "Earth's rotation"),
            ("ENV", "How long does Earth take to spin once?", ["24 hours", "7 days", "30 days", "365 days"], "24 hours"),
            ("ENV", "Which layer of soil is richest for plants?", ["Topsoil", "Bedrock", "Sandstone", "Gravel"], "Topsoil"),
            ("ENV", "What turns water vapour back to droplets?", ["Condensation", "Burning", "Sifting", "Melting"], "Condensation"),
            ("LAN", "Which state is famous for backwaters?", ["Kerala", "Rajasthan", "Punjab", "Ladakh"], "Kerala"),
            ("LAN", "Which plateau lies in southern India?", ["Deccan Plateau", "Tibet", "Prairies", "Steppes"], "Deccan Plateau"),
            ("LAN", "Who designed India's Constitution committee?", ["Dr B.R. Ambedkar", "Isaac Newton", "Galileo", "Wright brothers"], "Dr B.R. Ambedkar"),
            ("LAN", "Which harvest festival is celebrated in Punjab?", ["Baisakhi", "Onam", "Pongal", "Bihu"], "Baisakhi"),
            ("LAN", "Which harvest festival is celebrated in Assam?", ["Bihu", "Lohri", "Onam", "Holi"], "Bihu"),
            ("LAN", "What are India's coastal areas bordered by?", ["Seas & Ocean", "Snow caps", "Deserts", "Glaciers"], "Seas & Ocean"),
            ("SAF", "What helps a fainted person breathe easily?", ["Fresh air & lie flat", "Crowd around", "Shake hard", "Give hot tea"], "Fresh air & lie flat"),
            ("SAF", "In an earthquake, move under a?", ["Sturdy table", "Tall mirror", "Glass window", "Lift"], "Sturdy table"),
            ("SAF", "Never use which thing during a fire?", ["Lift/Elevator", "Stairs", "Fire alarm", "Exit door"], "Lift/Elevator"),
            ("ENV", "Which resource is renewable?", ["Wind energy", "Petrol", "Coal", "Diesel"], "Wind energy"),
            ("ENV", "Why do migratory birds fly to India?", ["Warmer winter", "No sky", "More traffic", "Dry grass"], "Warmer winter"),
            ("LAN", "Which river is called the Ganga of the South?", ["Godavari", "Beas", "Teesta", "Luni"], "Godavari"),
            ("SAF", "What does ORS help treat?", ["Dehydration", "Toothache", "Cold wind", "Bruise"], "Dehydration"),
            ("ENV", "Which instrument measures temperature?", ["Thermometer", "Ruler", "Compass", "Scale"], "Thermometer"),
            ("ENV", "Which instrument shows direction?", ["Compass", "Clock", "Bucket", "Torch"], "Compass"),
            ("LAN", "Which Indian island group is in Arabian Sea?", ["Lakshadweep", "Andaman", "Nicobar", "Sunderbans"], "Lakshadweep"),
            ("ENV", "What is a food chain producer?", ["Green plant", "Lion", "Eagle", "Tiger"], "Green plant"),
            ("SAF", "What should you do after dog scratch?", ["Wash & tell adult", "Ignore it", "Cover with mud", "Hide it"], "Wash & tell adult"),
        ]
    }

    hi_bank = {
        1: [
            ("ANI", "इनमें पालतू जानवर कौन-सा है?", ["🐕 कुत्ता", "🦁 शेर", "🐯 बाघ", "🐘 हाथी"], "🐕 कुत्ता"),
            ("ANI", "कौन-सा जानवर हमें दूध देता है?", ["🐄 गाय", "🐟 मछली", "🦅 चील", "🐸 मेंढक"], "🐄 गाय"),
            ("ANI", "कौन-सा पक्षी पानी में तैरता है?", ["🦆 बत्तख", "🦜 तोता", "🐦 चिड़िया", "🦅 बाज़"], "🦆 बत्तख"),
            ("ANI", "घोंसले में कौन रहता है?", ["🐦 पक्षी", "🐄 गाय", "🐕 कुत्ता", "🐟 मछली"], "🐦 पक्षी"),
            ("ANI", "कौन गाजर खाना पसंद करता है?", ["🐇 खरगोश", "🐢 कछुआ", "🐍 साँप", "🐐 बकरी"], "🐇 खरगोश"),
            ("ANI", "म्याऊँ-म्याऊँ कौन बोलती है?", ["🐈 बिल्ली", "🐕 कुत्ता", "🐄 गाय", "🦆 बत्तख"], "🐈 बिल्ली"),
            ("PLA", "पौधे का हरा भाग कौन-सा है?", ["पत्ती", "जड़", "मिट्टी", "पत्थर"], "पत्ती"),
            ("PLA", "इनमें फल कौन-सा है?", ["🥭 आम", "🥔 आलू", "🧅 प्याज़", "🥕 गाजर"], "🥭 आम"),
            ("PLA", "सूरज की ओर मुड़ने वाला फूल?", ["सूरजमुखी", "कमल", "गुलाब", "गेंदा"], "सूरजमुखी"),
            ("PLA", "पौधों को बढ़ने के लिए क्या चाहिए?", ["पानी व धूप", "खिलौने", "पत्थर", "प्लास्टिक"], "पानी व धूप"),
            ("FOO", "मुर्गी से हमें क्या मिलता है?", ["🥚 अंडा", "🍎 सेब", "🍚 चावल", "🥔 आलू"], "🥚 अंडा"),
            ("FOO", "हमें रोज़ क्या पीना चाहिए?", ["साफ़ पानी", "स्याही", "साबुन", "तेल"], "साफ़ पानी"),
            ("FOO", "सुबह के भोजन को क्या कहते हैं?", ["नाश्ता", "रात का खाना", "दोपहर भोजन", "चाय"], "नाश्ता"),
            ("FOO", "स्वस्थ नाश्ता कौन-सा है?", ["🍌 केला", "ढेर सारी टॉफ़ी", "चाक", "कागज़"], "🍌 केला"),
            ("BOD", "दिन में कितनी बार ब्रश करें?", ["दो बार", "हफ्ते में एक बार", "कभी नहीं", "महीने में एक बार"], "दो बार"),
            ("BOD", "हम किस अंग से देखते हैं?", ["आँखें", "कान", "नाक", "पैर"], "आँखें"),
            ("BOD", "हम संगीत किससे सुनते हैं?", ["कान", "आँखें", "हाथ", "दाँत"], "कान"),
            ("BOD", "हाथ धोने के लिए क्या लें?", ["साबुन और पानी", "धूल", "मिट्टी", "गोंद"], "साबुन और पानी"),
            ("BOD", "फूल की खुशबू किससे सूँघते हैं?", ["नाक", "घुटने", "कोहनी", "बाल"], "नाक"),
            ("FAM", "माँ के पिताजी को क्या कहते हैं?", ["नाना जी", "भाई", "दोस्त", "पड़ोसी"], "नाना जी"),
            ("FAM", "घर में खाना कहाँ बनता है?", ["रसोई में", "छत पर", "सड़क पर", "बस में"], "रसोई में"),
            ("FAM", "घर साफ़ रखने में कौन मदद करे?", ["सब मिलकर", "कोई नहीं", "सिर्फ खिलौने", "सिर्फ बाहर वाले"], "सब मिलकर"),
            ("FAM", "मदद करने पर क्या बोलें?", ["धन्यवाद", "चले जाओ", "कुछ नहीं", "मत बोलो"], "धन्यवाद"),
            ("FOO", "इनमें सब्ज़ी कौन-सी है?", ["🥕 गाजर", "🍇 अंगूर", "🍌 केला", "🥭 आम"], "🥕 गाजर"),
            ("ANI", "पानी में रहने वाला जीव?", ["🐟 मछली", "🐈 बिल्ली", "🐐 बकरी", "🐪 ऊँट"], "🐟 मछली"),
        ],
        2: [
            ("ANI", "रेगिस्तान का जहाज़ किसे कहते हैं?", ["🐪 ऊँट", "🐧 पेंग्विन", "🐟 मछली", "🐸 मेंढक"], "🐪 ऊँट"),
            ("ANI", "शहद कौन बनाता है?", ["🐝 मधुमक्खी", "🐜 चींटी", "🦟 मच्छर", "🪰 मक्खी"], "🐝 मधुमक्खी"),
            ("ANI", "ज़मीन का सबसे बड़ा जानवर?", ["🐘 हाथी", "🐈 बिल्ली", "🐇 खरगोश", "🦊 लोमड़ी"], "🐘 हाथी"),
            ("ANI", "पक्षी का शरीर किससे ढका होता है?", ["पंखों से", "काँच से", "छाल से", "पत्थर से"], "पंखों से"),
            ("PLA", "पौधे को मिट्टी में कौन जमाए रखता है?", ["जड़", "पत्ती", "फूल", "फल"], "जड़"),
            ("PLA", "कौन-सा पेड़ छाया देता है?", ["नीम", "घास", "पत्थर", "कैक्टस"], "नीम"),
            ("PLA", "खाने में पीला रंग किस मसाले से आता है?", ["हल्दी", "चीनी", "नमक", "बर्फ़"], "हल्दी"),
            ("FOO", "हड्डियाँ मज़बूत कौन करता है?", ["🥛 दूध", "कोल्ड ड्रिंक", "चिप्स", "टॉफ़ी"], "🥛 दूध"),
            ("FOO", "गेहूँ कहाँ उगता है?", ["खेत में", "बोतल में", "दीवार पर", "पाइप में"], "खेत में"),
            ("FOO", "ज़मीन के नीचे कौन-सा सूखा मेवा उगता है?", ["मूँगफली", "आम", "सेब", "संतरा"], "मूँगफली"),
            ("BOD", "साबुन से हाथ कितनी देर धोएँ?", ["20 सेकंड", "1 सेकंड", "कभी नहीं", "1 घंटा"], "20 सेकंड"),
            ("BOD", "दिमाग की रक्षा कौन करता है?", ["खोपड़ी", "जूता", "दस्ताने", "बेल्ट"], "खोपड़ी"),
            ("BOD", "नींबू का स्वाद किससे पता चलता है?", ["जीभ", "कान", "पैर", "नाखून"], "जीभ"),
            ("FAM", "दादा-दादी के साथ वाला परिवार?", ["संयुक्त परिवार", "स्कूल", "बाज़ार", "दुकान"], "संयुक्त परिवार"),
            ("FAM", "दीपों का त्योहार कौन-सा है?", ["दिवाली", "सोमवार", "परीक्षा", "छुट्टी"], "दिवाली"),
            ("FAM", "सड़क पार करने की सही जगह?", ["ज़ेब्रा क्रॉसिंग", "मोड़ पर", "भागते हुए", "लाल बत्ती"], "ज़ेब्रा क्रॉसिंग"),
            ("ANI", "कुत्ते के बच्चे को क्या कहते हैं?", ["पिल्ला", "बछड़ा", "चूज़ा", "शावक"], "पिल्ला"),
            ("ANI", "गाय के बच्चे को क्या कहते हैं?", ["बछड़ा", "पिल्ला", "चूज़ा", "मेमना"], "बछड़ा"),
            ("PLA", "सहारे से चढ़ने वाली बेल?", ["मनी प्लांट", "बरगद", "नीम", "आम"], "मनी प्लांट"),
            ("FOO", "दूध से बनने वाला भोजन?", ["पनीर", "चावल", "रोटी", "पालक"], "पनीर"),
            ("BOD", "जल्दी सोने से क्या होता है?", ["आराम और बढ़त", "थकान", "डर", "कुछ नहीं"], "आराम और बढ़त"),
            ("ANI", "दूर तक न उड़ने वाला पक्षी?", ["🐔 मुर्गी", "🦅 चील", "🕊 कबूतर", "🐦 कौवा"], "🐔 मुर्गी"),
            ("FOO", "गर्मी में सबसे अच्छा पेय?", ["नींबू पानी", "गरम सूप", "खारा पानी", "स्याही"], "नींबू पानी"),
            ("FAM", "चिट्ठी कौन पहुँचाता है?", ["डाकिया", "रसोइया", "पायलट", "बढ़ई"], "डाकिया"),
            ("PLA", "तालाब में कौन-सा फूल खिलता है?", ["कमल", "कैक्टस", "चमेली", "चीड़"], "कमल"),
        ],
        3: [
            ("WAT", "पानी को ठंडा करने पर क्या बनता है?", ["बर्फ़", "भाप", "धुआँ", "रेत"], "बर्फ़"),
            ("WAT", "बारिश का पानी कहाँ से आता है?", ["बादलों से", "पंखे से", "सड़क से", "खिलौने से"], "बादलों से"),
            ("WAT", "ब्रश करते समय पानी कैसे बचाएँ?", ["नल बंद रखें", "नल खुला छोड़ें", "फर्श भिगोएँ", "बाल्टी बहाएँ"], "नल बंद रखें"),
            ("WAT", "भाप पानी का कौन-सा रूप है?", ["गैस रूप", "ठोस रूप", "मिट्टी", "पत्थर"], "गैस रूप"),
            ("WAT", "गंदे पानी को उबालने से क्या होता है?", ["कीटाणु मरते हैं", "नमक बढ़ता है", "बर्फ़ बनती है", "रंग बदलता है"], "कीटाणु मरते हैं"),
            ("WAT", "सबसे बड़ा जल स्रोत कौन-सा है?", ["महासागर", "तालाब", "कुआँ", "नाला"], "महासागर"),
            ("SAF", "लाल ट्रैफ़िक बत्ती का अर्थ?", ["रुकिए", "तेज़ चलिए", "मुड़िए", "हॉर्न बजाएँ"], "रुकिए"),
            ("SAF", "स्कूटर पर क्या पहनना ज़रूरी है?", ["हेलमेट", "चप्पल", "टोपी", "रूमाल"], "हेलमेट"),
            ("SAF", "खेलने के लिए सुरक्षित जगह?", ["पार्क", "मुख्य सड़क", "तारों के पास", "सीढ़ी पर"], "पार्क"),
            ("SAF", "तेज़ कैंची किसकी मदद से चलाएँ?", ["बड़ों की", "अकेले बच्चे", "पालतू जानवर", "छोटे शिशु"], "बड़ों की"),
            ("SAF", "पीली बत्ती क्या बताती है?", ["तैयार रहो", "तेज़ भागो", "वापस जाओ", "बंद करो"], "तैयार रहो"),
            ("SAF", "बिजली के स्विच किससे न छुएँ?", ["गीले हाथों से", "सूखी लकड़ी", "सुरक्षित कवर", "कोई नहीं"], "गीले हाथों से"),
            ("TRA", "पटरी पर कौन चलती है?", ["🚂 रेलगाड़ी", "🚌 बस", "🚲 साइकिल", "⛵ नाव"], "🚂 रेलगाड़ी"),
            ("TRA", "आसमान में क्या उड़ता है?", ["✈️ हवाई जहाज़", "🚜 ट्रैक्टर", "🛵 स्कूटर", "🚢 जहाज़"], "✈️ हवाई जहाज़"),
            ("TRA", "पानी पर कौन चलता है?", ["🚢 जहाज़", "🚗 कार", "🏍 बाइक", "🚂 रेल"], "🚢 जहाज़"),
            ("TRA", "बिना धुएँ की सवारी कौन-सी?", ["🚲 साइकिल", "पुरानी ट्रक", "डीज़ल बस", "रॉकेट"], "🚲 साइकिल"),
            ("TRA", "हवाई जहाज़ कहाँ उतरते हैं?", ["हवाई अड्डा", "बस स्टैंड", "बंदरगाह", "पार्क"], "हवाई अड्डा"),
            ("WAT", "वर्षा जल संचयन से क्या होता है?", ["पानी बचता है", "पानी बहता है", "पेड़ कटते हैं", "गर्मी बढ़ती है"], "पानी बचता है"),
            ("SAF", "कार में सुरक्षा क्या देता है?", ["सीट बेल्ट", "खड़े रहना", "खुला दरवाज़ा", "तेज़ हॉर्न"], "सीट बेल्ट"),
            ("TRA", "गाँव में गाड़ी कौन खींचता है?", ["बैल", "मछली", "बत्तख", "तोता"], "बैल"),
            ("WAT", "पानी का ठोस रूप क्या है?", ["बर्फ़", "भाप", "नदी", "बारिश"], "बर्फ़"),
            ("SAF", "आग कौन बुझाता है?", ["दमकलकर्मी", "बेकरी वाला", "चित्रकार", "गायक"], "दमकलकर्मी"),
            ("TRA", "स्कूल के बाहर गति कम क्या करता है?", ["स्पीड ब्रेकर", "तेज़ लेन", "अँधेरा", "बड़ा हॉर्न"], "स्पीड ब्रेकर"),
            ("WAT", "भारत में भारी बारिश का मौसम?", ["मानसून", "सर्दी", "पतझड़", "वसंत"], "मानसून"),
            ("SAF", "छोटी चोट पर पहले किससे धोएँ?", ["साफ़ पानी", "मिट्टी", "पेंट", "धूल"], "साफ़ पानी"),
        ],
        4: [
            ("ENV", "पेड़ हमें साँस लेने को कौन-सी गैस देते हैं?", ["ऑक्सीजन", "धुआँ", "धूल", "प्लास्टिक"], "ऑक्सीजन"),
            ("ENV", "सूर्य से मिलने वाली ऊर्जा?", ["सौर ऊर्जा", "धुआँ", "शोर", "कचरा"], "सौर ऊर्जा"),
            ("ENV", "3R नियम का क्या अर्थ है?", ["कम करो, पुनः उपयोग, रीसाइकिल", "भागो, पढ़ो, सोओ", "काटो, फाड़ो, फेंको", "लाल, नीला, हरा"], "कम करो, पुनः उपयोग, रीसाइकिल"),
            ("ENV", "सब्ज़ी के छिलके किस डिब्बे में?", ["हरे (गीले) डिब्बे", "नीले डिब्बे", "लोहे के डिब्बे", "काँच जार"], "हरे (गीले) डिब्बे"),
            ("ENV", "कागज़ व प्लास्टिक किस डिब्बे में?", ["नीले (सूखे) डिब्बे", "हरे डिब्बे", "कटोरे", "मटके"], "नीले (सूखे) डिब्बे"),
            ("ENV", "उत्तर भारत का सबसे ठंडा मौसम?", ["सर्दी", "गर्मी", "लू", "मानसून"], "सर्दी"),
            ("ENV", "हानिकारक किरणों से कौन बचाती है?", ["ओज़ोन परत", "प्लास्टिक थैली", "धुआँ", "सड़क"], "ओज़ोन परत"),
            ("LAN", "भारत के उत्तर में ऊँचे पर्वत?", ["हिमालय", "आल्प्स", "एंडीज़", "रॉकी"], "हिमालय"),
            ("LAN", "दिल्ली से कौन-सी नदी बहती है?", ["यमुना", "कावेरी", "नर्मदा", "गोदावरी"], "यमुना"),
            ("LAN", "पश्चिम भारत का बड़ा रेगिस्तान?", ["थार", "सहारा", "गोबी", "आर्कटिक"], "थार"),
            ("LAN", "भारत की राजधानी क्या है?", ["नई दिल्ली", "मुंबई", "जयपुर", "पुणे"], "नई दिल्ली"),
            ("LAN", "भारत के दक्षिण में कौन-सा सागर है?", ["हिंद महासागर", "आर्कटिक", "अटलांटिक", "प्रशांत"], "हिंद महासागर"),
            ("LAN", "कथकली नृत्य किस राज्य का है?", ["केरल", "पंजाब", "गुजरात", "असम"], "केरल"),
            ("SAF", "भारत में आपातकालीन नंबर?", ["112", "9999", "000", "555"], "112"),
            ("SAF", "हल्का जलने पर क्या करें?", ["ठंडे पानी में रखें", "गरम तेल", "रेत", "पेस्ट"], "ठंडे पानी में रखें"),
            ("SAF", "पट्टी-मरहम किस डिब्बे में होते हैं?", ["प्राथमिक उपचार बॉक्स", "खिलौने", "जूता रैक", "ओवन"], "प्राथमिक उपचार बॉक्स"),
            ("ENV", "ज़्यादा पेड़ काटने से क्या होता है?", ["मिट्टी कटाव", "ज़्यादा बारिश", "ठंडी हवा", "साफ़ नदी"], "मिट्टी कटाव"),
            ("LAN", "पानी से भरे खेतों की मुख्य फ़सल?", ["धान/चावल", "कैक्टस", "सेब", "बादाम"], "धान/चावल"),
            ("ENV", "दिन में समुद्र से आने वाली हवा?", ["समुद्री समीर", "बर्फ़ीला तूफ़ान", "लू", "सूखी आँधी"], "समुद्री समीर"),
            ("SAF", "मच्छरों से बचाव का उपाय?", ["मच्छरदानी व सफाई", "खुली बाल्टी", "मीठा पानी", "गीले कपड़े"], "मच्छरदानी व सफाई"),
            ("LAN", "भारत का राष्ट्रीय पक्षी कौन-सा?", ["मोर", "कौवा", "गौरैया", "चील"], "मोर"),
            ("ENV", "खाद किससे बनती है?", ["रसोई के गीले कचरे से", "बैटरी से", "काँच से", "प्लास्टिक से"], "रसोई के गीले कचरे से"),
            ("LAN", "गुलाबी शहर किसे कहते हैं?", ["जयपुर", "कोच्चि", "शिमला", "नागपुर"], "जयपुर"),
            ("SAF", "कपड़ों में आग लगे तो क्या करें?", ["रुको, लेटो, लुढ़को", "तेज़ भागो", "कूदो", "हाथ हिलाओ"], "रुको, लेटो, लुढ़को"),
            ("ENV", "सबसे कम धुआँ देने वाला ईंधन?", ["सीएनजी", "कोयला", "टायर", "गीली लकड़ी"], "सीएनजी"),
        ],
        5: [
            ("ENV", "पौधे अपना भोजन किस क्रिया से बनाते हैं?", ["प्रकाश संश्लेषण", "पाचन", "वाष्पन", "जमना"], "प्रकाश संश्लेषण"),
            ("ENV", "जड़ से पानी ऊपर कौन ले जाता है?", ["तना", "पंखुड़ी", "बीज", "छिलका"], "तना"),
            ("ENV", "दिन में पौधे कौन-सी गैस लेते हैं?", ["कार्बन डाइऑक्साइड", "धुआँ", "नियॉन", "आर्गन"], "कार्बन डाइऑक्साइड"),
            ("ENV", "दिन और रात क्यों होते हैं?", ["पृथ्वी का घूमना", "बादल चलना", "बारिश", "ज्वार"], "पृथ्वी का घूमना"),
            ("ENV", "पृथ्वी एक चक्कर कितनी देर में लगाती है?", ["24 घंटे", "7 दिन", "30 दिन", "365 दिन"], "24 घंटे"),
            ("ENV", "पौधों के लिए सबसे उपजाऊ मिट्टी परत?", ["ऊपरी मिट्टी", "कठोर चट्टान", "बजरी", "कंकड़"], "ऊपरी मिट्टी"),
            ("ENV", "भाप का वापस बूँद बनना कहलाता है?", ["संघनन", "जलना", "पिघलना", "छानना"], "संघनन"),
            ("LAN", "बैकवॉटर झीलों के लिए प्रसिद्ध राज्य?", ["केरल", "राजस्थान", "पंजाब", "लद्दाख"], "केरल"),
            ("LAN", "दक्षिण भारत का प्रमुख पठार?", ["दक्कन पठार", "तिब्बत", "प्रेयरी", "स्टेपी"], "दक्कन पठार"),
            ("LAN", "संविधान प्रारूप समिति के अध्यक्ष?", ["डॉ. बी.आर. आंबेडकर", "न्यूटन", "गैलीलियो", "राइट बंधु"], "डॉ. बी.आर. आंबेडकर"),
            ("LAN", "पंजाब का फ़सल उत्सव?", ["बैसाखी", "ओणम", "पोंगल", "बिहू"], "बैसाखी"),
            ("LAN", "असम का फ़सल उत्सव?", ["बिहू", "लोहड़ी", "ओणम", "होली"], "बिहू"),
            ("LAN", "भारत की तटीय सीमा किससे लगती है?", ["सागर व महासागर", "हिमनद", "मरुस्थल", "बर्फ़"], "सागर व महासागर"),
            ("SAF", "बेहोश व्यक्ति के लिए पहले क्या करें?", ["खुली हवा व लिटाएँ", "भीड़ लगाएँ", "ज़ोर से हिलाएँ", "चाय दें"], "खुली हवा व लिटाएँ"),
            ("SAF", "भूकंप आने पर कहाँ छिपें?", ["मज़बूत मेज़ नीचे", "शीशे पास", "लिफ्ट में", "खिड़की पर"], "मज़बूत मेज़ नीचे"),
            ("SAF", "आग लगने पर क्या इस्तेमाल न करें?", ["लिफ्ट", "सीढ़ियाँ", "अलार्म", "बाहरी द्वार"], "लिफ्ट"),
            ("ENV", "कौन-सा संसाधन नवीकरणीय है?", ["पवन ऊर्जा", "पेट्रोल", "कोयला", "डीज़ल"], "पवन ऊर्जा"),
            ("ENV", "प्रवासी पक्षी सर्दी में भारत क्यों आते हैं?", ["गर्म मौसम के लिए", "धुएँ के लिए", "शोर के लिए", "सूखी घास"], "गर्म मौसम के लिए"),
            ("LAN", "दक्षिण की गंगा किस नदी को कहते हैं?", ["गोदावरी", "ब्यास", "तीस्ता", "लूनी"], "गोदावरी"),
            ("SAF", "ओआरएस किस परेशानी में मददगार है?", ["शरीर में पानी की कमी", "दाँत दर्द", "जुकाम", "चोट"], "शरीर में पानी की कमी"),
            ("ENV", "तापमान मापने का यंत्र?", ["थर्मामीटर", "स्केल", "कंपास", "घड़ी"], "थर्मामीटर"),
            ("ENV", "दिशा बताने वाला यंत्र?", ["कंपास", "घड़ी", "बाल्टी", "टॉर्च"], "कंपास"),
            ("LAN", "अरब सागर का भारतीय द्वीप समूह?", ["लक्षद्वीप", "अंडमान", "निकोबार", "सुंदरबन"], "लक्षद्वीप"),
            ("ENV", "खाद्य श्रृंखला का उत्पादक कौन?", ["हरे पौधे", "शेर", "बाज़", "चीता"], "हरे पौधे"),
            ("SAF", "कुत्ते के काटने पर पहले क्या करें?", ["धोकर बड़ों को बताएँ", "छुपाएँ", "मिट्टी लगाएँ", "अनदेखा करें"], "धोकर बड़ों को बताएँ"),
        ]
    }

    odd_en = {
        1: [
            ("ANI", "Which one is not an animal?", ["🐄 Cow", "🐕 Dog", "🍎 Apple", "🐈 Cat"], "🍎 Apple"),
            ("FOO", "Which one is not a fruit?", ["🥭 Mango", "🍌 Banana", "🚗 Car", "🍇 Grapes"], "🚗 Car"),
            ("PLA", "Which one is not a plant part?", ["Leaf", "Root", "Shoe", "Stem"], "Shoe"),
            ("BOD", "Which one is not on your face?", ["Nose", "Eyes", "Knee", "Mouth"], "Knee"),
            ("FOO", "Which one is not for eating?", ["🥔 Potato", "🍚 Rice", "🪨 Stone", "🥛 Milk"], "🪨 Stone"),
            ("ANI", "Which one does not fly?", ["🐦 Bird", "🦋 Butterfly", "🐄 Cow", "🐝 Bee"], "🐄 Cow"),
        ],
        2: [
            ("ANI", "Which one does not live in water?", ["🐟 Fish", "🐬 Dolphin", "🐪 Camel", "🐙 Octopus"], "🐪 Camel"),
            ("FOO", "Which one is not made from milk?", ["Curd", "Butter", "Paneer", "Onion"], "Onion"),
            ("PLA", "Which one is not a vegetable?", ["Carrot", "Spinach", "Potato", "Scooter"], "Scooter"),
            ("FAM", "Which one is not a room at home?", ["Kitchen", "Bedroom", "Bus stop", "Bathroom"], "Bus stop"),
            ("BOD", "Which one is not a sense organ?", ["Eye", "Ear", "Elbow", "Nose"], "Elbow"),
            ("ANI", "Which one is not an insect?", ["Ant", "Honeybee", "Butterfly", "Elephant"], "Elephant"),
        ],
        3: [
            ("TRA", "Which one does not run on road?", ["Car", "Bus", "Ship", "Auto"], "Ship"),
            ("WAT", "Which one is not a water source?", ["River", "Well", "Cupboard", "Pond"], "Cupboard"),
            ("SAF", "Which one is not safe to touch?", ["Toy ball", "Wet wire", "Story book", "Crayon"], "Wet wire"),
            ("TRA", "Which one has no wheels?", ["Bicycle", "Boat", "Car", "Train"], "Boat"),
            ("WAT", "Which one is not a form of water?", ["Ice", "Steam", "Liquid water", "Wood"], "Wood"),
            ("SAF", "Which one is not a traffic colour?", ["Red", "Yellow", "Green", "Purple"], "Purple"),
        ],
        4: [
            ("ENV", "Which one is not recyclable?", ["Paper", "Bottle", "Food peel", "Cardboard"], "Food peel"),
            ("LAN", "Which one is not a river?", ["Ganga", "Yamuna", "Kaveri", "Thar"], "Thar"),
            ("ENV", "Which one is not a season?", ["Summer", "Winter", "Monsoon", "Tuesday"], "Tuesday"),
            ("SAF", "Which one is not in first-aid kit?", ["Bandage", "Antiseptic", "Cotton", "Firecracker"], "Firecracker"),
            ("LAN", "Which one is not a city?", ["Jaipur", "Mumbai", "Kochi", "Himalaya"], "Himalaya"),
            ("ENV", "Which one causes air smoke?", ["Solar panel", "Windmill", "Burning tyre", "Bicycle"], "Burning tyre"),
        ],
        5: [
            ("ENV", "Which one is not renewable?", ["Sunlight", "Wind", "Coal", "Water flow"], "Coal"),
            ("LAN", "Which one is not a harvest festival?", ["Baisakhi", "Bihu", "Pongal", "Republic Day"], "Republic Day"),
            ("ENV", "Which one is not a plant need?", ["Sunlight", "Water", "Carbon dioxide", "Plastic"], "Plastic"),
            ("SAF", "Which one is not safe in earthquake?", ["Table cover", "Open ground", "Glass window", "Stay calm"], "Glass window"),
            ("ENV", "Which one is not a weather tool?", ["Thermometer", "Barometer", "Rain gauge", "Spoon"], "Spoon"),
            ("LAN", "Which one is not a state capital?", ["Jaipur", "Bhopal", "Patna", "Ganga"], "Ganga"),
        ]
    }

    odd_hi = {
        1: [
            ("ANI", "इनमें अलग क्या है (जानवर नहीं)?", ["🐄 गाय", "🐕 कुत्ता", "🍎 सेब", "🐈 बिल्ली"], "🍎 सेब"),
            ("FOO", "इनमें फल कौन-सा नहीं है?", ["🥭 आम", "🍌 केला", "🚗 कार", "🍇 अंगूर"], "🚗 कार"),
            ("PLA", "पौधे का हिस्सा कौन-सा नहीं?", ["पत्ती", "जड़", "जूता", "तना"], "जूता"),
            ("BOD", "चेहरे पर क्या नहीं होता?", ["नाक", "आँख", "घुटना", "मुँह"], "घुटना"),
            ("FOO", "क्या खाने की चीज़ नहीं है?", ["🥔 आलू", "🍚 चावल", "🪨 पत्थर", "🥛 दूध"], "🪨 पत्थर"),
            ("ANI", "कौन उड़ नहीं सकता?", ["🐦 चिड़िया", "🦋 तितली", "🐄 गाय", "🐝 मक्खी"], "🐄 गाय"),
        ],
        2: [
            ("ANI", "पानी में कौन नहीं रहता?", ["🐟 मछली", "🐬 डॉल्फ़िन", "🐪 ऊँट", "🐙 ऑक्टोपस"], "🐪 ऊँट"),
            ("FOO", "दूध से क्या नहीं बनता?", ["दही", "मक्खन", "पनीर", "प्याज़"], "प्याज़"),
            ("PLA", "सब्ज़ी कौन-सी नहीं है?", ["गाजर", "पालक", "आलू", "स्कूटर"], "स्कूटर"),
            ("FAM", "घर का कमरा कौन-सा नहीं?", ["रसोई", "सोने का कमरा", "बस स्टॉप", "स्नानघर"], "बस स्टॉप"),
            ("BOD", "इंद्रिय अंग कौन-सा नहीं?", ["आँख", "कान", "कोहनी", "नाक"], "कोहनी"),
            ("ANI", "इनमें कीड़ा कौन-सा नहीं?", ["चींटी", "मधुमक्खी", "तितली", "हाथी"], "हाथी"),
        ],
        3: [
            ("TRA", "सड़क पर कौन नहीं चलता?", ["कार", "बस", "जहाज़", "ऑटो"], "जहाज़"),
            ("WAT", "पानी का स्रोत कौन-सा नहीं?", ["नदी", "कुआँ", "अलमारी", "तालाब"], "अलमारी"),
            ("SAF", "छूने को क्या सुरक्षित नहीं?", ["गेंद", "गीला तार", "किताब", "पेंसिल"], "गीला तार"),
            ("TRA", "किसमें पहिये नहीं होते?", ["साइकिल", "नाव", "कार", "रेल"], "नाव"),
            ("WAT", "पानी का रूप कौन-सा नहीं?", ["बर्फ़", "भाप", "तरल पानी", "लकड़ी"], "लकड़ी"),
            ("SAF", "ट्रैफ़िक बत्ती का रंग कौन-सा नहीं?", ["लाल", "पीला", "हरा", "बैंगनी"], "बैंगनी"),
        ],
        4: [
            ("ENV", "सूखा रीसाइकिल कचरा कौन नहीं?", ["कागज़", "बोतल", "छिलका", "गत्ता"], "छिलका"),
            ("LAN", "इनमें नदी कौन-सी नहीं?", ["गंगा", "यमुना", "कावेरी", "थार"], "थार"),
            ("ENV", "इनमें मौसम कौन-सा नहीं?", ["गर्मी", "सर्दी", "मानसून", "मंगलवार"], "मंगलवार"),
            ("SAF", "फ़र्स्ट-एड बॉक्स में क्या नहीं?", ["पट्टी", "दवाई", "रुई", "पटाखा"], "पटाखा"),
            ("LAN", "इनमें शहर कौन-सा नहीं?", ["जयपुर", "मुंबई", "कोच्चि", "हिमालय"], "हिमालय"),
            ("ENV", "धुआँ किससे निकलता है?", ["सौर पैनल", "पवन चक्की", "टायर जलना", "साइकिल"], "टायर जलना"),
        ],
        5: [
            ("ENV", "नवीकरणीय ऊर्जा कौन-सी नहीं?", ["सूर्य", "हवा", "कोयला", "बहता पानी"], "कोयला"),
            ("LAN", "फ़सल उत्सव कौन-सा नहीं?", ["बैसाखी", "बिहू", "पोंगल", "गणतंत्र दिवस"], "गणतंत्र दिवस"),
            ("ENV", "पौधे को किसकी ज़रूरत नहीं?", ["धूप", "पानी", "हवा", "प्लास्टिक"], "प्लास्टिक"),
            ("SAF", "भूकंप में क्या असुरक्षित है?", ["मज़बूत मेज़", "खुला मैदान", "शीशे की खिड़की", "शांत रहना"], "शीशे की खिड़की"),
            ("ENV", "मौसम मापने का यंत्र कौन नहीं?", ["थर्मामीटर", "बैरोमीटर", "वर्षामापी", "चम्मच"], "चम्मच"),
            ("LAN", "इनमें राजधानी कौन-सी नहीं?", ["जयपुर", "भोपाल", "पटना", "गंगा"], "गंगा"),
        ]
    }

    for cls in range(1, 6):
        for i, (t, p, opts, ans) in enumerate(en_bank[cls]):
            o = list(opts); rng.shuffle(o)
            add_item("QUIZ", "MCQ", "EVS", cls, "en", t, (i % 5) + 1, p, p, o, ans, "Think about everyday life.", f"Answer: {ans}")
        for i, (t, p, opts, ans) in enumerate(odd_en[cls]):
            o = list(opts); rng.shuffle(o)
            add_item("PUZZLE", "ODD_ONE_OUT", "EVS", cls, "en", t, (i % 4) + 1, p, p, o, ans, "Look for the one that belongs to another group.", f"{ans} is different.")
        for i, (t, p, opts, ans) in enumerate(hi_bank[cls]):
            o = list(opts); rng.shuffle(o)
            add_item("QUIZ", "MCQ", "EVS", cls, "hi", t, (i % 5) + 1, p, p, o, ans, "रोज़ की चीज़ों के बारे में सोचो।", f"सही उत्तर: {ans}")
        for i, (t, p, opts, ans) in enumerate(odd_hi[cls]):
            o = list(opts); rng.shuffle(o)
            add_item("PUZZLE", "ODD_ONE_OUT", "EVS", cls, "hi", t, (i % 4) + 1, p, p, o, ans, "जो बाकी तीनों से अलग हो उसे चुनो।", f"{ans} अलग है।")

def generate_english():
    en_data = {
        1: [
            ("LET", "Which word starts with B?", ["Ball", "Cat", "Dog", "Sun"], "Ball"),
            ("LET", "Which word starts with M?", ["Mango", "Apple", "Pen", "Cup"], "Mango"),
            ("LET", "Which letter comes after G?", ["H", "F", "J", "K"], "H"),
            ("LET", "Which letter comes before D?", ["C", "E", "A", "B"], "C"),
            ("LET", "Which word starts with S?", ["Star", "Toy", "Bag", "Hat"], "Star"),
            ("WRD", "Find the colour word:", ["Blue", "Run", "Jump", "Chair"], "Blue"),
            ("WRD", "Which word means a pet?", ["Cat", "Cup", "Mat", "Hat"], "Cat"),
            ("WRD", "Complete: _ _ t (a pet)", ["ca", "do", "ru", "bo"], "ca"),
            ("WRD", "Which word names a fruit?", ["Pear", "Pen", "Pin", "Pan"], "Pear"),
            ("WRD", "Find the number word:", ["Five", "Fish", "Flag", "Fan"], "Five"),
            ("RHY", "Which word rhymes with cat?", ["Bat", "Cup", "Dog", "Pen"], "Bat"),
            ("RHY", "Which word rhymes with sun?", ["Fun", "Sad", "Top", "Bag"], "Fun"),
            ("RHY", "Which word rhymes with pin?", ["Tin", "Pan", "Pot", "Box"], "Tin"),
            ("RHY", "Which word rhymes with red?", ["Bed", "Rug", "Run", "Cap"], "Bed"),
            ("RHY", "Which word rhymes with log?", ["Dog", "Lid", "Lap", "Bat"], "Dog"),
            ("RHY", "Which word rhymes with map?", ["Cap", "Mud", "Mat", "Men"], "Cap"),
            ("OPP", "Opposite of 'big' is?", ["Small", "Tall", "Fast", "Blue"], "Small"),
            ("OPP", "Opposite of 'hot' is?", ["Cold", "Warm", "Dry", "Wet"], "Cold"),
            ("OPP", "Opposite of 'up' is?", ["Down", "In", "Out", "On"], "Down"),
            ("OPP", "Opposite of 'day' is?", ["Night", "Sun", "Sky", "Morning"], "Night"),
            ("OPP", "Opposite of 'happy' is?", ["Sad", "Glad", "Fun", "Kind"], "Sad"),
            ("OPP", "Opposite of 'open' is?", ["Close", "Push", "Lift", "Wave"], "Close"),
            ("PLU", "More than one 'cat':", ["Cats", "Catss", "Cates", "Cat"], "Cats"),
            ("PLU", "More than one 'book':", ["Books", "Bookes", "Book", "Boks"], "Books"),
            ("PLU", "More than one 'cup':", ["Cups", "Cupes", "Cup", "Cupe"], "Cups"),
            ("PLU", "More than one 'star':", ["Stars", "Stares", "Star", "Strs"], "Stars"),
            ("PLU", "One box, two __:", ["Boxes", "Boxs", "Box", "Boxez"], "Boxes"),
            ("RHY", "Odd one out (rhyming):", ["Cat", "Hat", "Mat", "Dog"], "Dog"),
            ("WRD", "Odd one out (colour):", ["Red", "Green", "Blue", "Chair"], "Chair"),
            ("LET", "Next letter: A, B, C, ?", ["D", "F", "E", "G"], "D"),
            ("PLU", "One mango, two __:", ["Mangoes", "Mangos", "Mango", "Mang"], "Mangoes"),
            ("OPP", "Opposite of 'fast' is?", ["Slow", "Quick", "Hard", "High"], "Slow"),
        ],
        2: [
            ("WRD", "Missing vowel: b _ s", ["u", "z", "k", "p"], "u"),
            ("WRD", "Missing vowel: f _ sh", ["i", "b", "m", "n"], "i"),
            ("WRD", "Spell the day after Monday:", ["Tuesday", "Friday", "Sunday", "Thursday"], "Tuesday"),
            ("WRD", "Spell the day before Sunday:", ["Saturday", "Monday", "Tuesday", "Wednesday"], "Saturday"),
            ("WRD", "A place with many books:", ["Library", "Kitchen", "Garden", "Market"], "Library"),
            ("RHY", "Which rhymes with 'cake'?", ["Lake", "Cup", "Come", "Card"], "Lake"),
            ("RHY", "Which rhymes with 'ring'?", ["Sing", "Run", "Red", "Road"], "Sing"),
            ("RHY", "Which rhymes with 'bell'?", ["Well", "Ball", "Book", "Bike"], "Well"),
            ("RHY", "Which rhymes with 'boat'?", ["Coat", "Bag", "Bun", "Box"], "Coat"),
            ("RHY", "Which rhymes with 'tree'?", ["Free", "Top", "Tin", "Toy"], "Free"),
            ("OPP", "Opposite of 'light' (weight):", ["Heavy", "Bright", "Soft", "Sweet"], "Heavy"),
            ("OPP", "Opposite of 'early':", ["Late", "Soon", "Fast", "New"], "Late"),
            ("OPP", "Opposite of 'full':", ["Empty", "Wide", "Big", "Deep"], "Empty"),
            ("OPP", "Opposite of 'sweet':", ["Sour", "Nice", "Warm", "Good"], "Sour"),
            ("OPP", "Opposite of 'clean':", ["Dirty", "Shiny", "Neat", "Fresh"], "Dirty"),
            ("OPP", "Opposite of 'hard':", ["Soft", "Long", "Tall", "Loud"], "Soft"),
            ("PLU", "One child, many __:", ["Children", "Childs", "Childes", "Child"], "Children"),
            ("PLU", "One tooth, many __:", ["Teeth", "Tooths", "Toothes", "Toth"], "Teeth"),
            ("PLU", "One leaf, many __:", ["Leaves", "Leafs", "Leafes", "Leaf"], "Leaves"),
            ("PLU", "One bus, two __:", ["Buses", "Buss", "Bus", "Buz"], "Buses"),
            ("PLU", "One foot, two __:", ["Feet", "Foots", "Footes", "Fet"], "Feet"),
            ("LET", "How many vowels in English?", ["5", "4", "6", "3"], "5"),
            ("LET", "Which word starts with a vowel?", ["Apple", "Ball", "Lamp", "Kite"], "Apple"),
            ("LET", "Use 'an' before which word?", ["Orange", "Mango", "Pear", "Banana"], "Orange"),
            ("WRD", "Use 'a' before which word?", ["Pencil", "Eraser", "Apple", "Inkpot"], "Pencil"),
            ("OPP", "Opposite of 'near':", ["Far", "Close", "Here", "In"], "Far"),
            ("RHY", "Odd one out (sound):", ["Sing", "Ring", "King", "Book"], "Book"),
            ("WRD", "Odd one out (day):", ["Monday", "Friday", "Sunday", "Mango"], "Mango"),
            ("LET", "Pattern: A, C, E, ?", ["G", "F", "H", "I"], "G"),
            ("PLU", "One butterfly, two __:", ["Butterflies", "Butterflys", "Butterfly", "Butterfl"], "Butterflies"),
            ("WRD", "Put in order: morning, __, night", ["afternoon", "yesterday", "winter", "rain"], "afternoon"),
            ("OPP", "Opposite of 'loud':", ["Quiet", "Strong", "Sharp", "Big"], "Quiet"),
        ],
        3: [
            ("GRM", "Which word is a naming word (noun)?", ["Table", "Run", "Jump", "Quickly"], "Table"),
            ("GRM", "Which word is an action word (verb)?", ["Dance", "River", "Blue", "Chair"], "Dance"),
            ("GRM", "Pick the pronoun: __ is reading.", ["She", "Book", "Red", "Sing"], "She"),
            ("GRM", "Pick the verb: Rohan __ a kite.", ["flies", "yellow", "park", "high"], "flies"),
            ("GRM", "Which word describes size?", ["Huge", "Walk", "School", "Rain"], "Huge"),
            ("GRM", "Plural of 'tomato':", ["Tomatoes", "Tomatos", "Tomato", "Tomate"], "Tomatoes"),
            ("GRM", "Past tense of 'play':", ["Played", "Plays", "Playing", "Play"], "Played"),
            ("GRM", "Past tense of 'jump':", ["Jumped", "Jumps", "Jumping", "Jump"], "Jumped"),
            ("GRM", "Fill in: Birds __ in the sky.", ["fly", "flies", "flew", "flying"], "fly"),
            ("GRM", "Fill in: The dog __ barking.", ["is", "are", "were", "am"], "is"),
            ("SEN", "A sentence ends with a?", ["Full stop", "Letter", "Space", "Dash"], "Full stop"),
            ("SEN", "A question ends with a?", ["Question mark", "Comma", "Dot", "Star"], "Question mark"),
            ("SEN", "First letter of a sentence is?", ["Capital", "Small", "Hidden", "Italic"], "Capital"),
            ("SEN", "Proper noun: __ lives in Delhi.", ["Meera", "girl", "friend", "river"], "Meera"),
            ("SEN", "Pick the correct sentence:", ["I like mangoes.", "like I mangoes", "mangoes I.", "i Like."], "I like mangoes."),
            ("SEN", "Fill in: __ is your favourite game?", ["What", "Run", "Green", "Table"], "What"),
            ("SEN", "Fill in: __ do you live?", ["Where", "Big", "Eat", "Cat"], "Where"),
            ("VOC", "A person who teaches is a?", ["Teacher", "Baker", "Driver", "Tailor"], "Teacher"),
            ("VOC", "A person who stitches clothes:", ["Tailor", "Doctor", "Farmer", "Pilot"], "Tailor"),
            ("VOC", "Meaning of 'kind':", ["Caring", "Mean", "Loud", "Angry"], "Caring"),
            ("VOC", "Meaning of 'brave':", ["Courageous", "Scared", "Lazy", "Shy"], "Courageous"),
            ("VOC", "Meaning of 'tiny':", ["Very small", "Very tall", "Very loud", "Very cold"], "Very small"),
            ("VOC", "Meaning of 'glad':", ["Happy", "Sad", "Sleepy", "Cross"], "Happy"),
            ("VOC", "Sound made by a lion:", ["Roar", "Chirp", "Bark", "Meow"], "Roar"),
            ("VOC", "Sound made by a frog:", ["Croak", "Bleat", "Hoot", "Buzz"], "Croak"),
            ("VOC", "Group of lions is a?", ["Pride", "Flock", "School", "Herd"], "Pride"),
            ("GRM", "Odd one out (verb):", ["Run", "Jump", "Play", "Apple"], "Apple"),
            ("GRM", "Odd one out (noun):", ["Book", "School", "River", "Quickly"], "Quickly"),
            ("SEN", "Order: I / water / drink", ["I drink water.", "Water I drink.", "Drink water I.", "I water drink."], "I drink water."),
            ("VOC", "Opposite of 'polite':", ["Rude", "Kind", "Sweet", "Calm"], "Rude"),
            ("GRM", "Past tense of 'go':", ["Went", "Goed", "Going", "Goes"], "Went"),
            ("VOC", "Young one of a cow:", ["Calf", "Cub", "Pup", "Foal"], "Calf"),
        ],
        4: [
            ("GRM", "Pick the adjective: The tall tree swayed.", ["Tall", "Tree", "Swayed", "The"], "Tall"),
            ("GRM", "Pick the adverb: She ran quickly.", ["Quickly", "She", "Ran", "Fastest"], "Quickly"),
            ("GRM", "Past tense of 'write':", ["Wrote", "Writed", "Written", "Writes"], "Wrote"),
            ("GRM", "Past tense of 'sing':", ["Sang", "Singed", "Song", "Sings"], "Sang"),
            ("GRM", "Past tense of 'eat':", ["Ate", "Eated", "Eats", "Eating"], "Ate"),
            ("GRM", "Future tense: We __ visit Jaipur.", ["will", "was", "did", "had"], "will"),
            ("GRM", "Fill in: Neither Anu __ Kabir went.", ["nor", "and", "but", "or"], "nor"),
            ("GRM", "Pick the conjunction: Tea __ milk?", ["or", "very", "here", "soon"], "or"),
            ("GRM", "Pick the preposition: Cat is __ the table.", ["under", "fast", "happy", "red"], "under"),
            ("GRM", "Comparative of 'tall':", ["Taller", "Tallest", "More tall", "Tall"], "Taller"),
            ("GRM", "Superlative of 'good':", ["Best", "Gooder", "Goodest", "Better"], "Best"),
            ("VOC", "Synonym for 'begin':", ["Start", "Finish", "Close", "Stop"], "Start"),
            ("VOC", "Synonym for 'clever':", ["Smart", "Slow", "Dull", "Lazy"], "Smart"),
            ("VOC", "Synonym for 'huge':", ["Enormous", "Tiny", "Thin", "Weak"], "Enormous"),
            ("VOC", "Synonym for 'silent':", ["Quiet", "Noisy", "Loud", "Wild"], "Quiet"),
            ("VOC", "Synonym for 'help':", ["Assist", "Ignore", "Harm", "Block"], "Assist"),
            ("VOC", "Antonym of 'ancient':", ["Modern", "Old", "Past", "Historic"], "Modern"),
            ("VOC", "Antonym of 'victory':", ["Defeat", "Win", "Prize", "Joy"], "Defeat"),
            ("VOC", "Antonym of 'polite':", ["Rude", "Gentle", "Nice", "Fair"], "Rude"),
            ("VOC", "One who loves books:", ["Bookworm", "Painter", "Singer", "Driver"], "Bookworm"),
            ("CMP", "Meera saved ₹5 a day for 4 days. She was?", ["Thrifty", "Careless", "Noisy", "Tired"], "Thrifty"),
            ("CMP", "Sky turned dark and thunder boomed. Next?", ["Rain started", "Sun set", "Ice melted", "Snow flew"], "Rain started"),
            ("CMP", "Dev watered his sapling daily. It will?", ["Grow healthy", "Dry up", "Turn blue", "Run away"], "Grow healthy"),
            ("CMP", "'A stitch in time saves nine' means:", ["Act early", "Sew slow", "Buy cloth", "Count nine"], "Act early"),
            ("CMP", "Priya shared her tiffin with a friend. She is?", ["Generous", "Selfish", "Angry", "Shy"], "Generous"),
            ("GRM", "Odd one out (adjective):", ["Bright", "Smooth", "Kind", "Walk"], "Walk"),
            ("VOC", "Odd one out (synonym of big):", ["Large", "Huge", "Giant", "Tiny"], "Tiny"),
            ("GRM", "Correct order: never / late / is / He", ["He is never late.", "Never he late is.", "Late is he never.", "Is he late never."], "He is never late."),
            ("GRM", "Opposite of 'always':", ["Never", "Often", "Daily", "Soon"], "Never"),
            ("VOC", "Homophone of 'sun':", ["Son", "Soon", "Sand", "Sin"], "Son"),
            ("VOC", "Homophone of 'sea':", ["See", "Say", "Sit", "Set"], "See"),
            ("GRM", "Plural of 'goose':", ["Geese", "Gooses", "Goos", "Geess"], "Geese"),
        ],
        5: [
            ("GRM", "Identify tense: 'They are playing chess.'", ["Present continuous", "Simple past", "Future", "Past perfect"], "Present continuous"),
            ("GRM", "Identify tense: 'We visited the fort.'", ["Simple past", "Future", "Present", "Continuous"], "Simple past"),
            ("GRM", "Identify tense: 'She will plant a tree.'", ["Simple future", "Simple past", "Present", "Past"], "Simple future"),
            ("GRM", "Pick the abstract noun:", ["Honesty", "Chair", "Apple", "River"], "Honesty"),
            ("GRM", "Pick the collective noun:", ["Bouquet", "Flower", "Leaf", "Stem"], "Bouquet"),
            ("GRM", "Fill in: __ you finish the book yet?", ["Have", "Has", "Are", "Was"], "Have"),
            ("GRM", "Fill in: Either Ravi __ Sana will lead.", ["or", "nor", "and", "but"], "or"),
            ("GRM", "Pick the adverb of time:", ["Yesterday", "Sweet", "Green", "Pencil"], "Yesterday"),
            ("GRM", "Comparative of 'beautiful':", ["More beautiful", "Beautifuller", "Most beautiful", "Beauty"], "More beautiful"),
            ("GRM", "Superlative of 'far':", ["Farthest", "Farer", "More far", "Furtherer"], "Farthest"),
            ("GRM", "Pick the possessive pronoun:", ["Mine", "Me", "I", "Myself"], "Mine"),
            ("VOC", "Synonym for 'courage':", ["Bravery", "Fear", "Doubt", "Anger"], "Bravery"),
            ("VOC", "Synonym for 'discover':", ["Find", "Hide", "Lose", "Forget"], "Find"),
            ("VOC", "Synonym for 'essential':", ["Necessary", "Optional", "Extra", "Rare"], "Necessary"),
            ("VOC", "Synonym for 'cheerful':", ["Joyful", "Gloomy", "Cross", "Tired"], "Joyful"),
            ("VOC", "Synonym for 'swift':", ["Fast", "Slow", "Weak", "Heavy"], "Fast"),
            ("VOC", "Antonym of 'expand':", ["Shrink", "Grow", "Stretch", "Widen"], "Shrink"),
            ("VOC", "Antonym of 'scarce':", ["Plentiful", "Rare", "Empty", "Little"], "Plentiful"),
            ("VOC", "Antonym of 'transparent':", ["Opaque", "Clear", "Thin", "Bright"], "Opaque"),
            ("VOC", "Prefix to make 'happy' opposite:", ["un-", "re-", "pre-", "co-"], "un-"),
            ("VOC", "Prefix meaning 'again':", ["re-", "un-", "dis-", "im-"], "re-"),
            ("CMP", "Kabir recycled old notebooks to make pads. He helps:", ["The Earth", "Pollution", "Traffic", "Noise"], "The Earth"),
            ("CMP", "'Honesty is the best policy' teaches us to:", ["Tell the truth", "Win races", "Save coins", "Draw well"], "Tell the truth"),
            ("CMP", "Bees visit flowers for nectar and help:", ["Pollination", "Freezing", "Flooding", "Erosion"], "Pollination"),
            ("CMP", "Reading every day builds strong:", ["Vocabulary", "Traffic", "Weather", "Plastic"], "Vocabulary"),
            ("GRM", "Odd one out (abstract noun):", ["Kindness", "Bravery", "Wisdom", "Bucket"], "Bucket"),
            ("VOC", "Odd one out (antonym pair):", ["Fast-Slow", "Hot-Cold", "Big-Small", "Happy-Glad"], "Happy-Glad"),
            ("GRM", "Order: truth / always / speak / the", ["Always speak the truth.", "Speak always truth the.", "Truth the speak always.", "The always truth speak."], "Always speak the truth."),
            ("VOC", "Idiom 'piece of cake' means:", ["Very easy", "Sweet snack", "Too hard", "Very cold"], "Very easy"),
            ("VOC", "One who repairs water pipes:", ["Plumber", "Pilot", "Chef", "Barber"], "Plumber"),
            ("GRM", "Past participle of 'break':", ["Broken", "Broke", "Breaked", "Breaks"], "Broken"),
            ("VOC", "Homophone of 'write':", ["Right", "Rate", "Root", "Ride"], "Right"),
        ]
    }
    for cls in range(1, 6):
        for i, (t, p, opts, ans) in enumerate(en_data[cls]):
            o = list(opts); rng.shuffle(o)
            kind = "PUZZLE" if "Odd one out" in p or "Order:" in p or "Next letter" in p or "Pattern:" in p or "Put in order" in p else "QUIZ"
            fmt = "ODD_ONE_OUT" if "Odd one out" in p else ("SEQUENCE" if "Order:" in p else ("PATTERN" if "Pattern:" in p or "Next letter" in p else "MCQ"))
            add_item(kind, fmt, "ENGLISH", cls, "en", t, (i % 5) + 1, p, p, o, ans, "Read the clue carefully.", f"Answer: {ans}")

def generate_hindi():
    hi_data = {
        1: [
            ("VAR", "'अ' से क्या शुरू होता है?", ["अनार", "कमल", "नदी", "पतंग"], "अनार"),
            ("VAR", "'क' से शुरू होने वाला शब्द?", ["कमल", "आम", "उल्लू", "एक"], "कमल"),
            ("VAR", "'म' से शुरू होने वाला फल?", ["मौसमी", "सेब", "केला", "अंगूर"], "मौसमी"),
            ("VAR", "'प' के बाद कौन-सा वर्ण आता है?", ["फ", "क", "च", "त"], "फ"),
            ("VAR", "'ग' से पहले कौन-सा वर्ण आता है?", ["ख", "घ", "च", "ज"], "ख"),
            ("VAR", "स्वर वर्ण कौन-सा है?", ["अ", "क", "प", "म"], "अ"),
            ("MTR", "'आ' की मात्रा वाला शब्द?", ["आम", "कल", "घर", "वन"], "आम"),
            ("MTR", "'इ' (ि) की मात्रा वाला शब्द?", ["दिन", "दूध", "फूल", "गाय"], "दिन"),
            ("MTR", "'ई' (ी) की मात्रा वाला शब्द?", ["पानी", "नल", "फल", "जग"], "पानी"),
            ("MTR", "'उ' (ु) की मात्रा वाला शब्द?", ["पुल", "पेड़", "नाव", "रात"], "पुल"),
            ("MTR", "'ऊ' (ू) की मात्रा वाला शब्द?", ["फूल", "कमल", "मन", "रथ"], "फूल"),
            ("MTR", "'ए' (े) की मात्रा वाला शब्द?", ["सेब", "आम", "कलम", "हल"], "सेब"),
            ("MTR", "'ओ' (ो) की मात्रा वाला शब्द?", ["मोर", "बतख", "नदी", "चमच"], "मोर"),
            ("SHB", "बिना मात्रा का शब्द चुनें:", ["कमल", "किताब", "सूरज", "रोटी"], "कमल"),
            ("SHB", "दो अक्षर वाला शब्द कौन-सा?", ["घर", "मटर", "अमन", "सड़क"], "घर"),
            ("SHB", "तीन अक्षर वाला शब्द कौन-सा?", ["मटर", "नल", "जल", "फल"], "मटर"),
            ("SHB", "फल का नाम चुनें:", ["सेब", "कलम", "कुर्सी", "मेज़"], "सेब"),
            ("SHB", "रंग का नाम चुनें:", ["लाल", "गाय", "आम", "पेड़"], "लाल"),
            ("SHB", "पानी पीने की चीज़?", ["गिलास", "किताब", "जूता", "छाता"], "गिलास"),
            ("SHB", "तुक मिलाओ: नल — ?", ["फल", "आम", "रोटी", "सेब"], "फल"),
            ("SHB", "तुक मिलाओ: घर — ?", ["डर", "फूल", "गाय", "चाँद"], "डर"),
            ("SHB", "तुक मिलाओ: मन — ?", ["वन", "दिन", "मोर", "आम"], "वन"),
            ("GIN", "5 को हिंदी में क्या लिखते हैं?", ["पाँच", "सात", "तीन", "दस"], "पाँच"),
            ("GIN", "3 को हिंदी में क्या कहते हैं?", ["तीन", "दो", "चार", "एक"], "तीन"),
            ("GIN", "8 को हिंदी में क्या कहते हैं?", ["आठ", "छह", "नौ", "सात"], "आठ"),
            ("GIN", "10 को हिंदी में क्या कहते हैं?", ["दस", "पाँच", "बीस", "नौ"], "दस"),
            ("GIN", "क्रम पूरा करो: एक, दो, तीन, ?", ["चार", "छह", "आठ", "नौ"], "चार"),
            ("VAR", "अलग चुनें (स्वर नहीं):", ["अ", "इ", "उ", "क"], "क"),
            ("SHB", "अलग चुनें (फल नहीं):", ["आम", "केला", "सेब", "किताब"], "किताब"),
            ("MTR", "सही जोड़: म + ो + र = ?", ["मोर", "मर", "मार", "मीरा"], "मोर"),
            ("GIN", "7 के बाद कौन-सी गिनती?", ["आठ", "छह", "पाँच", "चार"], "आठ"),
            ("VAR", "'स' से शुरू होने वाला शब्द?", ["सूरज", "चंदा", "तारा", "रात"], "सूरज"),
        ],
        2: [
            ("VAR", "'च' वर्ग का तीसरा वर्ण?", ["ज", "छ", "झ", "क"], "ज"),
            ("VAR", "संयुक्त अक्षर वाला शब्द?", ["कक्षा", "कमल", "नदी", "फल"], "कक्षा"),
            ("VAR", "चन्द्रबिंदु (ँ) वाला शब्द?", ["चाँद", "कमल", "घर", "पवन"], "चाँद"),
            ("MTR", "'ऐ' (ै) की मात्रा वाला शब्द?", ["पैसा", "सेब", "मोर", "नल"], "पैसा"),
            ("MTR", "'औ' (ौ) की मात्रा वाला शब्द?", ["पौधा", "कमल", "पानी", "दिन"], "पौधा"),
            ("MTR", "'अं' (ं) की मात्रा वाला शब्द?", ["पतंग", "घर", "सेब", "मोर"], "पतंग"),
            ("MTR", "सही वर्तनी चुनें (पुस्तक):", ["किताब", "कीताब", "कताब", "कतब"], "किताब"),
            ("MTR", "सही वर्तनी चुनें (सूर्य):", ["सूरज", "सुरज", "सरज", "सारज"], "सूरज"),
            ("MTR", "सही वर्तनी चुनें (उपवन):", ["बगीचा", "बगचा", "बगीच", "बागचा"], "बगीचा"),
            ("SHB", "अनेक का एक रूप चुनें: तारे →", ["तारा", "तारों", "तारी", "तार"], "तारा"),
            ("SHB", "एक का अनेक: किताब →", ["किताबें", "किताबा", "किताबी", "किताबो"], "किताबें"),
            ("SHB", "एक का अनेक: केला →", ["केले", "केली", "केलों", "केला"], "केले"),
            ("SHB", "तुक मिलाओ: रात — ?", ["बात", "दिन", "मोर", "सेब"], "बात"),
            ("SHB", "तुक मिलाओ: नाच — ?", ["काँच", "फूल", "गाय", "जल"], "काँच"),
            ("SHB", "तुक मिलाओ: खेल — ?", ["मेल", "वन", "घर", "नल"], "मेल"),
            ("GIN", "12 को हिंदी में क्या कहते हैं?", ["बारह", "दस", "ग्यारह", "चौदह"], "बारह"),
            ("GIN", "15 को हिंदी में क्या कहते हैं?", ["पंद्रह", "सोलह", "तेरह", "बीस"], "पंद्रह"),
            ("GIN", "18 को हिंदी में क्या कहते हैं?", ["अठारह", "सत्रह", "उन्नीस", "बारह"], "अठारह"),
            ("GIN", "20 को हिंदी में क्या कहते हैं?", ["बीस", "तीस", "दस", "पंद्रह"], "बीस"),
            ("GIN", "25 को हिंदी में क्या कहते हैं?", ["पच्चीस", "तीस", "बीस", "छब्बीस"], "पच्चीस"),
            ("GIN", "दो, चार, छह, ?", ["आठ", "सात", "नौ", "दस"], "आठ"),
            ("SHB", "सप्ताह में कितने दिन?", ["सात", "पाँच", "छह", "आठ"], "सात"),
            ("SHB", "सोमवार के बाद क्या आता है?", ["मंगलवार", "बुधवार", "शुक्रवार", "रविवार"], "मंगलवार"),
            ("SHB", "शुक्रवार के बाद क्या आता है?", ["शनिवार", "रविवार", "मंगलवार", "सोमवार"], "शनिवार"),
            ("SHB", "अलग चुनें (दिन नहीं):", ["सोमवार", "मंगलवार", "रविवार", "दीवाली"], "दीवाली"),
            ("MTR", "अलग चुनें ('आ' मात्रा नहीं):", ["आम", "कान", "नाम", "कमल"], "कमल"),
            ("SHB", "विलोम: दिन × ?", ["रात", "सुबह", "धूप", "चाँद"], "रात"),
            ("SHB", "विलोम: बड़ा × ?", ["छोटा", "लंबा", "मोटा", "ऊँचा"], "छोटा"),
            ("SHB", "विलोम: ऊपर × ?", ["नीचे", "बाएँ", "दाएँ", "पीछे"], "नीचे"),
            ("GIN", "साल में कितने महीने?", ["बारह", "दस", "आठ", "सात"], "बारह"),
            ("SHB", "अक्षर जोड़ो: क + म + ल = ?", ["कमल", "कलम", "मलक", "लमक"], "कमल"),
            ("SHB", "विलोम: गर्म × ?", ["ठंडा", "तेज़", "साफ़", "मीठा"], "ठंडा"),
        ],
        3: [
            ("VIL", "'अच्छा' का विलोम शब्द?", ["बुरा", "सुंदर", "नया", "मीठा"], "बुरा"),
            ("VIL", "'सत्य' का विलोम शब्द?", ["असत्य", "साफ़", "सच", "ठीक"], "असत्य"),
            ("VIL", "'सुख' का विलोम शब्द?", ["दुःख", "हँसी", "शांति", "नींद"], "दुःख"),
            ("VIL", "'आसान' का विलोम शब्द?", ["कठिन", "सरल", "सीधा", "छोटा"], "कठिन"),
            ("VIL", "'मित्र' का विलोम शब्द?", ["शत्रु", "दोस्त", "साथी", "भाई"], "शत्रु"),
            ("VIL", "'साफ़' का विलोम शब्द?", ["गंदा", "चमकदार", "उजला", "सूखा"], "गंदा"),
            ("VIL", "'ऊँचा' का विलोम शब्द?", ["नीचा", "लंबा", "चौड़ा", "सीधा"], "नीचा"),
            ("VIL", "'हँसना' का विलोम शब्द?", ["रोना", "गाना", "खेलना", "बोलना"], "रोना"),
            ("VIL", "'सुबह' का विलोम शब्द?", ["शाम", "दिन", "दोपहर", "धूप"], "शाम"),
            ("VIL", "'नया' का विलोम शब्द?", ["पुराना", "सुंदर", "छोटा", "ताज़ा"], "पुराना"),
            ("SAN", "व्यक्ति का नाम कौन-सी संज्ञा?", ["कबीर", "दौड़ना", "लाल", "तेज़"], "कबीर"),
            ("SAN", "शहर का नाम चुनें (संज्ञा):", ["दिल्ली", "पढ़ना", "हरा", "धीरे"], "दिल्ली"),
            ("SAN", "इनमें संज्ञा शब्द चुनें:", ["किताब", "खाना", "नीला", "अच्छा"], "किताब"),
            ("SAN", "'मेरा कुत्ता प्यारा है' में संज्ञा?", ["कुत्ता", "मेरा", "प्यारा", "है"], "कुत्ता"),
            ("SAN", "'फूल सुंदर है' में संज्ञा शब्द?", ["फूल", "सुंदर", "है", "कुछ नहीं"], "फूल"),
            ("SAN", "फल की संज्ञा चुनें:", ["पपीता", "चलना", "छोटा", "मीठा"], "पपीता"),
            ("SAN", "नदी की संज्ञा चुनें:", ["गंगा", "बहना", "साफ़", "तेज़"], "गंगा"),
            ("SAN", "अलग चुनें (संज्ञा नहीं):", ["मेज़", "कुर्सी", "स्कूल", "दौड़ना"], "दौड़ना"),
            ("VAK", "सही वाक्य चुनें:", ["बच्चे खेल रहे हैं।", "खेल बच्चे हैं रहे।", "रहे हैं खेल बच्चे।", "हैं बच्चे खेल रहे।"], "बच्चे खेल रहे हैं।"),
            ("VAK", "वाक्य के अंत में क्या लगाते हैं?", ["पूर्ण विराम (।)", "अंक", "अक्षर", "तारा"], "पूर्ण विराम (।)"),
            ("VAK", "प्रश्न वाक्य के अंत में क्या?", ["प्रश्न चिह्न (?)", "बिंदु", "डैश", "कुछ नहीं"], "प्रश्न चिह्न (?)"),
            ("VAK", "रिक्त स्थान: मैं रोज़ स्कूल __ हूँ।", ["जाता", "गए", "जाएंगे", "जाकर"], "जाता"),
            ("VAK", "रिक्त स्थान: चिड़िया आकाश में __ है।", ["उड़ती", "तैरती", "सोती", "पढ़ती"], "उड़ती"),
            ("VAK", "रिक्त स्थान: गाय हमें __ देती है।", ["दूध", "पानी", "पत्थर", "तेल"], "दूध"),
            ("VAK", "क्रम: है / सुंदर / बगीचा", ["बगीचा सुंदर है।", "सुंदर है बगीचा।", "है बगीचा सुंदर।", "बगीचा है सुंदर।"], "बगीचा सुंदर है।"),
            ("VAK", "सही क्रिया: अमन गीत __ है।", ["गाता", "पीता", "खेलता", "सोता"], "गाता"),
            ("VIL", "अलग चुनें (विलोम नहीं):", ["दिन-रात", "ऊँचा-नीचा", "सुख-दुःख", "खुश-प्रसन्न"], "खुश-प्रसन्न"),
            ("SAN", "पशु का नाम चुनें:", ["हिरण", "मीठा", "गाना", "ऊपर"], "हिरण"),
            ("VIL", "'तेज़' का विलोम?", ["धीमा", "जल्दी", "बड़ा", "लंबा"], "धीमा"),
            ("VAK", "सही बहुवचन: लड़का पढ़ता है →", ["लड़के पढ़ते हैं।", "लड़का पढ़ते है।", "लड़के पढ़ता है।", "लड़की पढ़ता है।"], "लड़के पढ़ते हैं।"),
            ("SAN", "वस्तु की संज्ञा चुनें:", ["कलम", "हँसना", "अच्छा", "जल्दी"], "कलम"),
            ("VIL", "'अंदर' का विलोम?", ["बाहर", "ऊपर", "आगे", "पास"], "बाहर"),
        ],
        4: [
            ("VYA", "'लड़का' का स्त्रीलिंग क्या होगा?", ["लड़की", "लड़के", "लड़कपन", "बालक"], "लड़की"),
            ("VYA", "'शेर' का स्त्रीलिंग?", ["शेरनी", "शेरों", "शेरिया", "शावक"], "शेरनी"),
            ("VYA", "'मोर' का स्त्रीलिंग?", ["मोरनी", "मोरिया", "मोरों", "कोयल"], "मोरनी"),
            ("VYA", "'अध्यापक' का स्त्रीलिंग?", ["अध्यापिका", "अध्यापकें", "शिक्षक", "छात्रा"], "अध्यापिका"),
            ("VYA", "'गाय' का पुल्लिंग?", ["बैल", "घोड़ा", "ऊँट", "हाथी"], "बैल"),
            ("VYA", "'बच्चा' का बहुवचन?", ["बच्चे", "बच्ची", "बचपन", "बच्चा"], "बच्चे"),
            ("VYA", "'पत्ता' का बहुवचन?", ["पत्ते", "पत्ती", "पत्तों", "पेड़"], "पत्ते"),
            ("VYA", "'आँख' का बहुवचन?", ["आँखें", "आँख", "आँखों", "आँखिया"], "आँखें"),
            ("VYA", "'नदी' का बहुवचन?", ["नदियाँ", "नदी", "नदियों", "नाला"], "नदियाँ"),
            ("VYA", "'माला' का बहुवचन?", ["मालाएँ", "मालें", "माली", "माला"], "मालाएँ"),
            ("PAR", "'सूर्य' का पर्यायवाची?", ["रवि", "शशि", "नीर", "पवन"], "रवि"),
            ("PAR", "'पानी' का पर्यायवाची?", ["जल", "अग्नि", "वायु", "गगन"], "जल"),
            ("PAR", "'फूल' का पर्यायवाची?", ["पुष्प", "वृक्ष", "फल", "पत्ती"], "पुष्प"),
            ("PAR", "'आकाश' का पर्यायवाची?", ["गगन", "धरती", "सागर", "पर्वत"], "गगन"),
            ("PAR", "'पृथ्वी' का पर्यायवाची?", ["धरा", "अंबर", "रवि", "समीर"], "धरा"),
            ("PAR", "'हवा' का पर्यायवाची?", ["पवन", "नीर", "अनल", "नभ"], "पवन"),
            ("PAR", "'पेड़' का पर्यायवाची?", ["वृक्ष", "पुष्प", "पत्थर", "जंगल"], "वृक्ष"),
            ("PAR", "'चाँद' का पर्यायवाची?", ["शशि", "दिनकर", "वारि", "वायु"], "शशि"),
            ("PAR", "'घर' का पर्यायवाची?", ["गृह", "मार्ग", "वन", "खेत"], "गृह"),
            ("PAR", "'मित्र' का पर्यायवाची?", ["सखा", "शत्रु", "राजा", "पड़ोसी"], "सखा"),
            ("CMP", "दीया रोज़ पौधों में पानी देती है। वह है:", ["जिम्मेदार", "आलसी", "गुस्सैल", "भुलक्कड़"], "जिम्मेदार"),
            ("CMP", "काले बादल घिरे और बिजली चमकी। आगे क्या?", ["बारिश हुई", "धूप बढ़ी", "बर्फ़ गिरी", "सूखा पड़ा"], "बारिश हुई"),
            ("CMP", "कबीर ने अपने खिलौने दोस्त संग बाँटे। वह:", ["दयालु है", "स्वार्थी है", "नाराज़ है", "डरपोक है"], "दयालु है"),
            ("CMP", "'एकता में बल' का अर्थ क्या?", ["मिलकर ताकत", "अकेले भागो", "लड़ाई करो", "चुप रहो"], "मिलकर ताकत"),
            ("CMP", "सवेरे सैर करने से क्या लाभ?", ["सेहत अच्छी", "थकान", "आलस", "नींद आना"], "सेहत अच्छी"),
            ("VYA", "अलग चुनें (स्त्रीलिंग नहीं):", ["नदी", "हवा", "पुस्तक", "पहाड़"], "पहाड़"),
            ("PAR", "अलग चुनें (पानी का नहीं):", ["जल", "नीर", "वारि", "अनल"], "अनल"),
            ("VYA", "सही वचन: 'तीन __ उड़ रही हैं।'", ["चिड़ियाँ", "चिड़िया", "चिड़ी", "चिड़ियों"], "चिड़ियाँ"),
            ("PAR", "'कमल' का पर्यायवाची?", ["पंकज", "पवन", "अंबर", "रवि"], "पंकज"),
            ("VYA", "'बहन' का पुल्लिंग?", ["भाई", "माता", "चाची", "दादी"], "भाई"),
            ("PAR", "'आँख' का पर्यायवाची?", ["नेत्र", "कान", "हाथ", "पग"], "नेत्र"),
            ("VYA", "'घोड़ा' का बहुवचन?", ["घोड़े", "घोड़ी", "घोड़ों", "घोड़ा"], "घोड़े"),
        ],
        5: [
            ("VYA", "'लेखक' का स्त्रीलिंग रूप?", ["लेखिका", "लेखनी", "लिखना", "पाठक"], "लेखिका"),
            ("VYA", "'कवि' का स्त्रीलिंग रूप?", ["कवयित्री", "कविता", "कविनी", "गायिका"], "कवयित्री"),
            ("VYA", "'हाथी' का स्त्रीलिंग रूप?", ["हथिनी", "हाथिया", "हाथिन", "गाय"], "हथिनी"),
            ("VYA", "'राजा' का स्त्रीलिंग रूप?", ["रानी", "राजकुमारी", "मंत्री", "सैनिक"], "रानी"),
            ("VYA", "'साधु' का स्त्रीलिंग रूप?", ["साध्वी", "साधुनी", "देवी", "माता"], "साध्वी"),
            ("VYA", "'छात्र' का बहुवचन (संबोधन नहीं)?", ["छात्रगण", "छात्रा", "स्कूल", "पुस्तक"], "छात्रगण"),
            ("VYA", "'तितली' का बहुवचन?", ["तितलियाँ", "तितली", "तितलें", "तितलियों"], "तितलियाँ"),
            ("VYA", "'सड़क' का बहुवचन?", ["सड़कें", "सड़कों", "सड़का", "सड़क"], "सड़कें"),
            ("VYA", "'कहानी' का बहुवचन?", ["कहानियाँ", "कहानी", "कहानें", "कथा"], "कहानियाँ"),
            ("VYA", "'गौ' का बहुवचन?", ["गाएँ", "गाय", "गौव", "बैल"], "गाएँ"),
            ("PAR", "'अग्नि' का पर्यायवाची?", ["अनल", "नीर", "गगन", "शशि"], "अनल"),
            ("PAR", "'समुद्र' का पर्यायवाची?", ["सागर", "नभ", "पर्वत", "वन"], "सागर"),
            ("PAR", "'पर्वत' का पर्यायवाची?", ["गिरि", "समीर", "वारि", "अंबर"], "गिरि"),
            ("PAR", "'जंगल' का पर्यायवाची?", ["वन", "उपवन", "सागर", "नदी"], "वन"),
            ("PAR", "'नदी' का पर्यायवाची?", ["सरिता", "धरा", "अनल", "रवि"], "सरिता"),
            ("PAR", "'बादल' का पर्यायवाची?", ["मेघ", "कमल", "तारा", "सूर्य"], "मेघ"),
            ("PAR", "'रात्रि' का पर्यायवाची?", ["निशा", "प्रभात", "दिन", "धूप"], "निशा"),
            ("PAR", "'प्रकाश' का पर्यायवाची?", ["उजाला", "अँधेरा", "धुआँ", "छाया"], "उजाला"),
            ("PAR", "'संदेश' का पर्यायवाची?", ["समाचार", "किताब", "पेड़", "हवा"], "समाचार"),
            ("PAR", "'पुस्तक' का पर्यायवाची?", ["ग्रंथ", "कलम", "बस्ता", "कागज़"], "ग्रंथ"),
            ("CMP", "'समय अमूल्य है' का भावार्थ?", ["समय की कद्र करो", "देर से सोओ", "घड़ी मत देखो", "जल्दी भागो"], "समय की कद्र करो"),
            ("CMP", "पेड़ धूल रोकते व ऑक्सीजन देते हैं। अतः:", ["पेड़ लगाएँ", "पेड़ काटें", "कचरा जलाएँ", "धुआँ बढ़ाएँ"], "पेड़ लगाएँ"),
            ("CMP", "अभ्यास से ही बच्चे निपुण बनते हैं। सीख:", ["रोज़ अभ्यास करें", "काम टालें", "हार मानें", "खेलें नहीं"], "रोज़ अभ्यास करें"),
            ("CMP", "प्लास्टिक कम करने से क्या होगा?", ["धरती स्वच्छ रहेगी", "बाढ़ आएगी", "गर्मी बढ़ेगी", "पेड़ सूखेंगे"], "धरती स्वच्छ रहेगी"),
            ("CMP", "बुज़ुर्गों की सेवा करने से क्या मिलता है?", ["आशीर्वाद व सीख", "क्रोध", "दुःख", "आलस"], "आशीर्वाद व सीख"),
            ("VYA", "अलग चुनें (पुल्लिंग नहीं):", ["पहाड़", "सागर", "सूर्य", "नदी"], "नदी"),
            ("PAR", "अलग चुनें (आकाश का नहीं):", ["नभ", "गगन", "अंबर", "धरा"], "धरा"),
            ("VYA", "सही क्रिया: बच्चे पुस्तकालय में __ हैं।", ["पढ़ते", "पढ़ता", "पढ़ती", "पढ़ना"], "पढ़ते"),
            ("PAR", "'धन' का पर्यायवाची?", ["संपत्ति", "दुःख", "क्रोध", "शोर"], "संपत्ति"),
            ("VYA", "'विद्वान' का स्त्रीलिंग?", ["विदुषी", "विद्वानी", "पंडिता", "गुरु"], "विदुषी"),
            ("PAR", "'माता' का पर्यायवाची?", ["जननी", "भगिनी", "सखी", "पुत्री"], "जननी"),
            ("VYA", "'नौका' का बहुवचन?", ["नौकाएँ", "नौकों", "नौके", "नाव"], "नौकाएँ"),
        ]
    }
    for cls in range(1, 6):
        for i, (t, p, opts, ans) in enumerate(hi_data[cls]):
            o = list(opts); rng.shuffle(o)
            kind = "PUZZLE" if "अलग चुनें" in p or "क्रम" in p else "QUIZ"
            fmt = "ODD_ONE_OUT" if "अलग चुनें" in p else ("SEQUENCE" if "क्रम" in p else "MCQ")
            add_item(kind, fmt, "HINDI", cls, "hi", t, (i % 5) + 1, p, p, o, ans, "शब्द ध्यान से पढ़ो।", f"सही उत्तर: {ans}")

def generate_read_aloud():
    # Word count limits: C1: 2-5, C2: 3-8, C3: 6-15, C4-5: 10-25
    en_ra = {
        1: [
            "The sun is bright.", "A red ball rolls.", "My cat naps now.", "Birds sing sweet songs.", "Rain falls on leaves.",
            "Dogs run very fast.", "I love fresh mangoes.", "Stars shine at night.", "Drink clean water daily.", "Books are good friends.",
            "Cows give us milk.", "Trees give cool shade.", "Fish swim in ponds.", "Frogs jump high up.", "We share our toys.",
            "Flowers smell so nice.", "Look at the moon.", "Smile every single day.", "Wash your hands well.", "Brush your teeth twice.",
            "Bees make sweet honey.", "Ants walk in lines."
        ],
        2: [
            "Meera walks to school every morning.", "The yellow sunflower faces the morning sun.", "Rohan helps his grandmother water the plants.",
            "Little sparrows build nests on mango trees.", "We keep our classroom neat and tidy.", "Fresh green vegetables make our bodies strong.",
            "Dark clouds bring cool rain in July.", "Kabir reads a bedtime story every night.", "A bright butterfly sat on a lotus.",
            "Always look both ways before crossing roads.", "My family eats dinner together at eight.", "Balloons float gently up into the sky.",
            "The brown puppy wagged its fluffy tail.", "Drinking enough water keeps us feeling fresh.", "Priya packed her favourite storybook inside her bag.",
            "Autumn winds blow dry leaves across paths.", "We say thank you when friends help.", "Frogs croak loudly near the village pond.",
            "Dev draws colourful kites on white paper.", "Turn off lights when leaving the room.", "Grandfather tells funny stories under neem trees.",
            "Early morning air feels cool and clean."
        ],
        3: [
            "Every morning Ananya wakes up early and waters the tiny tulsi plant.",
            "Saving even a small bucket of water each day helps our whole neighbourhood.",
            "Trains move smoothly along steel tracks and carry families across many Indian cities.",
            "During the monsoon season green fields look fresh and frogs sing near ponds.",
            "Vikram always wears his helmet while riding his bicycle in the evening park.",
            "Honeybees travel from flower to flower collecting sweet nectar for their busy hive.",
            "When we turn off the tap while brushing we save litres of water.",
            "Sharing storybooks with classmates makes reading twice as joyful for everyone at school.",
            "Sana planted a small neem sapling near the playground and watched it grow.",
            "Traffic lights keep roads safe when drivers stop carefully at the red signal.",
            "Grandmother taught us how to fold colourful paper boats during rainy afternoons.",
            "A balanced lunch with dal, rice, vegetables and fruit gives steady energy.",
            "Clean hands keep germs away so we stay healthy for games and study.",
            "Rohan keeps his school bag ready at night so mornings feel calm.",
            "Peacocks open their shimmering feathers and dance happily when dark rain clouds arrive.",
            "Libraries hold wonderful worlds inside books waiting patiently for curious young readers.",
            "Kind words can brighten someone else's day faster than a shiny golden coin.",
            "We sort dry paper and wet peels into separate bins at our home.",
            "A compass needle always points north to guide travellers on long journeys.",
            "Riding a bicycle keeps muscles strong and does not release smoke into air.",
            "Always greet elders warmly and listen carefully when someone is speaking to you.",
            "Every seed holds a tiny sleeping plant waiting for water and warm sunlight."
        ],
        4: [
            "Deep in the northern Himalayas, tall snowy peaks feed mighty rivers that carry fresh water down to farms across the plains.",
            "Green trees quietly absorb carbon dioxide from the air during daytime and release the clean oxygen that every living creature breathes.",
            "When Aarav discovered an old tin box in the attic, he turned it into a cheerful pencil holder instead of throwing it away.",
            "Solar panels on rooftops capture bright golden sunlight and turn it into clean electricity without filling our neighbourhood skies with dark smoke.",
            "India celebrates many colourful harvest festivals like Baisakhi, Pongal, Onam and Bihu to thank farmers and nature for bringing food to every plate.",
            "Washing fresh fruits thoroughly before eating removes hidden dust and helps keep our stomachs happy, comfortable and ready for active outdoor play.",
            "In a bustling morning market, vendors arrange bright orange marigolds, crunchy carrots and juicy mangoes while families carry sturdy cloth bags.",
            "Reading aloud for just ten minutes every evening helps young learners speak more clearly, learn new words and enjoy wonderful adventures.",
            "Compost made from kitchen vegetable peels turns everyday waste into rich dark soil that helps balcony flowers and garden herbs grow tall.",
            "If we ever spot a dripping tap at school or at home, closing it tightly protects a precious drop of drinking water.",
            "Across the golden sands of the Thar desert, sturdy camels carry supplies steadily while villagers save every precious shower inside underground tanks.",
            "Kindness is like a small lamp that lights another lamp without ever losing any of its own gentle warmth or bright glow.",
            "Diya and her brother made a neat chart of planets and hung it beside their study table to revise before science class.",
            "Playing outdoor games like kho-kho, kabaddi or football builds teamwork, keeps our hearts healthy and helps us sleep peacefully after dinner.",
            "Migratory birds travel thousands of kilometres across mountains and seas each winter to rest warmly near India's peaceful lakes and wetlands.",
            "First aid kits keep clean bandages, cotton and antiseptic ready so small scrapes from playground tumbles can be cared for safely.",
            "Paper made from recycled notebooks saves countless forest trees and teaches students how small thoughtful habits protect our shared planet.",
            "Every city and village in India speaks with its own musical rhythm, woven together by respect, hospitality and shared curiosity.",
            "When we plan one phone-free hour each evening, families laugh together, share stories and discover how quickly time flies offline.",
            "Gentle habits practiced patiently every single day gradually build strong confidence, sharper thinking and lasting happiness throughout school years.",
            "The Yamuna river winds past historic monuments in Delhi, reminding everyone why keeping our rivers clean matters for future generations.",
            "Watching a tiny butterfly emerge from its quiet cocoon teaches us that patience and steady growth create something truly remarkable."
        ],
        5: [
            "Every living ecosystem depends on balance, beginning with green plants that capture sunlight to make food through the remarkable process of photosynthesis.",
            "Long before modern satellites floated above Earth, clever sailors watched stars, wind patterns and compass needles carefully to navigate wide oceans safely.",
            "When our school science club measured daily electricity use, turning off empty classroom fans saved enough energy to light the library for a week.",
            "Earth spins steadily on its tilted axis once every twenty-four hours, giving us bright mornings for learning and calm nights for restful sleep.",
            "Healthy topsoil is filled with tiny helpful organisms that break down fallen leaves into rich nutrients for sturdy crops and blooming gardens.",
            "Dr. B.R. Ambedkar worked tirelessly with the drafting committee to write a Constitution promising equality, dignity and justice to every citizen of India.",
            "Switching from single-use plastic bags to reusable cotton totes dramatically cuts litter clogging city drains during heavy monsoon downpours.",
            "When clouds rise into cooler layers of the sky, invisible water vapour condenses into tiny shimmering droplets that fall gently as refreshing rain.",
            "Keeping a simple daily reading journal lets students note new words, favourite sentences and thoughtful questions sparked by every chapter they explore.",
            "During an earthquake drill, teachers remind students to stay calm, drop under sturdy desks, hold tightly and move outdoors safely afterwards.",
            "Renewable sources such as wind turbines and rooftop solar arrays replenish themselves naturally, helping reduce smoke and protect delicate mountain climates.",
            "Across the backwaters of Kerala, palm-lined canals carry wooden boats quietly past lush rice fields where farmers work in harmony with tides.",
            "When you solve a tricky maths puzzle patiently without rushing, your brain builds stronger pathways that make tomorrow's challenges feel much simpler.",
            "Community libraries welcome every curious child equally, offering quiet corners where imagination can travel from ancient forts to distant sparkling galaxies.",
            "Drinking homemade oral rehydration solution mixed cleanly with safe water, sugar and salt helps restore energy quickly on scorching summer afternoons.",
            "A well-written story paints vivid pictures using just chosen words, inviting readers to hear gentle rain, smell wet earth and feel brave.",
            "True teamwork means listening respectfully to quiet voices, dividing work fairly and celebrating every teammate's honest effort rather than only final scores.",
            "By walking short distances or cycling safely instead of asking for car rides, families breathe cleaner air and keep their bodies energetic.",
            "Every morning newspaper connects towns across India, sharing discoveries in space research, local sports victories and inspiring stories of helpful neighbours.",
            "Learning to speak clearly in both Hindi and English opens welcoming doors to wider friendships, richer books and creative ideas everywhere.",
            "Wetlands act like giant natural sponges that absorb heavy floodwaters safely while sheltering colourful herons, ducks and rare winter cranes.",
            "Curiosity is the brightest spark a student can carry, turning ordinary questions about clouds, bridges or cooking into lifelong joyful learning."
        ]
    }

    hi_ra = {
        1: [
            "सूरज चमक रहा है।", "मेरा घर सुंदर है।", "बच्चा हँस रहा है।", "पानी साफ़ पीना चाहिए।", "मोर नाच रहा है।",
            "चिड़िया गाना गाती है।", "आम बहुत मीठा है।", "फूल खिल गए हैं।", "किताब रोज़ पढ़ा करो।", "गाय दूध देती है।",
            "पेड़ छाया देते हैं।", "रात को तारे चमके।", "मीरा स्कूल जाती है।", "रोहन गेंद खेलता है।", "हाथ साबुन से धो।",
            "बिल्ली सो रही है।", "मछली तैर रही है।", "दाँत रोज़ साफ़ करो।", "पतंग ऊपर उड़ती है।", "बारिश बरस रही है।",
            "कमल तालाब में खिला।", "हम सब दोस्त हैं।"
        ],
        2: [
            "आसमान में काले बादल छाए हैं।", "मीरा रोज़ सुबह समय पर उठती है।", "बगीचे में सुंदर पीले फूल खिले हैं।",
            "रोहन ने दादाजी को पानी का गिलास दिया।", "पेड़ हमें ठंडी छाया और फल देते हैं।", "हमें रोज़ हरी सब्ज़ियाँ खानी चाहिए।",
            "नीली चिड़िया नीम की डाल पर बैठी है।", "किताबें हमारी सबसे अच्छी और सच्ची दोस्त हैं।", "तालाब के पास मेंढक टर्र-टर्र बोल रहे हैं।",
            "कबीर हर रात एक मज़ेदार कहानी पढ़ता है।", "हमें अपना कमरा हमेशा साफ़ रखना चाहिए।", "छोटे खरगोश ने खेत से गाजर खाई।",
            "सुबह की हवा मन खुश करती है।", "घंटी बजी और बच्चे कतार में चले।", "बिजली और पानी को बेकार न बहाएँ।",
            "सड़क पार करते समय दोनों तरफ़ देखो।", "प्रिया ने रंगीन पेंसिल से सुंदर चित्र बनाया।", "मधुमक्खियाँ फूलों से मीठा रस लाती हैं।",
            "शाम को पार्क में बच्चे फुटबॉल खेलते हैं।", "तितली रंग-बिरंगे पंखों से उड़ रही थी।", "दादीजी ने हमें एक प्यारी कविता सुनाई।",
            "मेहनत करने वाले बच्चे हमेशा आगे बढ़ते हैं।"
        ],
        3: [
            "हर सुबह अनन्या जल्दी उठकर तुलसी के छोटे पौधे में पानी देती है।",
            "ब्रश करते समय नल बंद रखने से हर दिन बहुत साफ़ पानी बचता है।",
            "रेलगाड़ी पटरियों पर चलकर लोगों को एक शहर से दूसरे शहर ले जाती है।",
            "मानसून के मौसम में चारों ओर हरियाली छा जाती है और हवा ठंडी लगती है।",
            "विक्रम हमेशा पार्क में साइकिल चलाते समय ध्यान से सड़क के किनारे चलता है।",
            "कक्षा में दोस्तों के साथ किताबें बाँटकर पढ़ने से सीखना और भी मज़ेदार होता है।",
            "साना ने आँगन में एक छोटा नीम का पौधा लगाया और रोज़ उसकी देखभाल की।",
            "ट्रैफ़िक सिग्नल पर लाल बत्ती होने पर हर वाहन को सुरक्षा के लिए रुकना चाहिए।",
            "बारिश के दिनों में दादाजी ने हमें रंगीन कागज़ की सुंदर नावें बनाना सिखाया।",
            "दाल, रोटी, सब्ज़ी और ताज़े फल खाने से शरीर में ताकत और ऊर्जा आती है।",
            "खाना खाने से पहले हाथ धोने से कीटाणु दूर रहते हैं और सेहत बनती है।",
            "रात को बस्ता तैयार रखने से सुबह स्कूल जाना बहुत आसान हो जाता है।",
            "काले बादलों को देखकर मोर अपने सुंदर पंख फैलाकर खुशी से नाचने लगते हैं।",
            "पुस्तकालय में तरह-तरह की कहानियाँ और ज्ञान की रोचक किताबें बच्चों की प्रतीक्षा करती हैं।",
            "मीठी और विनम्र बातें बोलने से हर चेहरे पर प्यारी मुस्कान आ जाती है।",
            "हम घर में गीला और सूखा कचरा अलग-अलग डिब्बों में डालकर सफाई रखते हैं।",
            "साइकिल चलाने से शरीर मज़बूत रहता है और हवा में ज़हरीला धुआँ नहीं फैलता।",
            "हमें अपने बड़ों का आदर करना चाहिए और उनकी बातें ध्यान से सुननी चाहिए।",
            "हर छोटे बीज के भीतर एक पौधा छिपा होता है जो धूप से बढ़ता है।",
            "रात को समय पर सोने से सुबह दिमाग़ ताज़ा रहता है और मन लगता है।",
            "खेलते समय दूसरों की मदद करना और नियम मानना सच्ची दोस्ती की पहचान है।",
            "पानी की हर बूँद अनमोल है इसलिए उसे सोच-समझकर और प्यार से खर्च करो।"
        ],
        4: [
            "भारत के उत्तर में ऊँचे हिमालय पर्वत से निकलने वाली नदियाँ मैदानों के खेतों और गाँवों तक मीठा साफ़ पानी पहुँचाती हैं।",
            "हरे पेड़ दिन के समय हवा से कार्बन डाइऑक्साइड लेकर हमारे साँस लेने के लिए शुद्ध ऑक्सीजन छोड़ते रहते हैं।",
            "आरव ने पुराने खाली डिब्बे को फेंकने के बजाय रंगीन कागज़ लपेटकर अपनी मेज़ के लिए सुंदर कलमदान बना दिया।",
            "छतों पर लगे सौर पैनल सूरज की चमकदार धूप से बिना धुएँ के साफ़ बिजली तैयार करके पर्यावरण की रक्षा करते हैं।",
            "हमारे देश में बैसाखी, पोंगल, ओणम और बिहू जैसे त्योहार किसानों की मेहनत और नई फ़सल का खुशी से स्वागत करते हैं।",
            "फलों और सब्ज़ियों को खाने से पहले साफ़ पानी से अच्छी तरह धोने से धूल और कीटाणु आसानी से हट जाते हैं।",
            "सुबह के बाज़ार में लोग कपड़े के मज़बूत थैले लेकर ताज़ी सब्ज़ियाँ, रसीले आम और गेंदे के फूल खरीद रहे थे।",
            "रोज़ शाम दस मिनट बोलकर पढ़ने से उच्चारण साफ़ होता है, नए शब्द याद होते हैं और आत्मविश्वास भी बढ़ता है।",
            "रसोई के सब्ज़ी छिलकों से बनी प्राकृतिक खाद गमलों और बगीचे के पौधों की मिट्टी को खूब उपजाऊ बना देती है।",
            "अगर घर या स्कूल में कोई नल टपकता हुआ दिखे तो उसे तुरंत बंद करके हम कीमती पानी बचा सकते हैं।",
            "थार मरुस्थल में लोग बारिश की एक-एक बूँद को संभालकर रखते हैं ताकि गर्मी में भी पीने का पानी कम न पड़े।",
            "दया और विनम्रता एक ऐसे दीपक की तरह हैं जो दूसरों का जीवन रोशन करते हुए खुद कभी मद्धिम नहीं होते।",
            "दीया और उसके भाई ने ग्रहों का सुंदर चार्ट बनाकर अपने कमरे में लगाया ताकि विज्ञान की तैयारी आसान हो।",
            "खो-खो, कबड्डी और फुटबॉल जैसे बाहरी खेल खेलने से शरीर तंदुरुस्त रहता है और टीम में काम करना आता है।",
            "सर्दी के मौसम में कई दूर देश के पक्षी हज़ारों किलोमीटर उड़कर भारत की शांत झीलों के पास आराम करने आते हैं।",
            "घर में प्राथमिक उपचार बॉक्स होने से खेलते समय लगी छोटी चोट की तुरंत साफ़ और सही देखभाल हो सकती है।",
            "पुरानी कॉपियों के कागज़ को रीसाइकिल करने से अनेक पेड़ कटने से बचते हैं और धरती हरी-भरी बनी रहती है।",
            "हर शाम परिवार के साथ एक घंटा बिना फ़ोन के बैठकर बातें करने से घर में खुशियाँ और अपनापन बढ़ता है।",
            "धैर्य के साथ रोज़ की गई छोटी अच्छी आदतें धीरे-धीरे बच्चों को समझदार, शांत और आत्मनिर्भर बनाती हैं।",
            "यमुना नदी के किनारे बसी दिल्ली हमें याद दिलाती है कि नदियों को स्वच्छ रखना आने वाली पीढ़ी की ज़िम्मेदारी है।",
            "तितली को शांत कोकून से बाहर आते देख हम सीखते हैं कि धैर्य से ही सबसे सुंदर बदलाव आते हैं।",
            "किताबें पढ़ना हमें बिना टिकट के दुनिया के अद्भुत पहाड़ों, सागरों और इतिहास की रोचक सैर करवाता है।"
        ],
        5: [
            "प्रकृति का संतुलन हरे पौधों से शुरू होता है जो सूरज की धूप और पानी की मदद से प्रकाश संश्लेषण द्वारा भोजन बनाते हैं।",
            "आधुनिक उपग्रहों के आने से बहुत पहले नाविक रात के तारों, हवा की दिशा और कंपास देखकर विशाल समुद्र पार करते थे।",
            "जब स्कूल के विज्ञान समूह ने बिजली की खपत मापी तो खाली कमरों के पंखे बंद करके हफ्ते भर की ऊर्जा बच गई।",
            "हमारी पृथ्वी चौबीस घंटे में अपनी धुरी पर एक बार घूमती है जिससे हमें पढ़ने के लिए दिन और आराम के लिए रात मिलती है।",
            "मिट्टी की ऊपरी उपजाऊ परत में मौजूद छोटे जीव गिरे पत्तों को खाद बनाकर खेतों और बगीचों को स्वस्थ बनाते रहते हैं।",
            "डॉक्टर भीमराव आंबेडकर ने प्रारूप समिति के साथ मिलकर हर नागरिक को समानता और न्याय दिलाने वाला संविधान तैयार किया।",
            "एक बार उपयोग होने वाली प्लास्टिक थैलियों की जगह कपड़े का थैला अपनाने से बारिश में नालियाँ बंद होने से बचती हैं।",
            "जब भाप ऊपर ठंडी हवा से मिलती है तो वह छोटी बूँदों में बदलकर बादल बनती है और फिर बारिश बनकर बरसती है।",
            "रोज़ की पढ़ाई के बाद एक छोटी डायरी में नए शब्द लिखने से भाषा की समझ और लिखने की कला मज़बूत होती है।",
            "भूकंप आने की स्थिति में हमें घबराए बिना किसी मज़बूत मेज़ के नीचे झुककर सिर बचाना चाहिए और फिर सुरक्षित बाहर आना चाहिए।",
            "पवन ऊर्जा और सौर ऊर्जा ऐसे नवीकरणीय साधन हैं जो कभी खत्म नहीं होते और वातावरण को धुएँ से बचाकर रखते हैं।",
            "केरल की शांत झीलों के किनारे नारियल के पेड़ और धान के खेत प्रकृति के साथ मनुष्य के सुंदर तालमेल को दिखाते हैं।",
            "जब हम किसी कठिन गणित पहेली को जल्दबाज़ी किए बिना हल करते हैं तो हमारा दिमाग़ और तेज़ व समझदार बनता है।",
            "सार्वजनिक पुस्तकालय हर जिज्ञासु बच्चे का स्वागत करते हैं जहाँ ज्ञान और कल्पना के अनगिनत दरवाज़े सबके लिए खुले हैं।",
            "गर्मी में साफ़ पानी, थोड़ी चीनी और चुटकी भर नमक का घोल शरीर में पानी की कमी को तुरंत पूरा करने में मदद करता है।",
            "सच्ची टीम भावना का अर्थ है सबकी राय शांति से सुनना, काम बराबर बाँटना और हर साथी की ईमानदार मेहनत की सराहना करना।",
            "छोटी दूरी के लिए पैदल चलने या साइकिल अपनाने से शहर की हवा साफ़ रहती है और हमारा शरीर भी ऊर्जावान रहता है।",
            "हिंदी और अंग्रेज़ी दोनों भाषाओं में स्पष्ट बोलना सीखने से ज्ञान, नई दोस्ती और रचनात्मक विचारों के कई रास्ते खुलते हैं।",
            "आर्द्रभूमि यानी झीलें और दलदल प्राकृतिक स्पंज की तरह बाढ़ का पानी सोखते हैं और अनोखे पक्षियों को आश्रय देते हैं।",
            "जिज्ञासा विद्यार्थी की सबसे बड़ी ताकत है जो बादलों, पुलों या रसोई से जुड़े साधारण सवालों को अद्भुत खोज बना देती है।",
            "बड़ों के अनुभवों को ध्यान से सुनकर हमें अपने फ़ैसलों में सही दिशा और कठिन समय में धैर्य रखने की सीख मिलती है।",
            "प्रकृति की रक्षा किसी एक व्यक्ति का काम नहीं बल्कि पूरे परिवार और समाज की साझा व सुंदर ज़िम्मेदारी है।"
        ]
    }
    for cls in range(1, 6):
        for i, line in enumerate(en_ra[cls]):
            add_item("READ_ALOUD", "READ_ALOUD", "ENGLISH", cls, "en", "RA", (i % 5) + 1, text=line)
        for i, line in enumerate(hi_ra[cls]):
            add_item("READ_ALOUD", "READ_ALOUD", "HINDI", cls, "hi", "RA", (i % 5) + 1, text=line)

def main():
    generate_maths()
    generate_evs()
    generate_english()
    generate_hindi()
    generate_read_aloud()
    root = Path(__file__).resolve().parents[2]
    out = root / "app/src/main/assets/content/pack.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"packVersion": 1, "items": items}, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Wrote {len(items)} items to {out}")

if __name__ == "__main__":
    main()
