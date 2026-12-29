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

// Material 3 date pickers store dates as UTC midnight (selectedDateMillis and the displayed
// month). Compose Multiplatform for web (material3 1.13.0-beta02, PlatformDateFormat.web.kt)
// formats them with Date.prototype.toLocaleDateString without a timeZone option, so the browser
// uses its local time zone. West of UTC that shows the previous day: tapping 17 shows
// "Mar 16, 2025", and March is labelled "February 2025".
//
// This shim formats dates that are exactly UTC midnight in UTC, so the text matches the
// selection, like on Android. Other dates (the current time, dates built from local fields
// such as `new Date(2000, 10, 23)`) keep local-time formatting. A local-field date is only UTC
// midnight when the local offset is 0, where both time zones give the same result.
//
// Remove this file once Compose Multiplatform formats picker dates in UTC.
(function installUtcMidnightDateFormatting() {
  const original = Date.prototype.toLocaleDateString;
  if (original.__utcMidnightShim) return;

  function isUtcMidnight(date) {
    return date.getUTCHours() === 0 && date.getUTCMinutes() === 0 &&
      date.getUTCSeconds() === 0 && date.getUTCMilliseconds() === 0;
  }

  function toLocaleDateString(locales, options) {
    // Only fill in a time zone when none was requested. `null` options are passed through
    // unchanged so the built-in behavior (including its errors) is preserved.
    if (options !== null && (options === undefined || options.timeZone === undefined) &&
        isUtcMidnight(this)) {
      options = Object.assign({}, options, { timeZone: 'UTC' });
    }
    return original.call(this, locales, options);
  }

  toLocaleDateString.__utcMidnightShim = true;
  Object.defineProperty(Date.prototype, 'toLocaleDateString', {
    value: toLocaleDateString,
    writable: true,
    configurable: true,
  });
})();
