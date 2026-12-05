import { useCallback } from 'react';
import { useI18n } from '../i18n/I18nContext';

/*
 * Locale-aware formatters that follow the selected language.
 * Many browsers ship without Kazakh (kk) date data, so for Kazakh the month names are
 * our own and numbers use the same grouping as Russian ("50 000 ₸").
 */
const KK_MONTHS = ['қаңтар', 'ақпан', 'наурыз', 'сәуір', 'мамыр', 'маусым', 'шілде', 'тамыз', 'қыркүйек', 'қазан', 'қараша', 'желтоқсан'];
const KK_MONTHS_SHORT = ['қаң', 'ақп', 'нау', 'сәу', 'мам', 'мау', 'шіл', 'там', 'қыр', 'қаз', 'қар', 'жел'];

export function useFormat() {
  const { lang, locale } = useI18n();
  const kk = lang === 'kk';
  const numLocale = kk ? 'ru-RU' : locale;

  const money = useCallback(
    (amount: number | null | undefined, currency = 'KZT') => {
      if (amount === null || amount === undefined) return '—';
      try {
        return new Intl.NumberFormat(numLocale, { style: 'currency', currency, currencyDisplay: 'narrowSymbol', maximumFractionDigits: 0 }).format(amount);
      } catch {
        return `${amount} ${currency}`;
      }
    },
    [numLocale],
  );
  const time = useCallback(
    (iso: string) => new Intl.DateTimeFormat(numLocale, { hour: '2-digit', minute: '2-digit', hour12: false }).format(new Date(iso)),
    [numLocale],
  );
  const date = useCallback(
    (iso: string) => {
      const d = new Date(iso);
      if (kk) return `${d.getFullYear()} ж. ${d.getDate()} ${KK_MONTHS[d.getMonth()]}`;
      return new Intl.DateTimeFormat(locale, { day: 'numeric', month: 'long', year: 'numeric' }).format(d);
    },
    [kk, locale],
  );
  const shortDate = useCallback(
    (iso: string) => {
      const d = new Date(iso);
      if (kk) return `${d.getDate()} ${KK_MONTHS_SHORT[d.getMonth()]}`;
      return new Intl.DateTimeFormat(locale, { day: 'numeric', month: 'short' }).format(d);
    },
    [kk, locale],
  );
  const month = useCallback(
    (iso: string) => {
      const d = new Date(iso);
      if (kk) return KK_MONTHS_SHORT[d.getMonth()];
      return new Intl.DateTimeFormat(locale, { month: 'short' }).format(d).replace('.', '');
    },
    [kk, locale],
  );
  const dateTime = useCallback(
    (iso: string) => {
      const d = new Date(iso);
      if (kk) return `${d.getDate()} ${KK_MONTHS_SHORT[d.getMonth()]} ${d.getFullYear()}, ${time(iso)}`;
      return new Intl.DateTimeFormat(locale, { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }).format(d);
    },
    [kk, locale, time],
  );
  return { money, date, shortDate, month, time, dateTime };
}

export const shortId = (id: string) => id.slice(0, 8).toUpperCase();

/** datetime-local input value <-> ISO string in UTC */
export const toIso = (local: string) => new Date(local).toISOString();
export const toLocalInput = (iso: string) => {
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
};
