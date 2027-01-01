import type { Metadata } from 'next';

import { PageNotFound } from '@/components/page-not-found';
import { StoreFrame } from '@/components/store-frame';
import { commonMessages } from '@/lib/labels';

export const metadata: Metadata = { title: commonMessages.pageNotFound };

/** 정해진 경로가 없는 주소는 어느 폴더의 틀도 쓰지 않으므로 여기서 고객 화면의 틀을 씌운다. */
export default function NotFound() {
  return (
    <StoreFrame>
      <PageNotFound />
    </StoreFrame>
  );
}
