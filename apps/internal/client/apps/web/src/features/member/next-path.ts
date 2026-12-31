const BASE = 'http://localhost';

/** 로그인한 뒤 다른 사이트로 보내지 않도록, 이 사이트 안의 경로만 돌려주고 나머지는 홈으로 바꾼다. */
export function safeNextPath(value: string | null): string {
  if (!value?.startsWith('/')) {
    return '/';
  }
  // 브라우저는 `/\`나 `/<탭>/`도 다른 사이트의 주소로 읽으므로 같은 방법으로 해석해 확인한다.
  const url = URL.parse(value, BASE);
  if (url?.origin !== BASE || url.pathname.startsWith('//')) {
    return '/';
  }
  return url.pathname + url.search + url.hash;
}

export function loginHref(next: string): string {
  return withNext('/login', next);
}

export function signUpHref(next: string): string {
  return withNext('/signup', next);
}

function withNext(path: string, next: string): string {
  return next === '/' ? path : `${path}?${new URLSearchParams({ next })}`;
}
