import createTranslit from './icu-translit.js';

const STRIP_COMBINING_MARKS = 0;
const TO_LATIN = 1;
const utf16 = new TextDecoder('utf-16le');

let icu = null;
let loading = null;

async function load() {
  const module = await createTranslit();
  const response = await fetch(new URL('./icudt79l.dat', import.meta.url));
  const data = new Uint8Array(await response.arrayBuffer());
  const pointer = module._malloc(data.length);
  module.HEAPU8.set(data, pointer);
  const status = module._translit_init(pointer);
  if (status !== 0) throw new Error(`ICU transliteration didn't start: ${status}`);
  icu = module;
}

function transform(transform, text) {
  if (icu === null) {
    loading ??= load().catch((error) => console.error(error));
    return null;
  }
  let capacity = text.length * 4 + 16;
  for (;;) {
    const buffer = icu._malloc(capacity * 2);
    const start = buffer >> 1;
    for (let i = 0; i < text.length; i++) icu.HEAPU16[start + i] = text.charCodeAt(i);
    const length = icu._translit_transform(transform, buffer, text.length, capacity);
    const result = length >= 0 ? utf16.decode(icu.HEAPU16.subarray(start, start + length)) : null;
    icu._free(buffer);
    if (length >= 0) return result;
    if (-length <= capacity) return null;
    capacity = -length;
  }
}

export function stripCombiningMarks(text) {
  return transform(STRIP_COMBINING_MARKS, text) ?? text.normalize('NFD').replace(/\p{Mn}/gu, '').normalize('NFC');
}

export function toLatin(text) {
  return transform(TO_LATIN, text) ?? text;
}
