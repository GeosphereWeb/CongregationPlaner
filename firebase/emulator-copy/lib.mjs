// Pure helpers of copy.mjs, kept free of firebase-admin so the tests run without npm install.
import { existsSync, readdirSync, statSync } from 'node:fs'
import { homedir } from 'node:os'
import { join } from 'node:path'

export const PROJECT = 'congregation-planer'

/** Value of `--name <value>` in argv, or undefined. */
export function arg(argv, name) {
    const i = argv.indexOf(`--${name}`)
    return i >= 0 ? argv[i + 1] : undefined
}

/** Newest service account key of the project in `dir`, or undefined. */
export function findKeyInDir(dir) {
    if (!dir || !existsSync(dir)) return undefined
    return readdirSync(dir)
        .filter(f => f.startsWith(`${PROJECT}-firebase-adminsdk-`) && f.endsWith('.json'))
        .map(f => join(dir, f))
        .sort((a, b) => statSync(b).mtimeMs - statSync(a).mtimeMs)[0]
}

/** Key file: --key, then GOOGLE_APPLICATION_CREDENTIALS, then the newest key in --key-dir / FIREBASE_KEY_DIR / ~/keys. */
export function resolveKey(argv, env) {
    return arg(argv, 'key')
        ?? env.GOOGLE_APPLICATION_CREDENTIALS
        ?? findKeyInDir(arg(argv, 'key-dir') ?? env.FIREBASE_KEY_DIR ?? join(homedir(), 'keys'))
}

/** Deep copy of document data with every reference rebuilt by `toRef` (cloud refs are bound to the cloud db). */
export function remapRefs(value, isRef, toRef) {
    if (isRef(value)) return toRef(value)
    if (Array.isArray(value)) return value.map(v => remapRefs(v, isRef, toRef))
    if (value && value.constructor === Object) {
        return Object.fromEntries(Object.entries(value).map(([k, v]) => [k, remapRefs(v, isRef, toRef)]))
    }
    return value // Timestamp, GeoPoint, Buffer, primitives: valid in any db
}

/** Emulator account for a cloud user record (same uid; password users get a password later). */
export function toEmulatorUser(u) {
    return {
        localId: u.uid,
        email: u.email,
        emailVerified: u.emailVerified,
        displayName: u.displayName,
        disabled: u.disabled,
        customAttributes: u.customClaims ? JSON.stringify(u.customClaims) : undefined,
        providerUserInfo: u.providerData
            .filter(p => p.providerId !== 'password')
            .map(p => ({ providerId: p.providerId, rawId: p.uid, email: p.email, displayName: p.displayName })),
    }
}

export const hasPassword = u => u.providerData.some(p => p.providerId === 'password')
