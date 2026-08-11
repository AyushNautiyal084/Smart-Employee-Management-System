/**
 * Shared chart color palette for the SEMS dashboard.
 * Semantic tokens map to Tailwind CSS variables in both light and dark modes.
 * Recharts requires hex strings for Cell fill, so we use HSL-computed values.
 *
 * For dark mode support, each semantic color has a light and dark variant.
 * We use the light variant by default; charts inside cards (which carry
 * the bg-card class) will inherit the correct theme via CSS variables.
 */

// Raw HSL values (no alpha) — computed from the design system tokens
const LIGHT = {
  primary:      'hsl(221, 83%, 53%)',   // blue-500
  success:      'hsl(142, 71%, 45%)',   // green-500
  warning:      'hsl(38, 92%, 50%)',    // amber-500
  destructive:  'hsl(0, 84%, 60%)',     // red-500
  accent:       'hsl(271, 91%, 65%)',   // purple-500
  muted:        'hsl(215, 16%, 47%)',   // slate-500
  secondary:    'hsl(199, 89%, 48%)',   // sky-500
  tertiary:     'hsl(160, 84%, 39%)',   // emerald-500
  rose:         'hsl(350, 89%, 60%)',   // rose-500
  orange:       'hsl(24, 95%, 53%)',    // orange-500
} as const

// Cell fill colors for Recharts — array is used in order for PieChart Cells
export const CHART_PALETTE: string[] = [
  LIGHT.primary,
  LIGHT.success,
  LIGHT.warning,
  LIGHT.accent,
  LIGHT.secondary,
  LIGHT.tertiary,
  LIGHT.rose,
  LIGHT.orange,
  LIGHT.muted,
]

// Semantic color map — useful for <Line stroke="..."> or <Bar fill="..."> keys
export const CHART_COLORS = {
  /** Attendance / present */
  primary:     LIGHT.primary,
  /** Approved / success state */
  success:     LIGHT.success,
  /** Warning / late */
  warning:     LIGHT.warning,
  /** Absent / rejected / destructive */
  destructive: LIGHT.destructive,
  /** Accent / purple */
  accent:      LIGHT.accent,
  /** Muted / neutral */
  muted:       LIGHT.muted,
  /** Secondary / sky */
  secondary:   LIGHT.secondary,
  /** Tertiary / emerald */
  tertiary:    LIGHT.tertiary,
  /** Rose */
  rose:        LIGHT.rose,
  /** Orange */
  orange:      LIGHT.orange,
} as const

// Named palettes for specific chart contexts
export const ATTENDANCE_CHART_COLORS = {
  present:      LIGHT.success,
  absent:       LIGHT.destructive,
  late:         LIGHT.warning,
  halfDay:      LIGHT.orange,
  onLeave:      LIGHT.muted,
  workFromHome: LIGHT.tertiary,
} as const

export const LEAVE_TYPE_CHART_COLORS: Record<string, string> = {
  CL:   LIGHT.primary,
  PL:   LIGHT.accent,
  SL:   LIGHT.warning,
  EL:   LIGHT.success,
  ML:   LIGHT.rose,
  LWP:  LIGHT.muted,
  RH:   LIGHT.secondary,
  OPTIONAL: LIGHT.tertiary,
}

export const LEAVE_STATUS_CHART_COLORS: Record<string, string> = {
  APPROVED:  LIGHT.success,
  PENDING:   LIGHT.warning,
  REJECTED:  LIGHT.destructive,
  CANCELLED: LIGHT.muted,
}
