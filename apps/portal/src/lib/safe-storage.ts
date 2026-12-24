function getStorage(): Storage | null {
  try {
    if (typeof window !== "undefined" && window.localStorage) {
      return window.localStorage;
    }
    if (
      typeof globalThis !== "undefined" &&
      "localStorage" in globalThis &&
      globalThis.localStorage
    ) {
      return globalThis.localStorage;
    }
    return null;
  } catch {
    return null;
  }
}

/**
 * Read a JSON array from localStorage, returning `[]` when the key is missing,
 * unparsable, not an array, or when localStorage itself is blocked.
 */
export function readArray<T>(
  key: string,
  isItem: (value: unknown) => value is T
): T[] {
  try {
    const storage = getStorage();
    if (!storage) return [];
    const raw = storage.getItem(key);
    if (!raw) return [];
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(isItem);
  } catch {
    return [];
  }
}

/**
 * Read a plain JSON object from localStorage, returning `{}` when the key is
 * missing, unparsable, `null`, an array/primitive, or when localStorage is blocked.
 */
export function readRecord(key: string): Record<string, unknown>;
export function readRecord<T>(
  key: string,
  isValue: (value: unknown) => value is T
): Record<string, T>;
export function readRecord<T>(
  key: string,
  isValue?: (value: unknown) => value is T
): Record<string, T> {
  try {
    const storage = getStorage();
    if (!storage) return {};
    const raw = storage.getItem(key);
    if (!raw) return {};
    const parsed: unknown = JSON.parse(raw);
    if (
      typeof parsed !== "object" ||
      parsed === null ||
      Array.isArray(parsed)
    ) {
      return {};
    }
    if (!isValue) {
      return parsed as Record<string, T>;
    }
    const result: Record<string, T> = {};
    for (const [entryKey, entryValue] of Object.entries(parsed)) {
      if (isValue(entryValue)) {
        result[entryKey] = entryValue;
      }
    }
    return result;
  } catch {
    return {};
  }
}
