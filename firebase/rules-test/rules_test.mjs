// Checks ../firestore.rules against the Firestore emulator with real auth tokens (auth emulator).
// For usage see README.md; the script needs the running emulators from firebase.json.

const PROJECT = 'demo-rules-test';
const FS = `http://127.0.0.1:18080/v1/projects/${PROJECT}/databases/(default)/documents`;
const AUTH = 'http://127.0.0.1:19099/identitytoolkit.googleapis.com/v1';
const CIRCUIT = 'region/R/subregion/S/branch/B/country/L/circuit/C';
const CONG = `${CIRCUIT}/congregation/K`;

const failures = [];
let count = 0;

function enc(value) {
  if (value === null) return { nullValue: null };
  if (typeof value === 'boolean') return { booleanValue: value };
  if (typeof value === 'number') return { integerValue: String(value) };
  if (value instanceof Uint8Array) return { bytesValue: Buffer.from(value).toString('base64') };
  if (Array.isArray(value)) return { arrayValue: { values: value.map(enc) } };
  if (typeof value === 'object') return { mapValue: fields(value) };
  return { stringValue: value };
}

const fields = (data) => ({ fields: Object.fromEntries(Object.entries(data).map(([key, value]) => [key, enc(value)])) });

async function call(method, url, body, token) {
  const headers = { 'Content-Type': 'application/json' };
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  return { status: response.status, text: await response.text() };
}

const api = (method, path, body, token) => call(method, `${FS}/${path}`, body, token);

// Several writes atomically, like the app's batch; the rules see the state afterwards (getAfter/existsAfter).
const DOCS = `projects/${PROJECT}/databases/(default)/documents`;
const setDoc = (path, data) => ({ update: { name: `${DOCS}/${path}`, ...fields(data) } });
const delDoc = (path) => ({ delete: `${DOCS}/${path}` });
const commit = (writes, token) => call('POST', `${FS}:commit`, { writes }, token);

async function signUp(email) {
  const { status, text } = await call('POST', `${AUTH}/accounts:signUp?key=fake`, {
    email,
    password: 'secret12',
    returnSecureToken: true,
  });
  if (status !== 200) throw new Error(`Sign-up failed: ${text}`);
  const data = JSON.parse(text);
  return { uid: data.localId, token: data.idToken };
}

/** User with a confirmed e-mail address: the auth emulator sets the flag, the new token carries `email_verified`. */
async function signUpVerified(email) {
  const user = await signUp(email);
  const marked = await call('POST', `${AUTH.replace('/v1', '/v1/projects/' + PROJECT)}/accounts:update`,
    { localId: user.uid, emailVerified: true }, 'owner');
  if (marked.status !== 200) throw new Error(`Verifying the e-mail failed: ${marked.text}`);
  const signedIn = await call('POST', `${AUTH}/accounts:signInWithPassword?key=fake`,
    { email, password: 'secret12', returnSecureToken: true });
  return { uid: user.uid, token: JSON.parse(signedIn.text).idToken };
}

/** allowed = true expects 200, allowed = false expects 403 (the rules deny); any other answer is an error. */
async function expect(name, pending, allowed) {
  count += 1;
  const { status, text } = await pending;
  const ok = allowed ? status === 200 : status === 403;
  if (!ok) failures.push(`${name}: expected ${allowed ? 200 : 403}, got ${status} ${text.slice(0, 160)}`);
}

// Complete member document: the rules require all profile fields, the app always writes them.
const fullProfile = {
  lastName: '', firstName: '', gender: null, baptized: false, appointment: 'NONE', mobilePhone: '', landlinePhone: '',
  isSpeaker: false, talkNumbers: [], familyHeadId: null, relationToHead: null, serviceGroupId: null, serviceGroupRole: null, emails: [], street: '', postalCode: '', city: '', emergencyContacts: [],
};
const memberFields = (email, roles, extra = {}) =>
  ({ email, displayName: email, approved: true, roles, hasAccount: true, demo: false, ...fullProfile, ...extra });
const memberDoc = (email, roles, extra = {}) => fields(memberFields(email, roles, extra));
// All time fields of a congregation; the rules require them completely.
const fullMeeting = {
  midweek_meeting_time: '19:00', midweek_meeting_weekday: 3, weekend_meeting_time: '17:30', weekend_meeting_weekday: 7,
  yearly_meeting_times: [], event_horizon: '3M', hall_address: '',
};

// ---------- Users and data (seeding with the owner token bypasses the rules) ----------
const admin = await signUp('admin@test.de');
const planner = await signUp('planner@test.de');
const taskPlanner = await signUp('taskplanner@test.de');
const plain = await signUp('plain@test.de');

const owner = 'owner';
await api('PATCH', `admins/${admin.uid}`, { fields: {} }, owner);
await api('PATCH', `${CONG}/members/${planner.uid}`, memberDoc('planner@test.de', ['TALK_PLANNER']), owner);
await api('PATCH', `${CONG}/members/${taskPlanner.uid}`, memberDoc('taskplanner@test.de', ['TASK_PLANNER']), owner);
await api('PATCH', `${CONG}/members/${plain.uid}`, memberDoc('plain@test.de', []), owner);
const congAdmin = await signUp('congadmin@test.de');
await api('PATCH', `${CONG}/members/${congAdmin.uid}`, memberDoc('congadmin@test.de', ['CONGREGATION_ADMIN'], { displayName: 'ca' }), owner);
const adminPlanner = await signUp('adminplanner@test.de');
await api('PATCH', `${CONG}/members/${adminPlanner.uid}`, memberDoc('adminplanner@test.de', ['CONGREGATION_ADMIN', 'TALK_PLANNER'], { displayName: 'ap' }), owner);
// A separate admin for the tests in which an admin changes the own role list.
const selfAdmin = await signUp('selfadmin@test.de');
await api('PATCH', `${CONG}/members/${selfAdmin.uid}`, memberDoc('selfadmin@test.de', ['CONGREGATION_ADMIN']), owner);
await api('PATCH', 'region/R/subregion/S/branch/B/country/L/circuit/C/uniqueCongregationNames/berlin', fields({ congregationId: 'K' }), owner);
const OTHER_CONG ='region/R/subregion/S/branch/B/country/L/circuit/C/congregation/OTHER';
// The circuits must exist: a congregation is only created in an existing circuit.
await api('PATCH', CIRCUIT, fields({ name: 'Kreis C' }), owner);
await api('PATCH', 'region/R/subregion/S/branch/B/country/L/circuit/C2', fields({ name: 'Kreis C2' }), owner);
await api('PATCH', CONG, fields({ name: 'Berlin', ...fullMeeting }), owner);
await api('PATCH', OTHER_CONG, fields({ name: 'Hamburg', ...fullMeeting }), owner);

const SLOT = `${CONG}/talkSchedule`;
const base = { time: '17:30', talkCancelled: false, confirmed: false, requestId: null };
const speaker = { speakerMemberId: 'm1', speakerLastName: 'Muster', speakerFirstName: 'Max' };
const chairman = { chairmanMemberId: 'm2', chairmanLastName: 'Alt', chairmanFirstName: 'Anton' };
const external = {
  externalSpeakerId: 'e1',
  speakerLastName: 'Extern',
  speakerFirstName: 'Eva',
  speakerCongregation: 'Nord',
};
const externalWithoutCongregation = Object.fromEntries(
  Object.entries(external).filter(([key]) => key !== 'speakerCongregation'),
);

const putSlot = (day, data, token = planner.token) => api('PATCH', `${SLOT}/${day}`, fields(data), token);

// ---------- Slots ----------
await expect('Termin minimal', putSlot('2026-10-25', base), true);
await expect('Termin mit Mitglied als Redner und Vorsitzendem', putSlot('2026-10-25', { ...base, ...speaker, ...chairman }), true);
await expect(
  'Redner = Vorsitzender',
  putSlot('2026-10-25', { ...base, ...speaker, chairmanMemberId: 'm1', chairmanLastName: 'Muster', chairmanFirstName: 'Max' }),
  false,
);
await expect(
  'Mitglied und externer Redner zugleich',
  putSlot('2026-10-25', { ...base, ...speaker, externalSpeakerId: 'e1', speakerCongregation: 'Nord' }),
  false,
);
await expect('externer Redner', putSlot('2026-10-25', { ...base, ...external }), true);
await expect('externer Redner mit Vorsitzendem', putSlot('2026-10-25', { ...base, ...external, ...chairman }), true);
await expect('externer Redner ohne Versammlung', putSlot('2026-10-25', { ...base, ...externalWithoutCongregation }), false);
await expect('Versammlung ohne externen Redner', putSlot('2026-10-25', { ...base, ...speaker, speakerCongregation: 'Nord' }), false);
// CP-140: enter speaker and talk freely (without ID or number)
await expect('frei eingetragener Redner (Name ohne ID)', putSlot('2026-10-25', { ...base, speakerLastName: 'Muster (Hamburg)', speakerFirstName: '' }), true);
await expect('frei eingetragener Redner ohne Vornamen-Feld', putSlot('2026-10-25', { ...base, speakerLastName: 'Muster' }), false);
await expect('frei eingetragener Redner mit leerem Namen', putSlot('2026-10-25', { ...base, speakerLastName: '', speakerFirstName: '' }), false);
await expect('frei eingetragener Redner mit Versammlung', putSlot('2026-10-25', { ...base, speakerLastName: 'Muster', speakerFirstName: '', speakerCongregation: 'Nord' }), false);
await expect('frei eingetragener Vortrag (Titel ohne Nummer)', putSlot('2026-10-25', { ...base, talkTitle: 'Sondervortrag' }), true);
await expect('frei eingetragener Vortrag mit zu langem Titel', putSlot('2026-10-25', { ...base, talkTitle: 'x'.repeat(201) }), false);
await expect('Redner-ID ohne Namen', putSlot('2026-10-25', { ...base, speakerMemberId: 'm1' }), false);
await expect('Vorsitzender unvollständig', putSlot('2026-10-25', { ...base, chairmanMemberId: 'm2', chairmanLastName: 'Alt' }), false);
await expect('Vortrag mit Nummer und Titel', putSlot('2026-10-25', { ...base, talkNumber: 12, talkTitle: 'Der Weg zum Glück' }), true);
await expect('Vortrag nur mit Nummer', putSlot('2026-10-25', { ...base, talkNumber: 12 }), false);
await expect('Vortragsnummer 0', putSlot('2026-10-25', { ...base, talkNumber: 0, talkTitle: 'x' }), false);
await expect('Wochenereignis mit ID und Name', putSlot('2026-10-25', { ...base, weekEventId: 'k', weekEventName: 'Kongress' }), true);
await expect('Wochenereignis nur mit ID', putSlot('2026-10-25', { ...base, weekEventId: 'k' }), false);
await expect('ungültiges Datum 2026-13-01', putSlot('2026-13-01', base), false);
await expect('ungültiges Datum 2026-2-1', putSlot('2026-2-1', base), false);
await expect('Datum 2026-02-31 gibt es nicht', putSlot('2026-02-31', base), false);
await expect('Datum 2026-04-31 gibt es nicht', putSlot('2026-04-31', base), false);
await expect('Datum 2026-02-30 gibt es nicht', putSlot('2026-02-30', base), false);
await expect('Schalttag 2028-02-29', putSlot('2028-02-29', base), true);
await expect('Jahresende 2026-12-31', putSlot('2026-12-31', base), true);
await expect('Termin ohne Bestätigungsfeld', putSlot('2026-10-25', { time: '17:30', talkCancelled: false, requestId: null }), false);
await expect('Termin ohne Anfragefeld (CP-188)', putSlot('2026-10-25', { time: '17:30', talkCancelled: false, confirmed: false }), false);
await expect('Vortragsnummer 9999', putSlot('2026-10-25', { ...base, talkNumber: 9999, talkTitle: 'x' }), true);
await expect('Vortragsnummer 10000', putSlot('2026-10-25', { ...base, talkNumber: 10000, talkTitle: 'x' }), false);
await expect('unbekanntes Feld', putSlot('2026-10-25', { ...base, extra: 'x' }), false);
await expect('Termin bestätigt', putSlot('2026-10-25', { ...base, confirmed: true }), true);
await expect('Termin nicht bestätigt', putSlot('2026-10-25', { ...base, confirmed: false }), true);
await expect('Bestätigung kein Bool', putSlot('2026-10-25', { ...base, confirmed: 'ja' }), false);
await expect('Notiz gültig', putSlot('2026-10-25', { ...base, note: 'Redner bringt Beamer mit' }), true);
await expect('Notiz 500 Zeichen', putSlot('2026-10-25', { ...base, note: 'x'.repeat(500) }), true);
await expect('Notiz 501 Zeichen', putSlot('2026-10-25', { ...base, note: 'x'.repeat(501) }), false);
await expect('Notiz kein String', putSlot('2026-10-25', { ...base, note: 5 }), false);
await expect('ungültige Uhrzeit', putSlot('2026-10-25', { ...base, time: '25:00' }), false);
await expect('Planer liest Termin', api('GET', `${SLOT}/2026-10-25`, undefined, planner.token), true);
await expect('Nutzer ohne Planerrolle schreibt Termin', putSlot('2026-11-01', base, plain.token), false);
await expect('Nutzer ohne Planerrolle liest Termin', api('GET', `${SLOT}/2026-10-25`, undefined, plain.token), false);
await expect('Planer löscht Termin', api('DELETE', `${SLOT}/2026-10-25`, undefined, planner.token), true);
// ADR-0037: members read the slots with a week event (home), otherwise none.
const queryEventSlots = (token) => call('POST', `${FS}/${CONG}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'talkSchedule' }],
    where: { unaryFilter: { field: { fieldPath: 'weekEventId' }, op: 'IS_NOT_NULL' } },
  },
}, token);
await expect('Termin mit Wochenereignis anlegen', putSlot('2026-11-08', { ...base, weekEventId: 'k', weekEventName: 'Kongress' }), true);
await expect('Mitglied liest Termin mit Wochenereignis', api('GET', `${SLOT}/2026-11-08`, undefined, plain.token), true);
await expect('Mitglied fragt Termine mit Wochenereignis ab', queryEventSlots(plain.token), true);
await expect('Mitglied listet alle Termine', api('GET', SLOT, undefined, plain.token), false);
await expect('Mitglied einer anderen Versammlung liest Termin mit Wochenereignis', call('POST', `${FS}/${OTHER_CONG}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'talkSchedule' }],
    where: { unaryFilter: { field: { fieldPath: 'weekEventId' }, op: 'IS_NOT_NULL' } },
  },
}, plain.token), false);

// ---------- Directory of external speakers (circuit → congregation → speaker) ----------
const EXT_CIRCUITS = `${CONG}/externalCircuits`;
const EXT_CONGREGATIONS = `${CONG}/externalCongregations`;
const EXT_SPEAKERS = `${CONG}/visitingSpeakers`;
const post = (path, data, token = planner.token) => call('POST', `${FS}/${path}`, fields(data), token);
const validCircuit = { name: 'Kreis Nord' };
const validCongregation = { circuitId: 'c1', name: 'Musterstadt' };
const validSpeaker = {
  congregationId: 'g1',
  lastName: 'Extern',
  firstName: 'Eva',
  mobilePhone: '0170 1234',
  landlinePhone: '08092 1234',
  email: 'eva@example.org',
  talkNumbers: [12, 45],
  ranking: 3,
  excludedFromPlanning: false,
};
await expect('externen Kreis anlegen', post(EXT_CIRCUITS, validCircuit), true);
await expect('externer Kreis ohne Namen', post(EXT_CIRCUITS, { name: '' }), false);
await expect('externer Kreis mit Zusatzfeld', post(EXT_CIRCUITS, { ...validCircuit, x: 'y' }), false);
await expect('externe Versammlung anlegen', post(EXT_CONGREGATIONS, validCongregation), true);
await expect('externe Versammlung ohne Kreis', post(EXT_CONGREGATIONS, { name: 'Musterstadt' }), false);
await expect('externen Redner anlegen', post(EXT_SPEAKERS, validSpeaker), true);
await expect('externer Redner ohne Vortragsliste', post(EXT_SPEAKERS, { ...validSpeaker, talkNumbers: [] }), true);
await expect('externer Redner ohne Versammlung', post(EXT_SPEAKERS, { ...validSpeaker, congregationId: '' }), false);
await expect('externer Redner mit leerem Familiennamen', post(EXT_SPEAKERS, { ...validSpeaker, lastName: '' }), false);
await expect('externer Redner mit Vortragsliste als Text', post(EXT_SPEAKERS, { ...validSpeaker, talkNumbers: '12' }), false);
await expect('externer Redner mit zu langer Handynummer', post(EXT_SPEAKERS, { ...validSpeaker, mobilePhone: '1'.repeat(31) }), false);
await expect('externer Redner mit zu langer Festnetznummer', post(EXT_SPEAKERS, { ...validSpeaker, landlinePhone: '1'.repeat(31) }), false);
await expect('externer Redner mit 3,5 Sternen (7 halbe)', post(EXT_SPEAKERS, { ...validSpeaker, ranking: 7 }), true);
await expect('externer Redner mit 5 Sternen (10 halbe)', post(EXT_SPEAKERS, { ...validSpeaker, ranking: 10 }), true);
await expect('externer Redner mit Bewertung 11', post(EXT_SPEAKERS, { ...validSpeaker, ranking: 11 }), false);
await expect('externer Redner mit negativer Bewertung', post(EXT_SPEAKERS, { ...validSpeaker, ranking: -1 }), false);
await expect('externer Redner mit Bewertung als Text', post(EXT_SPEAKERS, { ...validSpeaker, ranking: '3' }), false);
await expect('externer Redner ohne Bewertung', post(EXT_SPEAKERS, Object.fromEntries(Object.entries(validSpeaker).filter(([key]) => key !== 'ranking'))), false);
await expect('externer Redner von der Planung ausgeschlossen', post(EXT_SPEAKERS, { ...validSpeaker, excludedFromPlanning: true }), true);
await expect('externer Redner mit Ausschluss als Text', post(EXT_SPEAKERS, { ...validSpeaker, excludedFromPlanning: 'ja' }), false);
await expect('externer Redner ohne Ausschluss-Feld', post(EXT_SPEAKERS, Object.fromEntries(Object.entries(validSpeaker).filter(([key]) => key !== 'excludedFromPlanning'))), false);
await expect('externer Redner mit Zusatzfeld', post(EXT_SPEAKERS, { ...validSpeaker, x: 'y' }), false);
await expect('externes Verzeichnis lesen als Planer', api('GET', EXT_SPEAKERS, undefined, planner.token), true);
await expect('externe Kreise lesen ohne Planerrolle', api('GET', EXT_CIRCUITS, undefined, plain.token), false);
await expect('externe Redner lesen ohne Planerrolle', api('GET', EXT_SPEAKERS, undefined, plain.token), false);
await expect('externen Redner anlegen ohne Planerrolle', post(EXT_SPEAKERS, validSpeaker, plain.token), false);

// ---------- Talk history (CP-139: computed from the slots, no separate collection any more) ----------
const HIST = `${CONG}/talkHistory`;
await expect('Planer schreibt keine talkHistory mehr', api('PATCH', `${HIST}/7`, fields({ heldOn: ['2026-03-01'] }), planner.token), false);
await expect('Planer liest keine talkHistory mehr', api('GET', HIST, undefined, planner.token), false);

// ---------- Cut-off dates of the planning assistant (CP-141) ----------
const SETTINGS = `${CONG}/settings`;
const putSettings = (id, data, token = planner.token) => api('PATCH', `${SETTINGS}/${id}`, fields(data), token);
await expect('Planer setzt Stichtage', putSettings('talkPlanning', { speakerFreeSince: '2025-11-01', talkFreeSince: '2024-01-15' }), true);
await expect('Planer setzt Stichtage zurück', putSettings('talkPlanning', { speakerFreeSince: null, talkFreeSince: null }), true);
await expect('Planer setzt nur einen Stichtag', putSettings('talkPlanning', { talkFreeSince: '2024-01-15' }), true);
await expect('Stichtag mit ungültigem Datum', putSettings('talkPlanning', { speakerFreeSince: '2025-13-01' }), false);
await expect('Stichtag als Zahl', putSettings('talkPlanning', { speakerFreeSince: 20251101 }), false);
await expect('Stichtage mit Zusatzfeld', putSettings('talkPlanning', { speakerFreeSince: null, x: 'y' }), false);
await expect('Planer pausiert Vorträge', putSettings('talkPlanning', { speakerFreeSince: null, talkPauses: { 12: { from: null, to: '2027-05-31' }, 47: { from: '2027-03-01', to: null } } }), true);
await expect('Pausen als Liste', putSettings('talkPlanning', { talkPauses: [12, 47] }), false);
await expect('Pausen als Text', putSettings('talkPlanning', { talkPauses: '12,47' }), false);
await expect('Zu viele Pausen', putSettings('talkPlanning', { talkPauses: Object.fromEntries(Array.from({ length: 501 }, (_, i) => [String(i + 1), { from: null, to: null }])) }), false);
await expect('Alte Liste abgeschalteter Vorträge', putSettings('talkPlanning', { disabledTalks: [12] }), false);
await expect('anderes Einstellungsdokument', putSettings('other', { speakerFreeSince: null }), false);
await expect('Stichtage lesen als Planer', api('GET', `${SETTINGS}/talkPlanning`, undefined, planner.token), true);
await expect('Stichtage lesen ohne Planerrolle', api('GET', `${SETTINGS}/talkPlanning`, undefined, plain.token), false);
await expect('Stichtage setzen ohne Planerrolle', putSettings('talkPlanning', { speakerFreeSince: null }, plain.token), false);
await expect('Planer löscht die Stichtage nicht', api('DELETE', `${SETTINGS}/talkPlanning`, undefined, planner.token), false);

// ---------- Reading members (planner roles) ----------
const MEMBERS = `${CONG}/members`;
await expect('Vortragsplaner listet Mitglieder', api('GET', MEMBERS, undefined, planner.token), true);
await expect('Vortragsplaner liest das eigene Mitglied', api('GET', `${MEMBERS}/${planner.uid}`, undefined, planner.token), true);
await expect('Vortragsplaner liest ein fremdes Mitglied', api('GET', `${MEMBERS}/${plain.uid}`, undefined, planner.token), true);
await expect('Aufgabenplaner listet Mitglieder', api('GET', MEMBERS, undefined, taskPlanner.token), true);
await expect('Aufgabenplaner liest ein fremdes Mitglied', api('GET', `${MEMBERS}/${plain.uid}`, undefined, taskPlanner.token), true);
await expect(
  'Vortragsplaner schreibt ein Mitglied nicht',
  api('PATCH', `${MEMBERS}/${plain.uid}?updateMask.fieldPaths=approved`, { fields: { approved: { booleanValue: false } } }, planner.token),
  false,
);
await expect(
  'Aufgabenplaner schreibt ein Mitglied nicht',
  api('PATCH', `${MEMBERS}/${plain.uid}?updateMask.fieldPaths=approved`, { fields: { approved: { booleanValue: false } } }, taskPlanner.token),
  false,
);
await expect('Mitglied ohne Rolle listet Mitglieder', api('GET', MEMBERS, undefined, plain.token), false);
await expect('Mitglied ohne Rolle liest ein fremdes Mitglied', api('GET', `${MEMBERS}/${planner.uid}`, undefined, plain.token), false);
await expect('Global Admin listet Mitglieder nicht', api('GET', MEMBERS, undefined, admin.token), false);

// ---------- Talk list and week events (per country, ADR-0034) ----------
const COUNTRY = 'region/R/subregion/S/branch/B/country/L';
await api('PATCH', COUNTRY, fields({ name: 'Land L' }), owner);
const version = (title = 'T', extra = {}) => ({ title, ...extra });
const talk = (title = 'T', versions = [version(title)]) => fields({ versions });
await expect('Vortragsliste lesen als angemeldeter Nutzer', api('GET', `${COUNTRY}/talkCatalog`, undefined, plain.token), true);
await expect('Vortragsliste lesen ohne Anmeldung', api('GET', `${COUNTRY}/talkCatalog`), false);
await expect('Vortrag schreiben als normaler Nutzer', api('PATCH', `${COUNTRY}/talkCatalog/12`, talk(), plain.token), false);
await expect('Vortrag schreiben als Planer', api('PATCH', `${COUNTRY}/talkCatalog/12`, talk(), planner.token), false);
await expect('Vortrag schreiben als Global Admin', api('PATCH', `${COUNTRY}/talkCatalog/12`, talk('Der Weg'), admin.token), true);
await expect('Vortrag Nummer 0', api('PATCH', `${COUNTRY}/talkCatalog/0`, talk(), admin.token), false);
await expect('Vortrag Nummer 012', api('PATCH', `${COUNTRY}/talkCatalog/012`, talk(), admin.token), false);
await expect('Vortrag Nummer 10000', api('PATCH', `${COUNTRY}/talkCatalog/10000`, talk(), admin.token), false);
await expect('Vortrag mit leerem Titel', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk(''), admin.token), false);
await expect('Vortrag ohne Varianten', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('T', []), admin.token), false);
await expect('Vortrag ohne versions-Feld', api('PATCH', `${COUNTRY}/talkCatalog/13`, fields({ title: 'T' }), admin.token), false);
await expect('Vortrag mit altem Feld active', api('PATCH', `${COUNTRY}/talkCatalog/13`, fields({ versions: [version()], active: true }), admin.token), false);
const dated = (i) => version('x'.repeat(200), { validFrom: `2027-01-${String(i + 1).padStart(2, '0')}`, validTo: `2027-01-${String(i + 1).padStart(2, '0')}` });
const tenVersions = [...Array(10).keys()].map(dated);
await expect('Vortrag mit Gültigkeit', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', [version('Alt', { validTo: '2026-12-31' }), version('Neu', { validFrom: '2027-01-01' })]), admin.token), true);
await expect('Vortrag mit zehn Varianten', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', tenVersions), admin.token), true);
await expect('Vortrag mit elf Varianten', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', [...tenVersions, dated(10)]), admin.token), false);
await expect('Variante ohne gültiges Datum', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', [version('Alt', { validFrom: '1.1.2027' })]), admin.token), false);
await expect('Variante mit Datum als Zahl', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', [version('Alt', { validTo: 20270101 })]), admin.token), false);
await expect('Variante ohne Titel', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', [{ validFrom: '2027-01-01' }]), admin.token), false);
await expect('Variante mit Zusatzfeld', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt', [version('N', { note: 'x' })]), admin.token), false);
await expect('Variante als Planer', api('PATCH', `${COUNTRY}/talkCatalog/13`, talk('Alt'), planner.token), false);
const pauseOnly = (pause) => fields({ pause });
const pauseUrl = `${COUNTRY}/talkCatalog/12?updateMask.fieldPaths=pause`;
await expect('Vortrag mit Landespause als Global Admin', api('PATCH', `${COUNTRY}/talkCatalog/13`, fields({ versions: [version()], pause: { from: '2027-03-01' } }), admin.token), true);
await expect('nur Landespause als Global Admin', api('PATCH', pauseUrl, pauseOnly({ from: '2027-03-01', to: '2027-05-31' }), admin.token), true);
await expect('dauerhafte Landespause als Global Admin', api('PATCH', pauseUrl, pauseOnly({}), admin.token), true);
await expect('Landespause entfernen als Global Admin', api('PATCH', pauseUrl, fields({}), admin.token), true);
await expect('Landespause als Planer', api('PATCH', pauseUrl, pauseOnly({ from: '2027-03-01' }), planner.token), false);
await expect('Landespause mit fremdem Schlüssel', api('PATCH', pauseUrl, pauseOnly({ note: 'x' }), admin.token), false);
await expect('Landespause mit ungültigem Datum', api('PATCH', pauseUrl, pauseOnly({ from: '2027-13-01' }), admin.token), false);
await expect('Landespause mit Datum als Zahl', api('PATCH', pauseUrl, pauseOnly({ to: 20270101 }), admin.token), false);
await expect('Landespause als Text', api('PATCH', pauseUrl, pauseOnly('immer'), admin.token), false);
await expect('Vortrag löschen als Global Admin', api('DELETE', `${COUNTRY}/talkCatalog/12`, undefined, admin.token), true);
await expect('Vortrag löschen als normaler Nutzer', api('DELETE', `${COUNTRY}/talkCatalog/12`, undefined, plain.token), false);
await expect('Wochenereignis schreiben als Global Admin', api('PATCH', `${COUNTRY}/weekEvents/k`, fields({ name: 'Kongress', cancelsTalk: true }), admin.token), true);
await expect('Wochenereignis ohne cancelsTalk', api('PATCH', `${COUNTRY}/weekEvents/k2`, fields({ name: 'Kongress' }), admin.token), false);
await expect('Wochenereignis mit leerem Namen', api('PATCH', `${COUNTRY}/weekEvents/k2`, fields({ name: '', cancelsTalk: false }), admin.token), false);
await expect('Wochenereignis schreiben als normaler Nutzer', api('PATCH', `${COUNTRY}/weekEvents/k3`, fields({ name: 'X', cancelsTalk: false }), plain.token), false);
await expect('Wochenereignisse lesen als angemeldeter Nutzer', api('GET', `${COUNTRY}/weekEvents`, undefined, plain.token), true);
await expect('Wochenereignis löschen als Global Admin', api('DELETE', `${COUNTRY}/weekEvents/k`, undefined, admin.token), true);
const GHOST_COUNTRY = 'region/R/subregion/S/branch/B/country/GHOST';
await expect('Vortrag in einem nicht vorhandenen Land', api('PATCH', `${GHOST_COUNTRY}/talkCatalog/12`, talk(), admin.token), false);
await expect('Wochenereignis in einem nicht vorhandenen Land', api('PATCH', `${GHOST_COUNTRY}/weekEvents/k`, fields({ name: 'X', cancelsTalk: false }), admin.token), false);
await expect('Globale Vortragsliste gibt es nicht mehr', api('PATCH', 'talkCatalog/12', talk(), admin.token), false);
await expect('Globale Wochenereignisse gibt es nicht mehr', api('GET', 'weekEvents', undefined, plain.token), false);

// ---------- Congregation metadata (congregation admin only for the own congregation) ----------
const mask = (name) => `?updateMask.fieldPaths=${name}`;
const time = (value) => ({ fields: { midweek_meeting_time: { stringValue: value } } });
await expect('Versammlungsadmin ändert Zeiten der eigenen Versammlung', api('PATCH', `${CONG}${mask('midweek_meeting_time')}`, time('18:30'), congAdmin.token), true);
const weekdayBody = (value) => ({ fields: { midweek_meeting_weekday: { integerValue: String(value) } } });
await expect('Versammlungsadmin setzt ungültige Uhrzeit', api('PATCH', `${CONG}${mask('midweek_meeting_time')}`, time('25:00'), congAdmin.token), false);
await expect('Versammlungsadmin setzt Uhrzeit als Zahl', api('PATCH', `${CONG}${mask('midweek_meeting_time')}`, { fields: { midweek_meeting_time: { integerValue: '19' } } }, congAdmin.token), false);
await expect('Versammlungsadmin setzt Wochentag 7', api('PATCH', `${CONG}${mask('midweek_meeting_weekday')}`, weekdayBody(7), congAdmin.token), true);
await expect('Versammlungsadmin setzt Wochentag 0', api('PATCH', `${CONG}${mask('midweek_meeting_weekday')}`, weekdayBody(0), congAdmin.token), false);
await expect('Versammlungsadmin setzt Wochentag 8', api('PATCH', `${CONG}${mask('midweek_meeting_weekday')}`, weekdayBody(8), congAdmin.token), false);
await expect('Versammlungsadmin setzt Jahreszeiten als Text', api('PATCH', `${CONG}${mask('yearly_meeting_times')}`, { fields: { yearly_meeting_times: { stringValue: 'x' } } }, congAdmin.token), false);
await expect('Versammlungsadmin setzt Jahreszeiten', api('PATCH', `${CONG}${mask('yearly_meeting_times')}`, { fields: { yearly_meeting_times: { arrayValue: { values: [{ stringValue: '2026|3|19:00|7|17:30' }] } } } }, congAdmin.token), true);
await expect('Versammlungsadmin setzt zu viele Jahreszeiten', api('PATCH', `${CONG}${mask('yearly_meeting_times')}`, { fields: { yearly_meeting_times: { arrayValue: { values: Array.from({ length: 101 }, () => ({ stringValue: '2026|3|19:00|7|17:30' })) } } } }, congAdmin.token), false);
const horizon = (value) => api('PATCH', `${CONG}${mask('event_horizon')}`, { fields: { event_horizon: { stringValue: value } } }, congAdmin.token);
await expect('Versammlungsadmin setzt Zeitraum 30 Tage', horizon('30D'), true);
await expect('Versammlungsadmin setzt Zeitraum 365 Tage', horizon('365D'), true);
await expect('Versammlungsadmin setzt Zeitraum 24 Monate', horizon('24M'), true);
await expect('Versammlungsadmin setzt Zeitraum 366 Tage', horizon('366D'), false);
await expect('Versammlungsadmin setzt Zeitraum 25 Monate', horizon('25M'), false);
await expect('Versammlungsadmin setzt Zeitraum 0 Tage', horizon('0D'), false);
await expect('Versammlungsadmin setzt Zeitraum ohne Einheit', horizon('3'), false);
await expect('Versammlungsadmin löscht den Zeitraum', api('PATCH', `${CONG}${mask('event_horizon')}`, { fields: {} }, congAdmin.token), false);
await expect('Global Admin setzt den Zeitraum', api('PATCH', `${CONG}${mask('event_horizon')}`, { fields: { event_horizon: { stringValue: '1M' } } }, admin.token), false);
const hallAddress = (value, token = congAdmin.token) => api('PATCH', `${CONG}${mask('hall_address')}`, { fields: { hall_address: value } }, token);
await expect('Versammlungsadmin speichert die Saaladresse', hallAddress({ stringValue: 'Hauptstr. 1, 12345 Berlin' }), true);
await expect('Versammlungsadmin speichert eine Saaladresse mit 200 Zeichen', hallAddress({ stringValue: 'x'.repeat(200) }), true);
await expect('Saaladresse mit 201 Zeichen', hallAddress({ stringValue: 'x'.repeat(201) }), false);
await expect('Saaladresse keine Zeichenkette', hallAddress({ integerValue: '1' }), false);
await expect('Versammlungsadmin löscht die Saaladresse', api('PATCH', `${CONG}${mask('hall_address')}`, { fields: {} }, congAdmin.token), false);
await expect('Globaler Admin ändert die Saaladresse', hallAddress({ stringValue: 'Nebenstr. 2' }, admin.token), false);
await expect('Planer ändert die Saaladresse', hallAddress({ stringValue: 'Nebenstr. 2' }, planner.token), false);
await expect('Versammlungsadmin ändert fremdes Feld der eigenen Versammlung', api('PATCH', `${CONG}${mask('secret')}`, { fields: { secret: { stringValue: 'x' } } }, congAdmin.token), false);
await expect('Versammlungsadmin ändert Zeiten einer fremden Versammlung', api('PATCH', `${OTHER_CONG}${mask('midweek_meeting_time')}`, time('18:30'), congAdmin.token), false);
await expect('Versammlungsadmin löscht die eigene Versammlung', api('DELETE', CONG, undefined, congAdmin.token), false);
await expect('Planer ändert Zeiten der Versammlung', api('PATCH', `${CONG}${mask('midweek_meeting_time')}`, time('18:30'), planner.token), false);

// ---------- Admin changes the own member: role list yes (but never without the admin role), approval no ----------
const rolesMask = (uid) => `${CONG}/members/${uid}?updateMask.fieldPaths=roles`;
const rolesBody = (...roles) => ({ fields: { roles: { arrayValue: { values: roles.map((stringValue) => ({ stringValue })) } } } });
await expect('Admin ergänzt die eigene Planerrolle', api('PATCH', rolesMask(selfAdmin.uid), rolesBody('CONGREGATION_ADMIN', 'TALK_PLANNER'), selfAdmin.token), true);
await expect('Admin ergänzt die eigene Aufgabenplaner-Rolle', api('PATCH', rolesMask(selfAdmin.uid), rolesBody('CONGREGATION_ADMIN', 'TALK_PLANNER', 'TASK_PLANNER'), selfAdmin.token), true);
await expect('Admin entfernt die eigene Planerrolle', api('PATCH', rolesMask(selfAdmin.uid), rolesBody('CONGREGATION_ADMIN'), selfAdmin.token), true);
await expect('Admin entfernt die eigene Admin-Rolle', api('PATCH', rolesMask(selfAdmin.uid), rolesBody('TALK_PLANNER'), selfAdmin.token), false);
await expect('Admin leert die eigene Rollenliste', api('PATCH', rolesMask(selfAdmin.uid), rolesBody(), selfAdmin.token), false);
await expect('Admin ändert die eigene Freigabe', api('PATCH', `${CONG}/members/${selfAdmin.uid}?updateMask.fieldPaths=approved`, { fields: { approved: { booleanValue: false } } }, selfAdmin.token), false);
await expect('Rollenliste mit unbekannter Rolle', api('PATCH', rolesMask(selfAdmin.uid), rolesBody('CONGREGATION_ADMIN', 'BOSS'), selfAdmin.token), false);
await expect('Rollenliste mit doppelter Rolle', api('PATCH', rolesMask(selfAdmin.uid), rolesBody('CONGREGATION_ADMIN', 'CONGREGATION_ADMIN'), selfAdmin.token), false);
await expect('Admin vergibt einem Mitglied Rollen', api('PATCH', rolesMask(plain.uid), rolesBody('TASK_PLANNER'), congAdmin.token), true);
await expect('Admin nimmt einem Mitglied die Rollen wieder', api('PATCH', rolesMask(plain.uid), rolesBody(), congAdmin.token), true);
await expect('Admin nimmt einem anderen Admin die Admin-Rolle', api('PATCH', rolesMask(adminPlanner.uid), rolesBody('TALK_PLANNER'), congAdmin.token), true);
await api('PATCH', rolesMask(adminPlanner.uid), rolesBody('CONGREGATION_ADMIN', 'TALK_PLANNER'), owner);
await expect('Vortragsplaner vergibt sich eine Rolle', api('PATCH', rolesMask(planner.uid), rolesBody('TALK_PLANNER', 'CONGREGATION_ADMIN'), planner.token), false);
await expect('Mitglied ohne Rolle vergibt sich eine Rolle', api('PATCH', rolesMask(plain.uid), rolesBody('TASK_PLANNER'), plain.token), false);

// ---------- Own name: every member may change only first and last name in the own document ----------
const ownName = (uid, ...names) => `${CONG}/members/${uid}?${names.map((n) => `updateMask.fieldPaths=${n}`).join('&')}`;
const nameBody = (lastName, firstName) => ({ fields: { lastName: { stringValue: lastName }, firstName: { stringValue: firstName } } });
await expect('Mitglied ändert den eigenen Namen', api('PATCH', ownName(plain.uid, 'lastName', 'firstName'), nameBody('Muster', 'Max'), plain.token), true);
await expect('Mitglied ändert nur den eigenen Nachnamen', api('PATCH', ownName(plain.uid, 'lastName'), { fields: { lastName: { stringValue: 'Neu' } } }, plain.token), true);
await expect('Mitglied mit leerem Namen', api('PATCH', ownName(plain.uid, 'lastName', 'firstName'), nameBody('', ''), plain.token), true);
await expect('Mitglied mit zu langem Namen', api('PATCH', ownName(plain.uid, 'lastName', 'firstName'), nameBody('x'.repeat(101), 'Max'), plain.token), false);
await expect('Mitglied ändert den Namen eines anderen', api('PATCH', ownName(planner.uid, 'lastName', 'firstName'), nameBody('Fremd', 'Name'), plain.token), false);
await expect('Mitglied setzt zum Namen das Geschlecht', api('PATCH', ownName(plain.uid, 'lastName', 'gender'), { fields: { lastName: { stringValue: 'Muster' }, gender: { stringValue: 'MALE' } } }, plain.token), false);
await expect('Mitglied setzt Namen und Telefonnummer zusammen', api('PATCH', ownName(plain.uid, 'lastName', 'mobilePhone'), { fields: { lastName: { stringValue: 'Muster' }, mobilePhone: { stringValue: '0171' } } }, plain.token), true);
await expect('Mitglied ordnet sich selbst einer Familie zu', api('PATCH', ownName(plain.uid, 'familyHeadId', 'relationToHead'), { fields: { familyHeadId: { stringValue: 'head-uid' }, relationToHead: { stringValue: 'SPOUSE' } } }, plain.token), false);
await expect('Mitglied setzt sich als Redner', api('PATCH', ownName(plain.uid, 'isSpeaker'), { fields: { isSpeaker: { booleanValue: true } } }, plain.token), false);
await expect('Vortragsplaner ändert den eigenen Namen', api('PATCH', ownName(planner.uid, 'lastName', 'firstName'), nameBody('Planer', 'Paul'), planner.token), true);
await expect('Admin ändert den eigenen Namen', api('PATCH', ownName(adminPlanner.uid, 'lastName', 'firstName'), nameBody('Admin', 'Anna'), adminPlanner.token), true);

// ---------- Own phone numbers in the member document ----------
await expect('Mitglied ändert die eigenen Telefonnummern', api('PATCH', ownName(plain.uid, 'mobilePhone', 'landlinePhone'), { fields: { mobilePhone: { stringValue: '0170 123456' }, landlinePhone: { stringValue: '+49 (30) 1234-56' } } }, plain.token), true);
await expect('Mitglied mit ungültiger Telefonnummer', api('PATCH', ownName(plain.uid, 'mobilePhone'), { fields: { mobilePhone: { stringValue: '0170-abc' } } }, plain.token), false);
await expect('Mitglied ändert die Telefonnummer eines anderen', api('PATCH', ownName(planner.uid, 'mobilePhone'), { fields: { mobilePhone: { stringValue: '0170' } } }, plain.token), false);

// ---------- Own additional e-mail addresses in the member document ----------
const emailsBody = (...emails) => ({ fields: { emails: { arrayValue: { values: emails.map((stringValue) => ({ stringValue })) } } } });
await expect('Mitglied speichert drei E-Mail-Adressen', api('PATCH', ownName(plain.uid, 'emails'), emailsBody('a@b.de', 'c.d@e-f.org', 'x+y@z.com'), plain.token), true);
await expect('Mitglied speichert vier E-Mail-Adressen', api('PATCH', ownName(plain.uid, 'emails'), emailsBody('a@b.de', 'c@d.de', 'e@f.de', 'g@h.de'), plain.token), false);
await expect('Mitglied speichert ungültige E-Mail-Adresse', api('PATCH', ownName(plain.uid, 'emails'), emailsBody('keine-adresse'), plain.token), false);
await expect('Mitglied ändert die E-Mail-Adressen eines anderen', api('PATCH', ownName(planner.uid, 'emails'), emailsBody('a@b.de'), plain.token), false);
await expect('Mitglied ändert die Anmelde-E-Mail', api('PATCH', ownName(plain.uid, 'email'), { fields: { email: { stringValue: 'neu@b.de' } } }, plain.token), false);

// ---------- Own WhatsApp templates (members/{uid}/settings/messageTemplates) ----------
const templatesPath = (uid, id = 'messageTemplates') => `${CONG}/members/${uid}/settings/${id}`;
const putTemplates = (uid, templates, token, id) => api('PATCH', templatesPath(uid, id), fields({ templates }), token);
const tenTemplates = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map((i) => ({ name: 'V'.repeat(40), text: `Hallo {Vorname} ${i} `.padEnd(1000, 'x') }));
await expect('Mitglied speichert eine Vorlage', putTemplates(plain.uid, [{ name: 'Anfrage', text: 'Hallo {Vorname}' }], plain.token), true);
await expect('Mitglied speichert zehn Vorlagen in voller Länge', putTemplates(plain.uid, tenTemplates, plain.token), true);
await expect('Mitglied liest die eigenen Vorlagen', api('GET', templatesPath(plain.uid), undefined, plain.token), true);
await expect('Admin speichert die eigenen Vorlagen', putTemplates(adminPlanner.uid, [{ name: 'A', text: 'B' }], adminPlanner.token), true);
await expect('Mitglied speichert elf Vorlagen', putTemplates(plain.uid, [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11].map((i) => ({ name: `V${i}`, text: 'T' })), plain.token), false);
await expect('Mitglied speichert keine Vorlage', putTemplates(plain.uid, [], plain.token), false);
await expect('Vorlage ohne Text', putTemplates(plain.uid, [{ name: 'Anfrage', text: '' }], plain.token), false);
await expect('Vorlage mit zu langem Namen', putTemplates(plain.uid, [{ name: 'x'.repeat(41), text: 'T' }], plain.token), false);
await expect('Vorlage mit zu langem Text', putTemplates(plain.uid, [{ name: 'A', text: 'x'.repeat(1001) }], plain.token), false);
await expect('Vorlage mit Kalendertermin', putTemplates(plain.uid, [{ name: 'Erinnerung', text: 'Hallo', attachCalendar: true }, { name: 'Dank', text: 'Danke', attachCalendar: false }], plain.token), true);
await expect('Kalendertermin keine Wahrheitsangabe', putTemplates(plain.uid, [{ name: 'A', text: 'T', attachCalendar: 'ja' }], plain.token), false);
await expect('Vorlage mit Zusatzfeld', putTemplates(plain.uid, [{ name: 'A', text: 'T', isDefault: true }], plain.token), false);
await expect('Vorlagen-Dokument mit Zusatzfeld', api('PATCH', templatesPath(plain.uid), fields({ templates: [{ name: 'A', text: 'T' }], extra: 1 }), plain.token), false);
await expect('Anderes Einstellungs-Dokument', putTemplates(plain.uid, [{ name: 'A', text: 'T' }], plain.token, 'other'), false);
await expect('Mitglied ändert die Vorlagen eines anderen', putTemplates(planner.uid, [{ name: 'A', text: 'T' }], plain.token), false);
await expect('Mitglied liest die Vorlagen eines anderen', api('GET', templatesPath(planner.uid), undefined, plain.token), false);
await expect('Versammlungsadmin ändert die Vorlagen eines Mitglieds', putTemplates(plain.uid, [{ name: 'A', text: 'T' }], congAdmin.token), false);
await expect('Versammlungsadmin liest die Vorlagen eines Mitglieds', api('GET', templatesPath(plain.uid), undefined, congAdmin.token), false);

// ---------- Address and emergency contacts in the member document (ADR-0016) ----------
const ADDRESS_FIELDS = ['street', 'postalCode', 'city', 'emergencyContacts'];
const phonesValue = (phones) => ({ arrayValue: { values: phones.map((stringValue) => ({ stringValue })) } });
const emergency = (name, phone, relation, more = [], city = undefined) => ({ mapValue: { fields: { name: { stringValue: name }, phones: phonesValue([phone, ...more]), ...(relation === undefined ? {} : { relation: { stringValue: relation } }), ...(city === undefined ? {} : { city: { stringValue: city } }) } } });
const addressBody = (contacts, extra = {}) => ({ fields: { street: { stringValue: 'Hauptstr. 1' }, postalCode: { stringValue: '10115' }, city: { stringValue: 'Berlin' }, emergencyContacts: { arrayValue: { values: contacts } }, ...extra } });
const putAddress = (uid, body, token, fields = ADDRESS_FIELDS) => api('PATCH', ownName(uid, ...fields), body, token);
await expect('Mitglied speichert eigene Adresse und Notfallkontakte', putAddress(plain.uid, addressBody([emergency('Anna Muster', '0170 1', 'Ehefrau'), emergency('Ben Muster', '030 2')]), plain.token), true);
await expect('Notfallkontakt ist kein Eintrag mit Feldern', putAddress(plain.uid, addressBody([emergency('Anna Muster', '0170 1'), { stringValue: 'Ben Muster' }]), plain.token), false);
// Worst case for the limit of 1000 expressions per request: everything at its maximum.
const fullContacts = [1, 2, 3, 4, 5].map((i) => emergency(`Kontakt ${i}`, `0170 ${i}`, 'Ehefrau', [`030 ${i}`, `0201 ${i}`], 'x'.repeat(100)));
const fullExtras = { emails: { arrayValue: { values: ['a@b.de', 'c@d.de', 'e@f.de'].map((stringValue) => ({ stringValue })) } }, mobilePhone: { stringValue: '0170 123456' }, landlinePhone: { stringValue: '030 123456' } };
const fullFields = [...ADDRESS_FIELDS, 'emails', 'mobilePhone', 'landlinePhone'];
await expect('Mitglied speichert fünf Notfallkontakte mit je drei Nummern', putAddress(plain.uid, addressBody(fullContacts, fullExtras), plain.token, fullFields), true);
await expect('Admin speichert fünf Notfallkontakte mit je drei Nummern', putAddress(plain.uid, addressBody(fullContacts, fullExtras), congAdmin.token, fullFields), true);
await expect('Mitglied speichert sechs Notfallkontakte', putAddress(plain.uid, addressBody([1, 2, 3, 4, 5, 6].map((i) => emergency(`K${i}`, `0${i}`))), plain.token), false);
await expect('Notfallkontakt ohne Telefon', putAddress(plain.uid, addressBody([{ mapValue: { fields: { name: { stringValue: 'Anna' } } } }]), plain.token), false);
await expect('Notfallkontakt mit drei Telefonnummern', putAddress(plain.uid, addressBody([emergency('Anna', '0170 1', 'Ehefrau', ['030 2', '0201 3'])]), plain.token), true);
await expect('Notfallkontakt mit vier Telefonnummern', putAddress(plain.uid, addressBody([emergency('Anna', '0170 1', undefined, ['030 2', '0201 3', '089 4'])]), plain.token), false);
await expect('Notfallkontakt mit leerer Telefonliste', putAddress(plain.uid, addressBody([{ mapValue: { fields: { name: { stringValue: 'Anna' }, phones: phonesValue([]) } } }]), plain.token), false);
await expect('Notfallkontakt mit Ort', putAddress(plain.uid, addressBody([emergency('Anna', '0170 1', 'Ehefrau', [], 'Potsdam')]), plain.token), true);
await expect('Notfallkontakt mit zu langem Ort', putAddress(plain.uid, addressBody([emergency('Anna', '0170 1', 'Ehefrau', [], 'x'.repeat(101))]), plain.token), false);
await expect('Notfallkontakt mit Beziehung von 50 Zeichen', putAddress(plain.uid, addressBody([emergency('Anna', '0170 1', 'x'.repeat(50))]), plain.token), true);
await expect('Notfallkontakt mit zu langer Beziehung', putAddress(plain.uid, addressBody([emergency('Anna', '0170 1', 'x'.repeat(51))]), plain.token), false);
const emergencyRaw = (extra) => ({ mapValue: { fields: { name: { stringValue: 'Anna' }, phones: phonesValue(['0170 1']), ...extra } } });
await expect('Notfallkontakt mit Ort ohne Text', putAddress(plain.uid, addressBody([emergencyRaw({ city: { integerValue: '1' } })]), plain.token), false);
await expect('Notfallkontakt mit Beziehung ohne Text', putAddress(plain.uid, addressBody([emergencyRaw({ relation: { integerValue: '1' } })]), plain.token), false);
await expect('Notfallkontakt ohne Namen', putAddress(plain.uid, addressBody([emergency('', '0170')]), plain.token), false);
await expect('Notfallkontakt mit Zusatzfeld', putAddress(plain.uid, addressBody([{ mapValue: { fields: { name: { stringValue: 'Anna' }, phones: phonesValue(['0170']), email: { stringValue: 'a@b.de' } } } }]), plain.token), false);
await expect('Mitglied speichert ein unbekanntes Feld', putAddress(plain.uid, addressBody([], { iban: { stringValue: 'DE00' } }), plain.token, [...ADDRESS_FIELDS, 'iban']), false);
await expect('Adresse mit zu langer Postleitzahl', putAddress(plain.uid, addressBody([], { postalCode: { stringValue: '12345678901' } }), plain.token), false);
await expect('Mitglied ändert die Adresse eines anderen', putAddress(planner.uid, addressBody([]), plain.token), false);
await expect('Mitglied setzt sich zur Adresse als getauft', putAddress(plain.uid, addressBody([], { baptized: { booleanValue: true } }), plain.token, [...ADDRESS_FIELDS, 'baptized']), false);
await expect('Versammlungsadmin ändert Adresse und Notfallkontakte eines Mitglieds', putAddress(plain.uid, addressBody([emergency('Anna', '0170')]), congAdmin.token), true);
await expect('Vortragsplaner ändert die Adresse eines Mitglieds', putAddress(plain.uid, addressBody([]), planner.token), false);
await expect('Vortragsplaner liest ein Mitglied mit Adresse', api('GET', `${CONG}/members/${plain.uid}`, undefined, planner.token), true);
await expect('Mitglied ohne Rolle liest kein fremdes Mitglied', api('GET', `${CONG}/members/${planner.uid}`, undefined, plain.token), false);

// ---------- Planning only as talk planner: the congregation admin role alone is not enough ----------
await expect('Versammlungsadmin ohne Planerrolle schreibt Termin', putSlot('2026-11-08', base, congAdmin.token), false);
await expect('Versammlungsadmin ohne Planerrolle liest Termine', api('GET', SLOT, undefined, congAdmin.token), false);
await expect('Aufgabenplaner schreibt keinen Termin', putSlot('2026-11-08', base, taskPlanner.token), false);
await expect('Versammlungsadmin mit Vortragsplaner-Rolle schreibt Termin', putSlot('2026-11-08', base, adminPlanner.token), true);

// ---------- Self-registration: without roles and without the obsolete fields ----------
const registerFields = (email, extra = {}) => ({ email, displayName: 'n', approved: false, roles: [], hasAccount: true, demo: false, ...fullProfile, ...extra });
const registerBody = (email, extra = {}) => fields(registerFields(email, extra));
const newcomer = await signUpVerified('newcomer@test.de');
const newcomer2 = await signUpVerified('newcomer2@test.de');
const newcomer3 = await signUpVerified('newcomer3@test.de');
const newcomer5 = await signUpVerified('newcomer5@test.de');
const newcomer6 = await signUpVerified('newcomer6@test.de');
const newcomer7 = await signUpVerified('newcomer7@test.de');
const registerPath = (user) => `${CONG}/members/${user.uid}`;
await expect('Selbstregistrierung mit roles []', api('PATCH', registerPath(newcomer), registerBody('newcomer@test.de'), newcomer.token), true);
await expect('Selbstregistrierung mit Rolle', api('PATCH', registerPath(newcomer2), registerBody('newcomer2@test.de', { roles: ['CONGREGATION_ADMIN'] }), newcomer2.token), false);
await expect('Selbstregistrierung freigegeben', api('PATCH', registerPath(newcomer3), registerBody('newcomer3@test.de', { approved: true }), newcomer3.token), false);
await expect('Selbstregistrierung ohne roles', api('PATCH', registerPath(newcomer5), fields({ email: 'newcomer5@test.de', displayName: 'n', approved: false }), newcomer5.token), false);
await expect('Selbstregistrierung mit Vor- und Nachname', api('PATCH', registerPath(newcomer6), registerBody('newcomer6@test.de', { firstName: 'Max', lastName: 'Muster' }), newcomer6.token), true);
await expect('Selbstregistrierung mit Namen und anderen Profilangaben', api('PATCH', registerPath(newcomer7), registerBody('newcomer7@test.de', { firstName: 'Max', lastName: 'Muster', baptized: true }), newcomer7.token), false);
await expect('Selbstregistrierung mit fremder E-Mail-Adresse', api('PATCH', registerPath(newcomer5), registerBody('other@test.de'), newcomer5.token), false);
const unconfirmedNewcomer = await signUp('unconfirmednewcomer@test.de');
await expect('Selbstregistrierung ohne bestätigte E-Mail-Adresse', api('PATCH', registerPath(unconfirmedNewcomer), registerBody('unconfirmednewcomer@test.de'), unconfirmedNewcomer.token), false);


// ---------- Admin contacts: names of the admins, readable even before approval ----------
const pending = await signUp('pending@test.de');
await api('PATCH', `${CONG}/members/${pending.uid}`, memberDoc('pending@test.de', [], { displayName: 'p', approved: false }), owner);
const outsider = await signUp('outsider@test.de');
const namedAdmin = await signUp('named@test.de');
await api('PATCH', `${CONG}/members/${namedAdmin.uid}`, memberDoc('named@test.de', ['CONGREGATION_ADMIN'], { displayName: 'n', firstName: 'Anna', lastName: 'Admin' }), owner);
const CONTACTS = `${CONG}/adminContacts`;
const contact = (firstName, lastName) => fields({ firstName, lastName });
const putContact = (uid, data, token) => api('PATCH', `${CONTACTS}/${uid}`, data, token);
await expect('Admin-Kontakt passend zum Admin anlegen', putContact(namedAdmin.uid, contact('Anna', 'Admin'), namedAdmin.token), true);
await expect('Admin-Kontakt mit falschem Namen', putContact(namedAdmin.uid, contact('Anna', 'Andere'), namedAdmin.token), false);
await expect('Admin-Kontakt mit Zusatzfeld E-Mail', putContact(namedAdmin.uid, fields({ firstName: 'Anna', lastName: 'Admin', email: 'named@test.de' }), namedAdmin.token), false);
await expect('Admin-Kontakt für ein Mitglied, das kein Admin ist', putContact(plain.uid, contact('', ''), congAdmin.token), false);
await expect('Admin-Kontakt für einen Admin im neuen Format', putContact(selfAdmin.uid, contact('', ''), congAdmin.token), true);
await expect('Admin-Kontakt für eine nicht freigegebene Person', putContact(pending.uid, contact('', ''), congAdmin.token), false);
await expect('Admin-Kontakt ohne Namen eines Admins ohne Namen', putContact(congAdmin.uid, contact('', ''), congAdmin.token), true);
await expect('Admin-Kontakt von einem anderen Versammlungsadmin pflegen', putContact(namedAdmin.uid, contact('Anna', 'Admin'), congAdmin.token), true);
await expect('Admin-Kontakt von Global Admin pflegen', putContact(namedAdmin.uid, contact('Anna', 'Admin'), admin.token), false);
await expect('Admin-Kontakt schreiben ohne Freigabe', putContact(namedAdmin.uid, contact('Anna', 'Admin'), pending.token), false);
await expect('Admin-Kontakt schreiben als normales Mitglied', putContact(namedAdmin.uid, contact('Anna', 'Admin'), plain.token), false);
await expect('Admin-Kontakt lesen ohne Freigabe', api('GET', `${CONTACTS}/${namedAdmin.uid}`, undefined, pending.token), true);
await expect('Admin-Kontakte auflisten ohne Freigabe', api('GET', CONTACTS, undefined, pending.token), true);
await expect('Admin-Kontakt lesen als Freigegebener', api('GET', `${CONTACTS}/${namedAdmin.uid}`, undefined, plain.token), true);
await expect('Admin-Kontakt lesen ohne Mitglied der Versammlung', api('GET', `${CONTACTS}/${namedAdmin.uid}`, undefined, outsider.token), false);
await expect('Admin-Kontakt lesen ohne Anmeldung', api('GET', `${CONTACTS}/${namedAdmin.uid}`), false);
await expect('Admin-Kontakt lesen in einer fremden Versammlung', api('GET', `${OTHER_CONG}/adminContacts/${namedAdmin.uid}`, undefined, pending.token), false);
await expect('Nutzer ohne Freigabe liest weiterhin keine Mitglieder', api('GET', `${CONG}/members/${namedAdmin.uid}`, undefined, pending.token), false);
await expect('Nutzer ohne Freigabe listet keine Mitglieder', api('GET', `${CONG}/members`, undefined, pending.token), false);
await expect('Admin-Kontakt löschen ohne Freigabe', api('DELETE', `${CONTACTS}/${namedAdmin.uid}`, undefined, pending.token), false);
await expect('Admin-Kontakt eines anderen löschen ohne Freigabe', api('DELETE', `${CONTACTS}/${namedAdmin.uid}`, undefined, pending.token), false);
await expect('eigenen Admin-Kontakt löschen auch ohne Admin-Rolle', api('DELETE', `${CONTACTS}/${pending.uid}`, undefined, pending.token), true);
await expect('Admin-Kontakt löschen als Versammlungsadmin', api('DELETE', `${CONTACTS}/${namedAdmin.uid}`, undefined, congAdmin.token), true);


// ---------- Global admin without access to congregation data (ADR-0013) ----------
const approvedMask = '?updateMask.fieldPaths=approved';
const falseApproved = { fields: { approved: { booleanValue: false } } };
await expect('Global Admin liest ein Mitglied nicht', api('GET', `${MEMBERS}/${plain.uid}`, undefined, admin.token), false);
await expect('Global Admin ändert ein Mitglied nicht', api('PATCH', `${MEMBERS}/${plain.uid}${approvedMask}`, falseApproved, admin.token), false);
await expect('Global Admin löscht ein Mitglied nicht', api('DELETE', `${MEMBERS}/${plain.uid}`, undefined, admin.token), false);
await expect(
  'Global Admin erfasst keine Person ohne Konto',
  call('POST', `${FS}/${MEMBERS}`, fields({ email: null, displayName: null, approved: false, roles: [], hasAccount: false, demo: false, lastName: 'Muster', firstName: 'Lena' }), admin.token),
  false,
);
await expect('Global Admin plant keinen Termin', putSlot('2026-12-06', base, admin.token), false);
await expect('Global Admin liest keine Termine', api('GET', SLOT, undefined, admin.token), false);
await expect('Global Admin liest keine Vortragshistorie', api('GET', HIST, undefined, admin.token), false);
await expect('Global Admin liest kein Redner-Verzeichnis', api('GET', EXT_SPEAKERS, undefined, admin.token), false);
await expect('Global Admin legt keinen externen Redner an', post(EXT_SPEAKERS, validSpeaker, admin.token), false);
await expect('Global Admin liest weiter die Admin-Kontakte', api('GET', CONTACTS, undefined, admin.token), true);
await expect('Global Admin ändert den Namen der Versammlung nicht ohne Namensdokument', api('PATCH', `${CONG}${mask('name')}`, { fields: { name: { stringValue: 'Berlin-Mitte' } } }, admin.token), false);
await expect('Global Admin ändert den Namen der Versammlung samt Namensdokument', commit([
  { update: { name: `${DOCS}/${CONG}`, fields: { name: { stringValue: 'Berlin-Mitte' } } }, updateMask: { fieldPaths: ['name'] } },
  delDoc(`${CIRCUIT}/uniqueCongregationNames/berlin`),
  setDoc(`${CIRCUIT}/uniqueCongregationNames/berlin-mitte`, { congregationId: 'K' }),
], admin.token), true);
await expect('Global Admin ändert die Zeiten der Versammlung nicht', api('PATCH', `${CONG}${mask('midweek_meeting_time')}`, time('18:15'), admin.token), false);
await expect('Global Admin ändert ein fremdes Feld der Versammlung nicht', api('PATCH', `${CONG}${mask('secret')}`, { fields: { secret: { stringValue: 'x' } } }, admin.token), false);
const NEW_CONG = `${CIRCUIT}/congregation/NEW`;
const newCongregation = (name, uid, extra = {}) => fields({ name, createdBy: uid, ...fullMeeting, ...extra });
await expect('Global Admin legt eine Versammlung nicht ohne Namensdokument an', api('PATCH', NEW_CONG, newCongregation('Neu', admin.uid), admin.token), false);
await expect('Global Admin legt eine Versammlung mit Namensdokument an', commit([
  setDoc(NEW_CONG, { name: 'Neu', createdBy: admin.uid, ...fullMeeting }),
  setDoc(`${CIRCUIT}/uniqueCongregationNames/neu`, { congregationId: 'NEW' }),
], admin.token), true);
await expect('Global Admin löscht eine Versammlung nicht ohne ihr Namensdokument', api('DELETE', NEW_CONG, undefined, admin.token), false);
// A deleted congregation leaves a tombstone so that nobody can re-create its ID and inherit its members (CP-242).
const tombstone = (congId) => `${CIRCUIT}/deletedCongregations/${congId}`;
await expect('Global Admin löscht eine Versammlung ohne Grabstein', commit([
  delDoc(NEW_CONG),
  delDoc(`${CIRCUIT}/uniqueCongregationNames/neu`),
], admin.token), false);
await expect('Grabstein ohne Löschen der Versammlung', commit([setDoc(tombstone('NEW'), {})], admin.token), false);
await expect('Nicht-Admin legt Grabstein an', commit([
  delDoc(NEW_CONG),
  delDoc(`${CIRCUIT}/uniqueCongregationNames/neu`),
  setDoc(tombstone('NEW'), {}),
], plain.token), false);
await expect('Grabstein mit Feldern', commit([
  delDoc(NEW_CONG),
  delDoc(`${CIRCUIT}/uniqueCongregationNames/neu`),
  setDoc(tombstone('NEW'), { reason: 'x' }),
], admin.token), false);
await expect('Global Admin löscht eine Versammlung mit Grabstein', commit([
  delDoc(NEW_CONG),
  delDoc(`${CIRCUIT}/uniqueCongregationNames/neu`),
  setDoc(tombstone('NEW'), {}),
], admin.token), true);
await expect('Grabstein ist nicht lesbar', api('GET', tombstone('NEW'), undefined, admin.token), false);
await expect('Grabstein ändern', commit([setDoc(tombstone('NEW'), {})], admin.token), false);
await expect('Grabstein löschen', commit([delDoc(tombstone('NEW'))], admin.token), false);
await expect('Neuanlage unter der ID einer gelöschten Versammlung', commit([
  setDoc(NEW_CONG, { name: 'Wieder neu', createdBy: admin.uid, ...fullMeeting }),
  setDoc(`${CIRCUIT}/uniqueCongregationNames/wieder neu`, { congregationId: 'NEW' }),
], admin.token), false);
// The name document may be gone already (e.g. released by a rename); deleting still works with the tombstone.
await api('PATCH', `${CIRCUIT}/congregation/NONAMEDOC`, newCongregation('Ohne Namensdokument', admin.uid), owner);
await expect('Global Admin löscht eine Versammlung ohne Namensdokument mit Grabstein', commit([
  delDoc(`${CIRCUIT}/congregation/NONAMEDOC`),
  setDoc(tombstone('NONAMEDOC'), {}),
], admin.token), true);
await expect('Global Admin pflegt weiter die Kreise', api('PATCH', 'region/R2', fields({ name: 'Region 2' }), admin.token), true);
await expect('Normaler Nutzer pflegt keine Kreise', api('PATCH', 'region/R3', fields({ name: 'Region 3' }), plain.token), false);

// ---------- Organization tree: only the global admin, only known fields (CP-72) ----------
const ORG_UNITS = ['region/OR', 'region/OR/subregion/OS', 'region/OR/subregion/OS/branch/OB', 'region/OR/subregion/OS/branch/OB/country/OL'];
for (const unit of ORG_UNITS) {
  const level = unit.split('/').at(-2);
  await expect(`Global Admin legt ${level} an`, api('PATCH', unit, fields({ name: 'Neu' }), admin.token), true);
  await expect(`Global Admin benennt ${level} um`, api('PATCH', unit, fields({ name: 'Umbenannt' }), admin.token), true);
  await expect(`${level} ohne Namen`, api('PATCH', unit, fields({}), admin.token), false);
  await expect(`${level} mit leerem Namen`, api('PATCH', unit, fields({ name: '' }), admin.token), false);
  await expect(`${level} mit zu langem Namen`, api('PATCH', unit, fields({ name: 'x'.repeat(101) }), admin.token), false);
  await expect(`${level} mit Zusatzfeld`, api('PATCH', unit, fields({ name: 'Neu', extra: 'x' }), admin.token), false);
  await expect(`Versammlungsadmin legt keine ${level} an`, api('PATCH', unit, fields({ name: 'Neu' }), congAdmin.token), false);
  await expect(`Gast legt keine ${level} an`, api('PATCH', unit, fields({ name: 'Neu' })), false);
  await expect(`Gast liest ${level}`, api('GET', unit), true);
}
const ORG_CIRCUIT = 'region/OR/subregion/OS/branch/OB/country/OL/circuit/OC';
await expect('Global Admin legt einen Kreis an', api('PATCH', ORG_CIRCUIT, fields({ name: 'Kreis 1', overseer_name: 'Max Muster' }), admin.token), true);
await expect('Global Admin legt einen Kreis ohne Kreisaufseher an', api('PATCH', ORG_CIRCUIT, fields({ name: 'Kreis 1' }), admin.token), true);
await expect('Kreis ohne Namen', api('PATCH', ORG_CIRCUIT, fields({ overseer_name: 'Max' }), admin.token), false);
await expect('Kreis mit zu langem Kreisaufseher', api('PATCH', ORG_CIRCUIT, fields({ name: 'Kreis 1', overseer_name: 'x'.repeat(101) }), admin.token), false);
await expect('Kreis mit Zusatzfeld', api('PATCH', ORG_CIRCUIT, fields({ name: 'Kreis 1', number: '609a' }), admin.token), false);
await expect('Versammlungsadmin legt keinen Kreis an', api('PATCH', ORG_CIRCUIT, fields({ name: 'Kreis 1' }), congAdmin.token), false);
await expect('Versammlungsadmin löscht keinen Kreis', api('DELETE', ORG_CIRCUIT, undefined, congAdmin.token), false);
await expect('Versammlungsadmin löscht keine Region', api('DELETE', 'region/OR', undefined, congAdmin.token), false);
await expect('Global Admin löscht einen Kreis', api('DELETE', ORG_CIRCUIT, undefined, admin.token), true);
for (const unit of [...ORG_UNITS].reverse()) {
  await expect(`Global Admin löscht ${unit.split('/').at(-2)}`, api('DELETE', unit, undefined, admin.token), true);
}

// Double role: a global admin who is also talk planner of a congregation plans through that role.
const dualAdmin = await signUp('dualadmin@test.de');
await api('PATCH', `admins/${dualAdmin.uid}`, { fields: {} }, owner);
await api('PATCH', `${MEMBERS}/${dualAdmin.uid}`, memberDoc('dualadmin@test.de', ['TALK_PLANNER']), owner);
await expect('Global Admin mit Planerrolle plant über die Rolle', putSlot('2026-12-13', base, dualAdmin.token), true);
await expect('Global Admin mit Planerrolle liest Mitglieder über die Rolle', api('GET', MEMBERS, undefined, dualAdmin.token), true);
await expect('Global Admin mit Planerrolle ändert trotzdem kein Mitglied', api('PATCH', `${MEMBERS}/${plain.uid}${approvedMask}`, falseApproved, dualAdmin.token), false);
await expect('Global Admin mit Planerrolle pflegt weiter die Vortragsliste', api('PATCH', `${COUNTRY}/talkCatalog/77`, talk('Dual'), dualAdmin.token), true);


// ---------- Creating a congregation: the creator becomes admin, the name is unique per circuit ----------
const CIRCUIT_2 = 'region/R/subregion/S/branch/B/country/L/circuit/C2';
const creator = await signUpVerified('creator@test.de');
const unverified = await signUp('unverified@test.de');
const intruder = await signUpVerified('intruder@test.de');
const adminMember = (user, email, extra = {}) => ({
  ...fullProfile, email, displayName: 'Max Muster', approved: true, roles: ['CONGREGATION_ADMIN'], firstName: 'Max', lastName: 'Muster', hasAccount: true, demo: false, ...extra,
});
const createBatch = (circuit, congId, name, key, user, email, memberExtra = {}, congExtra = {}) => [
  setDoc(`${circuit}/congregation/${congId}`, { name, createdBy: user.uid, ...fullMeeting, ...congExtra }),
  setDoc(`${circuit}/uniqueCongregationNames/${key}`, { congregationId: congId }),
  setDoc(`${circuit}/congregation/${congId}/members/${user.uid}`, adminMember(user, email, memberExtra)),
];

await expect('Neue Versammlung mit Namensdokument und Admin-Mitglied', commit(createBatch(CIRCUIT, 'GRAFING', 'Grafing Süd', 'grafing süd', creator, 'creator@test.de'), creator.token), true);
await expect('Der Ersteller ist danach freigegebener Admin', api('GET', `${CIRCUIT}/congregation/GRAFING/members/${creator.uid}`, undefined, creator.token), true);
const { hall_address: _hall, ...meetingWithoutHall } = fullMeeting;
await expect('Neue Versammlung ohne Saaladresse', commit([
  setDoc(`${CIRCUIT}/congregation/NOHALL`, { name: 'Ohne Saal', createdBy: intruder.uid, ...meetingWithoutHall }),
  setDoc(`${CIRCUIT}/uniqueCongregationNames/ohne saal`, { congregationId: 'NOHALL' }),
  setDoc(`${CIRCUIT}/congregation/NOHALL/members/${intruder.uid}`, adminMember(intruder, 'intruder@test.de')),
], intruder.token), false);
await expect('Neue Versammlung mit Saaladresse als Zahl', commit(createBatch(CIRCUIT, 'HALLNUM', 'Saal Zahl', 'saal zahl', intruder, 'intruder@test.de', {}, { hall_address: 7 }), intruder.token), false);
await expect('Neue Versammlung ohne bestätigte E-Mail-Adresse', commit(createBatch(CIRCUIT, 'UNV', 'Unbestätigt', 'unbestätigt', unverified, 'unverified@test.de'), unverified.token), false);
await expect('Gleicher Name im selben Kreis (Groß-/Kleinschreibung egal)', commit(createBatch(CIRCUIT, 'DUP', 'GRAFING Süd', 'grafing süd', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Gleicher Name in einem anderen Kreis', commit(createBatch(CIRCUIT_2, 'GRAFING2', 'Grafing Süd', 'grafing süd', intruder, 'intruder@test.de'), intruder.token), true);
await expect('Versammlung ohne Namensdokument', commit([
  setDoc(`${CIRCUIT}/congregation/NONAME`, { name: 'Ohne Namensdokument', createdBy: intruder.uid, ...fullMeeting }),
], intruder.token), false);
await expect('Namensdokument mit falschem Schlüssel', commit(createBatch(CIRCUIT, 'WRONGKEY', 'Falscher Schlüssel', 'anderer name', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Versammlung mit fremdem createdBy', commit(createBatch(CIRCUIT, 'FOREIGN', 'Fremd', 'fremd', intruder, 'intruder@test.de', {}, { createdBy: creator.uid }), intruder.token), false);
// Only visible characters (CP-243): invisible look-alikes would make a visually identical copy of a congregation.
await expect('Versammlungsname mit Null-Breite-Zeichen', commit(createBatch(CIRCUIT, 'ZW', 'Muster\u200Bstadt', 'muster\u200Bstadt', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Versammlungsname mit geschütztem Leerzeichen', commit(createBatch(CIRCUIT, 'NBSP', 'Muster\u00A0stadt', 'muster\u00A0stadt', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Versammlungsname mit doppeltem Leerzeichen', commit(createBatch(CIRCUIT, 'DBL', 'Muster  Stadt', 'muster stadt', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Versammlungsname mit Leerzeichen am Rand', commit(createBatch(CIRCUIT, 'EDGE', ' Musterstadt', 'musterstadt', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Versammlungsname beginnt mit einem Satzzeichen', commit(createBatch(CIRCUIT, 'PUNCT', '-Grafing', '-grafing', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Versammlungsname mit Umlaut und Klammern', commit(createBatch(CIRCUIT, 'UML', 'Grafing-Süd (Nord)', 'grafing-süd (nord)', intruder, 'intruder@test.de'), intruder.token), true);
await expect('Versammlungsname mit Schrägstrich', commit(createBatch(CIRCUIT, 'SLASH', 'Nord/Süd', 'nord-süd', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Ersteller mit zusätzlicher Rolle', commit(createBatch(CIRCUIT, 'ROLES', 'Mit Rollen', 'mit rollen', intruder, 'intruder@test.de', { roles: ['CONGREGATION_ADMIN', 'TALK_PLANNER'] }), intruder.token), false);
await expect('Ersteller ohne Admin-Rolle als freigegebenes Mitglied', commit(createBatch(CIRCUIT, 'PLAIN', 'Ohne Admin', 'ohne admin', intruder, 'intruder@test.de', { roles: [] }), intruder.token), false);
await expect('Fremder macht sich zum Admin einer bestehenden Versammlung', api('PATCH', `${CIRCUIT}/congregation/GRAFING/members/${intruder.uid}`, fields(adminMember(intruder, 'intruder@test.de')), intruder.token), false);
await expect('Admin-Mitglied einer bestehenden Versammlung auch im Batch mit einer anderen Neuanlage', commit([
  ...createBatch(CIRCUIT, 'SECOND', 'Zweite', 'zweite', intruder, 'intruder@test.de'),
  setDoc(`${CIRCUIT}/congregation/GRAFING/members/${intruder.uid}`, adminMember(intruder, 'intruder@test.de')),
], intruder.token), false);

const renamed = (name) => ({ update: { name: `${DOCS}/${CIRCUIT}/congregation/GRAFING`, fields: { name: { stringValue: name } } }, updateMask: { fieldPaths: ['name'] } });
await expect('Admin benennt um ohne neues Namensdokument', commit([renamed('Grafing Nord')], creator.token), false);
await expect('Admin benennt um und nimmt einen vergebenen Namen', commit([
  renamed('Berlin-Mitte'), delDoc(`${CIRCUIT}/uniqueCongregationNames/grafing süd`), setDoc(`${CIRCUIT}/uniqueCongregationNames/berlin-mitte`, { congregationId: 'GRAFING' }),
], creator.token), false);
await expect('Admin gibt den Namen frei ohne umzubenennen', commit([delDoc(`${CIRCUIT}/uniqueCongregationNames/grafing süd`)], creator.token), false);
await expect('Admin benennt um und führt das Namensdokument mit', commit([
  renamed('Grafing Nord'), delDoc(`${CIRCUIT}/uniqueCongregationNames/grafing süd`), setDoc(`${CIRCUIT}/uniqueCongregationNames/grafing nord`, { congregationId: 'GRAFING' }),
], creator.token), true);
await expect('Der alte Name ist nach dem Umbenennen wieder frei', commit(createBatch(CIRCUIT, 'AGAIN', 'Grafing Süd', 'grafing süd', intruder, 'intruder@test.de'), intruder.token), true);
await expect('Namensdokumente sind ohne Anmeldung lesbar', api('GET', `${CIRCUIT}/uniqueCongregationNames/${encodeURIComponent('grafing nord')}`), true);

// ---------- Hardening (CP-123): only existing paths, complete documents, an admin stays admin ----------
const GHOST_CIRCUIT = 'region/R/subregion/S/branch/B/country/L/circuit/GHOST';
await expect('Versammlung in einem nicht existierenden Kreis', commit(createBatch(GHOST_CIRCUIT, 'G1', 'Geist', 'geist', intruder, 'intruder@test.de'), intruder.token), false);
await expect('Global Admin legt keine Versammlung in einem nicht existierenden Kreis an', commit([
  setDoc(`${GHOST_CIRCUIT}/congregation/G2`, { name: 'Geist 2', createdBy: admin.uid, ...fullMeeting }),
  setDoc(`${GHOST_CIRCUIT}/uniqueCongregationNames/geist 2`, { congregationId: 'G2' }),
], admin.token), false);
await expect('Versammlung ohne Zeitfelder', commit([
  setDoc(`${CIRCUIT}/congregation/NOTIMES`, { name: 'Ohne Zeiten', createdBy: intruder.uid }),
  setDoc(`${CIRCUIT}/uniqueCongregationNames/ohne zeiten`, { congregationId: 'NOTIMES' }),
  setDoc(`${CIRCUIT}/congregation/NOTIMES/members/${intruder.uid}`, adminMember(intruder, 'intruder@test.de')),
], intruder.token), false);
await expect('Versammlung mit ungültiger Uhrzeit', commit(createBatch(CIRCUIT, 'BADTIME', 'Falsche Zeit', 'falsche zeit', intruder, 'intruder@test.de', {}, { weekend_meeting_time: '25:61' }), intruder.token), false);
await expect('Versammlung mit ungültigem Wochentag', commit(createBatch(CIRCUIT, 'BADDAY', 'Falscher Tag', 'falscher tag', intruder, 'intruder@test.de', {}, { weekend_meeting_weekday: 0 }), intruder.token), false);

const ghostNewcomer = await signUpVerified('ghostnewcomer@test.de');
await expect('Selbstregistrierung in einer nicht existierenden Versammlung', api('PATCH', `${CIRCUIT}/congregation/NOPE/members/${ghostNewcomer.uid}`, registerBody('ghostnewcomer@test.de'), ghostNewcomer.token), false);
const incomplete = await signUpVerified('incomplete@test.de');
await expect('Selbstregistrierung ohne Profilfelder', api('PATCH', registerPath(incomplete), fields({ email: 'incomplete@test.de', displayName: 'n', approved: false, roles: [], hasAccount: true }), incomplete.token), false);
const noAccountFlag = await signUpVerified('noaccountflag@test.de');
const { hasAccount: _omitted, ...withoutHasAccount } = registerFields('noaccountflag@test.de');
await expect('Selbstregistrierung ohne hasAccount', api('PATCH', registerPath(noAccountFlag), fields(withoutHasAccount), noAccountFlag.token), false);
const noEmails = await signUpVerified('noemails@test.de');
const { emails: _noEmails, ...withoutEmails } = registerFields('noemails@test.de');
await expect('Selbstregistrierung ohne emails', api('PATCH', registerPath(noEmails), fields(withoutEmails), noEmails.token), false);

// Persons without an account: only the congregation admin, complete and without access.
const accountless = { email: null, displayName: null, hasAccount: false, approved: false, roles: [], demo: false, ...fullProfile, lastName: 'Muster', firstName: 'Lena' };
await expect('Versammlungsadmin erfasst eine Person ohne Konto', call('POST', `${FS}/${MEMBERS}`, fields(accountless), congAdmin.token), true);
await expect('Person ohne Konto mit Freigabe', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, approved: true }), congAdmin.token), false);
await expect('Person ohne Konto mit Rolle', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, roles: ['TALK_PLANNER'] }), congAdmin.token), false);
await expect('Person ohne Konto ohne Namen', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, lastName: '', firstName: '' }), congAdmin.token), false);
await expect('Vortragsplaner erfasst keine Person ohne Konto', call('POST', `${FS}/${MEMBERS}`, fields(accountless), planner.token), false);

// Talks of local speakers (CP-157): only for speakers, at most 200 numbers, the member does not maintain them.
const speakerless = { ...accountless, gender: 'MALE', baptized: true, appointment: 'ELDER' };
await expect('Redner ohne Dienstamt', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, appointment: 'NONE', isSpeaker: true }), congAdmin.token), false);
await expect('Dienstamt bei einer Schwester', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, gender: 'FEMALE' }), congAdmin.token), false);
await expect('Dienstamt ohne Taufe', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, baptized: false }), congAdmin.token), false);
await expect('Unbekanntes Geschlecht', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, gender: 'CHILD' }), congAdmin.token), false);
await expect('Altes Feld category', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, category: 'BROTHER' }), congAdmin.token), false);
// Families (CP-159): head and relation only together, only the admin maintains them.
await expect('Versammlungsadmin ordnet eine Person einer Familie zu', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, familyHeadId: 'head-uid', relationToHead: 'CHILD' }), congAdmin.token), true);
await expect('Familienoberhaupt ohne Beziehung', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, familyHeadId: 'head-uid' }), congAdmin.token), false);
await expect('Beziehung ohne Familienoberhaupt', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, relationToHead: 'SPOUSE' }), congAdmin.token), false);
await expect('Unbekannte Beziehung', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, familyHeadId: 'head-uid', relationToHead: 'COUSIN' }), congAdmin.token), false);
await expect('Leeres Familienoberhaupt', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, familyHeadId: '', relationToHead: 'SPOUSE' }), congAdmin.token), false);
await expect('Versammlungsadmin erfasst eine getaufte Schwester', call('POST', `${FS}/${MEMBERS}`, fields({ ...accountless, gender: 'FEMALE', baptized: true }), congAdmin.token), true);
await expect('Versammlungsadmin erfasst einen Redner mit Vorträgen', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, isSpeaker: true, talkNumbers: [12, 45] }), congAdmin.token), true);
await expect('Vorträge ohne Redner', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, talkNumbers: [12] }), congAdmin.token), false);
await expect('Mehr als 200 Vorträge', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, isSpeaker: true, talkNumbers: Array.from({ length: 201 }, (_, i) => i + 1) }), congAdmin.token), false);
await expect('Vorträge keine Liste', call('POST', `${FS}/${MEMBERS}`, fields({ ...speakerless, isSpeaker: true, talkNumbers: 12 }), congAdmin.token), false);
await expect('Mitglied setzt die eigenen Vorträge', api('PATCH', ownName(plain.uid, 'talkNumbers'), { fields: { talkNumbers: { arrayValue: { values: [{ integerValue: '12' }] } } } }, plain.token), false);

// Deleting: a member may leave, an admin may not delete the own document (else the congregation has no admin).
const leaver = await signUp('leaver@test.de');
const spare = await signUp('spare@test.de');
const lastAdmin = await signUp('lastadmin@test.de');
await api('PATCH', `${MEMBERS}/${leaver.uid}`, memberDoc('leaver@test.de', []), owner);
await api('PATCH', `${MEMBERS}/${spare.uid}`, memberDoc('spare@test.de', []), owner);
await api('PATCH', `${MEMBERS}/${lastAdmin.uid}`, memberDoc('lastadmin@test.de', ['CONGREGATION_ADMIN']), owner);
await expect('Admin löscht das eigene Mitgliedsdokument nicht', api('DELETE', `${MEMBERS}/${lastAdmin.uid}`, undefined, lastAdmin.token), false);
await expect('Mitglied verlässt die Versammlung', api('DELETE', `${MEMBERS}/${leaver.uid}`, undefined, leaver.token), true);
await expect('Mitglied löscht ein fremdes Mitglied nicht', api('DELETE', `${MEMBERS}/${spare.uid}`, undefined, plain.token), false);
await expect('Admin löscht ein anderes Mitglied', api('DELETE', `${MEMBERS}/${spare.uid}`, undefined, congAdmin.token), true);
await expect('Admin löscht einen anderen Admin', api('DELETE', `${MEMBERS}/${lastAdmin.uid}`, undefined, congAdmin.token), true);

// ---------- Global admin maintains the own contact data in the admin document (CP-125) ----------
const ADMIN_DOC = `admins/${admin.uid}`;
const adminProfile = { lastName: 'Admin', firstName: 'Anna', mobilePhone: '0170 123456', landlinePhone: '', emails: ['a@b.de'] };
const putAdminProfile = (uid, data, token) => api('PATCH', `admins/${uid}`, fields(data), token);
const withoutKey = (data, key) => Object.fromEntries(Object.entries(data).filter(([name]) => name !== key));
await expect('Global Admin pflegt die eigenen Kontaktdaten', putAdminProfile(admin.uid, adminProfile, admin.token), true);
await expect('Global Admin ändert die Kontaktdaten erneut', putAdminProfile(admin.uid, { ...adminProfile, lastName: 'Neu', emails: [] }, admin.token), true);
await expect('Kontaktdaten ohne E-Mail-Liste', putAdminProfile(admin.uid, withoutKey(adminProfile, 'emails'), admin.token), false);
await expect('Kontaktdaten ohne Namen', putAdminProfile(admin.uid, withoutKey(adminProfile, 'lastName'), admin.token), false);
await expect('Kontaktdaten mit Zusatzfeld', putAdminProfile(admin.uid, { ...adminProfile, role: 'x' }, admin.token), false);
await expect('Kontaktdaten mit Adresse', putAdminProfile(admin.uid, { ...adminProfile, street: 'Hauptstr. 1' }, admin.token), false);
await expect('Kontaktdaten mit ungültiger Telefonnummer', putAdminProfile(admin.uid, { ...adminProfile, mobilePhone: '0170-abc' }, admin.token), false);
await expect('Kontaktdaten mit zu langem Namen', putAdminProfile(admin.uid, { ...adminProfile, firstName: 'x'.repeat(101) }, admin.token), false);
await expect('Kontaktdaten mit ungültiger E-Mail-Adresse', putAdminProfile(admin.uid, { ...adminProfile, emails: ['keine-adresse'] }, admin.token), false);
await expect('Kontaktdaten mit vier E-Mail-Adressen', putAdminProfile(admin.uid, { ...adminProfile, emails: ['a@b.de', 'c@d.de', 'e@f.de', 'g@h.de'] }, admin.token), false);
await expect('Kontaktdaten mit Name als Zahl', putAdminProfile(admin.uid, { ...adminProfile, lastName: 5 }, admin.token), false);
await expect('Anderer Nutzer ändert die Kontaktdaten eines globalen Admins', putAdminProfile(admin.uid, adminProfile, plain.token), false);
await expect('Vortragsplaner ändert die Kontaktdaten eines globalen Admins', putAdminProfile(admin.uid, adminProfile, planner.token), false);
await expect('Global Admin ändert die Kontaktdaten eines anderen globalen Admins', putAdminProfile(dualAdmin.uid, adminProfile, admin.token), false);
await expect('Nutzer legt kein Admin-Dokument für sich an', putAdminProfile(plain.uid, adminProfile, plain.token), false);
await expect('Global Admin löscht das eigene Admin-Dokument nicht', api('DELETE', ADMIN_DOC, undefined, admin.token), false);
await expect('Global Admin liest das eigene Admin-Dokument', api('GET', ADMIN_DOC, undefined, admin.token), true);
await expect('Anderer Nutzer liest ein Admin-Dokument nicht', api('GET', ADMIN_DOC, undefined, plain.token), false);
await expect('Admin-Dokumente lassen sich nicht auflisten', api('GET', 'admins', undefined, admin.token), false);

// ---------- Minimum app version (CP-286, ADR-0056) ----------
const RELEASE_DOC = 'appConfig/release';
const requirement = { minVersion: '0.7.0', downloadUrl: 'https://1drv.ms/f/x' };
const putRelease = (data, token) => api('PATCH', RELEASE_DOC, fields(data), token);
await expect('Global Admin setzt die Mindestversion', putRelease(requirement, admin.token), true);
await expect('Global Admin ändert die Mindestversion', putRelease({ ...requirement, minVersion: '12.10.3' }, admin.token), true);
await expect('Mindestversion ist ohne Anmeldung lesbar', api('GET', RELEASE_DOC), true);
await expect('Mindestversion ohne Anmeldung setzen', putRelease(requirement), false);
await expect('Versammlungsadmin setzt die Mindestversion nicht', putRelease(requirement, congAdmin.token), false);
await expect('Mindestversion löschen', api('DELETE', RELEASE_DOC, undefined, admin.token), false);
await expect('App-Einstellungen lassen sich nicht auflisten', api('GET', 'appConfig', undefined, admin.token), false);
await expect('Andere App-Einstellung lesen', api('GET', 'appConfig/other', undefined, admin.token), false);
await expect('Andere App-Einstellung schreiben', api('PATCH', 'appConfig/other', fields(requirement), admin.token), false);
for (const minVersion of ['0.7', '0.7.0-dev', '1000.0.0', '', 7]) {
  await expect(`Mindestversion „${minVersion}“`, putRelease({ ...requirement, minVersion }, admin.token), false);
}
await expect('Download-Link mit http', putRelease({ ...requirement, downloadUrl: 'http://1drv.ms/f/x' }, admin.token), false);
await expect('Download-Link mit 500 Zeichen', putRelease({ ...requirement, downloadUrl: `https://${'x'.repeat(492)}` }, admin.token), true);
await expect('Download-Link mit 501 Zeichen', putRelease({ ...requirement, downloadUrl: `https://${'x'.repeat(493)}` }, admin.token), false);
await expect('Mindestversion ohne Download-Link', putRelease(withoutKey(requirement, 'downloadUrl'), admin.token), false);
await expect('Download-Link ohne Mindestversion', putRelease(withoutKey(requirement, 'minVersion'), admin.token), false);
await expect('Mindestversion mit Zusatzfeld', putRelease({ ...requirement, note: 'x' }, admin.token), false);

// ---------- Talk planning helper (CP-127, ADR-0023) ----------
const helper = await signUp('helper@test.de');
const pendingHelper = await signUp('pendinghelper@test.de');
const roleTarget = await signUp('roletarget@test.de');
const helperNewcomer = await signUpVerified('helpernewcomer@test.de');
await api('PATCH', `${MEMBERS}/${helper.uid}`, memberDoc('helper@test.de', ['TALK_HELPER']), owner);
await api('PATCH', `${MEMBERS}/${pendingHelper.uid}`, memberDoc('pendinghelper@test.de', ['TALK_HELPER'], { approved: false }), owner);
await api('PATCH', `${MEMBERS}/${roleTarget.uid}`, memberDoc('roletarget@test.de', []), owner);
const HELPER_SLOT = '2027-01-03';
await putSlot(HELPER_SLOT, { ...base, ...speaker });
const confirmedMask = `${SLOT}/${HELPER_SLOT}?updateMask.fieldPaths=confirmed`;
const confirmedBody = (value) => ({ fields: { confirmed: { booleanValue: value } } });
const slotMask = (...names) => `${SLOT}/${HELPER_SLOT}?${names.map((n) => `updateMask.fieldPaths=${n}`).join('&')}`;

await expect('Helfer liest einen Termin', api('GET', `${SLOT}/${HELPER_SLOT}`, undefined, helper.token), true);
await expect('Helfer pausiert keine Vorträge', putSettings('talkPlanning', { talkPauses: { 12: { from: null, to: null } } }, helper.token), false);
await expect('Helfer listet die Termine', api('GET', SLOT, undefined, helper.token), true);
await expect('Helfer liest die externen Kreise', api('GET', EXT_CIRCUITS, undefined, helper.token), true);
await expect('Helfer liest die externen Versammlungen', api('GET', EXT_CONGREGATIONS, undefined, helper.token), true);
await expect('Helfer liest die externen Redner', api('GET', EXT_SPEAKERS, undefined, helper.token), true);
await expect('Helfer liest keine talkHistory', api('GET', HIST, undefined, helper.token), false);
await expect('Helfer liest die Stichtage', api('GET', `${CONG}/settings/talkPlanning`, undefined, helper.token), true);
await expect('Helfer setzt keine Stichtage', api('PATCH', `${CONG}/settings/talkPlanning`, fields({ speakerFreeSince: null }), helper.token), false);
// Notice (CP-197): settings and images
const NOTICE = `${CONG}/settings/talkNotice`;
const noticeSettings = { title: 'Zusammenkünfte', colorSet: 'blue', defaultImageId: null };
const IMAGES = `${CONG}/noticeImages`;
const png = new Uint8Array([0x89, 0x50, 0x4e, 0x47]);
const putNotice = (data, token = planner.token) => api('PATCH', NOTICE, fields(data), token);
const putImage = (id, data, token = planner.token) => api('PATCH', `${IMAGES}/${id}`, fields(data), token);
await expect('Planer legt Aushang-Einstellungen an', putNotice(noticeSettings), true);
await expect('Planer ändert Aushang-Einstellungen', putNotice({ ...noticeSettings, colorSet: 'petrol', defaultImageId: 'img1' }), true);
await expect('Aushang-Titel leer', putNotice({ ...noticeSettings, title: '' }), false);
await expect('Aushang-Titel mit 121 Zeichen', putNotice({ ...noticeSettings, title: 'x'.repeat(121) }), false);
await expect('Aushang-Titel mit 120 Zeichen', putNotice({ ...noticeSettings, title: 'x'.repeat(120) }), true);
await expect('Aushang mit Zusatzfeld', putNotice({ ...noticeSettings, x: 'y' }), false);
await expect('Aushang ohne Farbschema', putNotice({ title: 'T', defaultImageId: null }), false);
await expect('Aushang mit unbekanntem Farbschema', putNotice({ ...noticeSettings, colorSet: 'pink' }), false);
await expect('Aushang mit leerer Bild-ID', putNotice({ ...noticeSettings, defaultImageId: '' }), false);
await expect('Helfer ändert Aushang-Einstellungen', putNotice(noticeSettings, helper.token), false);
await expect('Helfer liest Aushang-Einstellungen', api('GET', NOTICE, undefined, helper.token), true);
await expect('Fremder liest Aushang-Einstellungen nicht', api('GET', NOTICE, undefined, plain.token), false);
await expect('Planer löscht Aushang-Einstellungen nicht', api('DELETE', NOTICE, undefined, planner.token), false);
await expect('Planer legt Aushang-Bild an', putImage('img1', { name: 'Logo', png }), true);
await expect('Planer benennt Aushang-Bild um', putImage('img1', { name: 'Neu', png }), true);
await expect('Aushang-Bild ohne Namen', putImage('img2', { name: '', png }), false);
await expect('Aushang-Bild mit 61 Zeichen Namen', putImage('img2', { name: 'x'.repeat(61), png }), false);
await expect('Aushang-Bild mit Text statt Bytes', putImage('img2', { name: 'Logo', png: 'abc' }), false);
await expect('Aushang-Bild ohne Bytes', putImage('img2', { name: 'Logo', png: new Uint8Array([]) }), false);
await expect('Aushang-Bild mit genau 700000 Bytes', putImage('img700k', { name: 'Logo', png: new Uint8Array(700000) }), true);
await expect('Aushang-Bild mit zu großen Bytes', putImage('img2', { name: 'Logo', png: new Uint8Array(700001) }), false);
await expect('Aushang-Bild mit Zusatzfeld', putImage('img2', { name: 'Logo', png, x: 'y' }), false);
await expect('Helfer legt Aushang-Bild an', putImage('img3', { name: 'Logo', png }, helper.token), false);
await expect('Helfer liest Aushang-Bild', api('GET', `${IMAGES}/img1`, undefined, helper.token), true);
await expect('Fremder liest Aushang-Bild nicht', api('GET', `${IMAGES}/img1`, undefined, plain.token), false);
await expect('Helfer löscht Aushang-Bild nicht', api('DELETE', `${IMAGES}/img1`, undefined, helper.token), false);
await expect('Planer löscht Aushang-Bild', api('DELETE', `${IMAGES}/img1`, undefined, planner.token), true);
await expect('Helfer listet die Mitglieder', api('GET', MEMBERS, undefined, helper.token), true);
await expect('Helfer liest ein fremdes Mitglied', api('GET', `${MEMBERS}/${planner.uid}`, undefined, helper.token), true);

await expect('Helfer markiert den Redner als informiert', api('PATCH', confirmedMask, confirmedBody(true), helper.token), true);
await expect('Helfer nimmt die Markierung zurück', api('PATCH', confirmedMask, confirmedBody(false), helper.token), true);
await expect('Markierung ohne Bool', api('PATCH', confirmedMask, { fields: { confirmed: { stringValue: 'ja' } } }, helper.token), false);
await expect('Helfer ändert die Notiz', api('PATCH', slotMask('note'), { fields: { note: { stringValue: 'x' } } }, helper.token), false);
await expect('Helfer sagt den Vortrag ab', api('PATCH', slotMask('talkCancelled'), { fields: { talkCancelled: { booleanValue: true } } }, helper.token), false);
await expect('Helfer ändert Markierung und Notiz zusammen', api('PATCH', slotMask('confirmed', 'note'), { fields: { confirmed: { booleanValue: true }, note: { stringValue: 'x' } } }, helper.token), false);
await expect('Helfer ersetzt den ganzen Termin', putSlot(HELPER_SLOT, { ...base, ...speaker, note: 'x' }, helper.token), false);
await expect('Helfer legt einen Termin an', putSlot('2027-01-10', base, helper.token), false);
await expect('Helfer löscht einen Termin', api('DELETE', `${SLOT}/${HELPER_SLOT}`, undefined, helper.token), false);
await expect('Helfer legt einen externen Redner an', post(EXT_SPEAKERS, validSpeaker, helper.token), false);
await expect('Helfer ändert ein Mitglied', api('PATCH', `${MEMBERS}/${plain.uid}${approvedMask}`, falseApproved, helper.token), false);
await expect('Helfer vergibt sich eine Rolle', api('PATCH', rolesMask(helper.uid), rolesBody('TALK_HELPER', 'CONGREGATION_ADMIN'), helper.token), false);

await expect('Nicht freigegebener Helfer liest keine Termine', api('GET', SLOT, undefined, pendingHelper.token), false);
await expect('Nicht freigegebener Helfer markiert nicht', api('PATCH', confirmedMask, confirmedBody(true), pendingHelper.token), false);
await expect('Helfer liest die Termine einer anderen Versammlung nicht', api('GET', `${OTHER_CONG}/talkSchedule`, undefined, helper.token), false);
await expect('Mitglied ohne Rolle markiert nicht', api('PATCH', confirmedMask, confirmedBody(true), plain.token), false);
await expect('Aufgabenplaner markiert nicht', api('PATCH', confirmedMask, confirmedBody(true), taskPlanner.token), false);

await expect('Planer markiert den Redner als informiert', api('PATCH', confirmedMask, confirmedBody(true), planner.token), true);
await expect('Planer ersetzt weiter den ganzen Termin', putSlot(HELPER_SLOT, { ...base, ...speaker, note: 'Planer' }), true);

await expect('Admin vergibt die Helfer-Rolle', api('PATCH', rolesMask(roleTarget.uid), rolesBody('TALK_HELPER'), congAdmin.token), true);
await expect('Helfer-Rolle zusammen mit der Planerrolle', api('PATCH', rolesMask(roleTarget.uid), rolesBody('TALK_HELPER', 'TALK_PLANNER'), congAdmin.token), true);
await expect('Selbstregistrierung mit Helfer-Rolle', api('PATCH', registerPath(helperNewcomer), registerBody('helpernewcomer@test.de', { roles: ['TALK_HELPER'] }), helperNewcomer.token), false);

// ---------- Speaker requests (CP-188, ADR-0039) ----------
const REQ = `${CONG}/talkRequests`;
const attempt = (extra = {}) => ({ date: '2026-11-12', kind: 'CALL', result: 'NOT_REACHED', note: null, ...extra });
const requestDoc = (extra = {}) => ({
  createdOn: '2026-11-10',
  note: null,
  contactAttempts: [attempt()],
  speakerMemberId: null,
  speakerLastName: null,
  speakerFirstName: null,
  externalSpeakerId: null,
  speakerCongregation: null,
  talkNumber: null,
  talkTitle: null,
  remindOn: null,
  ...extra,
});
const putRequest = (id, data, token = planner.token) => api('PATCH', `${REQ}/${id}`, fields(data), token);

await expect('Planer legt Anfrage mit Tag an', putRequest('r1', requestDoc()), true);
await expect('Planer legt Anfrage ohne Tag an', putRequest('r2', requestDoc({ ...external, talkNumber: 12, talkTitle: 'x', note: 'Frühjahr' })), true);
await expect('Anfrage ohne Kontaktversuche', putRequest('r3', requestDoc({ contactAttempts: [] })), true);
await expect('Anfrage mit 20 Kontaktversuchen', putRequest('r3', requestDoc({ contactAttempts: Array(20).fill(attempt()) })), true);
await expect('Anfrage mit Erinnerung', putRequest('r3', requestDoc({ remindOn: '2026-12-20' })), true);
await expect('Erinnerung kein Datum', putRequest('r3', requestDoc({ remindOn: 'morgen' })), false);
await expect('Erinnerung als Zahl', putRequest('r3', requestDoc({ remindOn: 5 })), false);
await expect('Zurückgestellte Anfrage', putRequest('r3', requestDoc({ deferredOn: '2026-12-28' })), true);
await expect('Zurückgestellt kein Datum', putRequest('r3', requestDoc({ deferredOn: 'morgen' })), false);
await expect('Zurückgestellt als Zahl', putRequest('r3', requestDoc({ deferredOn: 5 })), false);
await expect('Kontaktversuche kein Array', putRequest('r3', requestDoc({ contactAttempts: 'x' })), false);
await expect('Anfrage mit 21 Kontaktversuchen', putRequest('r3', requestDoc({ contactAttempts: Array(21).fill(attempt()) })), false);
await expect('Kontaktversuch-Notiz 200 Zeichen', putRequest('r3', requestDoc({ contactAttempts: [attempt({ note: 'x'.repeat(200) })] })), true);
await expect('Anfrage-Notiz 501 Zeichen', putRequest('r3', requestDoc({ note: 'x'.repeat(501) })), false);
await expect('Anfrage ohne Anlagedatum', putRequest('r3', requestDoc({ createdOn: null })), false);
await expect('Anfrage mit unbekanntem Feld', putRequest('r3', requestDoc({ extra: 'x' })), false);
await expect('Anfrage mit ungültigem Redner', putRequest('r3', requestDoc({ speakerMemberId: 'm1' })), false);
await expect('Planer liest Anfragen', api('GET', REQ, undefined, planner.token), true);
await expect('Helfer liest Anfragen', api('GET', REQ, undefined, helper.token), true);
await expect('Helfer schreibt keine Anfrage', putRequest('r4', requestDoc(), helper.token), false);
await expect('Helfer löscht keine Anfrage', api('DELETE', `${REQ}/r1`, undefined, helper.token), false);
await expect('Mitglied liest keine Anfragen', api('GET', REQ, undefined, plain.token), false);
await expect('Mitglied liest keine einzelne Anfrage', api('GET', `${REQ}/r1`, undefined, plain.token), false);
await expect('Admin ohne Planerrolle liest keine Anfragen', api('GET', REQ, undefined, congAdmin.token), false);
await expect('Planer liest keine Anfragen einer anderen Versammlung', api('GET', `${OTHER_CONG}/talkRequests`, undefined, planner.token), false);

await expect('angefragter Termin mit Redner', putSlot('2027-02-07', { ...base, ...speaker, requestId: 'r1' }), true);
await expect('angefragter Termin ohne Vortrag, nur Redner frei eingetragen', putSlot('2027-02-14', { ...base, speakerLastName: 'Huber', speakerFirstName: '', requestId: 'r1' }), true);
await expect('angefragter Termin ohne Redner', putSlot('2027-02-21', { ...base, requestId: 'r1' }), false);
await expect('angefragter Termin, Vortrag entfällt', putSlot('2027-02-21', { ...base, ...speaker, talkCancelled: true, requestId: 'r1' }), false);
await expect('angefragter Termin informiert', putSlot('2027-02-21', { ...base, ...speaker, confirmed: true, requestId: 'r1' }), false);
await expect('Anfrage-ID leer', putSlot('2027-02-21', { ...base, ...speaker, requestId: '' }), false);
await expect('Termin verweist auf eine fehlende Anfrage', putSlot('2027-02-21', { ...base, ...speaker, requestId: 'missing' }), false);
await expect('Termin wechselt auf eine fehlende Anfrage', putSlot('2027-02-07', { ...base, ...speaker, requestId: 'missing' }), false);
await expect('Termin und neue Anfrage im selben Batch', commit([
  setDoc(`${SLOT}/2027-02-21`, { ...base, ...speaker, requestId: 'r5' }),
  setDoc(`${REQ}/r5`, requestDoc()),
], planner.token), true);
const requestedMask = `${SLOT}/2027-02-07?updateMask.fieldPaths=confirmed`;
await expect('Helfer markiert angefragten Termin nicht als informiert', api('PATCH', requestedMask, confirmedBody(true), helper.token), false);
await expect('Planer löscht Anfrage', api('DELETE', `${REQ}/r3`, undefined, planner.token), true);

// ---------- Special events (CP-160) ----------
const EVENTS = `${CONG}/events`;
const event = (audience, extra = {}) => fields({ title: 'Kongress', startDate: '2027-06-11', endDate: '2027-06-13', audience, ...extra });
const putEvent = (id, data, token = congAdmin.token) => api('PATCH', `${EVENTS}/${id}`, data, token);
// Query like the app: only events for the own groups.
const queryEvents = (groups, token, cong = CONG) => call('POST', `${FS}/${cong}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'events' }],
    where: { fieldFilter: { field: { fieldPath: 'audience' }, op: 'ARRAY_CONTAINS_ANY', value: enc(groups) } },
  },
}, token);
const elder = await signUp('elder@test.de');
await api('PATCH', `${MEMBERS}/${elder.uid}`, memberDoc('elder@test.de', [], { gender: 'MALE', baptized: true, appointment: 'ELDER' }), owner);
const sister = await signUp('sister@test.de');
await api('PATCH', `${MEMBERS}/${sister.uid}`, memberDoc('sister@test.de', [], { gender: 'FEMALE', baptized: true }), owner);

await expect('Admin legt ein Ereignis für alle an', putEvent('all', event(['ALL'])), true);
await expect('Admin legt ein Ereignis für Älteste an', putEvent('elders', event(['ELDERS'])), true);
await expect('Eintägiges Ereignis', putEvent('day', event(['SISTERS', 'BROTHERS'], { endDate: '2027-06-11' })), true);
await expect('Ende vor Beginn', putEvent('bad', event(['ALL'], { endDate: '2027-06-10' })), false);
await expect('Ohne Zielgruppe', putEvent('bad', event([])), false);
await expect('Unbekannte Zielgruppe', putEvent('bad', event(['CHILDREN'])), false);
await expect('Doppelte Zielgruppe', putEvent('bad', event(['ALL', 'ALL'])), false);
await expect('Leerer Titel', putEvent('bad', event(['ALL'], { title: '' })), false);
await expect('Ungültiges Datum', putEvent('bad', event(['ALL'], { startDate: '11.06.2027' })), false);
await expect('Zusätzliches Feld', putEvent('bad', event(['ALL'], { note: 'x' })), false);
await expect('Ereignis mit Ereignisart', putEvent('typed', event(['ALL'], { eventTypeId: 'kk' })), true);
await expect('Ereignis mit leerer Ereignisart', putEvent('bad', event(['ALL'], { eventTypeId: '' })), false);
await expect('Ereignis mit Ereignisart als Zahl', putEvent('bad', event(['ALL'], { eventTypeId: 7 })), false);
await expect('Planer legt kein Ereignis an', putEvent('p', event(['ALL']), planner.token), false);
await expect('Mitglied legt kein Ereignis an', putEvent('p', event(['ALL']), plain.token), false);
await expect('Mitglied löscht kein Ereignis', api('DELETE', `${EVENTS}/all`, undefined, plain.token), false);

await expect('Admin listet alle Ereignisse', api('GET', EVENTS, undefined, congAdmin.token), true);
await expect('Ältester fragt seine Ereignisse ab', queryEvents(['ALL', 'BROTHERS', 'ELDERS'], elder.token), true);
await expect('Ältester liest das Ereignis für Älteste', api('GET', `${EVENTS}/elders`, undefined, elder.token), true);
await expect('Schwester fragt ihre Ereignisse ab', queryEvents(['ALL', 'SISTERS'], sister.token), true);
await expect('Schwester liest das Ereignis für alle', api('GET', `${EVENTS}/all`, undefined, sister.token), true);
await expect('Schwester liest das Ereignis für Älteste nicht', api('GET', `${EVENTS}/elders`, undefined, sister.token), false);
await expect('Schwester fragt Ereignisse für Älteste ab', queryEvents(['ELDERS'], sister.token), false);
await expect('Schwester listet alle Ereignisse', api('GET', EVENTS, undefined, sister.token), false);
await expect('Nicht freigegebenes Mitglied fragt nicht ab', queryEvents(['ALL'], pending.token), false);
await expect('Fremde Versammlung fragt nicht ab', queryEvents(['ALL'], sister.token, OTHER_CONG), false);
await expect('Admin löscht ein Ereignis', api('DELETE', `${EVENTS}/day`, undefined, congAdmin.token), true);

// ---------- Event types of the congregation (ADR-0036) ----------
const TYPES = `${CONG}/eventTypes`;
const eventType = (extra = {}) => fields({ name: 'Kreiskongress', cancelsTalk: true, icon: 'ic_cp_arena_duo', ...extra });
const putType = (id, data, token = congAdmin.token) => api('PATCH', `${TYPES}/${id}`, data, token);

await expect('Admin legt eine Ereignisart an', putType('kk', eventType()), true);
await expect('Admin ändert eine Ereignisart', putType('kk', eventType({ icon: 'ic_cp_square' })), true);
await expect('Planer legt eine Ereignisart an (Import)', putType('dw', eventType({ name: 'Dienstwoche', cancelsTalk: false }), planner.token), true);
await expect('Planer ändert keine Ereignisart', putType('kk', eventType({ name: 'Anders' }), planner.token), false);
await expect('Planer löscht keine Ereignisart', api('DELETE', `${TYPES}/kk`, undefined, planner.token), false);
await expect('Mitglied legt keine Ereignisart an', putType('x', eventType(), plain.token), false);
await expect('Ereignisart ohne Icon', putType('bad', fields({ name: 'X', cancelsTalk: false })), false);
await expect('Ereignisart mit fremdem Icon-Namen', putType('bad', eventType({ icon: 'ic_launcher' })), false);
await expect('Ereignisart mit leerem Namen', putType('bad', eventType({ name: '' })), false);
await expect('Ereignisart mit zusätzlichem Feld', putType('bad', eventType({ note: 'x' })), false);
await expect('Mitglied liest die Ereignisarten', api('GET', TYPES, undefined, plain.token), true);
await expect('Nicht freigegebenes Mitglied liest keine Ereignisarten', api('GET', TYPES, undefined, pending.token), false);
await expect('Fremder liest keine Ereignisarten', api('GET', TYPES, undefined, outsider.token), false);
await expect('Admin löscht eine Ereignisart', api('DELETE', `${TYPES}/dw`, undefined, congAdmin.token), true);

// ---------- Notifications (CP-163, ADR-0035) ----------
const NOTES = `${CONG}/notifications`;
const note = (sender, extra = {}) => ({
  category: 'TALK_PLANNING', title: 'Redner informiert', body: 'Vortrag am 22.11.2026',
  audience: ['TALK_PLANNER', 'TALK_HELPER'], senderUid: sender.uid, ...extra,
});
// Like the app: a new document, `createdAt` as server time via a transform.
const sendNote = (id, data, token, { withTime = true, cong = CONG } = {}) => commit([{
  ...setDoc(`${cong}/notifications/${id}`, data),
  currentDocument: { exists: false },
  ...(withTime ? { updateTransforms: [{ fieldPath: 'createdAt', setToServerValue: 'REQUEST_TIME' }] } : {}),
}], token);
// Query like the app: only notifications for the own groups and roles.
const queryNotes = (audience, token) => call('POST', `${FS}/${CONG}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'notifications' }],
    where: { fieldFilter: { field: { fieldPath: 'audience' }, op: 'ARRAY_CONTAINS_ANY', value: enc(audience) } },
  },
}, token);

await expect('Helfer meldet „informiert“', sendNote('n1', note(helper), helper.token), true);
await expect('Planer meldet „informiert“', sendNote('n2', note(planner), planner.token), true);
await expect('Empfänger in anderer Reihenfolge', sendNote('n3', note(helper, { audience: ['TALK_HELPER', 'TALK_PLANNER'] }), helper.token), true);
await expect('Ohne Serverzeit', sendNote('bad', note(helper), helper.token, { withTime: false }), false);
await expect('Mit eigener Zeit', sendNote('bad', note(helper, { createdAt: '2026-11-22' }), helper.token, { withTime: false }), false);
await expect('Fremder Absender', sendNote('bad', note(planner), helper.token), false);
await expect('An alle statt an Planer und Helfer', sendNote('bad', note(helper, { audience: ['ALL'] }), helper.token), false);
await expect('Nur an die Planer', sendNote('bad', note(helper, { audience: ['TALK_PLANNER'] }), helper.token), false);
await expect('Doppelter Empfänger', sendNote('bad', note(helper, { audience: ['TALK_PLANNER', 'TALK_HELPER', 'TALK_HELPER'] }), helper.token), false);
await expect('Unbekannte Kategorie', sendNote('bad', note(helper, { category: 'ANNOUNCEMENT' }), helper.token), false);
await expect('Leerer Titel', sendNote('bad', note(helper, { title: '' }), helper.token), false);
await expect('Text zu lang', sendNote('bad', note(helper, { body: 'x'.repeat(501) }), helper.token), false);
await expect('Zusätzliches Feld', sendNote('bad', note(helper, { slot: '2026-11-22' }), helper.token), false);
await expect('Mitglied ohne Rolle meldet nicht', sendNote('bad', note(plain), plain.token), false);
await expect('Aufgabenplaner meldet nicht', sendNote('bad', note(taskPlanner), taskPlanner.token), false);
await expect('Nicht freigegebener Helfer meldet nicht', sendNote('bad', note(pendingHelper), pendingHelper.token), false);
await expect('Helfer meldet nicht in einer fremden Versammlung', sendNote('bad', note(helper), helper.token, { cong: OTHER_CONG }), false);
await expect('Helfer ändert keine Benachrichtigung', api('PATCH', `${NOTES}/n1`, fields(note(helper, { title: 'Anders' })), helper.token), false);
await expect('Helfer löscht keine Benachrichtigung', api('DELETE', `${NOTES}/n1`, undefined, helper.token), false);

await expect('Helfer fragt seine Benachrichtigungen ab', queryNotes(['ALL', 'TALK_HELPER'], helper.token), true);
// Exactly like the Android app (CP-164): filtered and sorted by time, at most 20.
await expect('Helfer fragt neue Benachrichtigungen ab', call('POST', `${FS}/${CONG}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'notifications' }],
    where: { compositeFilter: { op: 'AND', filters: [
      { fieldFilter: { field: { fieldPath: 'audience' }, op: 'ARRAY_CONTAINS_ANY', value: enc(['ALL', 'TALK_HELPER']) } },
      { fieldFilter: { field: { fieldPath: 'createdAt' }, op: 'GREATER_THAN', value: { timestampValue: '2020-01-01T00:00:00Z' } } },
    ] } },
    orderBy: [{ field: { fieldPath: 'createdAt' }, direction: 'ASCENDING' }],
    limit: 20,
  },
}, helper.token), true);
await expect('Planer liest eine Meldung des Helfers', api('GET', `${NOTES}/n1`, undefined, planner.token), true);
await expect('Schwester fragt ihre Benachrichtigungen ab', queryNotes(['ALL', 'SISTERS'], sister.token), true);
await expect('Schwester liest keine Meldung an Planer', api('GET', `${NOTES}/n1`, undefined, sister.token), false);
await expect('Schwester fragt Meldungen an Helfer ab', queryNotes(['TALK_HELPER'], sister.token), false);
await expect('Mitglied listet alle Benachrichtigungen', api('GET', NOTES, undefined, plain.token), false);
await expect('Nicht freigegebener Helfer fragt nicht ab', queryNotes(['TALK_HELPER'], pendingHelper.token), false);

// ---------- Announcements and the role "send notifications" (CP-165) ----------
const announcer = await signUp('announcer@test.de');
await api('PATCH', `${MEMBERS}/${announcer.uid}`, memberDoc('announcer@test.de', ['NOTIFICATION_SENDER']), owner);
const pendingAnnouncer = await signUp('pendingannouncer@test.de');
await api('PATCH', `${MEMBERS}/${pendingAnnouncer.uid}`, memberDoc('pendingannouncer@test.de', ['NOTIFICATION_SENDER'], { approved: false }), owner);
const announce = (sender, audience, extra = {}) =>
  note(sender, { category: 'ANNOUNCEMENT', title: 'Kongress', body: 'Bitte anmelden', audience, ...extra });

await expect('Admin vergibt die Rolle Benachrichtigungen senden', api('PATCH', rolesMask(roleTarget.uid), rolesBody('NOTIFICATION_SENDER'), congAdmin.token), true);
await expect('Selbstregistrierung mit der Rolle Benachrichtigungen senden', api('PATCH', registerPath(helperNewcomer), registerBody('helpernewcomer@test.de', { roles: ['NOTIFICATION_SENDER'] }), helperNewcomer.token), false);
await expect('Mitteilung an alle', sendNote('a1', announce(announcer, ['ALL']), announcer.token), true);
await expect('Mitteilung an Schwestern und Älteste', sendNote('a2', announce(announcer, ['SISTERS', 'ELDERS']), announcer.token), true);
await expect('Mitteilung an Aufgabenplaner', sendNote('a3', announce(announcer, ['TASK_PLANNER']), announcer.token), true);
await expect('Mitteilung an unbekannte Gruppe', sendNote('bad', announce(announcer, ['CHILDREN']), announcer.token), false);
await expect('Mitteilung ohne Empfänger', sendNote('bad', announce(announcer, []), announcer.token), false);
await expect('Mitteilung ohne Serverzeit', sendNote('bad', announce(announcer, ['ALL']), announcer.token, { withTime: false }), false);
await expect('Planer sendet keine Mitteilung', sendNote('bad', announce(planner, ['ALL']), planner.token), false);
await expect('Helfer sendet keine Mitteilung', sendNote('bad', announce(helper, ['ALL']), helper.token), false);
await expect('Admin ohne Rolle sendet keine Mitteilung', sendNote('bad', announce(congAdmin, ['ALL']), congAdmin.token), false);
await expect('Nicht freigegebener Sender sendet nicht', sendNote('bad', announce(pendingAnnouncer, ['ALL']), pendingAnnouncer.token), false);
await expect('Sender sendet nicht in einer fremden Versammlung', sendNote('bad', announce(announcer, ['ALL']), announcer.token, { cong: OTHER_CONG }), false);
await expect('Sender meldet nicht „informiert“', sendNote('bad', note(announcer), announcer.token), false);
await expect('Schwester liest die Mitteilung an alle', api('GET', `${NOTES}/a1`, undefined, sister.token), true);
await expect('Schwester liest die Mitteilung an Schwestern', api('GET', `${NOTES}/a2`, undefined, sister.token), true);
await expect('Mitglied liest keine Mitteilung an Aufgabenplaner', api('GET', `${NOTES}/a3`, undefined, plain.token), false);
await expect('Aufgabenplaner fragt mit seiner Rolle ab', queryNotes(['ALL', 'TASK_PLANNER'], taskPlanner.token), true);
await expect('Mitglied fragt mit fremder Rolle ab', queryNotes(['TASK_PLANNER'], plain.token), false);

// ---------- Cleaning up old notifications (CP-272): only the admin, only older than 30 days ----------
const daysAgo = (days) => new Date(Date.now() - days * 24 * 60 * 60 * 1000).toISOString();
const seedNote = (cong, id, days) => api('PATCH', `${cong}/notifications/${id}`, {
  fields: { ...fields(note(helper)).fields, createdAt: { timestampValue: daysAgo(days) } },
}, owner);
await seedNote(CONG, 'old1', 40);
await seedNote(CONG, 'old2', 40);
await seedNote(CONG, 'old3', 40);
await seedNote(CONG, 'young1', 5);
await seedNote(OTHER_CONG, 'old1', 40);
// Like the app: only by `createdAt` below the limit (31 days), at most 200.
const cleanupQuery = (token, cong = CONG) => call('POST', `${FS}/${cong}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'notifications' }],
    where: { fieldFilter: { field: { fieldPath: 'createdAt' }, op: 'LESS_THAN', value: { timestampValue: daysAgo(31) } } },
    limit: 200,
  },
}, token);

await expect('Admin fragt alte Benachrichtigungen ab', cleanupQuery(congAdmin.token), true);
await expect('Admin fragt nicht ohne Zeitgrenze ab', api('GET', NOTES, undefined, congAdmin.token), false);
await expect('Admin löscht eine alte Benachrichtigung', api('DELETE', `${NOTES}/old1`, undefined, congAdmin.token), true);
await expect('Admin löscht keine junge Benachrichtigung', api('DELETE', `${NOTES}/young1`, undefined, congAdmin.token), false);
await expect('Planer löscht keine alte Benachrichtigung', api('DELETE', `${NOTES}/old2`, undefined, planner.token), false);
await expect('Mitglied fragt alte Benachrichtigungen nicht ab', cleanupQuery(plain.token), false);
await expect('Mitglied löscht keine alte Benachrichtigung', api('DELETE', `${NOTES}/old2`, undefined, plain.token), false);
await expect('Admin fragt in einer fremden Versammlung nicht ab', cleanupQuery(congAdmin.token, OTHER_CONG), false);
await expect('Admin löscht nicht in einer fremden Versammlung', api('DELETE', `${OTHER_CONG}/notifications/old1`, undefined, congAdmin.token), false);

// ---------- Demo mode (CP-264, ADR-0051): read everything as with the roles, write nothing ----------
const demo = await signUp('demo@test.de');
await api('PATCH', `${CONG}/members/${demo.uid}`, memberDoc('demo@test.de', ['CONGREGATION_ADMIN', 'TALK_PLANNER', 'NOTIFICATION_SENDER'], { displayName: 'demo', demo: true }), owner);
const demoMask = (uid) => `${CONG}/members/${uid}?updateMask.fieldPaths=demo`;
const demoBody = (value) => fields({ demo: value });

await expect('Demo-Planer liest Termine', api('GET', SLOT, undefined, demo.token), true);
await expect('Demo-Planer liest Anfragen', api('GET', REQ, undefined, demo.token), true);
await expect('Demo-Admin liest die Mitglieder', api('GET', `${CONG}/members`, undefined, demo.token), true);
await expect('Demo-Planer schreibt keinen Termin', putSlot('2027-03-07', base, demo.token), false);
await expect('Demo-Planer löscht keinen Termin', api('DELETE', `${SLOT}/2027-02-07`, undefined, demo.token), false);
await expect('Demo-Planer schreibt keine Anfrage', putRequest('d1', requestDoc(), demo.token), false);
await expect('Demo-Planer löscht keine Anfrage', api('DELETE', `${REQ}/r1`, undefined, demo.token), false);
await expect('Demo-Planer ändert den Aushang nicht', putNotice(noticeSettings, demo.token), false);
await expect('Demo-Admin legt kein Ereignis an', putEvent('d1', event(['ALL']), demo.token), false);
await expect('Demo-Admin legt keine Ereignisart an', putType('d1', eventType(), demo.token), false);
await expect('Demo-Sender sendet keine Mitteilung', sendNote('d1', announce(demo, ['ALL']), demo.token), false);
await expect('Demo-Mitglied speichert keine Vorlage', putTemplates(demo.uid, [{ name: 'A', text: 'Hallo' }], demo.token), false);
await expect('Demo-Mitglied ändert das eigene Profil nicht', api('PATCH', `${CONG}/members/${demo.uid}?updateMask.fieldPaths=city`, fields({ city: 'Berlin' }), demo.token), false);
await expect('Demo-Admin gibt kein Mitglied frei', api('PATCH', `${CONG}/members/${plain.uid}?updateMask.fieldPaths=approved`, fields({ approved: false }), demo.token), false);
await expect('Demo-Admin schaltet keinen Demomodus', api('PATCH', demoMask(plain.uid), demoBody(true), demo.token), false);
await expect('Demo-Mitglied löscht sich nicht', api('DELETE', `${CONG}/members/${demo.uid}`, undefined, demo.token), false);
await expect('Demo-Admin löscht keine alte Benachrichtigung', api('DELETE', `${NOTES}/old3`, undefined, demo.token), false);

await expect('Admin schaltet ein Mitglied in den Demomodus', api('PATCH', demoMask(plain.uid), demoBody(true), congAdmin.token), true);
await expect('Admin schaltet den Demomodus wieder aus', api('PATCH', demoMask(plain.uid), demoBody(false), congAdmin.token), true);
await expect('Demomodus ist kein Wahrheitswert', api('PATCH', demoMask(plain.uid), demoBody('ja'), congAdmin.token), false);
await expect('Admin schaltet den eigenen Demomodus nicht', api('PATCH', demoMask(selfAdmin.uid), demoBody(true), selfAdmin.token), false);
await expect('Mitglied schaltet den eigenen Demomodus nicht', api('PATCH', demoMask(plain.uid), demoBody(true), plain.token), false);
const demoNewcomer = await signUpVerified('demonewcomer@test.de');
await expect('Selbstregistrierung im Demomodus', api('PATCH', registerPath(demoNewcomer), registerBody('demonewcomer@test.de', { demo: true }), demoNewcomer.token), false);
await expect('Selbstregistrierung ohne Demo-Feld', api('PATCH', registerPath(demoNewcomer), fields(Object.fromEntries(Object.entries(registerFields('demonewcomer@test.de')).filter(([key]) => key !== 'demo'))), demoNewcomer.token), false);

// ---------- Service groups (CP-285, ADR-0055): leaders and assistants read only their own group ----------
const GROUPS = `${CONG}/serviceGroups`;
const seedMember = async (email, extra, cong = CONG) => {
  const user = await signUp(email);
  await api('PATCH', `${cong}/members/${user.uid}`, memberDoc(email, [], extra), owner);
  return user;
};
const leader = await seedMember('leader@test.de', { serviceGroupId: 'g1', serviceGroupRole: 'LEADER' });
const assistant = await seedMember('assistant@test.de', { serviceGroupId: 'g1', serviceGroupRole: 'ASSISTANT' });
const pendingLeader = await seedMember('pendingleader@test.de', { approved: false, serviceGroupId: 'g1', serviceGroupRole: 'LEADER' });
const inGroup1 = await seedMember('ingroup1@test.de', { serviceGroupId: 'g1' });
const inGroup2 = await seedMember('ingroup2@test.de', { serviceGroupId: 'g2' });
const foreignLeader = await seedMember('foreignleader@test.de', { serviceGroupId: 'g1', serviceGroupRole: 'LEADER' }, OTHER_CONG);
// Query like the app: equality filter on the group.
const queryGroup = (id, token) => call('POST', `${FS}/${CONG}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId: 'members' }],
    where: { fieldFilter: { field: { fieldPath: 'serviceGroupId' }, op: 'EQUAL', value: enc(id) } },
  },
}, token);
const getMember = (uid, token) => api('GET', `${MEMBERS}/${uid}`, undefined, token);

await expect('Gruppenleiter fragt seine Gruppe ab', queryGroup('g1', leader.token), true);
await expect('Helfer fragt seine Gruppe ab', queryGroup('g1', assistant.token), true);
await expect('Gruppenleiter liest ein Mitglied seiner Gruppe', getMember(inGroup1.uid, leader.token), true);
await expect('Gruppenleiter fragt eine fremde Gruppe ab', queryGroup('g2', leader.token), false);
await expect('Gruppenleiter fragt Mitglieder ohne Gruppe ab', queryGroup(null, leader.token), false);
await expect('Gruppenleiter liest ein Mitglied einer fremden Gruppe', getMember(inGroup2.uid, leader.token), false);
await expect('Gruppenleiter listet alle Mitglieder', api('GET', MEMBERS, undefined, leader.token), false);
await expect('Gruppenleiter liest ein Mitglied ohne Gruppe', getMember(planner.uid, leader.token), false);
await expect('Nicht freigegebener Gruppenleiter fragt seine Gruppe ab', queryGroup('g1', pendingLeader.token), false);
await expect('Mitglied ohne Aufgabe fragt seine Gruppe ab', queryGroup('g1', inGroup1.token), false);
await expect('Mitglied ohne Gruppe liest ein Mitglied ohne Gruppe', getMember(planner.uid, plain.token), false);
await expect('Gruppenleiter einer anderen Versammlung fragt die Gruppe ab', queryGroup('g1', foreignLeader.token), false);
await expect('Gruppenleiter ändert ein Mitglied seiner Gruppe', api('PATCH', ownName(inGroup1.uid, 'city'), fields({ city: 'Berlin' }), leader.token), false);

const putAssignment = (uid, id, role, token) => api('PATCH', ownName(uid, 'serviceGroupId', 'serviceGroupRole'), fields({ serviceGroupId: id, serviceGroupRole: role }), token);
await expect('Mitglied setzt die eigene Gruppe', putAssignment(plain.uid, 'g1', null, plain.token), false);
await expect('Mitglied setzt die eigene Aufgabe', putAssignment(inGroup1.uid, 'g1', 'LEADER', inGroup1.token), false);
await expect('Gruppenleiter wechselt selbst die Gruppe', putAssignment(leader.uid, 'g2', 'LEADER', leader.token), false);
const groupNewcomer = await signUpVerified('groupnewcomer@test.de');
await expect('Selbstregistrierung mit Gruppe', api('PATCH', registerPath(groupNewcomer), registerBody('groupnewcomer@test.de', { serviceGroupId: 'g1' }), groupNewcomer.token), false);
await expect('Selbstregistrierung mit Aufgabe', api('PATCH', registerPath(groupNewcomer), registerBody('groupnewcomer@test.de', { serviceGroupId: 'g1', serviceGroupRole: 'LEADER' }), groupNewcomer.token), false);
await expect('Admin setzt eine Gruppe ohne Aufgabe', putAssignment(inGroup2.uid, 'g2', null, congAdmin.token), true);
await expect('Admin setzt eine Gruppe mit Aufgabe', putAssignment(inGroup2.uid, 'g2', 'ASSISTANT', congAdmin.token), true);
await expect('Admin entfernt Gruppe und Aufgabe', putAssignment(inGroup2.uid, null, null, congAdmin.token), true);
await expect('Aufgabe ohne Gruppe', putAssignment(inGroup2.uid, null, 'LEADER', congAdmin.token), false);
await expect('Unbekannte Aufgabe', putAssignment(inGroup2.uid, 'g2', 'CAPTAIN', congAdmin.token), false);
await expect('Leere Gruppen-ID', putAssignment(inGroup2.uid, '', null, congAdmin.token), false);

// Worst case for the limit of 1000 expressions per request: the largest profile with family, group and task.
const largestProfile = {
  ...addressBody(fullContacts, fullExtras).fields,
  ...fields({
    lastName: 'x'.repeat(100), firstName: 'x'.repeat(100), gender: 'MALE', baptized: true, appointment: 'ELDER',
    isSpeaker: true, talkNumbers: Array.from({ length: 200 }, (_, i) => i + 1), familyHeadId: 'head-uid',
    relationToHead: 'OTHER', serviceGroupId: 'g3', serviceGroupRole: 'LEADER',
  }).fields,
};
const putLargest = (uid, token) => api('PATCH', ownName(uid, ...Object.keys(largestProfile)), { fields: largestProfile }, token);
const allRoles = ['CONGREGATION_ADMIN', 'TALK_PLANNER', 'TALK_HELPER', 'TASK_PLANNER', 'NOTIFICATION_SENDER'];
const largest = await seedMember('largest@test.de', { roles: allRoles });
const largestOther = await seedMember('largestother@test.de', { roles: allRoles });
await expect('Admin speichert das größte Profil eines anderen', putLargest(largestOther.uid, largest.token), true);
await expect('Admin speichert das eigene größte Profil', putLargest(largest.uid, largest.token), true);
const largestPerson = { fields: { ...fields(accountless).fields, ...largestProfile } };
await expect('Admin erfasst eine Person ohne Konto mit dem größten Profil', api('PATCH', `${MEMBERS}/largestperson`, largestPerson, largest.token), true);
await expect('Admin speichert das größte Profil einer Person ohne Konto', putLargest('largestperson', largest.token), true);

const putGroup = (id, data, token = congAdmin.token) => api('PATCH', `${GROUPS}/${id}`, fields(data), token);
await expect('Admin legt eine Dienstgruppe an', putGroup('g1', { name: 'Gruppe Nord' }), true);
await expect('Admin legt eine zweite Dienstgruppe an', putGroup('g2', { name: 'x'.repeat(40) }), true);
await expect('Admin ändert eine Dienstgruppe', putGroup('g2', { name: 'Gruppe Süd' }), true);
await expect('Admin listet die Dienstgruppen', api('GET', GROUPS, undefined, congAdmin.token), true);
await expect('Dienstgruppe mit leerem Namen', putGroup('bad', { name: '' }), false);
await expect('Dienstgruppe mit 41 Zeichen', putGroup('bad', { name: 'x'.repeat(41) }), false);
await expect('Dienstgruppe mit Zusatzfeld', putGroup('bad', { name: 'A', leader: 'x' }), false);
await expect('Dienstgruppe ohne Namen', putGroup('bad', {}), false);
await expect('Demo-Admin erfasst keine Person ohne Konto', call('POST', `${FS}/${MEMBERS}`, fields(accountless), demo.token), false);
await expect('Demo-Admin legt keine Dienstgruppe an', putGroup('bad', { name: 'A' }, demo.token), false);
await expect('Demo-Admin löscht keine Dienstgruppe', api('DELETE', `${GROUPS}/g2`, undefined, demo.token), false);
await expect('Planer legt keine Dienstgruppe an', putGroup('bad', { name: 'A' }, planner.token), false);
await expect('Gruppenleiter ändert seine Dienstgruppe nicht', putGroup('g1', { name: 'A' }, leader.token), false);
await expect('Gruppenleiter löscht seine Dienstgruppe nicht', api('DELETE', `${GROUPS}/g1`, undefined, leader.token), false);
await expect('Gruppenleiter liest seine Dienstgruppe', api('GET', `${GROUPS}/g1`, undefined, leader.token), true);
await expect('Helfer liest seine Dienstgruppe', api('GET', `${GROUPS}/g1`, undefined, assistant.token), true);
await expect('Gruppenleiter liest eine fremde Dienstgruppe', api('GET', `${GROUPS}/g2`, undefined, leader.token), false);
await expect('Gruppenleiter listet die Dienstgruppen', api('GET', GROUPS, undefined, leader.token), false);
await expect('Mitglied ohne Aufgabe liest seine Dienstgruppe', api('GET', `${GROUPS}/g1`, undefined, inGroup1.token), false);
await expect('Admin löscht eine Dienstgruppe', api('DELETE', `${GROUPS}/g2`, undefined, congAdmin.token), true);

// ---------- Absences (CP-304, ADR-0060) ----------
const ABSENCES = `${CONG}/absences`;
const absence = (memberId, extra = {}) => ({ memberId, from: '2027-01-03', to: '2027-01-05', ...extra });
const putAbsence = (id, data, token) => api('PATCH', `${ABSENCES}/${id}`, fields(data), token);
const queryBy = (collectionId, field, value, token) => call('POST', `${FS}/${CONG}:runQuery`, {
  structuredQuery: {
    from: [{ collectionId }],
    where: { fieldFilter: { field: { fieldPath: field }, op: 'EQUAL', value: enc(value) } },
  },
}, token);

await expect('Mitglied trägt die eigene Abwesenheit ein', putAbsence('own', absence(plain.uid), plain.token), true);
await expect('Mitglied trägt keine fremde Abwesenheit ein', putAbsence('bad', absence(planner.uid), plain.token), false);
await expect('Helfer trägt keine fremde Abwesenheit ein', putAbsence('bad', absence(plain.uid), helper.token), false);
await expect('Nicht freigegebenes Mitglied trägt nichts ein', putAbsence('bad', absence(pendingHelper.uid), pendingHelper.token), false);
await expect('Versammlungsadmin trägt für andere ein', putAbsence('byAdmin', absence(plain.uid), congAdmin.token), true);
await expect('Vortragsplaner trägt für andere ein', putAbsence('byPlanner', absence('person'), planner.token), true);
await expect('Aufgabenplaner trägt für andere ein', putAbsence('byTaskPlanner', absence('person'), taskPlanner.token), true);
await expect('Demo-Admin trägt nichts ein', putAbsence('bad', absence(plain.uid), demo.token), false);
await expect('Abwesenheit mit Ende vor Anfang', putAbsence('bad', absence(plain.uid, { to: '2027-01-02' }), plain.token), false);
await expect('Abwesenheit mit ungültigem Datum', putAbsence('bad', absence(plain.uid, { from: '3.1.2027' }), plain.token), false);
await expect('Abwesenheit mit Zusatzfeld', putAbsence('bad', absence(plain.uid, { reason: 'x' }), plain.token), false);
await expect('Abwesenheit ohne Mitglied', putAbsence('bad', { from: '2027-01-03', to: '2027-01-05' }, congAdmin.token), false);
await expect('Abwesenheit wird nie geändert', putAbsence('own', absence(plain.uid, { to: '2027-01-09' }), plain.token), false);
await expect('Mitglied fragt die eigenen Abwesenheiten ab', queryBy('absences', 'memberId', plain.uid, plain.token), true);
await expect('Mitglied listet nicht alle Abwesenheiten', api('GET', ABSENCES, undefined, plain.token), false);
await expect('Helfer listet die Abwesenheiten', api('GET', ABSENCES, undefined, helper.token), true);
await expect('Fremder liest keine Abwesenheiten', api('GET', ABSENCES, undefined, outsider.token), false);
await expect('Mitglied löscht keine fremde Abwesenheit', api('DELETE', `${ABSENCES}/byPlanner`, undefined, plain.token), false);
await expect('Mitglied löscht die eigene Abwesenheit', api('DELETE', `${ABSENCES}/own`, undefined, plain.token), true);
await expect('Admin löscht eine fremde Abwesenheit', api('DELETE', `${ABSENCES}/byPlanner`, undefined, congAdmin.token), true);

await api('PATCH', `${SLOT}/2027-01-03`, fields({ ...base, speakerMemberId: plain.uid, speakerLastName: 'P', speakerFirstName: '' }), owner);
await api('PATCH', `${SLOT}/2027-01-10`, fields({ ...base, chairmanMemberId: plain.uid, chairmanLastName: 'P', chairmanFirstName: '' }), owner);
for (const field of ['speakerMemberId', 'chairmanMemberId']) {
  const query = (value, token) => queryBy('talkSchedule', field, value, token);
  await expect(`Mitglied fragt eigene Einteilungen ab (${field})`, query(plain.uid, plain.token), true);
  await expect(`Admin fragt Einteilungen eines Mitglieds ab (${field})`, query(plain.uid, congAdmin.token), true);
  await expect(`Aufgabenplaner fragt Einteilungen eines Mitglieds ab (${field})`, query(plain.uid, taskPlanner.token), true);
  await expect(`Mitglied fragt keine fremden Einteilungen ab (${field})`, query(planner.uid, plain.token), false);
  await expect(`Fremder fragt keine Einteilungen ab (${field})`, query(plain.uid, outsider.token), false);
}
await expect('Mitglied listet nicht den ganzen Plan', api('GET', SLOT, undefined, plain.token), false);
await expect('Aufgabenplaner listet nicht den ganzen Plan', api('GET', SLOT, undefined, taskPlanner.token), false);

console.log(`${count} checks, ${failures.length} failures`);
failures.forEach((failure) => console.log(`FAILURE: ${failure}`));
process.exitCode = failures.length === 0 ? 0 : 1;
