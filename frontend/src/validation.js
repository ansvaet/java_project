// Checks run in the browser before sending. They repeat the backend rules (DTO annotations)
// so the user sees mistakes at once; the backend checks everything again anyway.

export const COUNTRY = /^[A-Za-z]{2}$/
const DECIMAL = /^\d{1,4}([.,]\d{1,2})?$/
const INTEGER = /^\d+$/

/** IMO number: 7 digits, the last one is a check digit (sum of digits × 7..2, mod 10). */
export function isValidImo(imo) {
  if (!/^\d{7}$/.test(imo)) return false
  let sum = 0
  for (let i = 0; i < 6; i++) sum += Number(imo[i]) * (7 - i)
  return sum % 10 === Number(imo[6])
}

/** Trims every string; empty strings become null, as the backend expects for "not set". */
export function clean(values) {
  return Object.fromEntries(
    Object.entries(values).map(([key, value]) => {
      if (typeof value !== 'string') return [key, value]
      const trimmed = value.trim()
      return [key, trimmed === '' ? null : trimmed]
    }),
  )
}

const toNumber = (s) => (s == null ? null : Number(s.replace(',', '.')))

export function validateVessel(v) {
  const e = {}
  if (!v.name) e.name = 'Укажите название'
  else if (v.name.length > 150) e.name = 'Не длиннее 150 символов'
  if (!v.typeId) e.typeId = 'Выберите тип'
  if (!v.status) e.status = 'Выберите статус'

  if (v.imo && !/^\d{7}$/.test(v.imo)) e.imo = 'IMO — ровно 7 цифр'
  else if (v.imo && !isValidImo(v.imo)) e.imo = 'Неверная контрольная цифра IMO'
  if (v.mmsi && !/^\d{9}$/.test(v.mmsi)) e.mmsi = 'MMSI — ровно 9 цифр'
  if (v.callSign && v.callSign.length > 20) e.callSign = 'Не длиннее 20 символов'
  if (v.flag && !COUNTRY.test(v.flag)) e.flag = 'Код страны из 2 латинских букв, например RU'

  if (v.buildYear) {
    const year = Number(v.buildYear)
    if (!INTEGER.test(v.buildYear)) e.buildYear = 'Введите целое число'
    else if (year < 1800) e.buildYear = 'Не раньше 1800'
    else if (year > new Date().getFullYear()) e.buildYear = 'Год постройки не может быть в будущем'
  }
  for (const field of ['lengthM', 'beamM']) {
    if (!v[field]) continue
    if (!DECIMAL.test(v[field])) e[field] = 'Число до 4 цифр и 2 знаков после запятой, например 182.50'
    else if (toNumber(v[field]) <= 0) e[field] = 'Больше нуля'
  }
  if (!e.lengthM && !e.beamM && v.lengthM && v.beamM && toNumber(v.beamM) >= toNumber(v.lengthM)) {
    e.beamM = 'Ширина должна быть меньше длины'
  }
  if (v.grossTonnage && (!INTEGER.test(v.grossTonnage) || Number(v.grossTonnage) <= 0)) {
    e.grossTonnage = 'Целое число больше нуля'
  }
  return e
}

/** Form strings → JSON for /api/vessels. Call after validateVessel found no errors. */
export function vesselBody(v) {
  return {
    ...v,
    flag: v.flag?.toUpperCase() ?? null,
    buildYear: v.buildYear == null ? null : Number(v.buildYear),
    lengthM: toNumber(v.lengthM),
    beamM: toNumber(v.beamM),
    grossTonnage: v.grossTonnage == null ? null : Number(v.grossTonnage),
    typeId: v.typeId == null ? null : Number(v.typeId),
    ownerId: v.ownerId == null ? null : Number(v.ownerId),
    homePortId: v.homePortId == null ? null : Number(v.homePortId),
  }
}

export function validateCompany(c) {
  const e = {}
  if (!c.name) e.name = 'Укажите название'
  else if (c.name.length > 200) e.name = 'Не длиннее 200 символов'
  if (c.country && !COUNTRY.test(c.country)) e.country = 'Код страны из 2 латинских букв, например RU'
  if (c.email && !/^[^\s@]+@[^\s@]+$/.test(c.email)) e.email = 'Неверный адрес почты'
  if (c.phone && !/^[+0-9 ()-]{5,30}$/.test(c.phone)) e.phone = 'Только цифры, пробелы, + ( ) -, от 5 до 30 символов'
  return e
}

export function validatePort(p) {
  const e = {}
  if (!p.name) e.name = 'Укажите название'
  else if (p.name.length > 150) e.name = 'Не длиннее 150 символов'
  if (!p.country) e.country = 'Укажите страну'
  else if (!COUNTRY.test(p.country)) e.country = 'Код страны из 2 латинских букв, например RU'
  if (p.unlocode) {
    if (!/^[A-Za-z]{2}[A-Za-z0-9]{3}$/.test(p.unlocode)) e.unlocode = 'UN/LOCODE — 5 символов, например RULED'
    else if (p.country && !p.unlocode.toUpperCase().startsWith(p.country.toUpperCase())) {
      e.unlocode = 'Код должен начинаться с кода страны ' + p.country.toUpperCase()
    }
  }
  return e
}

export function validateRegistration({ username, password, confirmPassword }) {
  const e = {}
  if (username.trim().length < 4 || username.trim().length > 20) {
    e.username = 'Имя пользователя должно быть от 4 до 20 символов'
  } else if (!/^[a-zA-Z0-9]+$/.test(username)) {
    e.username = 'Только латинские буквы и цифры'
  }
  if (password.length < 6 || password.length > 72) e.password = 'Пароль должен быть от 6 до 72 символов'
  if (password !== confirmPassword) e.confirmPassword = 'Пароли не совпадают'
  return e
}
