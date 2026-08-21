/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        maryam: {
          bg: '#0D1117',
          surface: '#161B22',
          card: '#1F242C',
          border: '#30363D',
          primary: '#00E5FF',
          accent: '#10B981',
          hover: '#262C36',
          muted: '#8B949E'
        }
      }
    },
  },
  plugins: [],
}
