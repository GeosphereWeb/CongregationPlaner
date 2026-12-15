// Copies all Firestore documents of the cloud project 1:1 into the running Firestore emulator (no Auth users).
// Needs no service account key: it uses the login of the Firebase CLI (`firebase login`). See README.md.
import { execSync } from 'node:child_process'
import { createRequire } from 'node:module'
import { join } from 'node:path'
import { PROJECT, chunks, listDocuments } from './lib.mjs'

const FS_HOST = process.env.FIRESTORE_EMULATOR_HOST ?? '127.0.0.1:8080'
const DB = `projects/${PROJECT}/databases/(default)/documents`

function fail(message) {
    console.error(message)
    process.exit(1)
}

// The token functions of the globally installed firebase-tools; they refresh the token of `firebase login`.
const auth = createRequire(import.meta.url)(join(execSync('npm root -g').toString().trim(), 'firebase-tools/lib/auth.js'))
const account = auth.getGlobalDefaultAccount() ?? fail('Nicht angemeldet: zuerst `firebase login` ausfuehren')
const { access_token: token } = await auth.getAccessToken(account.tokens.refresh_token, [])

async function request(url, method, headers, body) {
    const res = await fetch(url, { method, headers: { ...headers, 'Content-Type': 'application/json' }, body: body && JSON.stringify(body) })
    if (!res.ok) throw new Error(`${method} ${url}: ${res.status} ${await res.text()}`)
    return res.json()
}
const cloud = (method, path, body) => request(`https://firestore.googleapis.com/v1/${path}`, method, { Authorization: `Bearer ${token}` }, body)
const emu = (method, path, body) => request(`http://${FS_HOST}/${path}`, method, { Authorization: 'Bearer owner' }, body)

await fetch(`http://${FS_HOST}/`).catch(() => fail(`Firestore-Emulator laeuft nicht (${FS_HOST})`))

// Read everything first, so a failing read leaves the emulator untouched.
const docs = await listDocuments(cloud, DB)
console.log(`Cloud: ${docs.length} Dokumente gelesen`)

await emu('DELETE', `emulator/v1/projects/${PROJECT}/databases/(default)/documents`)
for (const batch of chunks(docs, 400)) {
    const res = await emu('POST', `v1/${DB}:batchWrite`, { writes: batch.map(doc => ({ update: doc })) })
    const failed = (res.status ?? []).find(s => s.code)
    if (failed) fail(`Schreiben fehlgeschlagen: ${JSON.stringify(failed)}`)
}
console.log(`Emulator: ${docs.length} Dokumente geschrieben`)
