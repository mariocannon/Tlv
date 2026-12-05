# CardForge — user manual

How to encode access cards, fobs and phone credentials for your ICT (Protege) readers.

This is the day-to-day guide for whoever issues cards. For how it all works under the hood, the
reader wiring and the test suite, see the [main README](../README.md).

---

## 1. What CardForge does

CardForge turns an Android phone into a card encoder. It writes your site's credential
(a **site code** + a **card ID**) onto a blank MIFARE card or fob using **your own secret keys**,
so only your readers accept the cards and nobody else can copy or make them. It can also hand the
same credential to someone's phone instead of a card.

You need:

- An **Android phone with NFC** (Settings → check NFC is on).
- **Blank cards or fobs** — MIFARE DESFire EV2 or EV3 (recommended), or MIFARE Classic 1K/4K.
- The **keys for your site**, set up once (Section 3). The same keys must be loaded in the app on
  every phone that encodes for that site.

> **One rule to remember:** the keys are the whole security of the system. Anyone with your keys
> can make working cards. Keep them backed up somewhere private, and don't share the profile
> export with anyone outside your team.

---

## 2. The four tabs

Across the top of the app:

| Tab | What it's for |
|-----|---------------|
| **Encode** | Write a credential onto a blank card or fob. |
| **Verify** | Tap any card to check what's on it, the way the reader sees it. |
| **Wipe** | Erase a card back to blank so it can be reused. |
| **Phone** | Turn an Android phone into a credential (instead of a card). |
| **Keys** | Set up the site: keys, card type, format, and the reader settings. |

---

## 3. First-time setup (do this once per site)

You only do this when you start a new site. After that you just use the Encode tab.

1. Open the **Keys** tab.
2. Choose the **Card type**: *MIFARE DESFire* (recommended) or *MIFARE Classic*.
3. Set the **Site code** matching this site, and pick the **card format** (34-bit is the default).
4. Tap **Generate new random keys**. This creates a fresh, unique set of keys.
5. Tap **Save**. The keys are now stored, encrypted, on this phone.
6. **Back up the keys now:** tap **Export profile (for a 2nd phone)** and save the text somewhere
   private — a password manager is ideal. You need this to set up any other encoding phone, and to
   recover if this phone is lost.
7. Tap **ICT reader config + keyslot TLV** and program your reader with the values shown
   (see the [README](../README.md#ict-reader-programming-protege-config-app)). Do this once per
   reader. The reader only ever gets the **read key**, so even a stolen reader can't make cards.

To set up a **second encoding phone**, install the app, open **Keys → Import profile**, and paste
the export from step 6. Don't generate new keys on the second phone — that would make a different
set that your readers don't know.

---

## 4. Encode a card or fob

1. Open the **Encode** tab.
2. Enter the **Card ID** for the person (the Site code is already set). Card IDs are just numbers you
   assign — 1, 2, 3… — and each person gets a unique one.
3. Hold a **blank** card or fob flat against the back of the phone, near the top where the NFC
   antenna is.
4. Keep it still until you see **Encoded ✔**. That's it.
5. Write the card ID on the card, or record who got which ID (the Pool web app does this for you).

**Encoding a batch:** leave **Auto-increment card ID after each card** ticked. After each successful
card the ID counts up by one, so you just keep tapping fresh cards through the stack.

**Re-using a card that already has a credential:** tick **Overwrite if the card is already
encoded**, or wipe it first (Section 6).

If a card moves away mid-write you'll get a "card moved away" message — just hold it still and tap
again (tick Overwrite if it had started).

---

## 5. Verify a card

Open the **Verify** tab and tap any card. It reads the card exactly the way your reader does —
authenticating with the read key — and shows the site code, card ID and format. Use it to:

- check what ID is on an unlabelled card,
- confirm a freshly encoded card is good,
- tell whether a card belongs to your site at all (a card from another system just fails).

---

## 6. Wipe a card

Wiping erases your credential and returns the card to a blank, factory state so it can be reused or
safely thrown away.

1. Open the **Wipe** tab.
2. Tick **Armed (wipe the next card tapped)** — this is a safety catch so you don't wipe by accident.
3. Tap the card. You'll see **Wiped ✔**.

Wipe only works on cards encoded with *your* keys. A card from another system can't be wiped here,
and that's expected.

---

## 7. Phone credentials (instead of a card)

You can give someone's Android phone the same credential a card would carry. It's handy, but treat
it as a convenience rather than high security — see the note in the README.

1. On **that person's** phone, install CardForge and import your site profile
   (**Keys → Import profile**).
2. Open the **Phone** tab.
3. Enter their **Phone credential site code** and **card ID**.
4. Tap **Save phone credential**, then switch **Phone credential ON**.
5. To use it: keep the Phone tab open, screen on and unlocked, and hold the phone to the reader.
6. On the **reader** side, tap **ICT config for phone credentials** and add those settings once.

If the reader doesn't react, the log on the Phone tab shows every tap — send it over and we can see
what the reader is asking for.

---

## 8. When someone leaves or loses a card

- **Card returned / person left:** wipe the card (Section 6) so it can be reused, and remove that
  card ID from the reader/panel so the number stops working.
- **Card lost or stolen:** remove that card ID from the panel straight away. Don't re-issue that same
  number. Encode the person a new card with a new ID.

The [Pool web app](../web/README.md) manages all of this for you — assigning numbers, quarantining
returned ones until they're wiped, and retiring lost ones.

---

## 9. Security checklist

Keep these true and your cards can't be copied or forged:

- [ ] Keys were **generated** (not left at factory defaults) and **saved**.
- [ ] The key profile is **backed up** somewhere private.
- [ ] The **export is not shared** with anyone outside your team.
- [ ] Each site uses its **own** keys (don't reuse one site's keys on another).
- [ ] Lost/stolen card numbers are **removed from the panel** and never reissued.

On the question of wiping: a properly set-up DESFire card **cannot** be wiped or altered by anyone
without your keys — the card refuses every write or erase command unless it's authenticated with the
right AES key. The only ways to "wipe" one without keys are to physically destroy the chip, or if the
card was left on factory-default keys. So the checklist above is what actually protects you.

MIFARE Classic is the exception: its encryption is old and breakable, so use Classic only for
low-risk doors and use DESFire anywhere security matters.

---

## 10. Troubleshooting

| What you see | What to do |
|---|---|
| "This phone has no NFC" / nothing happens | Check the phone has NFC and it's turned on in Settings. |
| "Card moved away" mid-encode | Hold the card still against the top-back of the phone; tap again (tick Overwrite). |
| "Card already encoded" | Tick **Overwrite**, or wipe it first. |
| Verify/Wipe says the card isn't yours | It's from another system, or encoded with different keys. Expected. |
| Reader won't read a good card | Re-check the reader's ICT config matches the app (**Keys → ICT reader config**); confirm site code and format match. |
| New phone makes cards the reader rejects | You generated new keys instead of importing the site profile. Import the export from the original phone. |

---

*Questions or something not covered here? Note it down and we'll add it to this manual.*
