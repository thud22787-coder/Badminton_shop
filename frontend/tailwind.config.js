/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        // Cam vận động — giữ tinh thần màu cũ nhưng đủ thang độ.
        // Trước đây config chỉ có 50/100/500/600/700, trong khi code dùng cả 200/300/400/800:
        // những lớp đó im lặng không có tác dụng. Định nghĩa đủ để hết tình trạng đó.
        brand: {
          50: '#fff7ed',
          100: '#ffedd5',
          200: '#fed7aa',
          300: '#fdba74',
          400: '#fb923c',
          500: '#f97316',
          600: '#ea580c',
          700: '#c2410c',
          800: '#9a3412',
          900: '#7c2d12',
        },
        // Nền tối cho hero/footer — chất thể thao nằm ở tương phản mạnh, không phải xám nhạt.
        ink: {
          50: '#f4f5f7',
          100: '#e4e6eb',
          200: '#c7cbd4',
          400: '#7a8296',
          600: '#3d4459',
          700: '#2b3145',
          800: '#1c2133',
          900: '#0f1320',
        },
        // Xanh volt làm điểm nhấn tốc độ (giá khuyến mãi, nhãn NEW).
        volt: {
          300: '#d8f34a',
          400: '#c4e620',
          500: '#a8c800',
        },
      },
      fontFamily: {
        // Barlow Condensed cho tiêu đề: chữ hẹp, đậm — chất thể thao. Có bộ ký tự tiếng Việt.
        display: ['"Barlow Condensed"', 'Oswald', 'Impact', 'sans-serif'],
        // Be Vietnam Pro thiết kế riêng cho tiếng Việt, dấu không bị chồng.
        sans: ['"Be Vietnam Pro"', 'Inter', 'system-ui', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 2px rgba(15,19,32,.06), 0 8px 24px -12px rgba(15,19,32,.18)',
        'card-hover': '0 2px 4px rgba(15,19,32,.08), 0 16px 32px -12px rgba(15,19,32,.28)',
      },
      backgroundImage: {
        'court-lines':
          'repeating-linear-gradient(115deg, transparent 0 22px, rgba(255,255,255,.05) 22px 23px)',
      },
      keyframes: {
        'slide-up': {
          '0%': { opacity: '0', transform: 'translateY(8px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
      },
      animation: {
        'slide-up': 'slide-up .22s ease-out',
      },
    },
  },
  plugins: [],
}
