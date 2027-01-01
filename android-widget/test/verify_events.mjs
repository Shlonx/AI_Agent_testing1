// Compares Events with @hebcal/core (npm i @hebcal/core).
// Usage: java -cp <classes> Dump > dump.txt && node verify_events.mjs dump.txt
import {readFileSync} from 'node:fs';
import {HebrewCalendar, HDate} from '@hebcal/core';

const parashot = ('Bereshit,Noach,Lech-Lecha,Vayera,Chayei Sara,Toldot,Vayetzei,Vayishlach,Vayeshev,Miketz,'
  + 'Vayigash,Vayechi,Shemot,Vaera,Bo,Beshalach,Yitro,Mishpatim,Terumah,Tetzaveh,Ki Tisa,Vayakhel,Pekudei,'
  + 'Vayikra,Tzav,Shmini,Tazria,Metzora,Achrei Mot,Kedoshim,Emor,Behar,Bechukotai,Bamidbar,Nasso,'
  + "Beha'alotcha,Sh'lach,Korach,Chukat,Balak,Pinchas,Matot,Masei,Devarim,Vaetchanan,Eikev,Re'eh,Shoftim,"
  + "Ki Teitzei,Ki Tavo,Nitzavim,Vayeilech,Ha'azinu").split(',');
const hebrew = ('בראשית,נח,לך לך,וירא,חיי שרה,תולדות,ויצא,וישלח,וישב,מקץ,ויגש,ויחי,שמות,וארא,בא,בשלח,יתרו,'
  + 'משפטים,תרומה,תצוה,כי תשא,ויקהל,פקודי,ויקרא,צו,שמיני,תזריע,מצורע,אחרי מות,קדושים,אמור,בהר,בחוקותי,'
  + 'במדבר,נשא,בהעלותך,שלח,קרח,חוקת,בלק,פינחס,מטות,מסעי,דברים,ואתחנן,עקב,ראה,שופטים,כי תצא,כי תבוא,'
  + 'ניצבים,וילך,האזינו').split(',');

const fixedNames = {
  "Ta'anit Esther": 'תענית אסתר', 'Purim': 'פורים', 'Shushan Purim': 'שושן פורים', 'Purim Katan': 'פורים קטן',
  'Shushan Purim Katan': 'שושן פורים קטן', 'Tu BiShvat': 'ט״ו בשבט', 'Erev Pesach': 'ערב פסח',
  'Yom HaShoah': 'יום השואה', 'Yom HaZikaron': 'יום הזיכרון', "Yom HaAtzma'ut": 'יום העצמאות',
  'Pesach Sheni': 'פסח שני', 'Lag BaOmer': 'ל״ג בעומר', 'Yom Yerushalayim': 'יום ירושלים',
  'Erev Shavuot': 'ערב שבועות', 'Tzom Tammuz': 'צום י״ז בתמוז', "Tish'a B'Av": 'תשעה באב', "Tu B'Av": 'ט״ו באב',
  'Erev Rosh Hashana': 'ערב ראש השנה', 'Rosh Hashana II': 'ראש השנה ב׳', 'Tzom Gedaliah': 'צום גדליה',
  'Erev Yom Kippur': 'ערב יום כיפור', 'Yom Kippur': 'יום כיפור', 'Erev Sukkot': 'ערב סוכות',
  'Sukkot VII (Hoshana Raba)': 'הושענא רבה', 'Asara B\'Tevet': 'צום י׳ בטבת',
  'Shabbat Shekalim': 'שבת שקלים', 'Shabbat Zachor': 'שבת זכור', 'Shabbat Parah': 'שבת פרה',
  'Shabbat HaChodesh': 'שבת החודש', 'Shabbat HaGadol': 'שבת הגדול', 'Shabbat Shuva': 'שבת שובה',
  'Shabbat Chazon': 'שבת חזון', 'Shabbat Nachamu': 'שבת נחמו', 'Shabbat Shirah': 'שבת שירה',
};
const months = {'Tishrei': 'תשרי', 'Cheshvan': 'חשוון', 'Kislev': 'כסלו', 'Tevet': 'טבת', "Sh'vat": 'שבט',
  'Adar': 'אדר', 'Adar I': 'אדר א׳', 'Adar II': 'אדר ב׳', 'Nisan': 'ניסן', 'Iyyar': 'אייר', 'Sivan': 'סיוון',
  'Tamuz': 'תמוז', 'Av': 'אב', 'Elul': 'אלול'};
const candles = ['א׳', 'ב׳', 'ג׳', 'ד׳', 'ה׳', 'ו׳', 'ז׳', 'ח׳'];
const modern = new Set(['יום השואה', 'יום הזיכרון', 'יום העצמאות', 'יום ירושלים']);

// Returns the Hebrew name, or null for hebcal events that the widget does not show.
function translate(desc, il) {
  desc = desc.replace(/ \(observed\)$/, '');
  if (fixedNames[desc]) return fixedNames[desc];
  let m;
  if ((m = desc.match(/^Parashat (.+)$/))) {
    const name = m[1];
    if (parashot.includes(name)) return 'פרשת ' + hebrew[parashot.indexOf(name)];
    const i = parashot.findIndex((p, k) => name === p + '-' + parashot[k + 1]);
    return 'פרשת ' + hebrew[i] + '־' + hebrew[i + 1];
  }
  if ((m = desc.match(/^Rosh Chodesh (.+)$/))) return 'ראש חודש ' + months[m[1]];
  if ((m = desc.match(/^Chanukah: (\d) Candles?$/))) {
    // hebcal labels the evening with the number of candles lit, one day before that day of the festival.
    return m[1] === '1' ? null : 'חנוכה נר ' + candles[m[1] - 2];
  }
  if (desc === 'Chanukah: 8th Day') return 'חנוכה נר ח׳';
  if (/^Rosh Hashana \d+$/.test(desc)) return 'ראש השנה א׳';
  if (/CH''M/.test(desc)) return desc.startsWith('Pesach') ? 'חוה״מ פסח' : 'חוה״מ סוכות';
  const yomTov = {'Pesach I': 'פסח', 'Pesach II': 'פסח ב׳', 'Pesach VII': 'שביעי של פסח',
    'Pesach VIII': 'אחרון של פסח', 'Shavuot': 'שבועות', 'Shavuot I': 'שבועות', 'Shavuot II': 'שבועות ב׳',
    'Sukkot I': 'סוכות', 'Sukkot II': 'סוכות ב׳', 'Simchat Torah': 'שמחת תורה',
    'Shmini Atzeret': il ? 'שמחת תורה' : 'שמיני עצרת'};
  return yomTov[desc] ?? null;
}

const lines = readFileSync(process.argv[2], 'utf8').trim().split('\n');
const iso = (d) => [d.getFullYear(), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')].join('-');
let failures = 0;
for (const [column, il] of [[1, true], [2, false]]) {
  const expected = new Map();
  const events = HebrewCalendar.calendar({start: new Date(1900, 0, 1), end: new Date(2199, 11, 31), il, sedrot: true});
  for (const e of events) {
    const name = translate(e.getDesc(), il);
    if (!name) continue;
    const key = iso(e.getDate().greg());
    if (!expected.has(key)) expected.set(key, new Set());
    expected.get(key).add(name);
  }
  const seen = new Map();
  for (const line of lines) {
    const parts = line.split('|');
    const [date, year] = parts[0].split(' ');
    const skip = (n) => modern.has(n) && Number(year) < 5764;
    const got = new Set((parts[column] ? parts[column].split(';') : []).filter((n) => !skip(n)));
    const want = new Set([...(expected.get(date) ?? [])].filter((n) => !skip(n)));
    const missing = [...want].filter((n) => !got.has(n));
    const extra = [...got].filter((n) => !want.has(n));
    for (const n of missing) note('missing', n, date);
    for (const n of extra) note('extra', n, date);
  }
  function note(kind, name, date) {
    failures++;
    const key = kind + ' ' + name.replace(/^פרשת .*/, 'פרשה');
    const entry = seen.get(key) ?? {count: 0, date};
    entry.count++;
    seen.set(key, entry);
  }
  console.log(il ? 'Israel' : 'Diaspora', seen.size ? Object.fromEntries(seen) : 'all events match');
}
process.exit(failures ? 1 : 0);
