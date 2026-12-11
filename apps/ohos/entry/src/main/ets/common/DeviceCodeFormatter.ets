/**
 * Mirrors macOS `DeviceCodeFormatter` (DeviceBookStore.swift):
 * - Formats pure-digit device codes into 3-digit space-separated groups ("601550599" -> "601 550 599")
 * - Leaves IPs, domains, and `openuu://` tickets cleanly formatted without stray spaces.
 */

export function isDeviceCodeLike(raw: string): boolean {
  const trimmed = raw.trim();
  if (trimmed.length === 0) {
    return false;
  }
  for (let i = 0; i < trimmed.length; i++) {
    const ch = trimmed.charCodeAt(i);
    const isDigit = ch >= 48 && ch <= 57;
    const isSpace = ch === 32 || ch === 9 || ch === 10 || ch === 13;
    if (!isDigit && !isSpace) {
      return false;
    }
  }
  return true;
}

export function formatDeviceCodeInput(raw: string): string {
  if (raw.length === 0) {
    return '';
  }
  const trimmed = raw.trim();
  if (trimmed.length === 0) {
    return '';
  }
  if (isDeviceCodeLike(trimmed)) {
    let digits = '';
    for (let i = 0; i < trimmed.length; i++) {
      const ch = trimmed.charCodeAt(i);
      if (ch >= 48 && ch <= 57) {
        digits += trimmed.charAt(i);
      }
    }
    if (digits.length === 0) {
      return '';
    }
    const groups: Array<string> = [];
    for (let i = 0; i < digits.length; i += 3) {
      groups.push(digits.substring(i, Math.min(i + 3, digits.length)));
    }
    return groups.join(' ');
  }
  // Non-device-code input (IP, domain, openuu:// ticket): strip stray whitespace
  let compact = '';
  for (let i = 0; i < raw.length; i++) {
    const ch = raw.charCodeAt(i);
    if (ch !== 32 && ch !== 9 && ch !== 10 && ch !== 13) {
      compact += raw.charAt(i);
    }
  }
  return compact;
}

export function formatDeviceCodeDisplay(raw: string): string {
  return formatDeviceCodeInput(raw);
}

export function normalizeTargetForConnect(raw: string): string {
  const trimmed = raw.trim();
  if (trimmed.length === 0) {
    return '';
  }
  if (isDeviceCodeLike(trimmed)) {
    let digits = '';
    for (let i = 0; i < trimmed.length; i++) {
      const ch = trimmed.charCodeAt(i);
      if (ch >= 48 && ch <= 57) {
        digits += trimmed.charAt(i);
      }
    }
    return digits;
  }
  return trimmed;
}
