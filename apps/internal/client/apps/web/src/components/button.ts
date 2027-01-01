const BASE =
  'inline-flex min-h-12 cursor-pointer items-center justify-center border px-5.5 text-sm font-semibold transition-colors duration-150 disabled:cursor-default disabled:opacity-60';

/** 링크와 버튼이 같은 모양을 쓴다. */
export const buttonStyles = {
  primary: `${BASE} border-black bg-black text-white hover:bg-white hover:text-black`,
  secondary: `${BASE} border-control bg-white text-ink hover:border-black hover:bg-black hover:text-white`,
  /** 표 안에 여러 개를 둘 때 */
  small:
    'inline-flex min-h-9 cursor-pointer items-center justify-center whitespace-nowrap border border-control bg-white px-3 text-[13px] font-semibold text-ink transition-colors duration-150 hover:border-black hover:bg-black hover:text-white',
  brand: `${BASE} border-brand bg-brand text-white hover:bg-white hover:text-brand`,
} as const;
