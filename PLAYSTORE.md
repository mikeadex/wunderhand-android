# Publishing Wunderhand on Google Play

Everything Play Console asks for, written out. Drafts here are meant to be pasted in and edited if
you disagree — nothing here is in the build. The iOS twin of this file is
`../wunderhand/APPSTORE.md`; where the two say the same thing, they say it in the same words.

The one rule behind all of it: **the app sells nothing.** Shops sign up and pay on the web, and the
app never shows a price, a plan to buy or an upgrade prompt. The Plan row on the Shop tab says how
many seats and outlets a shop has and leads nowhere.

Play Console's forms change more often than Apple's, and the labels below are from memory of them,
not from the console in front of me. Where a label has moved, the *answer* is what matters: what the
app does is stated plainly in each section, so the right box can be found whatever it is called.

---

## 0. Before anything

| | |
|---|---|
| Developer account | An **organisation** account, Paradigm Shift Multimedia Ltd, since 22 September 2026. The 12-testers rule below no longer applies; the listing shows the company's name and address. |
| Create the app | App name `Wunderhand` · default language English (United Kingdom) · **App**, not game · **Free** · accept the declarations. |
| Package name | `com.wunderhand.app`. Permanent once the first bundle is uploaded. |
| Play App Signing | Accept it (the default). Google holds the key phones trust; you hold only an upload key, which can be replaced if lost. |

### Personal or organisation

A personal account made after 13 November 2023 must hold a closed test with **12 testers, each
opted in for 14 days without a break**, before Play will let it apply for production. (Made before
that date, the rule does not apply: the console says so by simply offering Production.) An
organisation account never has the rule.

**The account can be changed in place**, personal to organisation, and the apps stay where they
are: Play Console → Developer account → About you → Change account type. Google's own page
describes it as making a new payments profile of the organisation type, verifying it, and linking
it. It needs a **D-U-N-S number** for Paradigm Shift Multimedia Ltd (free from Dun & Bradstreet; a
UK company often has one already, so look it up before applying; a new one takes from a few days
to a few weeks), an address, a website and an email that agree with what D&B holds, and proof of
who you are as the company's representative. **It cannot be changed back.**

What it buys: no testers rule; the listing says the company's name and address instead of your own
legal name and home address (a personal account that earns nothing shows the name and country; one
that sells shows the full address, and this one sells nothing); and cover for the health question.
Google says health apps "such as Medical apps and Human Subjects Research apps" *should* come from
an organisation account. Wunderhand is neither, but it does hold health notes and does fill in the
health declaration (§3), and a reviewer who reads that broadly would ask for exactly this change.

**Done: the account became an organisation account on 22 September 2026.** The rest of this
section is kept for the record. If the console nonetheless shows the testers rule on the production
track, that is Google's console catching up, not a rule to satisfy: contact Play support from the
console with the account's new type, rather than start a closed test.

---

## 1. The upload key — yours to make, once

The build reads it from `keystore.properties`, which is git-ignored, as is every `.jks`. **I have
not made this key and should not**: its password is yours, and nobody else should have seen it.

```bash
keytool -genkeypair -v -keystore upload-keystore.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

It asks for a password and a name (your name or the company's; it is not shown to anybody). Then
create `keystore.properties` beside `PLAN.md`:

```properties
storeFile=upload-keystore.jks
storePassword=the password you chose
keyAlias=upload
keyPassword=the same password
```

**Back both files up somewhere that is not this Mac** — a password manager's file attachment is
ideal. Then the signed bundle is:

```bash
./gradlew :app:bundleRelease
```

and it lands at `app/build/outputs/bundle/release/app-release.aab` (7.7 MB). Without the two files
the same command still works and the bundle is simply unsigned, which Play will refuse.

Each upload needs a higher `versionCode` in `app/build.gradle.kts` (it is `1` now). `versionName`
is what people see: `1.0`.

---

## 2. Store listing

**App name** (30): `Wunderhand`

**Short description** (80 — this one is exactly 80):

> Your shop's diary at the chair: bookings, clients, the waiting list and takings.

**Full description** (4,000; this is about 1,100):

> Wunderhand is the staff app for appointment-based businesses: barbershops, hair and beauty
> salons, tattoo studios and any other business that runs on appointments.
>
> Sign in with your shop's Wunderhand account and see everything you need to run the day: who is
> coming in, what they are booked for, which team members are free and where the gaps are.
>
> Manage appointments, look after clients and keep the whole team working from the same schedule.
> On a tablet or an unfolded phone, see everyone's appointments side by side, with a column for
> each team member.
>
> YOUR DAY, ALL IN ONE PLACE
>
> • View appointments by day or week, across your team
> • Create bookings, reschedule, and mark appointments done, no-show or cancelled
> • Apply the booking, cancellation and deposit rules your shop has set
> • Spot gaps in the schedule and find clients on the waiting list who fit them
> • Record what was paid at the chair and keep track of the day's takings
>
> YOUR CLIENTS AND YOUR TEAM
>
> • Client profiles, appointment history, notes and outstanding balances
> • Sensitive medical notes protected by your fingerprint or face, for the trades that keep them
> • Your services, team members, locations and working hours
>
> ACCESS AND ACCOUNT REQUIREMENTS
>
> Wunderhand is for the authorised staff of businesses using the Wunderhand platform. Your shop
> must already have a Wunderhand account; staff access is provided and managed by the shop owner.
>
> There is nothing to buy in this app: no subscriptions, upgrades or purchases.
>
> If you work at a participating shop, ask your shop owner for your login details.

The same text as the App Store description of 22 September 2026 (`../wunderhand/APPSTORE.md` §1),
with three Android differences, all deliberate: "record what was paid at the chair", because
Play's payments reviewers read "take payment" as the app processing money, and it does not;
"fingerprint or face" for Face ID; and "a tablet or an unfolded phone" for iPad. The notifications
bullet is left out because push is off in the first release (PLAN.md, A7): a listing should not
promise what the build cannot do. Add it back — "A notification when a booking lands or a client
cancels" — with the release that switches push on. Nothing in it names where sign-up or billing
happens, for the reason the App Store rejection taught (APPSTORE.md §8).

**Category**: Business. **Tags**: Business, Productivity (choose what the console offers nearest).

**Contact details**: email `mike@wunderhand.com` (chairtime's own contact address — change it if
you want reviewers' mail elsewhere) · website `https://wunderhand.com`. A phone number is optional;
leave it out.

**Privacy policy**: `https://wunderhand.com/privacy` (live, public).

### Graphics
| Asset | Size | State |
|---|---|---|
| App icon | 512 × 512 PNG | **Done**: `play/icon-512.png`, written by `scripts/sync-brand.sh` |
| Feature graphic | 1024 × 500 PNG | **Done**: `play/feature-1024x500.png`, written by the same script. The lockup on the icon's ground and nothing else: Play puts the screenshots directly underneath, and a sentence would be too small to read on a phone. |
| Phone screenshots | 2–8, each side 320–3840 px, no side more than twice the other | **Done**: `play/phone/`, five, 1080 × 2092, from the emulator folded |
| 7-inch tablet | up to 8 | **Done**: `play/tablet-7/`, four, 2208 × 1840, from the emulator unfolded |
| 10-inch tablet | up to 8 | **Done**: `play/tablet-10/`, four, 2208 × 1380 — the same emulator's inner screen given a 10-inch tablet's shape (`wm size 2208x1380`, `wm density 276`: 1280 × 800dp, a Pixel Tablet's), because this Mac has not the 7 GB a second emulator wants |

Upload them in their file names' order. Phone: a full diary day, an appointment open, the waiting
list, a service with its develop gap, the client list filtered to Regulars. Wide: the team grid, an
appointment (over the grid at 7 inches, beside it at 10), a client beside the list, the Shop index
with hours open. All on the seeded shop's Wednesday 16 September, the one day it has 27 bookings
on; the status bar is Android's own demo mode (09:41, full battery, no notifications).

Left out, and why: the Money tab (the seeded month reads "down 78%"); a gap nobody fits; and **the
menu as a list**, because the development shop's menu has two rows called "ZZ UI service" that the
iOS interface tests left behind — so the phone shows one service open instead, and no wide shot has
the menu in it. Two things in them that a tidier demo shop would not have: the owner's banner about
uncollected deposits across the top of the diary, and "Team · 33 people" on the Shop tab. Both are
true of the seeded shop. If they bother you, the cure is in the data, not the app: finish the demo
shop's Stripe setup or photograph as a barber, and clear the test staff out.

---

## 3. App content — the declarations

### App access
"All or some functionality is restricted" → add instructions:

- Username `kit@fold.example` · Password `chairtime-demo-1`
- *"This is the owner of a demo shop, Fold Barbers, with six staff. All of its data is invented.
  The account stays live for future reviews. Accounts are created on our website; there is no
  registration, and nothing to buy, in the app. No other set-up is needed."*

Do not tick any box saying the credentials are for one-time use.

### Ads
No, the app does not contain ads.

### Content rating (the IARC questionnaire)
Category: **Utility, Productivity, Communication, or Other**. Every content question — violence,
sexuality, language, controlled substances, gambling, and the rest — **No**. Does the app let users
interact or exchange content with each other? **No**: a shop's staff see their own shop's records,
which is not user-to-user communication. Shares the user's location? **No**. Digital purchases?
**No**. The result should be Everyone / PEGI 3.

### Target audience and content
Age groups: **18 and over** only. Could it appeal to children unintentionally? **No**. It is a
work tool for a business's staff.

### News app · Government app
No, and no.

### Financial features
**The app provides no financial features.** It is worth being exact about why, because the app has
a till screen and a Money tab: the till *records* what a client handed over in person — cash, or the
shop's own card machine — and moves no money; the Money tab is the shop's own takings. No lending,
no banking, no payments processing, no crypto, no advice.

### Health apps declaration
The app is **not a health or medical app** and offers no health features to the person using it.
But it *does* hold health information, and the Data safety form below says so — so do not pick an
answer that denies it. If the form offers "my app does not have health features" alongside a place
to explain, choose that and paste the note; if it insists on a category, choose the nearest "other"
and paste the same note:

> Wunderhand is appointment software for barbers, salons and tattoo studios. It is not a medical
> app and gives no medical advice. Some trades record a client's allergies, medication or skin
> conditions against the shop's own consent form before a treatment; that is the shop's business
> record of its client. It is encrypted before it is stored, every access is logged, it is opened
> in the app only behind the phone's fingerprint, face or screen lock, the screen cannot be
> captured, nothing is cached on the device, and it is shared with nobody. The app does not use
> Health Connect, sensors or any health API.

### Data safety
Does the app collect or share any of the required user data types? **Yes.** Is all of it encrypted
in transit? **Yes.** Do you provide a way to request deletion? **Yes** — the URL below.

For **every** type below: **Collected** (it leaves the phone for our server) · **Not shared** with
third parties · **not** processed ephemerally · purpose **App functionality** (plus **Account
management** for the email address).

| Play's category → type | What it is here | Required or optional |
|---|---|---|
| Personal info → Name | The person signing in, and the shop's clients | Required |
| Personal info → Email address | The sign-in email, and clients' emails where a shop keeps them | Required |
| Personal info → Phone number | Clients' numbers | Optional |
| Personal info → Address | Where a client is, for an appointment the shop travels to | Optional |
| Health and fitness → Health info | Medical notes a shop keeps against its consent wording | Optional |
| App activity → Other user-generated content | Notes on a client; the shop's menu, hours and settings; what was recorded at the till | Optional |
| Device or other IDs → Device or other IDs | The push token, and Firebase's installation id that comes with it — **only once push is switched on** (A7) | Optional |

Nothing else: no location, no contacts (the system's picker hands over one number the person chose
and the app keeps nothing else), no photos, no advertising id, no analytics, no crash reporting
service. These are the same seven as Apple's privacy labels (`APPSTORE.md` §3), on purpose.

One judgement call, made and written down: **the till's amounts are declared as user-generated
content, not as "Financial info".** Play means the *user's own* financial information by that —
their purchases, their card, their credit. What is here is a business writing down its own
takings. If a reviewer disagrees it is a one-line change to add "Other financial info", same
answers.

### Account deletion
- In the app: **Shop → Your login → Delete my login**, and for an owner **Shop → Close this shop**.
- On the web, for the form's URL field: **`https://wunderhand.com/delete-account`**.

**That page is not live yet.** It is written and committed on chairtime's `feat/android-push`
branch (commit f0e4988), local only. Play checks the link, and `/delete-account` today redirects
to sign-in — which Play rejects. Until the branch is merged, `https://wunderhand.com/support` is a
public page that already describes both ways out and can stand in; swap it afterwards.

"Do you let users delete some data without deleting their account?" **Yes**: a client can be
removed, and medical notes erased, from inside the app.

---

## 4. Testing tracks

1. **Internal testing** — up to 100 people by email, live within minutes, no review. Put the first
   bundle here and install it on a real phone from the Play Store. This is where TalkBack, Doze
   and OEM battery savers get looked at (PLAN.md, A8).
2. **Closed testing** — optional for an organisation account (§0); a personal one served its 12 testers here. It needs the
   whole store listing and every declaration in §3 first, and its first bundle is reviewed, so the
   clock starts some days after you press the button, not when you do. Testers join by opening the
   opt-in link on the phone, signed in to the Google account you listed, and installing. Somebody
   who opts out and back in starts their 14 days again, so list 15 or so. They need not be
   barbers, and they need not have a Wunderhand login: opted in and installed is what is counted.
   Afterwards, "Apply for production" asks a few questions about what the test found.
3. **Production** — staged: 20%, then 100%.

A new account's first review can take a week. After that, a day or two.

---

## 5. After the first upload

Play Console → Test and release → App integrity → **App signing key certificate** → copy the
SHA-256. On 22 September 2026 the developer-verification page listed three keys for the package,
none of them the upload key, and which one signs the store copy is only labelled on the App
signing tab. Asset links take a list and an extra fingerprint costs nothing, so all three go in:

```
B7:0C:C3:08:4D:FE:AD:B8:68:42:BF:93:95:38:71:F7:61:88:3E:B5:EB:97:35:72:71:3A:D3:3D:5D:1E:81:ED
BA:56:10:AF:3E:94:00:BB:7D:EE:53:7B:F1:9E:6B:3E:D0:37:81:BA:73:5A:39:80:0F:AA:A5:7D:94:9B:D3:BA
FB:4A:68:57:A1:1C:D9:D3:1A:02:6C:D2:3A:97:D8:62:3D:83:37:22:EB:44:8E:0D:EC:B8:FD:75:8E:30:EE:FD
```

That is what makes `https://wunderhand.com/diary/…` links open the app:

- into chairtime's environment as `ANDROID_CERT_SHA256`, with the upload key's beside it, comma
  separated, for builds installed by hand. The exact value for Vercel, Google's three then the
  upload key:
  `B7:0C:C3:08:4D:FE:AD:B8:68:42:BF:93:95:38:71:F7:61:88:3E:B5:EB:97:35:72:71:3A:D3:3D:5D:1E:81:ED,BA:56:10:AF:3E:94:00:BB:7D:EE:53:7B:F1:9E:6B:3E:D0:37:81:BA:73:5A:39:80:0F:AA:A5:7D:94:9B:D3:BA,FB:4A:68:57:A1:1C:D9:D3:1A:02:6C:D2:3A:97:D8:62:3D:83:37:22:EB:44:8E:0D:EC:B8:FD:75:8E:30:EE:FD,A6:C4:3C:88:DB:78:3C:EA:DF:BA:6F:53:45:E7:8B:98:E0:FC:25:AB:6D:A9:18:70:74:BF:3D:42:42:F5:C0:3A`
- this Mac's debug key for `ANDROID_DEBUG_CERT_SHA256` is in PLAN.md (A7).

It needs the `feat/android-push` branch live, because that is where `/.well-known/assetlinks.json`
is.

---

## Android developer verification

Google's rule from 2026: every app installed on a certified Android phone must come from a verified
developer. **Done, 22 September 2026**: the organisation account is verified and the console shows
the app as registered. If it ever asks again, what belongs on its page is the Play app
`com.wunderhand.app`, and the upload key, because an APK signed with it was installed on a phone
outside Play: `A6:C4:3C:88:DB:78:3C:EA:DF:BA:6F:53:45:E7:8B:98:E0:FC:25:AB:6D:A9:18:70:74:BF:3D:42:42:F5:C0:3A`.
Debug builds installed over adb are exempt.

## Release notes (500 characters)

The same note for internal testing and the first production release:

```
The first Wunderhand release: the diary by day and week, bookings made, moved and marked done, the waiting list and gaps, the till, clients and their notes, medical notes behind the phone's lock, and your menu, team, outlets and hours. Phones, tablets and foldables.
```

## 6. Before pressing publish

- [x] Developer account made, and changed to an organisation account (verified 22 September 2026)
- [x] Upload key made (22 September 2026), the signed bundle built; **backed up somewhere that is not this Mac — do it**
- [x] Signed bundle uploaded to internal testing (22 September 2026, version code 1) — [ ] installed from the Play Store on a real phone
- [ ] TalkBack pass on that phone, screen by screen
- [x] Feature graphic made
- [x] Screenshots taken: phone, 7-inch, 10-inch
- [x] chairtime's `feat/android-push` merged (PR 41, 24 September 2026) — for `/delete-account`, and for App Links
- [x] Data safety, content rating, target audience, health, financial and advertising-id declarations, category Business (22 September 2026)
- [x] App access: the demo login (22 September 2026); [ ] production answering (it did not, on the morning of
      19 September 2026, when the database's monthly compute ran out — see PLAN.md)
- [ ] Both ways out pressed for real, once, on a throwaway shop (PLAN.md, A5)
- [ ] One offer sent and one bill rung through for real, on a throwaway shop (PLAN.md, A6)
- [ ] The notifications bullet in the description matches what the build does

## Live

Approved and live on Google Play and the App Store, 24 September 2026 (Android production release, iOS 1.0 build 7). The push freeze on chairtime is over. PR #41 merged and deployed 24 September 2026: `/.well-known/assetlinks.json` serves the four fingerprints, and `/delete-account` is live. **To do in Play Console**: App content → Data safety → account deletion URL → `https://wunderhand.com/delete-account` (was the support page).

## 1.2 (versionCode 3), 28 September 2026
Built against chairtime main 2a5c034 (PRs 82–88, live). New: links out open the web signed in as this
person; a visible "Change" on extras; walk-ins become clients from the appointment sheet (plus a
Walk-ins filter); service photos from the phone (Coil draws them; shrunk to 2048 px JPEG on the
device); and, server-side, the removal email and self-closing appointments. Do not upload while 1.0 is
still in Google's first review; when it clears, 1.2 replaces the never-uploaded 1.1 — use the internal
testing track first.

## Live, 5 October 2026
Google cleared 1.0 (versionCode 1). Next: upload 1.2 (versionCode 3, signed bundle from main 1c35deb) to the
internal testing track, then production; set the deletion URL to https://wunderhand.com/delete-account
in Data safety; put the Firebase FCM_* values on Vercel so Android pushes go out.

## 1.3 (versionCode 4), 23 November 2026
Built against chairtime main d0f5810 (PRs 129, 131–137, live). New since 1.2 (versionCode 3): two-step
sign-in; the Shop rows that opened the web are in the app (consent forms, quiet times, offers with
days and a cap, Your page, Your website — a domain section only where the plan already includes an
address of its own, and nothing that names a price or leads to buying); a home visit booked with the
client's address and the journey priced, with a Travel line on the sheet; buttons that follow who may
change or cancel; the calendar link; a booking's history. Only Getting paid and Export still open the
web. Also fixes the service photograph picker, which refused every picture in 1.2.

Release notes (500 characters):

```
More of your shop in the app: Your page and Your website, offers, quiet-time prices and consent forms. Book a home visit with the client's address and the travel worked out. Your diary in your phone's calendar, a history of each booking, and two-step sign-in if your shop uses it. Fixes adding a photo to a service.
```

Internal testing first. Watch for: a service photograph added (the 1.2 fault); a photograph, cover and
logo on Your page; an offer started with days and a cap; a home visit booked and its Travel line; a
team member who is not an owner on the Shop tab and on somebody else's appointment (never seen on a
running app: every demo login is an owner). Not seen on a running app either: quiet-time suggestions,
the last-visit address offered again, a real domain's cards, and most saves on Your page and Your
website (unit and network tests only).

**Published to internal testing, 23 November 2026**: 1.3 (versionCode 4), the signed bundle from
`release/1.3`. Next: install it from the Play Store on a real phone, go through the watch list above,
then promote it to production (staged, 20% then 100%).

## 1.4 (versionCode 5), 23 November 2026
Built against chairtime main 8cbaa09 (PR 139, live). 1.3 (versionCode 4) reached internal testing and
was not promoted, so this build carries everything in the 1.3 entry above as well. New since 1.3:
Time off — Shop → Time off, for an owner and for anybody else: whole days nobody can book, for one
person or the whole shop, with what is coming up, the bookings still inside each, and Remove. Taking
days off names what is already booked in them first; nothing is moved or cancelled, and nothing is
saved until "Take the time off anyway". The diary's list draws blocked time, which it did not before
(a day off read as "A clear day"), and the week views say "Time off". Nothing here names a price or
leads to buying.

Release notes (500 characters):

```
Time off, from your phone: take a holiday or close the shop for a few days, for yourself, someone on the team or everyone, and see what is already booked in those days before you save. Days off and breaks now show in your diary. Also new: Your page and Your website, offers, quiet-time prices, consent forms, home visits with the travel worked out, your diary in your phone's calendar, and two-step sign-in if your shop uses it.
```

If 1.3 is promoted first after all, cut the notes at "Also new".

Internal testing first. Watch for, on top of the 1.3 list: a day off taken for yourself with a booking
already in it; the shop closed for everyone for more than one day, and how the diary's list shows it
(one line naming everybody); the dates changed in the form (the instrumented test leaves them on
tomorrow); a day taken back from the diary and from Shop. Never seen on a running app: the date
pickers, an "Everyone" closure, a run of several days, a blocked hour's line in the list, and Time off
as somebody who is not an owner.

## 1.4 (versionCode 6), 23 November 2026
Replaces versionCode 5, which reached internal testing the same day and was not promoted. Same code
against the same chairtime main (8cbaa09), same release notes, with three fixes (PR 6), all found on
the Pixel Fold emulator signed in as somebody who is not the owner:
- A tap on a colleague's day off in the team's columns opened New booking. A block answers a tap
  only from the person whose it is, or an owner, and anybody else's tap went through to the column
  underneath. A tap on blocked time now books nobody.
- The notice on a day off shared by several people said "The shop is off this day" whoever was off,
  and told everybody to take days back in Shop. It now says the shop only when everybody in the
  diary is off and names who is off otherwise ("Kit and Sam are off this day"). Where to take days
  back is told to an owner, and to one of the people off for their own day; anyone else is told it
  is the owner's.
- Shop → Time off did not look again when it was come back to from another tab: an hour blocked in
  the diary was missing until the page was left and reopened, and "Saved." stayed up. It now reads
  its list again, keeps a form half filled in, and drops the notice.

Seen on the emulator with versionCode 5 on 23 November, so no longer "never seen": the date pickers,
an "Everyone" closure, a run of several days, a blocked hour's line in the list, and Time off as
somebody who is not an owner. Seen with this build's code as somebody who is not an owner: the
three fixes above.

Known and not fixed in this build:
- After signing out and signing in as somebody else without closing the app, the next person can be
  shown the last person's Shop pages, Time off among them: an owner's list and form in front of a
  stylist. The server refuses whatever they may not do. A fix is written and was not merged when
  this build was made; it wants a versionCode 7.
- Somebody who is not an owner can take their own day out of a closure the owner made for
  everyone. The server allows it on purpose; the owner's list then names who is still off.
- On a phone, one person's grid draws a whole day off with its label in the middle of the block, so
  the first screen is hatching with no words until it is scrolled. Looks only.

## 1.4 (versionCode 7), 23 November 2026
Replaces versionCode 6, which reached internal testing the same day and was not promoted. Same code
against the same chairtime main (8cbaa09), same release notes, with one fix (PR 8), the one
versionCode 6 listed as known:
- After signing out and signing in as somebody else without closing the app, the next person could
  be shown the last person's Shop pages as they were left, with nothing fetched: an owner's Time
  off, its "Who" and its half-filled form, in front of a stylist, and on Your calendar the owner's
  private link. The server refused whatever they were not allowed to do, but the page could be
  read. Every Shop page is now kept for the person signed in, at the shop they act for, so the next
  person's first look at a page asks the server for their own.

Seen on the emulator with this build's code: an owner opens Time off, opens the form and types a
note, signs out; somebody who is not an owner signs in and opens Time off, and sees their own page
with no form, no Who and no note. Before versionCode 6's fixes were merged the same was seen for
Working hours and Your calendar.

Known and not fixed in this build:
- Somebody who is not an owner can take their own day out of a closure the owner made for
  everyone. The server allows it on purpose; the owner's list then names who is still off.
- On a phone, one person's grid draws a whole day off with its label in the middle of the block, so
  the first screen is hatching with no words until it is scrolled. Looks only.
- Outside Shop, a client's edit form and health notes are kept by the client alone, so two people
  signing in one after the other on one phone, at one shop, share them. The health notes wipe
  themselves on leaving; the edit form does not.

## 1.4 (versionCode 8), 23 November 2026
Replaces versionCode 7, which reached internal testing the same day and was not promoted. Same
chairtime main (8cbaa09), same release notes, with the two things versionCode 7 listed as known and
two found while fixing them (PR 10):
- A client's edit form and their medical notes were kept by the client alone, one of each for as
  long as the app stayed open. What was typed and abandoned came back the next time Edit was
  pressed, a save could put back what had been changed on the web since, and two people signing in
  one after the other on one phone shared them. Each is now opened fresh.
- On a phone, one person's grid drew a whole day off with its label in the middle of the block. It
  is at the top, as on the team grid and the iPhone.
- A session ended by the server — signed out everywhere, or taken off the team — left the days kept
  for a bad signal on the phone. They are kept by shop, so the next person to sign in at the same
  shop could be shown the last person's diary with no signal. It now does what Sign out does: the
  notes lock and those days are dropped.
- `:app:lintDebug` passes. It had failed on the notification permission, checked behind a call lint
  cannot follow, and behind that on two more: a cast in the notes screen, and the agenda reading the
  diary's state in composition (from versionCode 6).

Seen on the emulator with this build's code: text typed into a client's edit form and abandoned is
gone when Edit is pressed again, and is kept when the phone is turned; the notes reopen empty; on
the folded screen a day the shop is off says so at the top of the owner's grid. Unit tests (1,005),
lint and the minified emulator tests pass.

Checked and left as it is: a tap on an empty stretch of a column opens New booking with "With: Not
chosen" until a service is picked, on both apps. The person's name comes from the service's list of
who does it, and shows as soon as there is one.

Known and not fixed in this build:
- Somebody who is not an owner can take their own day out of a closure the owner made for
  everyone. The server allows it on purpose; the owner's list then names who is still off.

## 1.4 (versionCode 8): what to paste when promoting it

Written 23 November 2026, after versionCode 8 reached internal testing. Play has no notes-to-the-
reviewer field for an ordinary release: what a reviewer reads is the release notes, the App access
instructions and the declarations. 1.3 was never promoted, so this release carries it too.

**Release notes** (428 characters of 500): the text in the 1.4 (versionCode 5) entry above, with
"Also new" kept.

**App content → App access → instructions** (447 characters; the field takes 500). Same
login as section 3; the words say what is new and that no code is asked for:

```
This is the owner of a demo shop, Fold Barbers, with six staff. All of its data is invented. The account stays live for future reviews and does not use two-step sign-in, so no code is asked for after the password. Accounts are created on our website; there is no registration, and nothing to buy, in the app. No other set-up is needed. New in this release: Shop > Time off, which takes whole days out of the diary for one person or the whole shop.
```

**Before promoting to production** (none of these can be seen from this Mac):
- [ ] The release being promoted is versionCode 8, not 5, 6 or 7.
- [ ] Kit's login signs in on production with the copy installed from the Play Store, and has not
      switched two-step sign-in on.
- [ ] Data safety: add **Photos and videos → Photos** (collected, not shared, App functionality,
      optional). Section 3 says "no photos", which stopped being true in 1.2 when a service's
      photograph could be added from the phone; 1.3 adds the page's photographs, cover and logo.
- [ ] Data safety: the account deletion URL is `https://wunderhand.com/delete-account`.
- [ ] Still open from section 6: a TalkBack pass, and an install from the Play Store on a real phone.
- [ ] Staged: 20%, then 100%.

## 1.5 (versionCode 9), 20 December 2026
Built against chairtime main ed7a96f (PRs 141 and 142, live; migration 0134 is on production). It
follows 1.4 (versionCode 8), which was on internal testing waiting to be promoted when this was
written. New since versionCode 8 (PR 13):
- Different hours on some dates: Shop → Working hours, under the week. A first day, a last day and a
  week of hours that replaces the usual one for those dates, per person and per outlet. Only the
  weekdays the dates reach are shown. "The same hours every day?" fills every working day at once.
  An owner can set a new one for everyone at the outlet. Each row has Change; the form opens in
  place, so a change to the week not yet saved is still there on the way back.
- Refused on the phone before anything is sent: a day that closes before it opens, and dates with
  no working day in them. The server refuses two periods that overlap for one person at one outlet.
- Nothing is moved or cancelled by any of it.
- The day rows, the time box and the clock dialog are now shared with the weekly screen, and the day
  field and calendar dialog with Time off. Time off is meant to behave as before.
- Nothing here names a price or leads to buying.

Release notes (358 characters of 500):

```
Different hours for some dates. Longer days before Christmas or a short week in August: set a first day, a last day and the hours in between, and your usual week comes back by itself afterwards. Set them for yourself, for someone on the team or for everyone at once, and change or remove them from Shop > Working hours. Bookings already made are never moved.
```

If versionCode 8 has not been promoted when this is ready, promote 9 in its place: it carries
everything in 8. Use these notes instead (437 characters), and the before-promoting list for
versionCode 8 above still applies:

```
Different hours for some dates: longer days before Christmas or a short week in August, and your usual week comes back by itself afterwards. Time off: take a holiday or close the shop for a few days, and see what is already booked first. Also new: Your page and Your website, offers, quiet-time prices, consent forms, home visits with the travel worked out, your diary in your phone's calendar, and two-step sign-in if your shop uses it.
```

**App content → App access → instructions** (449 characters; the field takes 500). Same login as
section 3:

```
This is the owner of a demo shop, Fold Barbers, with six staff. All of its data is invented. The account stays live for future reviews and does not use two-step sign-in, so no code is asked for after the password. Accounts are created on our website; there is no registration, and nothing to buy, in the app. No other set-up is needed. New in this release: Shop > Working hours > Add different hours, which sets a shop's hours for chosen dates only.
```

Seen on a Pixel 8 emulator (Android 15) on 20 December, minified build of PR 13's code against a
local chairtime: a one-day period added for today, listed as "On now", changed and removed (the
`DatedHoursScreenTest` run), and its pictures of the form and the list. Never seen on a running app:
a period of several days (the same-hours box and seven rows), "Set these for everyone" being used,
the screen as somebody who is not an owner, a folded or tablet layout, and Time off after its day
field and dialog were shared. The rest of the emulator tests were not run.

For this branch: the unit tests of `:core`, `:network` and `:app` pass (240, 114 and 267), lint has
no errors, and the minified build succeeds and reads versionCode 9, 1.5. The other modules' tests
were not run. No signed bundle was built here, and nothing was uploaded.

Known and not fixed in this build:
- A day switched on but outside the dates is still sent. If such a day closes before it opens, the
  phone's refusal names a row that is not on the screen. Stretching the dates shows it.
- As in 1.4: somebody who is not an owner can take their own day out of a closure the owner made
  for everyone. The server allows it on purpose.

**Before promoting to production** (none of these can be seen from this Mac):
- [ ] Internal testing first. Open Time off and add a day, since its date field was touched.
- [ ] The release being promoted is versionCode 9. Never 5 or 6: their Shop pages are stale.
- [ ] On production, as Kit, with the copy installed from the Play Store: Shop → Working hours shows
      "Different hours on some dates", a period can be added and removed, and Fold Barbers has none
      left over from testing.
- [ ] Whatever was still open on the versionCode 8 list above: Data safety → Photos, and the
      account deletion URL.
- [ ] Staged: 20%, then 100%.
- [ ] The help article "Set different hours for some dates, in the app" is published once the
      release is live: delete `draft: true` in chairtime's `content/help/different-hours-in-the-app.mdx`.
