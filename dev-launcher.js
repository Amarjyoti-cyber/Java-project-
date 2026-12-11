import { spawn, spawnSync } from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const projectDirectory = path.dirname(fileURLToPath(import.meta.url))
const frontendDirectory = path.join(projectDirectory, 'frontend')
const outputDirectory = path.join(projectDirectory, 'out')
const libDirectory = path.join(projectDirectory, 'lib')
const buildJavaOnly = process.argv.includes('--build-java-only')

fs.mkdirSync(outputDirectory, { recursive: true })

const connector = fs.readdirSync(libDirectory)
  .filter((file) => /^mysql-connector.*\.jar$/i.test(file))
  .map((file) => path.join(libDirectory, file))
  .sort()
  .at(-1)

if (!connector) {
  console.error('MySQL connector JAR was not found in:', libDirectory)
  process.exit(1)
}

const classPath = [
  projectDirectory,
  outputDirectory,
  connector
].join(path.delimiter)

const javac = process.platform === 'win32' ? 'javac.exe' : 'javac'
const java = process.platform === 'win32' ? 'java.exe' : 'java'
const viteCli = path.join(
  frontendDirectory,
  'node_modules',
  'vite',
  'bin',
  'vite.js'
)

console.log('Compiling UniFind Java API...')

const build = spawnSync(
  javac,
  [
    '-d',
    outputDirectory,
    '-cp',
    classPath,
    'ApiServer.java',
    'Item.java',
    'ItemService.java',
    path.join('src', 'DbConnection.java')
  ],
  {
    cwd: projectDirectory,
    stdio: 'inherit',
    shell: false
  }
)

if (build.error) {
  console.error('Unable to start javac:', build.error.message)
  process.exit(1)
}

if (build.status !== 0) {
  console.error('UniFind Java API compilation failed.')
  process.exit(build.status ?? 1)
}

console.log('Java API compilation complete.')

if (buildJavaOnly) {
  console.log('Output directory:', outputDirectory)
  process.exit(0)
}

async function portIsReachable(url) {
  try {
    const response = await fetch(url, { signal: AbortSignal.timeout(1000) })
    return response.status >= 200 && response.status < 500
  } catch {
    return false
  }
}

const apiAlreadyRunning = await portIsReachable(
  'http://127.0.0.1:8080/api/items'
)
const frontendAlreadyRunning = await portIsReachable(
  'http://127.0.0.1:5173/'
)

let apiServer = null
let frontend = null

if (apiAlreadyRunning) {
  console.log('UniFind Java API is already running on port 8080.')
} else {
  console.log('Starting UniFind Java API on http://localhost:8080...')
  apiServer = spawn(
    java,
    ['-cp', classPath, 'ApiServer'],
    {
      cwd: projectDirectory,
      stdio: 'inherit',
      shell: false
    }
  )
}

if (frontendAlreadyRunning) {
  console.log('UniFind frontend is already running at http://127.0.0.1:5173/')
  openInBrowser('http://127.0.0.1:5173/')
} else {
  console.log('Starting UniFind React frontend in Chrome...')
  frontend = spawn(
    process.execPath,
    [
      viteCli,
      '--host',
      '127.0.0.1',
      '--port',
      '5173',
      '--open'
    ],
    {
      cwd: frontendDirectory,
      stdio: 'inherit',
      shell: false
    }
  )
}

function openInBrowser(url) {
  if (process.platform === 'win32') {
    spawn('cmd.exe', ['/c', 'start', 'chrome', url], {
      stdio: 'ignore',
      shell: false
    })
  }
}

let stopping = false

function stopProcess(processToStop) {
  if (processToStop && !processToStop.killed) {
    processToStop.kill('SIGTERM')
  }
}

function stopProcesses() {
  if (stopping) {
    return
  }
  stopping = true
  stopProcess(frontend)
  stopProcess(apiServer)
  setTimeout(() => process.exit(0), 250)
}

if (apiServer) {
  apiServer.on('error', (error) => {
    console.error('Unable to start the Java API:', error.message)
    stopProcesses()
  })
  apiServer.on('exit', (code, signal) => {
    if (!stopping) {
      console.error(
        `Java API stopped unexpectedly (code ${code ?? 'unknown'}, signal ${signal ?? 'none'}).`
      )
      stopProcesses()
    }
  })
}

if (frontend) {
  frontend.on('error', (error) => {
    console.error('Unable to start the React frontend:', error.message)
    stopProcesses()
  })
  frontend.on('exit', (code, signal) => {
    if (!stopping) {
      console.log(
        `React frontend exited (code ${code ?? 'unknown'}, signal ${signal ?? 'none'}).`
      )
      stopProcesses()
    }
  })
}

process.on('SIGINT', stopProcesses)
process.on('SIGTERM', stopProcesses)
