import type { ServiceState } from '../api/types';

const BODY_COLORS = ['#f4f4f4', '#2f3b52', '#8b1e1e', '#3d6b4f', '#c9a227', '#4a6fa5', '#6b6b6b', '#1f1f1f'];
const SKY: Record<ServiceState, [string, string]> = {
  OK: ['#a9c7a2', '#e3eadf'],
  UPCOMING: ['#c9bd7a', '#ece6c6'],
  OVERDUE: ['#c99a92', '#eedad6'],
};

/**
 * Иллюстрация автомобиля вместо фотографии (в API нет фото).
 * Цвет кузова зависит от id, фон — от состояния ТО, на номерном знаке — госномер.
 */
export function CarImage({
  id,
  plate,
  state,
  className,
}: {
  id: number;
  plate: string;
  state: ServiceState;
  className?: string;
}) {
  const body = BODY_COLORS[id % BODY_COLORS.length];
  const light = ['#f4f4f4', '#c9a227'].includes(body);
  const [sky1, sky2] = SKY[state];
  const gid = `sky-${id}`;
  return (
    <svg className={className} viewBox="0 0 320 200" preserveAspectRatio="xMidYMid slice" role="img"
      aria-label={`Автомобиль ${plate}`}>
      <defs>
        <linearGradient id={gid} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor={sky1} />
          <stop offset="1" stopColor={sky2} />
        </linearGradient>
      </defs>
      <rect width="320" height="200" fill={`url(#${gid})`} />
      {/* деревья и забор на фоне */}
      <g fill="#58705a" opacity="0.55">
        <path d="M18 130 L38 60 L58 130 Z" />
        <path d="M262 130 L284 50 L306 130 Z" />
        <path d="M230 130 L246 80 L262 130 Z" />
      </g>
      <rect x="0" y="118" width="320" height="16" fill="#7a5a44" opacity="0.45" />
      <rect x="0" y="150" width="320" height="50" fill="#6e6e6e" />
      <rect x="0" y="150" width="320" height="50" fill="#000" opacity="0.08" />
      {/* тень */}
      <ellipse cx="160" cy="186" rx="118" ry="10" fill="#000" opacity="0.3" />
      {/* кузов, вид спереди */}
      <path d="M70 110 Q80 72 110 66 L210 66 Q240 72 250 110 Z" fill={body} />
      <path d="M92 106 Q100 80 118 76 L202 76 Q220 80 228 106 Z" fill="#26323d" opacity="0.85" />
      <path d="M104 100 Q110 84 122 82 L170 82 L150 100 Z" fill="#fff" opacity="0.12" />
      <path d="M48 114 Q52 104 70 104 L250 104 Q268 104 272 114 L276 156 Q276 170 262 170 L58 170 Q44 170 44 156 Z"
        fill={body} />
      <path d="M48 114 Q52 104 70 104 L250 104 Q268 104 272 114 L272 120 L48 120 Z" fill="#fff" opacity={light ? 0.25 : 0.12} />
      {/* фары */}
      <path d="M58 124 L104 126 L100 140 L60 138 Z" fill="#f2f2e8" stroke="#555" strokeWidth="2" />
      <path d="M262 124 L216 126 L220 140 L260 138 Z" fill="#f2f2e8" stroke="#555" strokeWidth="2" />
      {/* решётка */}
      <rect x="114" y="124" width="92" height="20" rx="4" fill="#2b2b2b" />
      <path d="M118 130 H202 M118 136 H202 M118 141 H202" stroke="#555" strokeWidth="2" />
      {/* бампер */}
      <rect x="50" y="150" width="220" height="14" rx="6" fill="#000" opacity="0.22" />
      {/* колёса */}
      <rect x="56" y="164" width="30" height="18" rx="4" fill="#1d1d1d" />
      <rect x="234" y="164" width="30" height="18" rx="4" fill="#1d1d1d" />
      {/* номерной знак */}
      <rect x="122" y="148" width="76" height="20" rx="3" fill="#fff" stroke="#222" strokeWidth="1.5" />
      <text x="160" y="162.5" textAnchor="middle" fontFamily="Rubik, Arial, sans-serif" fontWeight="700"
        fontSize="12" fill="#111">
        {plate.length > 10 ? plate.slice(0, 10) : plate}
      </text>
    </svg>
  );
}
