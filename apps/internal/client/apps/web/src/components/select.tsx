import type { ComponentProps } from 'react';

/** 모양은 globals.css의 .select에 있다. 목록까지 꾸밀 수 없는 브라우저에서는 목록만 기본 모양으로 나온다. */
export function Select({ className = '', ...props }: ComponentProps<'select'>) {
  return <select {...props} className={`select ${className}`} />;
}
