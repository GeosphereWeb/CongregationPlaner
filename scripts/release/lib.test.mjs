import { test } from 'node:test'
import assert from 'node:assert/strict'
import { ticketsFromSubjects, previousTag, parseNote, releaseDescription, planJira } from './lib.mjs'

test('ticketsFromSubjects takes CP numbers from headers and merge commits, once, by number', () => {
  const subjects = [
    'CP-12: ✨ feat: x',
    'Merge pull request #269 from GeosphereWeb/feature/CP-250-emulator',
    'JDI: fix typo',
    'CP-12: 🧪 test: y',
    'CP-9: 🐛 fix: z',
  ]
  assert.deepEqual(ticketsFromSubjects(subjects), ['CP-9', 'CP-12', 'CP-250'])
})

test('previousTag is the highest valid release tag below the current one', () => {
  const tags = ['v1.1.0', 'v1.2.0', 'v1.4', 'v1.3.0', 'v1.10.0', 'v1.2.0-rc1']
  assert.equal(previousTag(tags, 'v1.3.0'), 'v1.2.0')
  assert.equal(previousTag(tags, 'v1.10.0'), 'v1.3.0')
  assert.equal(previousTag(tags, 'v1.1.0'), null)
})

test('parseNote reads kind and text, also with BOM and CRLF', () => {
  assert.deepEqual(parseNote('CP-241.md', '﻿Neu\r\nGlobale Admins\r\n pausieren.\r\n\r\n'), {
    kind: 'Neu',
    text: 'Globale Admins pausieren.',
  })
  assert.throws(() => parseNote('CP-241.md', 'Feature\nx'), /CP-241\.md/)
  assert.throws(() => parseNote('notes.md', 'Neu\nx'), /notes\.md/)
  assert.throws(() => parseNote('CP-1.md', 'Neu\n' + 'a'.repeat(301)), /CP-1\.md/)
})

test('releaseDescription groups notes and names releases without notes', () => {
  assert.equal(releaseDescription([]), 'Nur interne Verbesserungen.')
  assert.equal(
    releaseDescription([
      { kind: 'Behoben', text: 'B' },
      { kind: 'Neu', text: 'A' },
    ]),
    'Neu:\n- A\n\nBehoben:\n- B',
  )
})

test('planJira reuses an existing version so a second run creates nothing', () => {
  assert.deepEqual(planJira([{ name: '1.4.0', id: '7' }], '1.4.0'), { create: false, versionId: '7' })
  assert.deepEqual(planJira([{ name: '1.3.0', id: '6' }], '1.4.0'), { create: true, versionId: null })
  assert.deepEqual(planJira([], '1.4.0'), { create: true, versionId: null })
})
