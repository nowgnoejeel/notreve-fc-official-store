/** 없거나 같은 이름이 여러 번 온 값은 null */
export function singleParam(value: string | string[] | undefined): string | null {
  return typeof value === 'string' ? value : null;
}
