// Runs in .github/workflows/release.yml when a tag vX.Y.Z is pushed: creates (or reuses) the Jira version X.Y.Z in CP,
// adds it as fix version to every ticket named in the commit headers since the previous tag, and releases it with the
// release notes as description. A ticket that cannot be updated is logged and skipped (ADR-0048).
import { execFileSync } from 'node:child_process'
import { previousTag, parseNote, planJira, releaseDescription, ticketsFromSubjects } from './lib.mjs'

const PROJECT = 'CP'
const tag = process.env.GITHUB_REF_NAME
const { JIRA_BASE_URL, JIRA_EMAIL, JIRA_API_TOKEN } = process.env

if (!/^v\d+\.\d+\.\d+$/.test(tag ?? '')) throw new Error(`Not a release tag: ${tag}`)
if (!JIRA_BASE_URL || !JIRA_EMAIL || !JIRA_API_TOKEN) {
  throw new Error('Secrets JIRA_BASE_URL, JIRA_EMAIL and JIRA_API_TOKEN must be set')
}

const git = (...args) => execFileSync('git', args, { encoding: 'utf8' }).trim()
const lines = (text) => text.split('\n').filter(Boolean)

const version = tag.slice(1)
const previous = previousTag(lines(git('tag', '--list', 'v*')), tag)
const range = previous ? `${previous}..${tag}` : tag
const tickets = ticketsFromSubjects(lines(git('log', '--format=%s', range)))
const noteFiles = previous
  ? lines(git('diff', '--name-only', '--diff-filter=A', previous, tag, '--', 'release-notes/'))
  : lines(git('ls-tree', '--name-only', tag, 'release-notes/'))
const notes = noteFiles
  .filter((path) => path.endsWith('.md'))
  .map((path) => parseNote(path.split('/').pop(), git('show', `${tag}:${path}`)))
const releaseDate = git('for-each-ref', '--format=%(creatordate:short)', `refs/tags/${tag}`)

const auth = Buffer.from(`${JIRA_EMAIL}:${JIRA_API_TOKEN}`).toString('base64')
async function jira(method, path, body) {
  const response = await fetch(`${JIRA_BASE_URL.replace(/\/$/, '')}/rest/api/3${path}`, {
    method,
    headers: { Authorization: `Basic ${auth}`, Accept: 'application/json', 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
  })
  const text = await response.text()
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${text.slice(0, 300)}`)
  return text ? JSON.parse(text) : null
}

console.log(`Release ${version} (previous ${previous ?? 'none'}): ${tickets.length} tickets, ${notes.length} notes`)

const project = await jira('GET', `/project/${PROJECT}`)
const plan = planJira(await jira('GET', `/project/${PROJECT}/versions`), version)
const versionId = plan.create
  ? (await jira('POST', '/version', { name: version, projectId: Number(project.id) })).id
  : plan.versionId
console.log(plan.create ? `Created Jira version ${version}` : `Reusing Jira version ${version}`)

for (const key of tickets) {
  try {
    await jira('PUT', `/issue/${key}`, { update: { fixVersions: [{ add: { name: version } }] } })
    console.log(`${key}: fix version ${version}`)
  } catch (error) {
    console.warn(`${key}: skipped (${error.message})`)
  }
}

await jira('PUT', `/version/${versionId}`, { released: true, releaseDate, description: releaseDescription(notes) })
console.log(`Released ${version} on ${releaseDate}`)
