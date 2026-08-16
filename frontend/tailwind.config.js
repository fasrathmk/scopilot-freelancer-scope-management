/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'system-ui', 'Segoe UI', 'sans-serif'],
      },
      colors: {
        ink: {
          950: '#111827',
          700: '#374151',
          500: '#6b7280',
          400: '#9ca3af',
        },
        accent: {
          DEFAULT: '#3f4c7a',
          dark: '#323c62',
        },
      },
      boxShadow: {
        card: '0 1px 2px rgba(17, 24, 39, 0.04)',
      },
    },
  },
  plugins: [],
}
