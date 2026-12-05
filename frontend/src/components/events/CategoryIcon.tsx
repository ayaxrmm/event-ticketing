import type { EventCategory } from '../../api/types';

const ICON: Record<EventCategory, string> = { CONCERT: '🎤', THEATRE: '🎭', SPORT: '🏟', CONFERENCE: '💡', OTHER: '✨' };
export const categoryIcon = (c: EventCategory) => ICON[c];
