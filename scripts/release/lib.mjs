// Pure helpers for jira-release.mjs (tested in lib.test.mjs). Note rules match buildSrc ReleaseNotes.kt.

const TAG = /^v(\d+)\.(\d+)\.(\d+)$/
const NOTE_FILE = /^CP-\d+(-\d+)?\.md$/
const KINDS = ['Neu', 'Behoben']
const MAX_TEXT = 300

/** CP ticket keys in commit headers (merge commits name the branch), unique, sorted by number. */
export function ticketsFromSubjects(subjects) {
  const numbers = new Set()
  for (const subject of subjects) {
    for (const match of subject.matchAll(/\bCP-(\d+)\b/g)) numbers.add(Number(match[1]))
  }
  return [...numbers].sort((a, b) => a - b).map((n) => `CP-${n}`)
}

const parts = (tag) => TAG.exec(tag)?.slice(1).map(Number) ?? null
const compare = (a, b) => a[0] - b[0] || a[1] - b[1] || a[2] - b[2]

/** The highest valid release tag below `current`, or null for the first release. */
export function previousTag(tags, current) {
  const now = parts(current)
  const older = tags.filter((tag) => parts(tag) && compare(parts(tag), now) < 0)
  older.sort((a, b) => compare(parts(b), parts(a)))
  return older[0] ?? null
}

/** A release note file: first line `Neu` or `Behoben`, then the user text (lines joined). */
export function parseNote(name, content) {
  if (!NOTE_FILE.test(name)) throw new Error(`Release note ${name}: name must be CP-<nr>.md or CP-<nr>-<n>.md`)
  const lines = content.replace(/^﻿/, '').split(/\r?\n/).map((line) => line.trim()).filter(Boolean)
  const kind = lines[0]
  if (!KINDS.includes(kind)) throw new Error(`Release note ${name}: first line must be 'Neu' or 'Behoben'`)
  const text = lines.slice(1).join(' ')
  if (text.length < 1 || text.length > MAX_TEXT) {
    throw new Error(`Release note ${name}: text must have 1 to ${MAX_TEXT} characters`)
  }
  return { kind, text }
}

/** Jira version description: notes grouped as "Neu" then "Behoben". */
export function releaseDescription(notes) {
  if (notes.length === 0) return 'Nur interne Verbesserungen.'
  return KINDS.map((kind) => [kind, notes.filter((note) => note.kind === kind)])
    .filter(([, group]) => group.length > 0)
    .map(([kind, group]) => `${kind}:\n${group.map((note) => `- ${note.text}`).join('\n')}`)
    .join('\n\n')
}

/** Whether the Jira version must be created, or which existing one to reuse. */
export function planJira(existingVersions, name) {
  const found = existingVersions.find((version) => version.name === name)
  return found ? { create: false, versionId: found.id } : { create: true, versionId: null }
}
