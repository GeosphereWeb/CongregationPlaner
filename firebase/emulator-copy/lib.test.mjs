import { test } from 'node:test'
import assert from 'node:assert/strict'
import { mkdtempSync, writeFileSync, utimesSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { arg, findKeyInDir, resolveKey, remapRefs, toEmulatorUser, hasPassword, listDocuments, chunks } from './lib.mjs'

class Ref { constructor(path) { this.path = path } }
const isRef = v => v instanceof Ref
const toRef = v => ({ emu: v.path })

test('remapRefs rebuilds nested references and keeps other values', () => {
    const date = new Date(0)
    const data = { a: new Ref('x/1'), list: [new Ref('y/2'), 3], nested: { r: new Ref('z/3'), d: date }, n: null }
    assert.deepEqual(remapRefs(data, isRef, toRef), {
        a: { emu: 'x/1' },
        list: [{ emu: 'y/2' }, 3],
        nested: { r: { emu: 'z/3' }, d: date },
        n: null,
    })
})

test('findKeyInDir picks the newest key of the project and ignores other files', () => {
    const dir = mkdtempSync(join(tmpdir(), 'keys-'))
    const old = join(dir, 'congregation-planer-firebase-adminsdk-a.json')
    const neu = join(dir, 'congregation-planer-firebase-adminsdk-b.json')
    writeFileSync(old, '{}')
    writeFileSync(neu, '{}')
    writeFileSync(join(dir, 'other-project-firebase-adminsdk-c.json'), '{}')
    utimesSync(old, 1000, 1000)
    utimesSync(neu, 2000, 2000)
    assert.equal(findKeyInDir(dir), neu)
    assert.equal(findKeyInDir(join(dir, 'missing')), undefined)
    assert.equal(findKeyInDir(mkdtempSync(join(tmpdir(), 'empty-'))), undefined)
})

test('resolveKey order: --key, GOOGLE_APPLICATION_CREDENTIALS, --key-dir, FIREBASE_KEY_DIR', () => {
    const dirA = mkdtempSync(join(tmpdir(), 'a-'))
    const dirB = mkdtempSync(join(tmpdir(), 'b-'))
    const keyA = join(dirA, 'congregation-planer-firebase-adminsdk-a.json')
    const keyB = join(dirB, 'congregation-planer-firebase-adminsdk-b.json')
    writeFileSync(keyA, '{}')
    writeFileSync(keyB, '{}')
    assert.equal(resolveKey(['--key', 'k.json', '--key-dir', dirA], { GOOGLE_APPLICATION_CREDENTIALS: 'g.json' }), 'k.json')
    assert.equal(resolveKey(['--key-dir', dirA], { GOOGLE_APPLICATION_CREDENTIALS: 'g.json' }), 'g.json')
    assert.equal(resolveKey(['--key-dir', dirA], { FIREBASE_KEY_DIR: dirB }), keyA)
    assert.equal(resolveKey([], { FIREBASE_KEY_DIR: dirB }), keyB)
})

test('arg reads a named value', () => {
    assert.equal(arg(['node', 'x', '--data-dir', 'd'], 'data-dir'), 'd')
    assert.equal(arg(['node', 'x'], 'data-dir'), undefined)
})

test('toEmulatorUser keeps the uid and drops the password provider', () => {
    const u = {
        uid: 'u1', email: 'a@b.de', emailVerified: true, displayName: 'A', disabled: false, customClaims: { x: 1 },
        providerData: [
            { providerId: 'password', uid: 'a@b.de', email: 'a@b.de' },
            { providerId: 'google.com', uid: 'g1', email: 'a@b.de', displayName: 'A' },
        ],
    }
    assert.deepEqual(toEmulatorUser(u), {
        localId: 'u1', email: 'a@b.de', emailVerified: true, displayName: 'A', disabled: false,
        customAttributes: '{"x":1}',
        providerUserInfo: [{ providerId: 'google.com', rawId: 'g1', email: 'a@b.de', displayName: 'A' }],
    })
    assert.equal(hasPassword(u), true)
    assert.equal(hasPassword({ providerData: [{ providerId: 'google.com' }] }), false)
})

test('listDocuments walks subcollections, follows pages and skips parents without data', async () => {
    const root = 'projects/p/databases/(default)/documents'
    const responses = {
        [`POST ${root}:listCollectionIds`]: [{ collectionIds: ['a'], nextPageToken: 't' }, { collectionIds: ['b'] }],
        [`GET ${root}/a`]: [{ documents: [{ name: `${root}/a/1`, createTime: 'x', fields: { f: { stringValue: 'v' } } }], nextPageToken: 't' },
            { documents: [{ name: `${root}/a/2`, createTime: 'x' }] }],
        [`GET ${root}/b`]: [{ documents: [{ name: `${root}/b/missing` }] }],
        [`POST ${root}/b/missing:listCollectionIds`]: [{ collectionIds: ['c'] }],
        [`GET ${root}/b/missing/c`]: [{ documents: [{ name: `${root}/b/missing/c/3`, createTime: 'x' }] }],
    }
    const call = async (method, path) => {
        const key = `${method} ${path.split('?')[0]}`
        return responses[key]?.shift() ?? {}
    }
    assert.deepEqual(await listDocuments(call, root), [
        { name: `${root}/a/1`, fields: { f: { stringValue: 'v' } } },
        { name: `${root}/a/2`, fields: {} },
        { name: `${root}/b/missing/c/3`, fields: {} },
    ])
})

test('chunks splits a list into pieces of the given size', () => {
    assert.deepEqual(chunks([1, 2, 3, 4, 5], 2), [[1, 2], [3, 4], [5]])
    assert.deepEqual(chunks([], 2), [])
})
