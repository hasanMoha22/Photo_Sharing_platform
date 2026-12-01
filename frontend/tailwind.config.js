/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#f2f4ff',
          100: '#e6e9ff',
          200: '#c3caff',
          300: '#9fabff',
          400: '#7c8dff',
          500: '#5b6bf5',
          600: '#4551d6',
          700: '#333ead',
          800: '#252d80',
          900: '#181d54'
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif']
      }
    }
  },
  plugins: []
}
