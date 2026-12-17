// The six digit unlock code: RFC 6238 with ten minute steps, the same as the app.
const STEP_SECONDS = 600

async function unlockCode(secretHex, step) {
  const bytes = Uint8Array.from(secretHex.match(/../g), (h) => parseInt(h, 16))
  const key = await crypto.subtle.importKey('raw', bytes, { name: 'HMAC', hash: 'SHA-1' }, false, ['sign'])
  const counter = new DataView(new ArrayBuffer(8))
  counter.setBigUint64(0, BigInt(step))
  const mac = new Uint8Array(await crypto.subtle.sign('HMAC', key, counter.buffer))
  const at = mac[19] & 15
  const value = ((mac[at] & 127) << 24) | (mac[at + 1] << 16) | (mac[at + 2] << 8) | mac[at + 3]
  return String(value % 1000000).padStart(6, '0')
}

if (typeof module !== 'undefined') module.exports = { unlockCode, STEP_SECONDS }
