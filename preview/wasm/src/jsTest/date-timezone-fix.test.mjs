/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// Tests for src/wasmJsMain/resources/date-timezone-fix.js in several time zones.
// Run: node --test preview/wasm/src/jsTest/date-timezone-fix.test.mjs
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const here = path.dirname(fileURLToPath(import.meta.url));
const shim = path.join(here, '../wasmJsMain/resources/date-timezone-fix.js');

// Runs `body` in a fresh Node process with the given TZ after loading the shim, and returns its
// JSON result.
function runIn(tz, body) {
  const script = `
    require(${JSON.stringify(shim)});
    const out = (() => { ${body} })();
    process.stdout.write(JSON.stringify(out));
  `;
  return JSON.parse(execFileSync(process.execPath, ['-e', script], { env: { ...process.env, TZ: tz } }));
}

const zones = [
  'America/Los_Angeles', 'America/St_Johns', 'America/Sao_Paulo', 'UTC', 'Europe/London',
  'Asia/Kolkata', 'Asia/Kathmandu', 'Asia/Tokyo', 'Pacific/Kiritimati', 'Pacific/Pago_Pago',
];
const opts = "{ year: 'numeric', month: 'short', day: 'numeric' }";

for (const tz of zones) {
  test(`UTC-midnight picker dates keep their day in ${tz}`, () => {
    const result = runIn(tz, `
      const march17 = Date.UTC(2025, 2, 17);
      const march1 = Date.UTC(2025, 2, 1);
      const dstStart = Date.UTC(2025, 2, 9);
      return [
        new Date(march17).toLocaleDateString('en-US', ${opts}),
        new Date(march1).toLocaleDateString('en-US', { year: 'numeric', month: 'long' }),
        new Date(dstStart).toLocaleDateString('en-US', ${opts}),
        new Date(march17).toLocaleDateString('en-US'),
      ];
    `);
    assert.deepEqual(result, ['Mar 17, 2025', 'March 2025', 'Mar 9, 2025', '3/17/2025']);
  });

  test(`local dates and explicit time zones are unchanged in ${tz}`, () => {
    const result = runIn(tz, `
      const local = new Date(2000, 10, 23);
      const noon = new Date(Date.UTC(2025, 2, 17, 12));
      return {
        local: local.toLocaleDateString('en-US', ${opts}),
        localDay: local.getDate(),
        explicitTz: new Date(Date.UTC(2025, 2, 17)).toLocaleDateString('en-US', { timeZone: 'America/Los_Angeles' }),
        noonLocal: noon.toLocaleDateString('en-US', { timeZone: undefined, ...${opts} }) ===
          new Intl.DateTimeFormat('en-US', ${opts}).format(noon),
      };
    `);
    assert.equal(result.local, 'Nov 23, 2000');
    assert.equal(result.localDay, 23);
    // An explicit time zone wins over the shim's UTC default.
    assert.equal(result.explicitTz, '3/16/2025');
    assert.equal(result.noonLocal, true);
  });
}

test('null options keep the built-in behavior', () => {
  const result = runIn('America/Los_Angeles', `
    const d = new Date(Date.UTC(2025, 2, 17));
    let shim, native;
    try { shim = d.toLocaleDateString('en-US', null); } catch (e) { shim = 'throws ' + e.name; }
    try { native = Intl.DateTimeFormat('en-US', null).format(d); } catch (e) { native = 'throws ' + e.name; }
    return { shim, native };
  `);
  assert.equal(result.shim, result.native);
});

test('loading the shim twice does not wrap it twice', () => {
  const result = runIn('America/Los_Angeles', `
    const first = Date.prototype.toLocaleDateString;
    delete require.cache[require.resolve(${JSON.stringify(shim)})];
    require(${JSON.stringify(shim)});
    return first === Date.prototype.toLocaleDateString;
  `);
  assert.equal(result, true);
});
