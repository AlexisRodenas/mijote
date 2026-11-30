// Starts Vitest from the project folder.
// On Windows, a path with a lower-case drive letter ("d:\...", as some editors open folders)
// makes Vitest load two copies of itself and fail with "failed to find the current suite".
// Starting it with upper-case drive letters everywhere avoids that.
import { spawnSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const upperDrive = path => path.replace(/^[a-z]:/, drive => drive.toUpperCase())
const project = upperDrive(fileURLToPath(new URL('..', import.meta.url)))
const vitest = upperDrive(fileURLToPath(new URL('../node_modules/vitest/vitest.mjs', import.meta.url)))

const result = spawnSync(process.execPath, [vitest, ...process.argv.slice(2)], { cwd: project, stdio: 'inherit' })
process.exit(result.status ?? 1)
