import type { Member } from './session';

/** 로그인한 회원을 보낼 경로. @param next 보던 화면의 경로. 없으면 null */
export function homePathOf(member: Member, next: string | null): string {
  return next ?? (member.role === 'ADMIN' ? '/admin' : '/');
}
