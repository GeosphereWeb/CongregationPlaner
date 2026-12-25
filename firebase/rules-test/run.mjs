// Starts the rules test: copies ../firestore.rules into this folder (the Firebase CLI allows no rules outside the
// project folder; the copy is excluded via .gitignore) and runs rules_test.mjs in the emulator.
import { spawnSync } from 'node:child_process';
import { copyFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
copyFileSync(join(here, '..', 'firestore.rules'), join(here, 'firestore.rules'));

const result = spawnSync(
  'firebase',
  ['emulators:exec', '--only', 'auth,firestore', '--project', 'demo-rules-test', '"node rules_test.mjs"'],
  { cwd: here, stdio: 'inherit', shell: true },
);
process.exitCode = result.status ?? 1;
