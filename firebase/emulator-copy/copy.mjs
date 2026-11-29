// Copies all Firestore documents and Auth users of the cloud project into the running local emulators.
// See README.md for usage and the service account key.
import { cpSync, existsSync, readFileSync } from 'node:fs'
import { initializeApp, cert } from 'firebase-admin/app'
import { getFirestore, DocumentReference } from 'firebase-admin/firestore'
import { getAuth } from 'firebase-admin/auth'
import { PROJECT, arg, resolveKey, remapRefs, toEmulatorUser, hasPassword } from './lib.mjs'

const FS_HOST = process.env.FIRESTORE_EMULATOR_HOST ?? '127.0.0.1:8080'
const AUTH_HOST = process.env.FIREBASE_AUTH_EMULATOR_HOST ?? '127.0.0.1:9099'
const OWNER = { Authorization: 'Bearer owner', 'Content-Type': 'application/json' }

const keyPath = resolveKey(process.argv, process.env)
const dataDir = arg(process.argv, 'data-dir') ?? process.env.EMULATOR_DATA_DIR
const password = process.env.EMULATOR_PASSWORD
if (!keyPath || !existsSync(keyPath)) fail('Kein Service-Account-Schluessel gefunden (siehe README: --key, --key-dir, FIREBASE_KEY_DIR, ~/keys)')
if (!password || password.length < 6) fail('EMULATOR_PASSWORD setzen (mind. 6 Zeichen)')
console.log(`Schluessel: ${keyPath}`)

async function emu(method, url, body) {
    const res = await fetch(url, { method, headers: OWNER, body: body && JSON.stringify(body) })
    if (!res.ok) throw new Error(`${method} ${url}: ${res.status} ${await res.text()}`)
    return res.json()
}

// Fail early if the emulators are not running or the key is not accepted, before anything is wiped.
await fetch(`http://${AUTH_HOST}/`).catch(() => fail(`Auth-Emulator laeuft nicht (${AUTH_HOST})`))
await fetch(`http://${FS_HOST}/`).catch(() => fail(`Firestore-Emulator laeuft nicht (${FS_HOST})`))
const credential = cert(JSON.parse(readFileSync(keyPath, 'utf8')))
await credential.getAccessToken().catch(e =>
    fail(`Schluessel abgelehnt (${e.cause?.message ?? e.message}). Schluessel geloescht oder Dienstkonto entfernt? Neuen Schluessel erzeugen, siehe README.`))

if (dataDir && existsSync(dataDir)) {
    const backup = `${dataDir}-backup-${new Date().toISOString().slice(0, 19).replace(/[:T]/g, '-')}`
    cpSync(dataDir, backup, { recursive: true })
    console.log(`Sicherung: ${backup}`)
} else {
    console.log('Keine Sicherung (kein --data-dir / EMULATOR_DATA_DIR oder Ordner fehlt)')
}

const cloud = initializeApp({ credential, projectId: PROJECT }, 'cloud')
const cloudDb = getFirestore(cloud)
const emuDb = getFirestore(initializeApp({ projectId: PROJECT }, 'emu'))
emuDb.settings({ host: FS_HOST, ssl: false })

// --- Auth ---
const users = []
let page
do {
    page = await getAuth(cloud).listUsers(1000, page?.pageToken)
    users.push(...page.users)
} while (page.pageToken)

await emu('DELETE', `http://${AUTH_HOST}/emulator/v1/projects/${PROJECT}/accounts`)
const base = `http://${AUTH_HOST}/identitytoolkit.googleapis.com/v1/projects/${PROJECT}`
if (users.length) await emu('POST', `${base}/accounts:batchCreate`, { users: users.map(toEmulatorUser) })
// Cloud password hashes are not usable in the emulator, so every password user gets EMULATOR_PASSWORD.
const pwUsers = users.filter(hasPassword)
for (const u of pwUsers) await emu('POST', `${base}/accounts:update`, { localId: u.uid, password })
console.log(`Auth: ${users.length} Konten kopiert (${pwUsers.length} mit Passwort)`)

// --- Firestore ---
await emu('DELETE', `http://${FS_HOST}/emulator/v1/projects/${PROJECT}/databases/(default)/documents`)

const isRef = v => v instanceof DocumentReference
const toRef = v => emuDb.doc(v.path)
const writer = emuDb.bulkWriter()
let docs = 0
async function copyCollections(collections) {
    for (const col of collections) {
        const refs = await col.listDocuments() // includes parents that only hold subcollections
        for (let i = 0; i < refs.length; i += 300) {
            for (const snap of await cloudDb.getAll(...refs.slice(i, i + 300))) {
                if (!snap.exists) continue
                writer.set(emuDb.doc(snap.ref.path), remapRefs(snap.data(), isRef, toRef))
                docs++
            }
        }
        for (const ref of refs) await copyCollections(await ref.listCollections())
    }
}
await copyCollections(await cloudDb.listCollections())
await writer.close()
console.log(`Firestore: ${docs} Dokumente kopiert`)
console.log('Fertig. Daten speichern: Emulator mit Strg+C beenden oder "firebase emulators:export <data-dir> --force".')

function fail(msg) {
    console.error(msg)
    process.exit(1)
}
