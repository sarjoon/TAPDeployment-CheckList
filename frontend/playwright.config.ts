import { defineConfig } from '@playwright/test';
export default defineConfig({
 testDir:'./e2e',fullyParallel:false,workers:1,timeout:60000,
 use:{baseURL:process.env['TAP_TEST_URL']||'http://127.0.0.1:18080',
  browserName:'chromium',launchOptions:{channel:'msedge'},headless:true,
  viewport:{width:1440,height:1000}},
 reporter:[['list']]
});
