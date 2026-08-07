# SEMS Frontend - Installation Summary

## ✅ Successfully Installed

### 1. **Animate UI** (via Motion)
- **Package**: `motion` (formerly Framer Motion)
- **Purpose**: Production-ready animation library for React
- **Location**: `node_modules/motion`
- **Usage**: Import animated components and hooks from `motion`

### 2. **Lenis** (Smooth Scroll)
- **Package**: `lenis@^1.3.25`
- **Purpose**: Lightweight smooth scroll library
- **Location**: `node_modules/lenis`
- **Hook**: `src/hooks/useLenis.ts` - Custom hook for initialization
- **Features**:
  - Smooth scrolling with configurable easing
  - Touch and wheel support
  - Works with all frameworks
  - Accessible and performant

### 3. **Gstack** (Claude Code Toolkit)
- **Location**: `~/.claude/skills/gstack`
- **Binary**: `browse.exe` built successfully
- **Purpose**: 23+ AI-powered slash commands for Claude Code
- **Available Skills**:
  - `/review` - Code review
  - `/qa` - Quality assurance
  - `/ship` - Deployment
  - `/office-hours` - Design consultation
  - `/plan-ceo-review` - Executive review
  - `/design-review` - Design feedback
  - And many more...

### 4. **Inspira UI** - SKIPPED
- **Reason**: Vue/Nuxt only - not compatible with React
- **Alternative Considered**: Aceternity UI for React animations

## 📦 Project Dependencies Installed

### Core
- React 19
- React Router DOM v7
- TypeScript

### UI & Styling
- Tailwind CSS
- shadcn/ui components (Radix primitives)
- Lucide React (icons)
- Class Variance Authority
- clsx + tailwind-merge

### State & Data
- TanStack Query v5
- React Hook Form
- Zod (validation)

### Animation
- Motion (Framer Motion)
- Lenis (smooth scroll)

### Charts
- Recharts

## 🎨 Project Structure

```
apps/frontend/
├── src/
│   ├── components/      # Reusable components
│   ├── pages/           # Page components
│   ├── hooks/           # Custom hooks
│   │   └── useLenis.ts  # Lenis smooth scroll
│   ├── services/        # API services
│   ├── stores/          # State management
│   ├── types/           # TypeScript types
│   ├── utils/           # Utility functions
│   ├── lib/             # Core libraries
│   │   └── utils.ts     # cn() helper
│   ├── styles/          # Global styles
│   │   └── globals.css  # Tailwind + theme
│   ├── App.tsx          # Root component
│   └── main.tsx         # Entry point
├── index.html
├── package.json
├── tsconfig.json
├── vite.config.ts
├── tailwind.config.js
└── postcss.config.js
```

## 🚀 Quick Start

### Start Development Server
```bash
cd apps/frontend
npm run dev
```

Access at: http://localhost:5173

### Build for Production
```bash
npm run build
```

### Preview Production Build
```bash
npm run preview
```

## 🔧 Gstack Usage

Gstack is now available in Claude Code. Try these commands:

- `/office-hours` - Get design and architecture help
- `/review` - Review code changes
- `/qa` - Test your application
- `/ship` - Deploy to production

### Upgrade Gstack
```bash
/gstack-upgrade
```

## 📚 Lenis Usage

The Lenis smooth scroll is already initialized in the app via the `useLenis` hook.

### Configuration Options
```typescript
const lenis = new Lenis({
  duration: 1.2,           // Animation duration
  easing: (t) => ...,      // Easing function
  orientation: 'vertical', // Scroll direction
  smoothWheel: true,       // Smooth wheel scrolling
  touchMultiplier: 2,      // Touch sensitivity
})
```

### Prevent Scroll on Elements
Add `data-lenis-prevent` attribute to prevent Lenis from handling scroll on specific elements.

## 🎯 Next Steps

1. **Start the backend**:
   ```bash
   cd apps/backend
   ./mvnw spring-boot:run
   ```

2. **Start the frontend**:
   ```bash
   cd apps/frontend
   npm run dev
   ```

3. **Access the application**:
   - Frontend: http://localhost:5173
   - Backend API: http://localhost:8080/api
   - Swagger UI: http://localhost:8080/api/swagger-ui.html

## 📝 Environment Variables

Create `.env` file in `apps/frontend/`:
```env
VITE_API_BASE_URL=http://localhost:8080/api
```

## 🎨 Theme

The project includes a complete dark/light theme system using CSS variables. Toggle by adding/removing the `dark` class on the `<html>` element.

### Theme Variables
- `--background` / `--foreground`
- `--primary` / `--primary-foreground`
- `--secondary` / `--secondary-foreground`
- `--muted` / `--muted-foreground`
- `--accent` / `--accent-foreground`
- `--destructive` / `--destructive-foreground`
- `--border`, `--input`, `--ring`
- `--radius`

---

Built with ❤️ for THDC India Limited
