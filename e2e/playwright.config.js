const { defineConfig } = require('@playwright/test');
module.exports = defineConfig({
  testDir: './tests',
  timeout: 90000,
  expect: { timeout: 4000 },
  workers: 1,
  retries: 0,
  reporter: [['list'], ['json', { outputFile: 'out/results.json' }]],
  outputDir: 'out/raw',
  use: {
    actionTimeout: 5000,
    baseURL: 'http://localhost:3000',
    viewport: { width: 900, height: 640 }, deviceScaleFactor: 2,
    video: { mode: 'on', size: { width: 900, height: 640 } },
    launchOptions: { slowMo: 60, executablePath: process.env.CHROME || undefined },
  },
});
