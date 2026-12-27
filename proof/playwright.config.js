const { defineConfig } = require('@playwright/test');
module.exports = defineConfig({
  testDir: './tests', timeout: 90000, expect: { timeout: 5000 }, workers: 1, retries: 0, reporter: 'list', outputDir: 'out/raw',
  use: {
    actionTimeout: 5000, baseURL: 'http://localhost:3000', viewport: { width: 760, height: 420 }, deviceScaleFactor: 2,
    launchOptions: { executablePath: process.env.CHROME || undefined },
  },
});
