import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { en, type MessageKey } from './en';
import { kk } from './kk';
import { ru } from './ru';

export type Lang = 'kk' | 'ru' | 'en';
export const LANGS: { code: Lang; label: string; locale: string }[] = [
  { code: 'kk', label: 'Қаз', locale: 'kk-KZ' },
  { code: 'ru', label: 'Рус', locale: 'ru-RU' },
  { code: 'en', label: 'Eng', locale: 'en-GB' },
];
const DICTS: Record<Lang, Record<MessageKey, string>> = { en, kk, ru };
const STORAGE_KEY = 'et.lang';

export type Translate = (key: MessageKey, vars?: Record<string, string | number>) => string;

interface I18nState { lang: Lang; locale: string; setLang: (l: Lang) => void; t: Translate }
const I18nContext = createContext<I18nState | null>(null);

function initialLang(): Lang {
  const saved = localStorage.getItem(STORAGE_KEY) as Lang | null;
  if (saved && saved in DICTS) return saved;
  const nav = navigator.language.slice(0, 2);
  return nav === 'ru' ? 'ru' : nav === 'kk' ? 'kk' : 'en';
}

export function I18nProvider({ children }: { children: ReactNode }) {
  const [lang, setLangState] = useState<Lang>(initialLang);

  useEffect(() => {
    document.documentElement.lang = lang;
  }, [lang]);

  const setLang = useCallback((l: Lang) => {
    localStorage.setItem(STORAGE_KEY, l);
    setLangState(l);
  }, []);

  const t = useCallback<Translate>(
    (key, vars) => {
      let text = DICTS[lang][key] ?? en[key] ?? key;
      if (vars) for (const [k, v] of Object.entries(vars)) text = text.split(`{${k}}`).join(String(v));
      return text;
    },
    [lang],
  );

  const value = useMemo(
    () => ({ lang, locale: LANGS.find((l) => l.code === lang)!.locale, setLang, t }),
    [lang, setLang, t],
  );
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n() {
  const ctx = useContext(I18nContext);
  if (!ctx) throw new Error('useI18n must be used inside I18nProvider');
  return ctx;
}
export const useT = () => useI18n().t;
