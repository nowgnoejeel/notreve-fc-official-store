import type { ComponentProps, ReactNode } from 'react';

/** 버튼 모양의 라디오. 이름이 같은 것끼리 하나만 고를 수 있다. */
export function RadioButton({ children, ...props }: Omit<ComponentProps<'input'>, 'type'> & { children: ReactNode }) {
  return (
    <label className="relative block">
      <input type="radio" {...props} className="peer absolute inset-0 size-full cursor-pointer opacity-0 disabled:cursor-default" />
      <span className="grid min-h-12 place-items-center border border-control px-2 py-1 text-center text-sm font-semibold transition-colors duration-150 peer-checked:border-black peer-checked:bg-black peer-checked:text-white peer-focus-visible:outline-3 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-[#ffa800] peer-disabled:border-line peer-disabled:bg-surface peer-disabled:text-muted peer-enabled:peer-not-checked:peer-hover:border-black peer-enabled:peer-not-checked:peer-hover:bg-surface">
        <span>{children}</span>
      </span>
    </label>
  );
}
