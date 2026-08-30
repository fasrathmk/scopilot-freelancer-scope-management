/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'system-ui', 'Segoe UI', 'sans-serif'],
      },
      colors: {
        brand: {
          gold: '#EBAE29',
          teal: '#589C80',
          ink: '#132228',
          cream: '#F5EED2',
          canvas: '#F4F4F1',
        },
        accent: {
          DEFAULT: '#589C80',
          dark: '#457866',
        },
      },
      boxShadow: {
        card: '0 1px 2px rgba(19, 34, 40, 0.04), 0 1px 3px rgba(19, 34, 40, 0.03)',
      },
      borderRadius: {
        card: '0.75rem',
      },
    },
  },
  plugins: [],
}
